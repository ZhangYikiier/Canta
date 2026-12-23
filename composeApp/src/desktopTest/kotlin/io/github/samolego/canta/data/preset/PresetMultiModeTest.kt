package io.github.samolego.canta.data.preset

import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.packages.PackageDetails
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PresetMultiModeTest {

    private fun fakeApp(
        pkg: String,
        name: String = pkg,
        installed: Boolean = true,
        hidden: Boolean = false,
        disabled: Boolean = false,
        suspended: Boolean = false,
    ): AppInfo = AppInfo(
        details = PackageDetails(
            packageName = pkg,
            label = name,
            installed = installed,
            hidden = hidden,
            disabled = disabled,
            suspended = suspended,
            isSystem = true,
        ),
    )

    @Test
    fun exportAndImportV2RoundTripPreservesAllModes() = runTest {
        val original = CantaPresetData(
            name = "Test Multi-Mode",
            description = "All four control modes",
            createdDate = 1_700_000_000_000L,
            apps = setOf("com.example.u", "com.example.h", "com.example.d", "com.example.s"),
            version = "2.0",
            uuid = "uuid-1",
            appActions = mapOf(
                "com.example.u" to PresetAppAction.UNINSTALL,
                "com.example.h" to PresetAppAction.HIDE,
                "com.example.d" to PresetAppAction.DISABLE,
                "com.example.s" to PresetAppAction.SUSPEND,
            ),
        )

        val json = exportPresetToJson(original)
        val imported = importPresetFromJson(json) { true }
        assertNotNull(imported)
        assertEquals(original.apps, imported.apps)
        assertEquals(PresetAppAction.UNINSTALL, imported.actionFor("com.example.u"))
        assertEquals(PresetAppAction.HIDE, imported.actionFor("com.example.h"))
        assertEquals(PresetAppAction.DISABLE, imported.actionFor("com.example.d"))
        assertEquals(PresetAppAction.SUSPEND, imported.actionFor("com.example.s"))
    }

    @Test
    fun importLegacyV1DefaultsActionsToUninstall() = runTest {
        val legacyJson = """
            {
              "name": "Legacy",
              "description": "Old format",
              "createdDate": 1000,
              "version": "1.0",
              "apps": ["com.example.one", "com.example.two"]
            }
        """.trimIndent()
        val imported = importPresetFromJson(legacyJson) { true }
        assertNotNull(imported)
        assertEquals(setOf("com.example.one", "com.example.two"), imported.apps)
        assertEquals(PresetAppAction.UNINSTALL, imported.actionFor("com.example.one"))
        assertEquals(PresetAppAction.UNINSTALL, imported.actionFor("com.example.two"))
    }

    @Test
    fun computePresetDiffDetectsAllTransitionsAndSkipsProtectedAndMissing() {
        val preset = CantaPresetData(
            name = "Diff Test",
            description = "",
            createdDate = 0L,
            apps = setOf(
                "com.example.matched",
                "com.example.normal_to_hide",
                "com.example.suspend_to_hide",
                "com.example.uninstalled_to_disable",
                "com.example.missing",
                CANTA_PACKAGE_NAME,
            ),
            appActions = mapOf(
                "com.example.matched" to PresetAppAction.DISABLE,
                "com.example.normal_to_hide" to PresetAppAction.HIDE,
                "com.example.suspend_to_hide" to PresetAppAction.HIDE,
                "com.example.uninstalled_to_disable" to PresetAppAction.DISABLE,
                "com.example.missing" to PresetAppAction.SUSPEND,
                CANTA_PACKAGE_NAME to PresetAppAction.UNINSTALL,
            ),
        )

        val deviceApps = listOf(
            fakeApp("com.example.matched", name = "Matched", disabled = true),
            fakeApp("com.example.normal_to_hide", name = "Alpha"),
            fakeApp("com.example.suspend_to_hide", name = "Beta", suspended = true),
            fakeApp("com.example.uninstalled_to_disable", name = "Gamma", installed = false),
            fakeApp(CANTA_PACKAGE_NAME, name = "Canta"),
        )

        val report = computePresetDiff(preset, deviceApps)
        assertEquals(1, report.alreadyMatchedCount)
        assertEquals(1, report.missingOnDeviceCount)
        assertEquals(1, report.skippedProtectedCount)
        assertEquals(3, report.diffs.size)

        // Sorted by cleanliness (HIDE before DISABLE) then name.
        assertEquals("com.example.normal_to_hide", report.diffs[0].packageName)
        assertEquals(null, report.diffs[0].currentState)
        assertEquals(PresetAppAction.HIDE, report.diffs[0].targetAction)

        assertEquals("com.example.suspend_to_hide", report.diffs[1].packageName)
        assertEquals(PresetAppAction.SUSPEND, report.diffs[1].currentState)
        assertEquals(PresetAppAction.HIDE, report.diffs[1].targetAction)

        assertEquals("com.example.uninstalled_to_disable", report.diffs[2].packageName)
        assertEquals(PresetAppAction.UNINSTALL, report.diffs[2].currentState)
        assertEquals(PresetAppAction.DISABLE, report.diffs[2].targetAction)
        assertTrue(report.diffs.none { it.packageName == CANTA_PACKAGE_NAME })
    }
}
