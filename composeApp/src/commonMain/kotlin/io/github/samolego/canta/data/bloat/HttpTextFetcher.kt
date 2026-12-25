package io.github.samolego.canta.data.bloat

/** Minimal platform HTTP GET client used solely for fetching UAD bloat-list metadata. */
fun interface HttpTextFetcher {
    suspend fun getText(url: String, timeoutMs: Long): String
}

internal expect fun createPlatformHttpTextFetcher(): HttpTextFetcher
