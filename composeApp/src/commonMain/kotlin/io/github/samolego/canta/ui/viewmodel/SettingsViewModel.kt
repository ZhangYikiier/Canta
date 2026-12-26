package io.github.samolego.canta.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.samolego.canta.data.AppThemeMode
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.CantaSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Exposes [CantaSettings] as [StateFlow]s for the UI. Every value is derived
 * from the store, so the UI can never drift from what is persisted.
 */
class SettingsViewModel(
    private val settingsStore: CantaSettings,
) : ViewModel() {

    private fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    private fun save(block: suspend CantaSettings.() -> Unit) {
        viewModelScope.launch { settingsStore.block() }
    }

    val autoUpdateBloatList = settingsStore.autoUpdateBloatListFlow.state(true)
    val bloatListUrl = settingsStore.bloatListUrlFlow.state("")
    val commitsUrl = settingsStore.commitsUrlFlow.state("")
    val allowUnsafeUninstalls = settingsStore.allowUnsafeUninstallsFlow.state(false)
    val authEnabled = settingsStore.authEnabledFlow.state(false)
    val themeMode = settingsStore.themeModeFlow.state(AppThemeMode.SYSTEM)
    val uiStyle = settingsStore.uiStyleFlow.state(AppUiStyle.LIQUID_GLASS)
    val rootModeEnabled = settingsStore.rootModeEnabledFlow.state(false)
    val shizukuModeEnabled = settingsStore.shizukuModeEnabledFlow.state(true)
    val dhizukuModeEnabled = settingsStore.dhizukuModeEnabledFlow.state(true)
    val predictiveBackEnabled = settingsStore.predictiveBackEnabledFlow.state(true)

    /** Set once the user accepted the disclaimer without "never show again". */
    private val riskAcceptedThisSession = MutableStateFlow(false)

    /**
     * Whether to show the disclaimer: until it is accepted for this session
     * or permanently. Starts false so it doesn't flash before settings load.
     */
    val showRiskDialog =
        combine(settingsStore.disableRiskDialogFlow, riskAcceptedThisSession) { disabled, accepted ->
            !disabled && !accepted
        }.state(false)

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
