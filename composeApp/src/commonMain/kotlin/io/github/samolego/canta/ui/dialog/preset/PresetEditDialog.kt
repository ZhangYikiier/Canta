package io.github.samolego.canta.ui.dialog.preset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.preset.CantaPresetData
import io.github.samolego.canta.data.preset.PresetAppAction
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.create_preset
import io.github.samolego.canta.generated.resources.create_preset_description
import io.github.samolego.canta.generated.resources.edit_preset
import io.github.samolego.canta.generated.resources.edit_preset_description
import io.github.samolego.canta.generated.resources.optional_description
import io.github.samolego.canta.generated.resources.preset_create_snapshot_empty
import io.github.samolego.canta.generated.resources.preset_create_snapshot_summary
import io.github.samolego.canta.generated.resources.preset_description_placeholder
import io.github.samolego.canta.generated.resources.preset_mode_disable
import io.github.samolego.canta.generated.resources.preset_mode_hide
import io.github.samolego.canta.generated.resources.preset_mode_suspend
import io.github.samolego.canta.generated.resources.preset_mode_uninstall
import io.github.samolego.canta.generated.resources.preset_name
import io.github.samolego.canta.generated.resources.preset_name_missing_error
import io.github.samolego.canta.generated.resources.preset_name_placeholder
import io.github.samolego.canta.generated.resources.preset_save_error
import io.github.samolego.canta.generated.resources.save
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.PresetsViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
private fun PresetDialog(
    title: String,
    description: String,
    initialName: String,
    initialDescription: String,
    snapshotNote: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var presetDescription by rememberSaveable(initialDescription) { mutableStateOf(initialDescription) }
    var nameError by rememberSaveable(initialName) { mutableStateOf(false) }

    CantaDialog(
        onDismissRequest = onDismiss,
        title = title,
        scrollable = true,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.cancel),
                tone = LiquidButtonTone.Neutral,
                onClick = onDismiss,
            )
            LiquidDialogButton(
                text = stringResource(Res.string.save),
                tone = LiquidButtonTone.Primary,
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name.trim(), presetDescription.trim()) },
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (snapshotNote != null) {
                Text(
                    text = snapshotNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = it.isBlank()
                },
                label = { Text(stringResource(Res.string.preset_name)) },
                placeholder = { Text(stringResource(Res.string.preset_name_placeholder)) },
                isError = nameError,
                supportingText =
                if (nameError) {
                    { Text(stringResource(Res.string.preset_name_missing_error)) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = presetDescription,
                onValueChange = { presetDescription = it },
                label = { Text(stringResource(Res.string.optional_description)) },
                placeholder = { Text(stringResource(Res.string.preset_description_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
        }
    }
}

@Composable
fun PresetCreateDialog(
    platform: CantaPlatform,
    appListViewModel: AppListViewModel,
    presetViewModel: PresetsViewModel,
    closeDialog: () -> Unit,
) {
    val presetSaveErrorText = stringResource(Res.string.preset_save_error)
    // Snapshot every currently uninstalled or restricted app with its exact control mode.
    val currentStates = remember(appListViewModel.apps) {
        appListViewModel.apps
            .mapNotNull { app -> app.currentControlState?.let { app.packageName to it } }
            .toMap()
    }
    val modeUninstall = stringResource(Res.string.preset_mode_uninstall)
    val modeHide = stringResource(Res.string.preset_mode_hide)
    val modeDisable = stringResource(Res.string.preset_mode_disable)
    val modeSuspend = stringResource(Res.string.preset_mode_suspend)
    val snapshotParts = buildList {
        PresetAppAction.entries.forEach { action ->
            val count = currentStates.values.count { it == action }
            if (count > 0) {
                val label = when (action) {
                    PresetAppAction.UNINSTALL -> modeUninstall
                    PresetAppAction.HIDE -> modeHide
                    PresetAppAction.DISABLE -> modeDisable
                    PresetAppAction.SUSPEND -> modeSuspend
                }
                add("$label $count")
            }
        }
    }
    val snapshotNote = if (snapshotParts.isEmpty()) {
        stringResource(Res.string.preset_create_snapshot_empty)
    } else {
        stringResource(Res.string.preset_create_snapshot_summary, snapshotParts.joinToString(" · "))
    }

    PresetDialog(
        title = stringResource(Res.string.create_preset),
        description = stringResource(Res.string.create_preset_description),
        initialName = "",
        initialDescription = "",
        snapshotNote = snapshotNote,
        onDismiss = closeDialog,
        onConfirm = { name, description ->
            presetViewModel.savePreset(
                name = name,
                description = description,
                apps = currentStates.keys,
                appActions = currentStates,
                onSuccess = { closeDialog() },
                onError = { platform.showMessage(presetSaveErrorText) },
            )
        }
    )
}

@Composable
fun PresetEditDialog(
    platform: CantaPlatform,
    preset: CantaPresetData,
    presetViewModel: PresetsViewModel,
    closeDialog: () -> Unit,
) {
    val presetSaveErrorText = stringResource(Res.string.preset_save_error)
    PresetDialog(
        title = stringResource(Res.string.edit_preset),
        description = stringResource(Res.string.edit_preset_description),
        initialName = preset.name,
        initialDescription = preset.description,
        onDismiss = closeDialog,
        onConfirm = { name, description ->
            presetViewModel.updatePreset(
                oldPreset = preset,
                newName = name,
                newDescription = description,
                onSuccess = { closeDialog() },
                onError = { platform.showMessage(presetSaveErrorText) },
            )
        }
    )
}
