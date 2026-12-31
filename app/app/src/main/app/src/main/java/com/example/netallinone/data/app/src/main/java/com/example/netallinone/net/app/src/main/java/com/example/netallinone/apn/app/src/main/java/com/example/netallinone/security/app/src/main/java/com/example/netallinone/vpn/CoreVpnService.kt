package com.example.netallinone.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.ProxyInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import java.io.IOException

class CoreVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var isRunning = false

    companion object {
        const val ACTION_CONNECT = "com.example.netallinone.CONNECT"
        const val ACTION_DISCONNECT = "com.example.netallinone.DISCONNECT"
        const val EXTRA_HOST = "extra_host"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_DNS = "extra_dns"
        const val EXTRA_MTU = "extra_mtu"
        const val EXTRA_GAME_PKG = "extra_game_pkg"
        const val EXTRA_GAME_ONLY = "extra_game_only"

        private const val CHANNEL_ID = "netallinone_tunnel"
        private const val NOTIF_ID = 202
        private const val TAG = "CoreVpnService"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT -> {
                val host = intent.getStringExtra(EXTRA_HOST).orEmpty()
                val port = intent.getIntExtra(EXTRA_PORT, 0)
                val dns = intent.getStringExtra(EXTRA_DNS).takeUnless { it.isNullOrBlank() } ?: "1.1.1.1"
                val mtu = intent.getIntExtra(EXTRA_MTU, 1380).coerceIn(1280, 1500)
                val gamePkg = intent.getStringExtra(EXTRA_GAME_PKG).orEmpty()
                val gameOnly = intent.getBooleanExtra(EXTRA_GAME_ONLY, false)

                startForeground(NOTIF_ID, buildNotification("Tunnel đang chạy (MTU $mtu, DNS $dns)"))
                startVpn(host, port, dns, mtu, gamePkg, gameOnly)
            }
            ACTION_DISCONNECT -> stopVpn()
        }
        return START_STICKY
    }

    private fun startVpn(
        host: String,
        port: Int,
        dns: String,
        mtu: Int,
        gamePkg: String,
        gameOnly: Boolean
    ) {
        if (isRunning) return
        try {
            val builder = Builder()
                .setSession("NetAllInOne Tunnel")
                .addAddress("10.0.0.2", 32)
                .addDnsServer(dns)
                .addRoute("0.0.0.0", 0)
                .setMtu(mtu)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && host.isNotBlank() && port > 0) {
                builder.setHttpProxy(ProxyInfo.buildDirectProxy(host, port))
            }

            builder.addDisallowedApplication(packageName)
            if (gameOnly && gamePkg.isNotBlank()) {
                builder.addAllowedApplication(gamePkg)
            }

            vpnInterface = builder.establish()
            isRunning = true
            Log.d(TAG, "VPN started: $host:$port")
        } catch (e: Exception) {
            Log.e(TAG, "VPN start failed: ${e.message}")
            stopVpn()
        }
    }

    private fun buildNotification(text: String): Notification {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "NetAllInOne Tunnel",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NetAllInOne")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .build()
    }

    private fun stopVpn() {
        isRunning = false
        try {
            vpnInterface?.close()
            vpnInterface = null
        } catch (_: IOException) {
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }
}
