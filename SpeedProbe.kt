package com.example.netallinone.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class ProbeResult(
    val host: String,
    val port: Int,
    val latencyMs: Long
)

object SpeedProbe {
    suspend fun measureTcp(host: String, port: Int, timeoutMs: Int = 1400): ProbeResult =
        withContext(Dispatchers.IO) {
            val start = System.nanoTime()
            try {
                Socket().use { socket ->
                    socket.tcpNoDelay = true
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                val elapsedMs = (System.nanoTime() - start) / 1_000_000
                ProbeResult(host, port, elapsedMs)
            } catch (_: Exception) {
                ProbeResult(host, port, -1L)
            }
        }

    suspend fun scanPorts(host: String, ports: List<Int>, timeoutMs: Int = 1200): List<ProbeResult> =
        withContext(Dispatchers.IO) {
            ports.map { port ->
                async { measureTcp(host, port, timeoutMs) }
            }.awaitAll()
                .filter { it.latencyMs >= 0 }
                .sortedBy { it.latencyMs }
        }
}
