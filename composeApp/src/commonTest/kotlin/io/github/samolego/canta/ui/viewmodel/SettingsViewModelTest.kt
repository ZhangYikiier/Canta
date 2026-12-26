package io.github.samolego.canta.ui.viewmodel

import io.github.samolego.canta.data.AppThemeMode
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.testing.MemoryStorage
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

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun disclaimerShowsUntilAcceptedForTheSession() = runTest {
        val settings = CantaSettings(MemoryStorage())
        val viewModel = SettingsViewModel(settings)
        assertEquals(true, viewModel.showRiskDialog.value)

        viewModel.acceptRiskDialog(neverShowAgain = false)

        assertEquals(false, viewModel.showRiskDialog.value)
        assertEquals(false, settings.disableRiskDialogFlow.first(), "only accepted for this session")
    }

    @Test
    fun neverShowAgainPersists() = runTest {
        val storage = MemoryStorage()
        val settings = CantaSettings(storage)
        SettingsViewModel(settings).acceptRiskDialog(neverShowAgain = true)
        // The store's state only changes once the write succeeded.
        settings.disableRiskDialogFlow.first { it }

        val reopened = SettingsViewModel(CantaSettings(storage))
        assertEquals(false, reopened.showRiskDialog.value)
    }

    @Test
    fun switchesReflectStoredValues() = runTest {
        val settings = CantaSettings(MemoryStorage())
        val viewModel = SettingsViewModel(settings)
        settings.setAutoUpdateBloatList(false)
        assertEquals(false, viewModel.autoUpdateBloatList.value)
    }

    @Test
    fun themeModePersistsAcrossReopen() = runTest {
        val storage = MemoryStorage()
        val settings = CantaSettings(storage)
        val viewModel = SettingsViewModel(settings)
        assertEquals(AppThemeMode.SYSTEM, viewModel.themeMode.value)

        viewModel.saveThemeMode(AppThemeMode.DARK)
        settings.themeModeFlow.first { it == AppThemeMode.DARK }

        val reopenedSettings = CantaSettings(storage)
        val reopened = SettingsViewModel(reopenedSettings)
        assertEquals(AppThemeMode.DARK, reopened.themeMode.value)

        reopened.saveThemeMode(AppThemeMode.LIGHT)
        reopenedSettings.themeModeFlow.first { it == AppThemeMode.LIGHT }
        assertEquals(AppThemeMode.LIGHT, reopened.themeMode.value)
    }

    @Test
    fun uiStylePersistsAcrossReopen() = runTest {
        val storage = MemoryStorage()
        val settings = CantaSettings(storage)
        val viewModel = SettingsViewModel(settings)
        assertEquals(AppUiStyle.LIQUID_GLASS, viewModel.uiStyle.value)

        viewModel.saveUiStyle(AppUiStyle.MATERIAL_EXPRESSIVE)
        settings.uiStyleFlow.first { it == AppUiStyle.MATERIAL_EXPRESSIVE }

        val reopenedSettings = CantaSettings(storage)
        val reopened = SettingsViewModel(reopenedSettings)
        assertEquals(AppUiStyle.MATERIAL_EXPRESSIVE, reopened.uiStyle.value)

        reopened.saveUiStyle(AppUiStyle.LIQUID_GLASS)
        reopenedSettings.uiStyleFlow.first { it == AppUiStyle.LIQUID_GLASS }
        assertEquals(AppUiStyle.LIQUID_GLASS, reopened.uiStyle.value)
    }

    @Test
    fun rootModePersistsAcrossReopen() = runTest {
        val storage = MemoryStorage()
        val settings = CantaSettings(storage)
        val viewModel = SettingsViewModel(settings)
        assertEquals(false, viewModel.rootModeEnabled.value)

        viewModel.saveRootModeEnabled(true)
        settings.rootModeEnabledFlow.first { it }

        val reopenedSettings = CantaSettings(storage)
        val reopened = SettingsViewModel(reopenedSettings)
        assertEquals(true, reopened.rootModeEnabled.value)

        reopened.saveRootModeEnabled(false)
        reopenedSettings.rootModeEnabledFlow.first { !it }
        assertEquals(false, reopened.rootModeEnabled.value)
    }

    @Test
    fun shizukuModePersistsAcrossReopen() = runTest {
        val storage = MemoryStorage()
        val settings = CantaSettings(storage)
        val viewModel = SettingsViewModel(settings)
        assertEquals(true, viewModel.shizukuModeEnabled.value)

        viewModel.saveShizukuModeEnabled(false)
        settings.shizukuModeEnabledFlow.first { !it }

        val reopenedSettings = CantaSettings(storage)
        val reopened = SettingsViewModel(reopenedSettings)
        assertEquals(false, reopened.shizukuModeEnabled.value)

        reopened.saveShizukuModeEnabled(true)
        reopenedSettings.shizukuModeEnabledFlow.first { it }
        assertEquals(true, reopened.shizukuModeEnabled.value)
    }

    @Test
    fun dhizukuModePersistsAcrossReopen() = runTest {
        val storage = MemoryStorage()
        val settings = CantaSettings(storage)
        val viewModel = SettingsViewModel(settings)
        assertEquals(true, viewModel.dhizukuModeEnabled.value)

        viewModel.saveDhizukuModeEnabled(false)
        settings.dhizukuModeEnabledFlow.first { !it }

        val reopenedSettings = CantaSettings(storage)
        val reopened = SettingsViewModel(reopenedSettings)
        assertEquals(false, reopened.dhizukuModeEnabled.value)

        reopened.saveDhizukuModeEnabled(true)
        reopenedSettings.dhizukuModeEnabledFlow.first { it }
        assertEquals(true, reopened.dhizukuModeEnabled.value)
    }

    @Test
    fun predictiveBackEnabledDefaultsTrueAndPersists() = runTest {
        val storage = MemoryStorage()
        val settings = CantaSettings(storage)
        val viewModel = SettingsViewModel(settings)
        assertEquals(true, viewModel.predictiveBackEnabled.value)

        viewModel.savePredictiveBackEnabled(false)
        settings.predictiveBackEnabledFlow.first { !it }

        val reopenedSettings = CantaSettings(storage)
        val reopened = SettingsViewModel(reopenedSettings)
        assertEquals(false, reopened.predictiveBackEnabled.value)

        reopened.savePredictiveBackEnabled(true)
        reopenedSettings.predictiveBackEnabledFlow.first { it }
        assertEquals(true, reopened.predictiveBackEnabled.value)
    }
}
