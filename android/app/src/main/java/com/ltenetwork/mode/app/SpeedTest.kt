package com.ltenetwork.mode.app

import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

data class SpeedTestResult(val pingMs: Long, val downloadMbps: Double, val uploadMbps: Double)

object RealSpeedTest {
    private fun probe(url: String, method: String = "GET", payload: ByteArray? = null): Long {
        val start = System.nanoTime()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10000
            readTimeout = 20000
            useCaches = false
            if (payload != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/octet-stream")
                setFixedLengthStreamingMode(payload.size)
            }
        }
        try {
            if (payload != null) connection.outputStream.use { it.write(payload) }
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("سرور تست پاسخ نداد: HTTP $code")
            connection.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                while (input.read(buffer) != -1) { }
            }
            return (System.nanoTime() - start) / 1_000_000
        } finally { connection.disconnect() }
    }

    fun run(): SpeedTestResult {
        val pings = (1..3).map {
            val start = System.nanoTime()
            val connection = (URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                useCaches = false
            }
            try {
                connection.responseCode
                (System.nanoTime() - start) / 1_000_000
            } finally { connection.disconnect() }
        }
        val ping = pings.sorted()[1]
        val downBytes = 5 * 1024 * 1024
        val downStart = System.nanoTime()
        val downConnection = (URL("https://speed.cloudflare.com/__down?bytes=$downBytes").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 30000
            useCaches = false
        }
        var received = 0L
        try {
            if (downConnection.responseCode !in 200..299) throw IllegalStateException("سرور دانلود در دسترس نیست")
            downConnection.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) { val n = input.read(buffer); if (n < 0) break; received += n }
            }
        } finally { downConnection.disconnect() }
        val downSeconds = ((System.nanoTime() - downStart).coerceAtLeast(1L)) / 1_000_000_000.0
        val download = received * 8.0 / downSeconds / 1_000_000.0

        val uploadPayload = ByteArray(1024 * 1024) { (it % 251).toByte() }
        val upStart = System.nanoTime()
        val upConnection = (URL("https://speed.cloudflare.com/__up").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "application/octet-stream")
            setFixedLengthStreamingMode(uploadPayload.size)
        }
        try {
            upConnection.outputStream.use { it.write(uploadPayload) }
            if (upConnection.responseCode !in 200..299) throw IllegalStateException("سرور آپلود در دسترس نیست")
            try { upConnection.inputStream.use { while (it.read() != -1) { } } } catch (_: Exception) { }
        } finally { upConnection.disconnect() }
        val upSeconds = ((System.nanoTime() - upStart).coerceAtLeast(1L)) / 1_000_000_000.0
        val upload = uploadPayload.size * 8.0 / upSeconds / 1_000_000.0
        return SpeedTestResult(ping, download, upload)
    }
}
