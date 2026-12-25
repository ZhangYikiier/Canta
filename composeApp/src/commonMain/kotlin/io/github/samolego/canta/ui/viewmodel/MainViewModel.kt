package io.github.samolego.canta.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.PRIVILEGE_APP_PACKAGES
import io.github.samolego.canta.core.CantaDevice
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.core.DeviceDiscovery
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.data.preset.PresetDiffItem
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.action_disable_requires_shizuku
import io.github.samolego.canta.generated.resources.action_hide_requires_dhizuku
import io.github.samolego.canta.generated.resources.auth_required
import io.github.samolego.canta.generated.resources.auth_required_description
import io.github.samolego.canta.generated.resources.cannot_restrict_privilege_app
import io.github.samolego.canta.generated.resources.cannot_uninstall_canta
import io.github.samolego.canta.generated.resources.device_unreachable
import io.github.samolego.canta.generated.resources.preset_apply_incomplete_title
import io.github.samolego.canta.generated.resources.preset_apply_success_msg
import io.github.samolego.canta.ui.AppAction
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.ui.dialog.message
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/** The dialog the main screen is showing; at most one at a time. */
sealed interface MainDialog {
    data class ChooseAction(val appsType: AppsType, val appCount: Int) : MainDialog
    data class ConfirmUninstall(val appCount: Int, val canResetToFactory: Boolean) : MainDialog
    data class ConfirmReinstall(val appCount: Int) : MainDialog
    data class Success(
        val count: Int,
        val action: AppAction = AppAction.UNINSTALL,
        val customMessage: String? = null,
    ) : MainDialog
    data class OperationIncomplete(
        val succeeded: Int,
        val unconfirmedPackages: List<String>,
        val action: AppAction = AppAction.UNINSTALL,
        val failureReasons: Map<String, String> = emptyMap(),
        val customTitle: String? = null,
        val customSuccessMessage: String? = null,
    ) : MainDialog
    data object ShizukuSetup : MainDialog
    data object ExplainBadges : MainDialog
    data class DeviceChooser(val devices: List<CantaDevice> = emptyList(), val isLoading: Boolean = false) : MainDialog
}

/**
 * Drives the main screen's flows: connecting to a device and the
 * authorize -> choose action -> confirm -> authenticate -> apply sequence,
 * exposing the current step as [dialog].
 */
