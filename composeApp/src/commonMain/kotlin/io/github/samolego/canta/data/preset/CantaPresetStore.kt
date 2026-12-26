package io.github.samolego.canta.data.preset

import io.github.samolego.canta.data.AppBlobStorage
import io.github.samolego.canta.data.proto.CantaPresetProto
import io.github.samolego.canta.data.proto.PresetsListProto
import io.github.samolego.canta.data.proto.ProtoBlobStore
import io.github.samolego.canta.util.mapState
import kotlinx.coroutines.flow.StateFlow

/**
 * Saved presets, persisted as one protobuf-encoded [PresetsListProto] in
 * [storage]; platforms only choose where that is. Every mutation returns
 * whether it was persisted.
 */
class CantaPresetStore(storage: AppBlobStorage) {

    private val store = ProtoBlobStore(
        storage = storage,
        serializer = PresetsListProto.serializer(),
        default = PresetsListProto(),
        tag = "CantaPresetStore",
        // Presets created before UUIDs existed get one.
        migrate = { list ->
            list.copy(presets = list.presets.map {
                it.toPresetData().ensureUuid().toProto()
            })
        },
    )

    val presetsFlow: StateFlow<List<CantaPresetData>> =
        store.state.mapState { list -> list.presets.map { it.toPresetData() } }

    private suspend fun update(transform: (List<CantaPresetData>) -> List<CantaPresetData>): Boolean =
        store.update { list ->
            PresetsListProto(transform(list.presets.map { it.toPresetData() }).map { it.toProto() })
        }

    suspend fun savePreset(preset: CantaPresetData): Boolean =
        update { it + preset.ensureUuid() }

    suspend fun deletePreset(preset: CantaPresetData): Boolean =
        update { presets -> presets.filterNot { it.matches(preset) } }

    suspend fun updatePreset(oldPreset: CantaPresetData, newPreset: CantaPresetData): Boolean =
        update { presets -> presets.map { if (it.matches(oldPreset)) newPreset.ensureUuid() else it } }

    suspend fun setPresetApps(
        preset: CantaPresetData,
        newApps: Set<String>,
        newAppActions: Map<String, PresetAppAction> = preset.appActions,
    ): Boolean =
        updatePreset(
            preset,
            preset.copy(
                apps = newApps,
                appActions = newAppActions.filterKeys { it in newApps },
            ),
        )
}

private fun CantaPresetProto.toPresetData(): CantaPresetData {
    val appSet = apps.toSet()
    val decodedActions = appActions
        .filterKeys { it in appSet }
        .mapValues { (_, key) -> PresetAppAction.fromKey(key) }
    return CantaPresetData(
        name = name,
        description = description,
        createdDate = createdDate,
        apps = appSet,
        version = version.ifEmpty { "1.0" },
        uuid = uuid,
        appActions = decodedActions,
    )
}

private fun CantaPresetData.toProto(): CantaPresetProto = CantaPresetProto(
    name = name,
    description = description,
    createdDate = createdDate,
    apps = apps.toList(),
    version = version,
    uuid = uuid,
    appActions = appActions
        .filterKeys { it in apps }
        .mapValues { (_, action) -> action.key },
)
