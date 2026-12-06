package com.whxinna.kmp.config

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RemoteConfig(
    val schemaVersion: Int = 1,
    val minSupportedVersionCode: Int = 0,
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val forceUpdate: Boolean = false,
    val downloadUrl: String = DEFAULT_RELEASE_URL,
    val changelog: String = "",
    val announcement: RemoteAnnouncement = RemoteAnnouncement(),
    val killSwitch: RemoteKillSwitch = RemoteKillSwitch()
) {
    fun hasUpdate(currentVersionCode: Int): Boolean =
        latestVersionCode > currentVersionCode && currentVersionCode > 0

    fun isBelowMinVersion(currentVersionCode: Int): Boolean =
        minSupportedVersionCode > 0 && currentVersionCode > 0 && currentVersionCode < minSupportedVersionCode

    fun isBlocked(currentVersionCode: Int): Boolean =
        killSwitch.enabled || isBelowMinVersion(currentVersionCode)

    companion object {
        const val DEFAULT_REPO_URL = "https://github.com/KazemiyaMione/whxinna-kmp"
        const val DEFAULT_RELEASE_URL = "https://github.com/KazemiyaMione/whxinna-kmp/releases/latest"

        val DEFAULT_CONFIG_URLS: List<String> = listOf(
            "https://cdn.jsdelivr.net/gh/KazemiyaMione/whxinna-kmp@main/remote-config.json",
            "https://fastly.jsdelivr.net/gh/KazemiyaMione/whxinna-kmp@main/remote-config.json",
            "https://raw.githubusercontent.com/KazemiyaMione/whxinna-kmp/main/remote-config.json",
            "https://gh-proxy.com/https://raw.githubusercontent.com/KazemiyaMione/whxinna-kmp/main/remote-config.json",
            "https://ghfast.top/https://raw.githubusercontent.com/KazemiyaMione/whxinna-kmp/main/remote-config.json"
        )

        val json: Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

        fun parseOrNull(raw: String): RemoteConfig? = runCatching {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@runCatching null
            json.decodeFromString(serializer(), trimmed)
        }.getOrNull()
    }
}

@Serializable
data class RemoteAnnouncement(
    val id: String = "",
    val enabled: Boolean = false,
    val title: String = "",
    val message: String = "",
    val linkUrl: String = ""
)

@Serializable
data class RemoteKillSwitch(
    val enabled: Boolean = false,
    val title: String = "应用已停止服务",
    val message: String = "当前客户端已通过远程配置暂停使用，请前往仓库查看最新公告。",
    val linkUrl: String = RemoteConfig.DEFAULT_REPO_URL
)
