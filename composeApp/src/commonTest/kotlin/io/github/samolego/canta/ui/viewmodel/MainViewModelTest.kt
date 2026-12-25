package io.github.samolego.canta.ui.viewmodel

import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.DHIZUKU_PACKAGE_NAME
import io.github.samolego.canta.SHIZUKU_PACKAGE_NAME
import io.github.samolego.canta.core.CantaDevice
import io.github.samolego.canta.core.DeviceConnectionFailure
import io.github.samolego.canta.core.DeviceDiscovery
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.action_disable_requires_shizuku
import io.github.samolego.canta.generated.resources.auth_required
import io.github.samolego.canta.generated.resources.auth_required_description
import io.github.samolego.canta.generated.resources.cannot_restrict_privilege_app
import io.github.samolego.canta.generated.resources.cannot_uninstall_canta
import io.github.samolego.canta.generated.resources.device_no_longer_available
import io.github.samolego.canta.testing.FakeHandler
import io.github.samolego.canta.testing.FakePlatform
import io.github.samolego.canta.testing.MemoryStorage
import io.github.samolego.canta.testing.offlineBloatRepository
import io.github.samolego.canta.ui.AppAction
import io.github.samolego.canta.ui.AppsType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.getString
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val handler = FakeHandler()
    private val platform = FakePlatform()
    private val settings = CantaSettings(MemoryStorage())

    /**
     * Compose resources read a string file on an IO thread the first time, so
     * the view model's coroutines would finish at an unpredictable moment.
     * Cached strings resolve synchronously, keeping the view model on the
     * test dispatcher.
     */
    private fun runVmTest(body: suspend TestScope.() -> Unit): TestResult = runTest {
        listOf(
            Res.string.cannot_uninstall_canta,
            Res.string.cannot_restrict_privilege_app,
            Res.string.auth_required,
            Res.string.auth_required_description,
            Res.string.device_no_longer_available,
            Res.string.action_disable_requires_shizuku,
        ).forEach { getString(it) }
        body()
    }

    private suspend fun mainViewModel(): Pair<MainViewModel, AppListViewModel> {
        val appList = AppListViewModel(handler, offlineBloatRepository())
        val main = MainViewModel(handler, platform, settings, appList)
        return main to appList
    }

    @Test
    fun cantaNeverUninstallsItself() = runVmTest {
        val (main, appList) = mainViewModel()
        appList.selectedApps.addAll(listOf("com.a", CANTA_PACKAGE_NAME))

        main.applyToSelected(AppsType.INSTALLED)

        assertEquals(listOf(getString(Res.string.cannot_uninstall_canta)), platform.shownMessages)
        assertTrue(handler.uninstallCalls.isEmpty())
        assertNull(main.dialog)
    }

    @Test
    fun uninstallIsConfirmedFirstAndReportsSuccess() = runVmTest {
        handler.resettable += "com.a"
        val (main, appList) = mainViewModel()
        appList.selectedApps.add("com.a")

        main.applyToSelected(AppsType.INSTALLED)
        assertEquals(MainDialog.ConfirmUninstall(appCount = 1, canResetToFactory = true), main.dialog)
        assertTrue(handler.uninstallCalls.isEmpty(), "nothing happens before confirming")

        main.onUninstallConfirmed(resetToFactory = true)
        assertEquals(listOf(listOf("com.a") to true), handler.uninstallCalls)
        assertEquals(MainDialog.Success(count = 1, action = AppAction.UNINSTALL), main.dialog)
    }

    @Test
    fun rejectedUninstallIsReported() = runVmTest {
        handler.failing += "com.b"
        val (main, appList) = mainViewModel()
        appList.selectedApps += "com.b"

        main.applyToSelected(AppsType.INSTALLED)
        main.onUninstallConfirmed(resetToFactory = false)

        val result = assertIs<MainDialog.OperationIncomplete>(main.dialog)
        assertEquals(0, result.succeeded)
        assertEquals(listOf("com.b"), result.unconfirmedPackages)
        assertEquals(AppAction.UNINSTALL, result.action)
    }

    @Test
    fun mixedUninstallDoesNotShowASuccessOnlyDialog() = runVmTest {
        handler.failing += "com.b"
        handler.failureMessages["com.b"] = "系统策略拒绝操作"
        val (main, appList) = mainViewModel()
        appList.selectedApps.addAll(listOf("com.a", "com.b"))

        main.applyToSelected(AppsType.INSTALLED)
        main.onUninstallConfirmed(resetToFactory = false)

        val result = assertIs<MainDialog.OperationIncomplete>(main.dialog)
        assertEquals(1, result.succeeded)
        assertEquals(listOf("com.b"), result.unconfirmedPackages)
        assertEquals(AppAction.UNINSTALL, result.action)
        assertEquals(mapOf("com.b" to "系统策略拒绝操作"), result.failureReasons)
    }

    @Test
    fun reinstallRequiresConfirmationAndShowsSuccessDialog() = runVmTest {
        val (main, appList) = mainViewModel()
        appList.selectedApps.add("com.a")

        main.applyToSelected(AppsType.UNINSTALLED)
        assertEquals(MainDialog.ConfirmReinstall(appCount = 1), main.dialog)
        assertTrue(handler.reinstallCalls.isEmpty(), "nothing happens before confirming reinstall")

        main.onReinstallConfirmed()
        assertEquals(listOf(listOf("com.a")), handler.reinstallCalls)
        assertEquals(MainDialog.Success(count = 1, action = AppAction.REINSTALL), main.dialog)
    }

    @Test
    fun privilegeAppsAreProtectedFromDestructiveActions() = runVmTest {
        handler.supportsAppControlModes = true
        val (main, appList) = mainViewModel()

        appList.selectedApps.add(DHIZUKU_PACKAGE_NAME)
        main.onFabClicked(AppsType.INSTALLED)
        assertEquals(listOf(getString(Res.string.cannot_restrict_privilege_app)), platform.shownMessages)
        assertNull(main.dialog)

        appList.selectedApps.clear()
        appList.selectedApps.add(SHIZUKU_PACKAGE_NAME)
        main.onActionSelected(AppAction.HIDE)
        assertTrue(handler.hideCalls.isEmpty())
        assertEquals(2, platform.shownMessages.size)
    }

    @Test
    fun nothingIsAppliedUntilBiometricsSucceed() = runVmTest {
        settings.setAuthEnabled(true)
        val (main, appList) = mainViewModel()
        appList.selectedApps.add("com.a")

        main.applyToSelected(AppsType.INSTALLED)
        assertEquals(MainDialog.ConfirmUninstall(appCount = 1, canResetToFactory = false), main.dialog)
        main.onUninstallConfirmed(resetToFactory = false)
        assertTrue(platform.biometricRequested)
        assertTrue(handler.uninstallCalls.isEmpty())

        platform.approveBiometric()
        assertEquals(listOf(listOf("com.a") to false), handler.uninstallCalls)
    }

    @Test
    fun failedConnectionIsExplainedAndTheChooserStaysOpen() = runVmTest {
        val device = CantaDevice(id = "serial", displayName = "Phone")
        val adbHandler = FakeHandler(authorized = false, deviceDiscovery = DeviceDiscovery.List).apply {
            devices = listOf(device)
            connectFailure = DeviceConnectionFailure.DeviceUnavailable
        }
        val appList = AppListViewModel(adbHandler, offlineBloatRepository())
        val main = MainViewModel(adbHandler, platform, settings, appList)
        assertEquals(MainDialog.DeviceChooser(devices = listOf(device)), main.dialog, "opens with discovered devices")

        main.selectDevice(device)

        assertEquals(listOf(getString(Res.string.device_no_longer_available)), platform.shownMessages)
        assertIs<MainDialog.DeviceChooser>(main.dialog)
        assertTrue(appList.apps.isEmpty(), "no apps without a device")

        adbHandler.connectFailure = null
        main.selectDevice(device)

        assertNull(main.dialog, "chooser closes once connected")
        assertFalse(appList.apps.isEmpty(), "apps load after connecting")
    }

    @Test
    fun setupDialogProceedsWithoutExtraRequestWhenAlreadyAuthorized() = runVmTest {
        handler.authorized = false
        val (main, appList) = mainViewModel()
        appList.selectedApps.add("com.a")

        main.applyToSelected(AppsType.INSTALLED)
        assertEquals(MainDialog.ShizukuSetup, main.dialog)

        // User authorized Dhizuku directly inside the setup dialog.
        handler.authorized = true
        main.onShizukuSetupClosed(proceed = true)

        assertEquals(0, handler.requestAuthCalls)
        assertEquals(MainDialog.ConfirmUninstall(appCount = 1, canResetToFactory = false), main.dialog)
    }

    @Test
    fun fabOpensActionChooserAndRunsSelectedNonRootMode() = runVmTest {
        handler.supportsAppControlModes = true
        handler.dhizukuStatus = PrivilegeStatus.ACTIVE
        val (main, appList) = mainViewModel()
        appList.loadApps().join()
        appList.selectedApps.add("com.a")

        main.onFabClicked(AppsType.INSTALLED)
        assertEquals(MainDialog.ChooseAction(appsType = AppsType.INSTALLED, appCount = 1), main.dialog)

        main.onActionSelected(AppAction.HIDE)
        assertEquals(listOf(listOf("com.a") to true), handler.hideCalls)
        assertEquals(MainDialog.Success(count = 1, action = AppAction.HIDE), main.dialog)
        assertTrue(appList.apps.first { it.packageName == "com.a" }.isHidden)
    }

    @Test
    fun disableWithoutShizukuShowsClearChineseHint() = runVmTest {
        handler.supportsAppControlModes = true
        handler.authorized = false // privilegeStatus != ACTIVE
        handler.dhizukuStatus = PrivilegeStatus.ACTIVE
        val (main, appList) = mainViewModel()
        appList.selectedApps.add("com.a")

        main.onActionSelected(AppAction.DISABLE)

        assertTrue(handler.disableCalls.isEmpty())
        assertEquals(listOf(getString(Res.string.action_disable_requires_shizuku)), platform.shownMessages)
    }

    @Test
    fun rootModeAllowsHideAndDisableWithoutShizukuOrDhizuku() = runVmTest {
        handler.supportsAppControlModes = true
        handler.authorized = false
        handler.dhizukuStatus = PrivilegeStatus.NOT_AVAILABLE
        handler.rootStatus = PrivilegeStatus.ACTIVE
        val (main, appList) = mainViewModel()
        appList.loadApps().join()
        appList.selectedApps.add("com.a")

        main.onActionSelected(AppAction.HIDE)
        assertEquals(listOf(listOf("com.a") to true), handler.hideCalls)
        assertEquals(MainDialog.Success(count = 1, action = AppAction.HIDE), main.dialog)

        main.dismissDialog()
        appList.selectedApps.add("com.b")
        main.onActionSelected(AppAction.DISABLE)
        assertEquals(listOf(listOf("com.b") to true), handler.disableCalls)
        assertEquals(MainDialog.Success(count = 1, action = AppAction.DISABLE), main.dialog)
    }
}
