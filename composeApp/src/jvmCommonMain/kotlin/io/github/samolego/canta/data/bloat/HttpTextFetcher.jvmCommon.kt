package io.github.samolego.canta.data.bloat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.util.zip.GZIPInputStream

internal actual fun createPlatformHttpTextFetcher(): HttpTextFetcher = HttpTextFetcher { url, timeoutMs ->
    withContext(Dispatchers.IO) {
        val timeout = timeoutMs.coerceIn(1_000L, 60_000L).toInt()
        val connection = (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeout
            readTimeout = timeout
            instanceFollowRedirects = true
            useCaches = false
            setRequestProperty("Accept-Encoding", "gzip")
            setRequestProperty("User-Agent", "CantaNeo")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code")
            }
            val rawStream = connection.inputStream
            val stream = if (connection.contentEncoding?.contains("gzip", ignoreCase = true) == true) {
                GZIPInputStream(rawStream)
            } else {
                rawStream
            }
            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
