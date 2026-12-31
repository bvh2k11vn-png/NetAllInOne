package com.example.netallinone.apn

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import com.example.netallinone.data.ApnConfig

object ApnHelper {
    fun openApnSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APN_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_DATA_ROAMING_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallback)
        }
    }

    fun copyApnToClipboard(context: Context, config: ApnConfig) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = buildString {
            appendLine("Name: ${config.name}")
            appendLine("APN: ${config.apn}")
            if (config.proxy.isNotBlank()) appendLine("Proxy: ${config.proxy}")
            if (config.port.isNotBlank()) appendLine("Port: ${config.port}")
            if (config.username.isNotBlank()) appendLine("Username: ${config.username}")
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("APN Config", text))
        Toast.makeText(context, "Đã copy APN: ${config.name}", Toast.LENGTH_SHORT).show()
    }
}
