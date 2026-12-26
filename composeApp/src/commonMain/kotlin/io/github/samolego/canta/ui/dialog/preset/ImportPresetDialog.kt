package io.github.samolego.canta.ui.dialog.preset

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.clipboard
import io.github.samolego.canta.generated.resources.import_button
import io.github.samolego.canta.generated.resources.import_preset
import io.github.samolego.canta.generated.resources.import_preset_clipboard
import io.github.samolego.canta.generated.resources.import_preset_clipboard_description
import io.github.samolego.canta.generated.resources.import_preset_description
import io.github.samolego.canta.generated.resources.paste_preset_json
import io.github.samolego.canta.generated.resources.paste_preset_json_here
import io.github.samolego.canta.generated.resources.text
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.SegmentedPillSwitcher
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import org.jetbrains.compose.resources.stringResource

@Composable
fun ImportPresetDialog(
    onDismiss: () -> Unit,
    onImportFromClipboard: () -> Unit,
    onImportFromText: (String) -> Unit
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedTab = ImportSource.entries[selectedTabIndex.coerceIn(0, ImportSource.entries.lastIndex)]
    var jsonText by rememberSaveable { mutableStateOf("") }
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val clipboardLabel = stringResource(Res.string.clipboard)
    val textLabel = stringResource(Res.string.text)

    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.import_preset),
        widthFraction = WIDE_DIALOG_WIDTH,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.cancel),
                tone = LiquidButtonTone.Neutral,
                onClick = onDismiss,
            )
            if (selectedTab == ImportSource.TEXT) {
                LiquidDialogButton(
                    text = stringResource(Res.string.import_button),
                    tone = LiquidButtonTone.Primary,
                    enabled = jsonText.isNotBlank(),
                    onClick = { onImportFromText(jsonText.trim()) },
                )
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(Res.string.import_preset_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            SegmentedPillSwitcher(
                selectedIndex = selectedTab.ordinal,
                labels = listOf(clipboardLabel, textLabel),
                onSelect = { selectedTabIndex = it },
                height = 42.dp,
                isExpressive = isExpressive,
                isDark = isDark,
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedTab) {
                ImportSource.CLIPBOARD -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.import_preset_clipboard_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        LiquidDialogButton(
                            text = stringResource(Res.string.import_preset_clipboard),
                            icon = CantaIcons.ContentPaste,
                            tone = LiquidButtonTone.Primary,
                            height = 46.dp,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onImportFromClipboard,
                        )
                    }
                }
                ImportSource.TEXT -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.paste_preset_json),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )

                        OutlinedTextField(
                            value = jsonText,
                            onValueChange = { jsonText = it },
                            placeholder = { Text(stringResource(Res.string.paste_preset_json_here)) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 6,
                        )
                    }
                }
            }
        }
    }
}

/** Where an imported preset comes from. */
private enum class ImportSource {
    CLIPBOARD,
    TEXT,
}
