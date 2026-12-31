package com.example.netallinone

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.netallinone.apn.ApnHelper
import com.example.netallinone.data.PresetRepository
import com.example.netallinone.net.SpeedProbe
import com.example.netallinone.security.CredentialVault
import com.example.netallinone.vpn.CoreVpnService
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var vault: CredentialVault
    private var isConnected = false

    private lateinit var tvStatus: TextView
    private lateinit var tvPermissions: TextView
    private lateinit var spPreset: Spinner
    private lateinit var etHost: EditText
    private lateinit var etPort: EditText
    private lateinit var etUser: EditText
    private lateinit var etPass: EditText
    private lateinit var etDns: EditText
    private lateinit var etMtu: EditText
    private lateinit var etGamePkg: EditText
    private lateinit var cbGameOnly: CheckBox
    private lateinit var btnConnect: Button

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startTunnel()
        } else {
            tvStatus.text = "Trạng thái: Chưa cấp quyền VPN"
        }
    }

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        updatePermissionSummary()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        vault = CredentialVault(this)

        tvStatus = findViewById(R.id.tvStatus)
        tvPermissions = findViewById(R.id.tvPermissions)
        spPreset = findViewById(R.id.spPreset)
        etHost = findViewById(R.id.etHost)
        etPort = findViewById(R.id.etPort)
        etUser = findViewById(R.id.etUser)
        etPass = findViewById(R.id.etPass)
        etDns = findViewById(R.id.etDns)
        etMtu = findViewById(R.id.etMtu)
        etGamePkg = findViewById(R.id.etGamePkg)
        cbGameOnly = findViewById(R.id.cbGameOnly)
        btnConnect = findViewById(R.id.btnConnect)

        val btnScanPorts: Button = findViewById(R.id.btnScanPorts)
        val btnOpenApn: Button = findViewById(R.id.btnOpenApn)
        val btnRequestPerms: Button = findViewById(R.id.btnRequestPerms)

        setupPresets()
        loadSavedFields()
        updatePermissionSummary()

        btnScanPorts.setOnClickListener {
            val host = etHost.text.toString().trim()
            if (host.isEmpty()) {
                tvStatus.text = "Trạng thái: Nhập Host trước khi quét cổng"
                return@setOnClickListener
            }
            tvStatus.text = "Trạng thái: Đang quét cổng trên $host..."
            lifecycleScope.launch {
                val openPorts = SpeedProbe.scanPorts(host, PresetRepository.commonPorts)
                if (openPorts.isNotEmpty()) {
                    val best = openPorts.first()
                    etPort.setText(best.port.toString())
                    tvStatus.text = "Cổng nhanh nhất: ${best.port} (${best.latencyMs} ms)"
                } else {
                    tvStatus.text = "Không phát hiện cổng mở trong danh sách mẫu"
                }
            }
        }

        btnConnect.setOnClickListener {
            if (!isConnected) {
                requestVpnAndStart()
            } else {
                stopTunnel()
            }
        }

        btnOpenApn.setOnClickListener {
            val apn = PresetRepository.defaultApns[1].copy(
                proxy = etHost.text.toString().trim(),
                port = etPort.text.toString().trim(),
                username = etUser.text.toString().trim()
            )
            ApnHelper.copyApnToClipboard(this, apn)
            ApnHelper.openApnSettings(this)
        }

        btnRequestPerms.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            val prep = VpnService.prepare(this)
            if (prep != null) vpnPermissionLauncher.launch(prep)
        }
    }

    private fun setupPresets() {
        val labels = PresetRepository.defaultProxies.map { "${it.name} - ${it.host}:${it.port}" }
        spPreset.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        spPreset.setOnItemSelectedListener(object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?,
                view: android.view.View?,
                position: Int,
                id: Long
            ) {
                val item = PresetRepository.defaultProxies[position]
                etHost.setText(item.host)
                etPort.setText(item.port.toString())
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        })
    }

    private fun loadSavedFields() {
        etHost.setText(vault.loadHost())
        etPort.setText(vault.loadPort().toString())
        etUser.setText(vault.loadUsername())
        etPass.setText(vault.loadPassword())
        etDns.setText(vault.loadDns())
        etMtu.setText(vault.loadMtu().toString())
    }

    private fun requestVpnAndStart() {
        val prep = VpnService.prepare(this)
        if (prep != null) {
            vpnPermissionLauncher.launch(prep)
        } else {
            startTunnel()
        }
    }

    private fun startTunnel() {
        val host = etHost.text.toString().trim()
        val port = etPort.text.toString().trim().toIntOrNull() ?: 0
        val user = etUser.text.toString().trim()
        val pass = etPass.text.toString()
        val dns = etDns.text.toString().trim().ifEmpty { "1.1.1.1" }
        val mtu = etMtu.text.toString().trim().toIntOrNull()?.coerceIn(1280, 1500) ?: 1380

        vault.saveCredentials(host, port, user, pass, dns, mtu)

        val intent = Intent(this, CoreVpnService::class.java).apply {
            action = CoreVpnService.ACTION_CONNECT
            putExtra(CoreVpnService.EXTRA_HOST, host)
            putExtra(CoreVpnService.EXTRA_PORT, port)
            putExtra(CoreVpnService.EXTRA_DNS, dns)
            putExtra(CoreVpnService.EXTRA_MTU, mtu)
            putExtra(CoreVpnService.EXTRA_GAME_PKG, etGamePkg.text.toString().trim())
            putExtra(CoreVpnService.EXTRA_GAME_ONLY, cbGameOnly.isChecked)
        }
        startService(intent)

        isConnected = true
        btnConnect.text = "NGẮT KẾT NỐI"
        tvStatus.text = "Trạng thái: Đang kết nối ($host:$port)"
    }

    private fun stopTunnel() {
        val intent = Intent(this, CoreVpnService::class.java).apply {
            action = CoreVpnService.ACTION_DISCONNECT
        }
        startService(intent)
        isConnected = false
        btnConnect.text = "KẾT NỐI"
        tvStatus.text = "Trạng thái: Đã ngắt kết nối"
    }

    private fun updatePermissionSummary() {
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        val vpnPrepared = VpnService.prepare(this) == null
        tvPermissions.text = "Quyền: VPN=${if (vpnPrepared) "OK" else "Cần cấp"} | Thông báo=${if (notifOk) "OK" else "Cần cấp"} | APN=Copy & Mở hệ thống"
    }
}
