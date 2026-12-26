package io.github.samolego.canta.data.bloat

import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.testing.MemoryStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BloatRepositoryTest {

    private val listJson =
        """{"com.a": {"description": "A", "removal": "Recommended", "list": "OEM", "dependencies": ["x"], "neededBy": ["y"]}}"""
    private val cachedJson = """{"com.cached": {"description": "C", "removal": "Expert"}}"""

    /** Serves the commits API and the list; records requested URLs. */
    private class Server(var sha: String? = "new", var listOk: Boolean = true, val list: String) {
        val requests = mutableListOf<String>()
        val fetcher = HttpTextFetcher { url, _ ->
            requests += url
            when {
                "api.github.com" in url && sha != null -> """[{"sha": "$sha"}]"""
                "raw.githubusercontent.com" in url && listOk -> list
                else -> throw IllegalStateException("HTTP 503")
            }
        }
        val listDownloads get() = requests.count { "raw.githubusercontent.com" in it }
    }

    private suspend fun settings(latestHash: String = "", autoUpdate: Boolean = true) =
        CantaSettings(MemoryStorage()).apply {
            setLatestCommitHash(latestHash)
            setAutoUpdateBloatList(autoUpdate)
        }

    @Test
    fun downloadsAndCachesCompactJsonWhenNothingIsCached() = runTest {
        val server = Server(list = listJson)
        val cache = MemoryStorage()
        val settings = settings()

        val bloat = BloatRepository(server.fetcher, cache, settings).load()

        assertEquals(setOf("com.a"), bloat.keys)
        assertEquals(AppBadgeInfo.RECOMMENDED, bloat["com.a"]?.badgeInfo)
        val cachedText = cache.content!!.decodeToString()
        val entry = Json.parseToJsonElement(cachedText).jsonObject["com.a"]!!.jsonObject
        assertTrue("description" in entry && "removal" in entry)
        assertFalse("list" in entry, "unused fields should be stripped from cache")
        assertFalse("dependencies" in entry, "unused fields should be stripped from cache")
        assertFalse("neededBy" in entry, "unused fields should be stripped from cache")
        assertEquals("new", settings.latestCommitHashFlow.first())
    }

    @Test
    fun usesCacheWhenUpToDate() = runTest {
        val server = Server(sha = "same", list = listJson)
        val bloat = BloatRepository(server.fetcher, MemoryStorage(cachedJson.encodeToByteArray()), settings("same")).load()

        assertEquals(setOf("com.cached"), bloat.keys)
        assertEquals(0, server.listDownloads)
    }

    @Test
    fun keepsCacheWhenDownloadFails() = runTest {
        val server = Server(sha = "newer", listOk = false, list = listJson)
        val cache = MemoryStorage(cachedJson.encodeToByteArray())

        val bloat = BloatRepository(server.fetcher, cache, settings("old")).load()

        assertEquals(setOf("com.cached"), bloat.keys)
        assertEquals(cachedJson, cache.content?.decodeToString())
    }

    @Test
    fun replacesCorruptCache() = runTest {
        val server = Server(sha = "same", list = listJson)
        val cache = MemoryStorage("{not json".encodeToByteArray())

        val bloat = BloatRepository(server.fetcher, cache, settings("same")).load()

        assertEquals(setOf("com.a"), bloat.keys)
        val cachedText = cache.content!!.decodeToString()
        assertTrue("com.a" in cachedText)
    }

    @Test
    fun noNetworkWhenAutoUpdateIsOffAndCacheExists() = runTest {
        val server = Server(list = listJson)
        BloatRepository(server.fetcher, MemoryStorage(cachedJson.encodeToByteArray()), settings(autoUpdate = false)).load()
        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun repeatedLoadsWithinCooldownReuseMemoryCache() = runTest {
        val server = Server(sha = "same", list = listJson)
        val repo = BloatRepository(server.fetcher, MemoryStorage(cachedJson.encodeToByteArray()), settings("same"))

        val first = repo.load()
        val firstRequests = server.requests.size
        val second = repo.load()

        assertEquals(setOf("com.cached"), first.keys)
        assertEquals(first, second)
        assertEquals(first, repo.peekCached())
        assertEquals(1, firstRequests)
        assertEquals(firstRequests, server.requests.size)

        repo.clearMemoryCache()
        assertEquals(null, repo.peekCached())
    }

    @Test
    fun dropsEmptyEntriesDuringParseAndCaching() = runTest {
        val raw = """
            {
              "com.keep": {"description": "Keep me", "removal": "Recommended"},
              "com.badge_only": {"description": "  ", "removal": "Expert"},
              "com.empty": {"description": "", "removal": "Unknown"},
              "com.nulls": {}
            }
        """.trimIndent()
        val server = Server(list = raw)
        val cache = MemoryStorage()

        val bloat = BloatRepository(server.fetcher, cache, settings()).load()

        assertEquals(setOf("com.keep", "com.badge_only"), bloat.keys)
        val cachedKeys = Json.parseToJsonElement(cache.content!!.decodeToString()).jsonObject.keys
        assertEquals(setOf("com.keep", "com.badge_only"), cachedKeys)
    }
}
