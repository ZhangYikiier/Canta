package io.github.samolego.canta.ui.viewmodel

import io.github.samolego.canta.data.preset.CantaPresetStore
import io.github.samolego.canta.testing.FakeHandler
import io.github.samolego.canta.testing.FakePlatform
import io.github.samolego.canta.testing.MemoryStorage
import io.github.samolego.canta.testing.installedApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PresetsViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val storage = MemoryStorage()
    private val store = CantaPresetStore(storage)
    // Lazy: viewModelScope picks its dispatcher on creation, which must come after setMain.
    private val viewModel by lazy { PresetsViewModel(store, FakeHandler(apps = installedApps("com.a")), FakePlatform()) }

    /** "success" or "error", whichever callback ran. */
    private fun import(json: String, knownPackages: Set<String> = emptySet()): List<String> {
        val outcome = mutableListOf<String>()
        viewModel.importFromJson(
            jsonString = json,
            knownPackages = knownPackages,
            onSuccess = { outcome += "success" },
            onError = { outcome += "error" },
        )
        return outcome
    }

    @Test
    fun importKeepsOnlyAppsOnThisDevice() = runTest {
        assertEquals(listOf("success"), import("""{"name": "P", "apps": ["com.a", "com.not.here"]}"""))

        assertEquals(listOf(setOf("com.a")), store.presetsFlow.first().map { it.apps })
    }

    @Test
    fun unreadableJsonIsReportedAndNothingSaved() = runTest {
        assertEquals(listOf("error"), import("""{"apps": ["com.a"]}"""))
        assertEquals(listOf("error"), import("   "))

        assertTrue(store.presetsFlow.first().isEmpty())
        assertEquals(0, storage.writes)
    }

    @Test
    fun importRetainsKnownCloakedPackagesNotReturnedByPackageExists() = runTest {
        assertEquals(
            listOf("success"),
            import(
                json = """{"name": "Telemetry", "apps": ["com.a", "com.cloaked.telemetry", "com.missing"], "appActions": {"com.cloaked.telemetry": "disable"}}""",
                knownPackages = setOf("com.cloaked.telemetry"),
            ),
        )

        val saved = store.presetsFlow.first().single()
        assertEquals(setOf("com.a", "com.cloaked.telemetry"), saved.apps)
        assertEquals("disable", saved.appActions["com.cloaked.telemetry"]?.key)
    }

    @Test
    fun failedSaveIsReported() = runTest {
        storage.failWrites = true

        assertEquals(listOf("error"), import("""{"name": "P", "apps": ["com.a"]}"""))
        assertTrue(store.presetsFlow.first().isEmpty())
    }
}
