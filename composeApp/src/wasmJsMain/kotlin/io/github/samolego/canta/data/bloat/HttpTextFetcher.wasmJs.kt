package io.github.samolego.canta.data.bloat

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.withTimeout

internal actual fun createPlatformHttpTextFetcher(): HttpTextFetcher {
    val client = HttpClient()
    return HttpTextFetcher { url, timeoutMs ->
        withTimeout(timeoutMs) {
            client.get(url).bodyAsText()
        }
    }
}
