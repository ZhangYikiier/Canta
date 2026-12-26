package io.github.samolego.canta.data.bloat

import io.github.samolego.canta.data.AppBlobStorage
import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.util.LogUtils
import io.github.samolego.canta.util.currentTimeMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.concurrent.Volatile

const val DEFAULT_BLOAT_URL =
    "https://raw.githubusercontent.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/main/resources/assets/uad_lists.json"
const val DEFAULT_BLOAT_COMMITS_URL =
    "https://api.github.com/repos/Universal-Debloater-Alliance/universal-android-debloater-next-generation/commits?path=resources%2Fassets%2Fuad_lists.json"

/** An app's entry in the UAD bloat list. */
data class BloatData(
    internal val description: String?,
    internal val badgeInfo: AppBadgeInfo?,
)

/**
 * Provides the UAD bloat list, cached in [cache] and refreshed from GitHub
 * when a newer commit exists (and the user allows auto-updates).
 *
 * A usable cached list is never thrown away because of a failed download,
 * and a corrupt cache is replaced by a fresh download.
 */
class BloatRepository(
    private val fetcher: HttpTextFetcher,
    private val cache: AppBlobStorage,
    private val settings: CantaSettings,
    private val workDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private companion object {
        const val TAG = "BloatRepository"
        const val REMOTE_CHECK_COOLDOWN_MS = 5 * 60 * 1000L
        const val NETWORK_TIMEOUT_MS = 8_000L
    }

    @Volatile
    private var memoryCache: Map<String, BloatData>? = null

    @Volatile
    private var lastRemoteCheckMs: Long = 0L

    /** Returns the already-parsed in-memory bloat list, or null if not yet loaded. */
    fun peekCached(): Map<String, BloatData>? = memoryCache

    /** Clears the in-memory parsed list when the OS reports memory pressure. */
    fun clearMemoryCache() {
        memoryCache = null
    }

    /** Retains only entries matching packages installed on the current device to shrink Java heap. */
    fun retainOnly(packageNames: Set<String>) {
        val current = memoryCache ?: return
        if (current.size <= packageNames.size) return
        val trimmed = HashMap<String, BloatData>(packageNames.size)
        for (pkg in packageNames) {
            current[pkg]?.let { trimmed[pkg] = it }
        }
        memoryCache = trimmed
    }

    suspend fun load(): Map<String, BloatData> {
        val cached = memoryCache ?: withContext(workDispatcher) { readCache() }?.also { memoryCache = it }
        if (cached == null) {
            LogUtils.i(TAG, "本地无标注列表缓存，正在下载")
        } else if (!settings.autoUpdateBloatListFlow.first()) {
            LogUtils.i(TAG, "自动更新标注列表已关闭，使用本地缓存")
            return cached
        } else if (lastRemoteCheckMs > 0L && currentTimeMillis() - lastRemoteCheckMs < REMOTE_CHECK_COOLDOWN_MS) {
            return cached
        }

        if (cached != null) {
            lastRemoteCheckMs = currentTimeMillis()
        }

        // Empty when unknown (offline, rate limited, timed out, ...).
        val remoteHash = fetchLatestHash()
        if (cached != null) {
            if (remoteHash.isEmpty()) {
                LogUtils.w(TAG, "无法检查标注列表更新，继续使用本地缓存")
                return cached
            }
            val needsUpdate = remoteHash != settings.latestCommitHashFlow.first()
            LogUtils.i(TAG, "标注列表是否需要更新：$needsUpdate（提交 ${remoteHash.take(7)}）")
            if (!needsUpdate) return cached
        }

        val start = currentTimeMillis()
        val raw = fetchBloatList() ?: return cached.orEmpty()
        val parsed = try {
            withContext(workDispatcher) { parseBloatList(raw) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LogUtils.e(TAG, "下载的标注列表格式无效", e)
            return cached.orEmpty()
        }

        memoryCache = parsed
        lastRemoteCheckMs = currentTimeMillis()
        try {
            // Persist a stripped compact JSON keeping only fields the app reads (~70% smaller on disk).
            val compact = withContext(workDispatcher) { serializeCompactBloatList(parsed) }
            cache.write(compact.encodeToByteArray())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LogUtils.e(TAG, "缓存标注列表失败", e)
        }
        if (remoteHash.isNotEmpty()) settings.setLatestCommitHash(remoteHash)
        LogUtils.i(TAG, "已更新标注列表，耗时 ${currentTimeMillis() - start}ms（共 ${parsed.size} 条，提交 ${remoteHash.take(7)}）")
        return parsed
    }

    /** The cached list, or null if there is none or it can't be parsed. */
    private fun readCache(): Map<String, BloatData>? =
        runCatching { cache.read()?.decodeToString()?.let(::parseBloatList) }
            .onFailure { LogUtils.w(TAG, "忽略损坏的标注列表缓存：$it") }
            .getOrNull()

    private suspend fun fetchLatestHash(): String = try {
        val url = settings.commitsUrlFlow.first()
        val body = withTimeoutOrNull(NETWORK_TIMEOUT_MS) {
            fetcher.getText(url, NETWORK_TIMEOUT_MS)
        }
        if (body == null) {
            LogUtils.w(TAG, "检查标注列表更新超时（${NETWORK_TIMEOUT_MS}ms）")
            ""
        } else {
            parseLatestHash(body)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        LogUtils.e(TAG, "检查标注列表更新失败", e)
        ""
    }

    private suspend fun fetchBloatList(): String? = try {
        val url = settings.bloatListUrlFlow.first()
        withTimeoutOrNull(NETWORK_TIMEOUT_MS) {
            fetcher.getText(url, NETWORK_TIMEOUT_MS)
        }.also {
            if (it == null) LogUtils.w(TAG, "下载标注列表超时（${NETWORK_TIMEOUT_MS}ms）")
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        LogUtils.e(TAG, "下载标注列表失败", e)
        null
    }
}

@Serializable
private data class RawBloatEntry(
    val description: String? = null,
    val removal: String? = null,
)

private val BloatJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

/** Parses a raw bloat-list JSON string directly into DTOs in a single pass, dropping empty entries. */
private fun parseBloatList(json: String): Map<String, BloatData> {
    val rawMap = BloatJson.decodeFromString<Map<String, RawBloatEntry>>(json)
    val result = HashMap<String, BloatData>(rawMap.size)
    for ((pkg, entry) in rawMap) {
        val desc = entry.description?.takeIf { it.isNotBlank() }
        val badge = entry.removal?.let { AppBadgeInfo.byNameIgnoreCaseOrNull(it) }
        if (desc != null || badge != null) {
            result[pkg] = BloatData(description = desc, badgeInfo = badge)
        }
    }
    return result
}

/** Serializes only non-empty `description` and `removal` fields to shrink on-disk storage and startup parse time. */
private fun serializeCompactBloatList(entries: Map<String, BloatData>): String =
    buildJsonObject {
        entries.forEach { (packageName, data) ->
            val desc = data.description?.takeIf { it.isNotBlank() }
            if (desc != null || data.badgeInfo != null) {
                put(
                    packageName,
                    buildJsonObject {
                        desc?.let { put("description", it) }
                        data.badgeInfo?.let { put("removal", it.name) }
                    },
                )
            }
        }
    }.toString()

/**
 * The latest commit hash from a GitHub commits API response: a JSON array
 * whose first element has a "sha" string. Returns "" when the payload is
 * empty, malformed or has no usable sha, so callers treat it as "unknown"
 * instead of a bogus hash.
 */
private fun parseLatestHash(commits: String): String {
    if (commits.isBlank()) return ""
    return try {
        Json.parseToJsonElement(commits)
            .jsonArray
            .firstOrNull()
            ?.jsonObject
            ?.get("sha")
            ?.jsonPrimitive
            ?.takeIf { it.isString }
            ?.content
            ?.takeIf { it.isNotBlank() }
            .orEmpty()
    } catch (_: Exception) {
        ""
    }
}
