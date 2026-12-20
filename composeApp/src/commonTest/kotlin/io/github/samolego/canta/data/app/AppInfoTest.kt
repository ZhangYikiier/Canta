package io.github.samolego.canta.data.app

import io.github.samolego.canta.packages.PackageDetails
import io.github.samolego.canta.ui.AppAction
import io.github.samolego.canta.ui.AppsType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppInfoTest {

    @Test
    fun missingDetailsUseFallbacks() {
        val app = AppInfo(PackageDetails(packageName = "com.example.foo", installed = true))
        assertEquals("foo", app.name)
        assertEquals("unknown", app.versionName)
        assertNull(app.apkSize, "size 0 means unknown")
    }

    @Test
    fun controlActionsAreStrictlyOrderedByCleanliness() {
        assertEquals(
            listOf(AppAction.UNINSTALL, AppAction.HIDE, AppAction.DISABLE, AppAction.SUSPEND),
            AppAction.CONTROL_ACTIONS_BY_CLEANLINESS,
        )
        assertEquals(
            listOf(AppAction.UNINSTALL, AppAction.HIDE, AppAction.DISABLE, AppAction.SUSPEND, AppAction.FREEZE),
            AppAction.INSTALLED_TAB_ACTIONS,
        )
        assertEquals(
            listOf(AppAction.UNFREEZE, AppAction.UNINSTALL, AppAction.HIDE, AppAction.DISABLE, AppAction.SUSPEND),
            AppAction.RESTRICTED_TAB_ACTIONS,
        )
    }

    @Test
    fun restrictionRankAndTabsSortCleanestFirst() {
        val suspended = AppInfo(PackageDetails(packageName = "com.a.suspended", label = "Alpha", installed = true, suspended = true))
        val disabled = AppInfo(PackageDetails(packageName = "com.b.disabled", label = "Beta", installed = true, disabled = true))
        // Hidden app even if OEM cleared installed flag must stay in RESTRICTED, not UNINSTALLED.
        val hidden = AppInfo(PackageDetails(packageName = "com.c.hidden", label = "Gamma", installed = false, hidden = true))
        val normal = AppInfo(PackageDetails(packageName = "com.d.normal", label = "Delta", installed = true))
        val gone = AppInfo(PackageDetails(packageName = "com.e.gone", label = "Echo", installed = false))

        assertTrue(AppsType.RESTRICTED.matches(hidden))
        assertFalse(AppsType.UNINSTALLED.matches(hidden))
        assertTrue(AppsType.RESTRICTED.matches(disabled))
        assertTrue(AppsType.RESTRICTED.matches(suspended))
        assertTrue(AppsType.INSTALLED.matches(normal))
        assertTrue(AppsType.UNINSTALLED.matches(gone))

        val sorted = listOf(suspended, disabled, hidden).sortedWith(compareBy({ it.restrictionRank }, { it.name.lowercase() }))
        assertEquals(
            listOf("com.c.hidden", "com.b.disabled", "com.a.suspended"),
            sorted.map { it.packageName },
        )
    }

    @Test
    fun filtersListRestrictionStatesInCleanlinessOrder() {
        val restrictionFilters = Filter.availableFilters.map { it.name }.filter { it in setOf("已隐藏", "已停用", "已暂停") }
        assertEquals(listOf("已隐藏", "已停用", "已暂停"), restrictionFilters)
    }
}
