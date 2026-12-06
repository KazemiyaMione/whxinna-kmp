package com.whxinna.kmp.config

import com.whxinna.kmp.crypto.currentEpochSeconds
import com.whxinna.kmp.network.WhxinnaApi
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.withTimeoutOrNull

class RemoteConfigClient(
    private val httpClient: HttpClient = WhxinnaApi.defaultHttpClient(),
    private val configUrls: List<String> = RemoteConfig.DEFAULT_CONFIG_URLS
) {
    /**
     * Fetches `remote-config.json` across jsDelivr, GitHub Raw, and gh-proxy mirrors
     * with short per-source timeouts and cache busting.
     */
    suspend fun fetch(): Result<RemoteConfig> = runCatching {
        var lastError: Throwable? = null
        val bust = currentEpochSeconds()
        for (url in configUrls) {
            try {
                val sep = if (url.contains('?')) '&' else '?'
                val text = withTimeoutOrNull(PER_SOURCE_TIMEOUT_MS) {
                    val resp = httpClient.get("$url${sep}_t=$bust") {
                        header(HttpHeaders.CacheControl, "no-cache")
                    }
                    if (!resp.status.isSuccess()) {
                        lastError = IllegalStateException("HTTP ${resp.status.value} from $url")
                        null
                    } else {
                        resp.bodyAsText()
                    }
                }
                if (text == null) {
                    if (lastError == null) {
                        lastError = IllegalStateException("Timeout from $url")
                    }
                    continue
                }
                val parsed = RemoteConfig.parseOrNull(text)
                if (parsed != null) {
                    return@runCatching parsed
                } else {
                    lastError = IllegalStateException("远程配置 JSON 解析失败")
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IllegalStateException("无法获取远程更新配置")
    }

    fun close() {
        httpClient.close()
    }

    private companion object {
        const val PER_SOURCE_TIMEOUT_MS = 4_500L
    }
}
