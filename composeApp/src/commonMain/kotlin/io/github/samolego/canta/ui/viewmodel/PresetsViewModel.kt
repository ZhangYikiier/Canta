package io.github.samolego.canta.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.preset.CantaPresetData
import io.github.samolego.canta.data.preset.CantaPresetStore
import io.github.samolego.canta.data.preset.PresetAppAction
import io.github.samolego.canta.data.preset.exportPresetToJson
import io.github.samolego.canta.data.preset.importPresetFromJson
import io.github.samolego.canta.data.preset.newPreset
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PresetsViewModel(
    private val presetStore: CantaPresetStore,
    private val cantaHandler: CantaHandler,
    private val platform: CantaPlatform
) : ViewModel() {

    companion object {
        private const val TAG = "PresetsViewModel"
    }

    /** The preset whose apps are being edited on the main screen, if any. */
    var editingPreset by mutableStateOf<CantaPresetData?>(null)

    val presets: StateFlow<List<CantaPresetData>> = presetStore.presetsFlow

    /** Runs a store [operation], then reports its outcome to [onSuccess] / [onError]. */
    private fun persist(
        label: String,
        onSuccess: () -> Unit,
        onError: () -> Unit,
        operation: suspend CantaPresetStore.() -> Boolean,
    ) {
        viewModelScope.launch {
            if (presetStore.operation()) {
                onSuccess()
            } else {
                LogUtils.e(TAG, "$label 失败")
                onError()
            }
        }
    }

    fun savePreset(
        name: String,
        description: String,
        apps: Set<String>,
        appActions: Map<String, PresetAppAction> = emptyMap(),
        onSuccess: () -> Unit,
        onError: () -> Unit,
    ) = persist("保存预设「$name」", onSuccess, onError) {
        savePreset(newPreset(name, description, apps, appActions))
    }

    fun deletePreset(preset: CantaPresetData, onSuccess: () -> Unit, onError: () -> Unit) =
        persist("删除预设「${preset.name}」", onSuccess, onError) { deletePreset(preset) }

    fun updatePreset(
        oldPreset: CantaPresetData,
        newName: String,
        newDescription: String,
        onSuccess: () -> Unit,
        onError: () -> Unit,
    ) = persist("更新预设「${oldPreset.name}」", onSuccess, onError) {
        updatePreset(oldPreset, oldPreset.copy(name = newName, description = newDescription))
    }

    fun setPresetApps(
        preset: CantaPresetData,
        newApps: Set<String>,
        newAppActions: Map<String, PresetAppAction> = preset.appActions,
        onSuccess: () -> Unit,
        onError: () -> Unit,
    ) = persist("更新预设「${preset.name}」的应用列表", onSuccess, onError) {
        setPresetApps(preset, newApps, newAppActions)
    }

    fun setPresetAppAction(
        preset: CantaPresetData,
        packageName: String,
        action: PresetAppAction,
        onError: () -> Unit,
    ) = persist("更新预设「${preset.name}」中「$packageName」的模式", {}, onError) {
        setPresetApps(preset, preset.apps, preset.appActions + (packageName to action))
    }

    fun exportToClipboard(preset: CantaPresetData) {
        platform.copyToClipboard(exportPresetToJson(preset))
    }

    fun importFromClipboard(
        knownPackages: Set<String> = emptySet(),
        onSuccess: () -> Unit,
        onError: () -> Unit,
    ) = importFromJson(platform.readClipboard().orEmpty(), knownPackages, onSuccess, onError)

    /**
     * Imports and saves a shared preset, keeping only apps that exist on this
     * device (using [knownPackages] first for O(1) hits including OEM-cloaked apps,
     * then batch-probing remaining names via [CantaHandler.filterExistingPackages]).
     * [onError] runs if it can't be parsed or saved.
     */
    fun importFromJson(
        jsonString: String,
        knownPackages: Set<String> = emptySet(),
        onSuccess: () -> Unit,
        onError: () -> Unit,
    ) {
        viewModelScope.launch {
            val parsed = jsonString.takeIf { it.isNotBlank() }
                ?.let { json -> importPresetFromJson(json) }
            val preset = parsed?.let { raw ->
                val unknown = raw.apps - knownPackages
                val valid = if (unknown.isEmpty()) {
                    raw.apps
                } else {
                    (raw.apps intersect knownPackages) + cantaHandler.filterExistingPackages(unknown)
                }
                raw.copy(
                    apps = valid,
                    appActions = raw.appActions.filterKeys { it in valid },
                )
            }
            when {
                preset == null -> onError()
                presetStore.savePreset(preset) -> onSuccess()
                else -> {
                    LogUtils.e(TAG, "保存导入的预设「${preset.name}」失败")
                    onError()
                }
            }
        }
    }
}
