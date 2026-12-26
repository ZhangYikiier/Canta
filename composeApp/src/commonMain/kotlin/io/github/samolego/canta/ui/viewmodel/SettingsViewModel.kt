package io.github.samolego.canta.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.samolego.canta.data.AppThemeMode
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.util.combineState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Exposes [CantaSettings] as [StateFlow]s for the UI. Every value is derived
 * from the store, so the UI can never drift from what is persisted.
 */
class SettingsViewModel(
    private val settingsStore: CantaSettings,
) : ViewModel() {

    private fun save(block: suspend CantaSettings.() -> Unit) {
        viewModelScope.launch { settingsStore.block() }
    }

    val autoUpdateBloatList: StateFlow<Boolean> = settingsStore.autoUpdateBloatListFlow
    val bloatListUrl: StateFlow<String> = settingsStore.bloatListUrlFlow
    val commitsUrl: StateFlow<String> = settingsStore.commitsUrlFlow
    val allowUnsafeUninstalls: StateFlow<Boolean> = settingsStore.allowUnsafeUninstallsFlow
    val authEnabled: StateFlow<Boolean> = settingsStore.authEnabledFlow
    val themeMode: StateFlow<AppThemeMode> = settingsStore.themeModeFlow
    val uiStyle: StateFlow<AppUiStyle> = settingsStore.uiStyleFlow
    val rootModeEnabled: StateFlow<Boolean> = settingsStore.rootModeEnabledFlow
    val shizukuModeEnabled: StateFlow<Boolean> = settingsStore.shizukuModeEnabledFlow
    val dhizukuModeEnabled: StateFlow<Boolean> = settingsStore.dhizukuModeEnabledFlow
    val predictiveBackEnabled: StateFlow<Boolean> = settingsStore.predictiveBackEnabledFlow

    /** Set once the user accepted the disclaimer without "never show again". */
    private val riskAcceptedThisSession = MutableStateFlow(false)

    /**
     * Whether to show the disclaimer: until it is accepted for this session
     * or permanently. Starts synced with stored settings with zero permanent coroutine.
     */
    val showRiskDialog: StateFlow<Boolean> =
        combineState(settingsStore.disableRiskDialogFlow, riskAcceptedThisSession) { disabled, accepted ->
            !disabled && !accepted
        }

    fun acceptRiskDialog(neverShowAgain: Boolean) {
        riskAcceptedThisSession.value = true
        if (neverShowAgain) save { setDisableRiskDialog(true) }
    }

    fun saveAutoUpdateBloatList(autoUpdate: Boolean) = save { setAutoUpdateBloatList(autoUpdate) }
    fun saveBloatListUrl(url: String) = save { setBloatListUrl(url) }
    fun saveCommitsUrl(url: String) = save { setCommitsUrl(url) }
    fun saveAllowUnsafeUninstalls(allow: Boolean) = save { setAllowUnsafeUninstalls(allow) }
    fun saveAuthEnabled(enabled: Boolean) = save { setAuthEnabled(enabled) }
    fun saveThemeMode(mode: AppThemeMode) = save { setThemeMode(mode) }
    fun saveUiStyle(style: AppUiStyle) = save { setUiStyle(style) }
    fun saveRootModeEnabled(enabled: Boolean) = save { setRootModeEnabled(enabled) }
    fun saveShizukuModeEnabled(enabled: Boolean) = save { setShizukuModeEnabled(enabled) }
    fun saveDhizukuModeEnabled(enabled: Boolean) = save { setDhizukuModeEnabled(enabled) }
    fun savePredictiveBackEnabled(enabled: Boolean) = save { setPredictiveBackEnabled(enabled) }

}
