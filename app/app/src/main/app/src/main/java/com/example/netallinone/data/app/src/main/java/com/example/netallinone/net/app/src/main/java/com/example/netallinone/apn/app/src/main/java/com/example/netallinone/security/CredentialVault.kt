package com.example.netallinone.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class CredentialVault(context: Context) {
    private val prefs = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "netallinone_vault",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_GCM,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        context.getSharedPreferences("netallinone_fallback", Context.MODE_PRIVATE)
    }

    fun saveCredentials(host: String, port: Int, username: String, password: String, dns: String, mtu: Int) {
        prefs.edit()
            .putString("host", host)
            .putInt("port", port)
            .putString("username", username)
            .putString("password", password)
            .putString("dns", dns)
            .putInt("mtu", mtu)
            .apply()
    }

    fun loadHost(): String = prefs.getString("host", "127.0.0.1").orEmpty()
    fun loadPort(): Int = prefs.getInt("port", 8080)
    fun loadUsername(): String = prefs.getString("username", "").orEmpty()
    fun loadPassword(): String = prefs.getString("password", "").orEmpty()
    fun loadDns(): String = prefs.getString("dns", "1.1.1.1").orEmpty()
    fun loadMtu(): Int = prefs.getInt("mtu", 1380)
}