class MainViewModel(
    private val handler: CantaHandler,
    private val platform: CantaPlatform,
    private val settings: CantaSettings,
    private val appList: AppListViewModel,
) : ViewModel() {

    var dialog by mutableStateOf<MainDialog?>(null)
        private set

    /** What to do once the pending connection/authorization succeeds. */
    private var afterConnect: (suspend () -> Unit)? = null

    init {
        if (handler.requiresDeviceSelection && !handler.isAuthorized) {
            openDeviceChooser { appList.loadApps() }
        } else {
            appList.loadApps()
        }
    }

    fun dismissDialog() {
        dialog = null
        afterConnect = null
    }

    fun showBadgesExplanation() {
        dialog = MainDialog.ExplainBadges
    }

    /** Called when the floating action button is tapped on [type]. */
    fun onFabClicked(type: AppsType) {
        viewModelScope.launch {
            if (appList.isOperating) return@launch
            if (checkProtectedSelection(type)) return@launch
            whenAuthorized {
                if (handler.supportsAppControlModes && (type == AppsType.INSTALLED || type == AppsType.RESTRICTED)) {
                    val count = appList.selectedApps.size
                    if (count > 0) {
                        dialog = MainDialog.ChooseAction(appsType = type, appCount = count)
                    }
                } else {
                    val defaultAction = when (type) {
                        AppsType.INSTALLED -> AppAction.UNINSTALL
                        AppsType.RESTRICTED -> AppAction.UNFREEZE
                        AppsType.UNINSTALLED -> AppAction.REINSTALL
                    }
                    confirmAndApply(defaultAction)
                }
            }
        }
    }

    /** Called after picking an action inside [MainDialog.ChooseAction]. */
    fun onActionSelected(action: AppAction) {
        dialog = null
        viewModelScope.launch {
            if (appList.isOperating) return@launch
            if (action != AppAction.UNFREEZE && action != AppAction.REINSTALL &&
                appList.selectedApps.any { it in PRIVILEGE_APP_PACKAGES }
            ) {
                platform.showMessage(getString(Res.string.cannot_restrict_privilege_app))
                return@launch
            }
            if (action == AppAction.DISABLE &&
                handler.privilegeStatus != PrivilegeStatus.ACTIVE &&
                !handler.isRootActive
            ) {
                platform.showMessage(getString(Res.string.action_disable_requires_shizuku))
                return@launch
            }
            if (action == AppAction.HIDE &&
                handler.dhizukuStatus != PrivilegeStatus.ACTIVE &&
                !handler.isRootActive
            ) {
                platform.showMessage(getString(Res.string.action_hide_requires_dhizuku))
                return@launch
            }
            confirmAndApply(action)
        }
    }

    /** Applies the tab's default action directly (kept for existing callers/tests). */
    fun applyToSelected(type: AppsType) {
        viewModelScope.launch {
            if (appList.isOperating) return@launch
            if (checkProtectedSelection(type)) return@launch
            val defaultAction = when (type) {
                AppsType.INSTALLED -> AppAction.UNINSTALL
                AppsType.RESTRICTED -> AppAction.UNFREEZE
                AppsType.UNINSTALLED -> AppAction.REINSTALL
            }
            whenAuthorized { confirmAndApply(defaultAction) }
        }
    }

    /** Executes multi-mode preset [diffs] with authorization, safety filtering, and biometric checks. */
    fun applyPresetDiffs(diffs: List<PresetDiffItem>) {
        viewModelScope.launch {
            if (appList.isOperating) return@launch
            val safeDiffs = diffs.filterNot {
                it.packageName == CANTA_PACKAGE_NAME || it.packageName in PRIVILEGE_APP_PACKAGES
            }
            if (safeDiffs.isEmpty()) return@launch
            whenAuthorized {
                if (settings.authEnabledFlow.first()) {
                    platform.requireBiometric(
                        title = getString(Res.string.auth_required),
                        subtitle = getString(Res.string.auth_required_description),
                    ) { viewModelScope.launch { runPresetDiffs(safeDiffs) } }
                } else {
                    runPresetDiffs(safeDiffs)
                }
            }
        }
    }

    private suspend fun runPresetDiffs(diffs: List<PresetDiffItem>) {
        val summary = appList.applyPresetDiffs(diffs)
        val successMsg = getString(Res.string.preset_apply_success_msg, summary.succeeded)
        when {
            summary.unconfirmedPackages.isNotEmpty() -> {
                dialog = MainDialog.OperationIncomplete(
                    succeeded = summary.succeeded,
                    unconfirmedPackages = summary.unconfirmedPackages,
                    action = AppAction.UNINSTALL,
                    failureReasons = summary.failureReasons,
                    customTitle = getString(Res.string.preset_apply_incomplete_title),
                    customSuccessMessage = if (summary.succeeded > 0) successMsg else null,
                )
            }
            summary.succeeded > 0 -> {
                dialog = MainDialog.Success(
                    count = summary.succeeded,
                    action = AppAction.UNINSTALL,
                    customMessage = successMsg,
                )
            }
        }
    }

    private suspend fun checkProtectedSelection(type: AppsType): Boolean {
        if (CANTA_PACKAGE_NAME in appList.selectedApps) {
            platform.showMessage(getString(Res.string.cannot_uninstall_canta))
            return true
        }
        if (type == AppsType.INSTALLED && appList.selectedApps.any { it in PRIVILEGE_APP_PACKAGES }) {
            platform.showMessage(getString(Res.string.cannot_restrict_privilege_app))
            return true
        }
        return false
    }

    private suspend fun whenAuthorized(action: suspend () -> Unit) {
        when {
            handler.isAuthorized -> action()
            handler.requiresDeviceSelection -> openDeviceChooser(action)
            else -> {
                afterConnect = action
                dialog = MainDialog.ShizukuSetup
            }
        }
    }

    /** [MainDialog.ShizukuSetup] closed; [proceed] requests authorization if still needed. */
    fun onShizukuSetupClosed(proceed: Boolean) {
        val action = afterConnect
        dismissDialog()
        if (!proceed || action == null) return
        viewModelScope.launch {
            if (!handler.isAuthorized) {
                handler.requestAuthorization()
            }
            if (handler.isAuthorized) action() else platform.showMessage(getString(Res.string.device_unreachable))
        }
    }

    private suspend fun confirmAndApply(action: AppAction) {
        val selected = appList.selectedApps.toList()
        if (selected.isEmpty()) return
        when (action) {
            AppAction.UNINSTALL -> {
                dialog = MainDialog.ConfirmUninstall(
                    appCount = selected.size,
                    canResetToFactory = selected.any { handler.canResetToFactory(it) },
                )
            }
            AppAction.REINSTALL -> {
                dialog = MainDialog.ConfirmReinstall(appCount = selected.size)
            }
            else -> authenticateAndApply(action, resetToFactory = false)
        }
    }

    fun onUninstallConfirmed(resetToFactory: Boolean) {
        dialog = null
        viewModelScope.launch { authenticateAndApply(AppAction.UNINSTALL, resetToFactory) }
    }

    fun onReinstallConfirmed() {
        dialog = null
        viewModelScope.launch { authenticateAndApply(AppAction.REINSTALL, resetToFactory = false) }
    }

    private suspend fun authenticateAndApply(action: AppAction, resetToFactory: Boolean) {
        if (settings.authEnabledFlow.first()) {
            platform.requireBiometric(
                title = getString(Res.string.auth_required),
                subtitle = getString(Res.string.auth_required_description),
            ) { viewModelScope.launch { apply(action, resetToFactory) } }
        } else {
            apply(action, resetToFactory)
        }
    }

    private suspend fun apply(action: AppAction, resetToFactory: Boolean) {
        val summary = appList.applyAction(action, resetToFactory)
        when {
            summary.unconfirmedPackages.isNotEmpty() -> {
                dialog = MainDialog.OperationIncomplete(
                    succeeded = summary.succeeded,
                    unconfirmedPackages = summary.unconfirmedPackages,
                    action = action,
                    failureReasons = summary.failureReasons,
                )
            }
            summary.succeeded > 0 -> {
                dialog = MainDialog.Success(count = summary.succeeded, action = action)
            }
        }
    }

    // Device selection (desktop, web).

    private fun openDeviceChooser(then: suspend () -> Unit) {
        afterConnect = then
        dialog = MainDialog.DeviceChooser()
        if (handler.deviceDiscovery == DeviceDiscovery.List) refreshDevices()
    }

    fun refreshDevices() {
        viewModelScope.launch {
            updateChooser { copy(isLoading = true) }
            val devices = handler.availableDevices()
            updateChooser { copy(devices = devices, isLoading = false) }
        }
    }

    fun selectDevice(device: CantaDevice) = connect {
        handler.selectDevice(device)
        handler.isAuthorized
    }

    fun pickSystemDevice() = connect { handler.pickSystemDevice() != null }

    private fun connect(attempt: suspend () -> Boolean) {
        viewModelScope.launch {
            updateChooser { copy(isLoading = true) }
            if (attempt()) {
                val action = afterConnect
                dismissDialog()
                action?.invoke()
            } else {
                updateChooser { copy(isLoading = false) }
                handler.lastConnectionFailure?.let { platform.showMessage(it.message()) }
                if (handler.deviceDiscovery == DeviceDiscovery.List) refreshDevices()
            }
        }
    }

    private fun updateChooser(update: MainDialog.DeviceChooser.() -> MainDialog.DeviceChooser) {
        (dialog as? MainDialog.DeviceChooser)?.let { dialog = it.update() }
    }
}
