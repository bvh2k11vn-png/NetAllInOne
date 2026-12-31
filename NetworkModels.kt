package com.example.netallinone.data

enum class ProxyType {
    HTTP, SOCKS5
}

data class ProxyConfig(
    val id: String,
    val name: String,
    val type: ProxyType,
    val host: String,
    val port: Int,
    val username: String = "",
    val password: String = "",
    val isPreset: Boolean = false
)

data class ApnConfig(
    val id: String,
    val name: String,
    val apn: String,
    val proxy: String = "",
    val port: String = "",
    val username: String = "",
    val password: String = "",
    val isPreset: Boolean = false
)

object PresetRepository {
    val defaultProxies = listOf(
        ProxyConfig("p1", "Local SOCKS5 (10808)", ProxyType.SOCKS5, "127.0.0.1", 10808, isPreset = true),
        ProxyConfig("p2", "Local HTTP (8080)", ProxyType.HTTP, "127.0.0.1", 8080, isPreset = true),
        ProxyConfig("p3", "Edge Tunnel (443)", ProxyType.HTTP, "proxy.example.com", 443, isPreset = true)
    )

    val defaultApns = listOf(
        ApnConfig("a1", "Mặc định / Không Proxy", "internet", isPreset = true),
        ApnConfig("a2", "Viettel (mẫu)", "v-internet", isPreset = true),
        ApnConfig("a3", "VNPT (mẫu)", "m3-world", isPreset = true),
        ApnConfig("a4", "MobiFone (mẫu)", "m-wap", isPreset = true)
    )

    val commonPorts = listOf(80, 443, 1080, 3128, 8080, 8443, 10808)
}
