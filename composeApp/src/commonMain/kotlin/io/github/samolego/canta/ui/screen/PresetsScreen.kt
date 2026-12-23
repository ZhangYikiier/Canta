package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.preset.CantaPresetData
import io.github.samolego.canta.data.preset.formatPresetDate
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.add_apps
import io.github.samolego.canta.generated.resources.apply_preset
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.create_preset
import io.github.samolego.canta.generated.resources.delete
import io.github.samolego.canta.generated.resources.delete_preset_confirm
import io.github.samolego.canta.generated.resources.delete_preset_title
import io.github.samolego.canta.generated.resources.edit
import io.github.samolego.canta.generated.resources.import_failed
import io.github.samolego.canta.generated.resources.import_preset
import io.github.samolego.canta.generated.resources.more_options
import io.github.samolego.canta.generated.resources.no_presets
import io.github.samolego.canta.generated.resources.num_selected_apps
import io.github.samolego.canta.generated.resources.preset_copied
import io.github.samolego.canta.generated.resources.preset_delete_error
import io.github.samolego.canta.generated.resources.preset_deleted
import io.github.samolego.canta.generated.resources.preset_overview
import io.github.samolego.canta.generated.resources.preset_overview_empty
import io.github.samolego.canta.generated.resources.preset_overview_title
import io.github.samolego.canta.generated.resources.preset_save_error
import io.github.samolego.canta.generated.resources.presets
import io.github.samolego.canta.generated.resources.presets_description
import io.github.samolego.canta.generated.resources.remove_from_preset
import io.github.samolego.canta.generated.resources.selected_apps
import io.github.samolego.canta.generated.resources.share
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import io.github.samolego.canta.ui.component.fab.ExpandableFAB
import io.github.samolego.canta.ui.component.text.IconText
import io.github.samolego.canta.ui.dialog.preset.ImportPresetDialog
import io.github.samolego.canta.ui.dialog.preset.PresetCreateDialog
import io.github.samolego.canta.ui.dialog.preset.PresetEditDialog
import io.github.samolego.canta.ui.menu.GlassMenuActionRow
import io.github.samolego.canta.ui.menu.GlassSlidingMenuEntry
import io.github.samolego.canta.ui.menu.LiquidGlassAnchoredMenu
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.PresetsViewModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PresetsScreen(
    platform: CantaPlatform,
    presetViewModel: PresetsViewModel,
    onNavigateBack: (appliedPreset: CantaPresetData?) -> Unit,
    appListViewModel: AppListViewModel,
) {
    var currentDialog by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    var activeMenuPreset by remember { mutableStateOf<CantaPresetData?>(null) }
    var activeMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    var lastMenuPreset by remember { mutableStateOf<CantaPresetData?>(null) }
    var overviewPresetUuid by remember { mutableStateOf<String?>(null) }

    val presets by presetViewModel.presets.collectAsStateWithLifecycle()
    val pageBg = MaterialTheme.colorScheme.surfaceContainerLow
    val presetsBackdrop = rememberLayerBackdrop {
        drawRect(pageBg)
        drawContent()
    }

    val createConfigDialog =
        @Composable {
            PresetCreateDialog(
                platform = platform,
                appListViewModel = appListViewModel,
                presetViewModel = presetViewModel,
                closeDialog = { currentDialog = null }
            )
        }

    val importDialog =
        @Composable {
            ImportDialog(
                platform = platform,
                presetViewModel = presetViewModel,
                hideDialog = { currentDialog = null },
            )
        }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val presetDeletedText = stringResource(Res.string.preset_deleted)
    val presetDeleteErrorText = stringResource(Res.string.preset_delete_error)
    val presetCopiedText = stringResource(Res.string.preset_copied)
    val presetSaveErrorText = stringResource(Res.string.preset_save_error)

    val overviewLabel = stringResource(Res.string.preset_overview)
    val editLabel = stringResource(Res.string.edit)
    val addAppsLabel = stringResource(Res.string.add_apps)
    val shareLabel = stringResource(Res.string.share)
    val deleteLabel = stringResource(Res.string.delete)

    CompositionLocalProvider(
        LocalLiquidBackdrop provides presetsBackdrop,
    ) {
        Box(modifier = Modifier.fillMaxSize().background(pageBg)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .layerBackdrop(presetsBackdrop),
            ) {
                if (presets.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = statusBarTop + 68.dp, bottom = navBottom + 44.dp),
                    ) {
                        EmptyPresetsState(
                            onCreateClick = { currentDialog = createConfigDialog },
                            onImportClick = { currentDialog = importDialog }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = statusBarTop + 72.dp,
                            bottom = navBottom + 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(presets, key = { it.uuid }) { preset ->
                            PresetCard(
                                preset = preset,
                                formatDate = ::formatPresetDate,
                                onApply = { onNavigateBack(preset) },
                                onMenuClick = { anchor ->
                                    activeMenuAnchor = anchor
                                    activeMenuPreset = preset
                                    lastMenuPreset = preset
                                },
                            )
                        }
                    }
                }
            }

            ProgressiveEdgeBlur(
                backdrop = presetsBackdrop,
                isTop = true,
                tintColor = pageBg,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop + 76.dp),
            )
            ProgressiveEdgeBlur(
                backdrop = presetsBackdrop,
                isTop = false,
                tintColor = pageBg,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(navBottom + 44.dp),
            )
            ScreenTopBar(
                onNavigateBack = { onNavigateBack(null) },
                title = { Text(stringResource(Res.string.presets)) },
                backdrop = presetsBackdrop,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            if (presets.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(16.dp),
                ) {
                    ExpandableFAB(
                        onBottomClick = { currentDialog = createConfigDialog },
                        bottomDescription = stringResource(Res.string.create_preset),
                        topDescription = stringResource(Res.string.import_preset),
                        expandDescription = stringResource(Res.string.more_options),
                        onTopClick = { currentDialog = importDialog }
                    )
                }
            }

            val menuTarget = activeMenuPreset ?: lastMenuPreset
            if (menuTarget != null) {
                LiquidGlassAnchoredMenu(
                    visible = activeMenuPreset != null,
                    anchorBottomEnd = activeMenuAnchor,
                    onDismiss = { activeMenuPreset = null },
                    backdrop = presetsBackdrop,
                    width = 190.dp,
                    entries = listOf(
                        GlassSlidingMenuEntry(
                            key = "overview",
                            showDividerBelow = true,
                            onActivate = {
                                activeMenuPreset = null
                                overviewPresetUuid = menuTarget.uuid
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = Icons.Default.Apps,
                                label = overviewLabel,
                                isHovered = isHovered,
                            )
                        },
                        GlassSlidingMenuEntry(
                            key = "edit",
                            showDividerBelow = true,
                            onActivate = {
                                activeMenuPreset = null
                                currentDialog = {
                                    PresetEditDialog(
                                        platform = platform,
                                        preset = menuTarget,
                                        presetViewModel = presetViewModel,
                                        closeDialog = { currentDialog = null }
                                    )
                                }
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = Icons.Default.Edit,
                                label = editLabel,
                                isHovered = isHovered,
                            )
                        },
                        GlassSlidingMenuEntry(
                            key = "add_apps",
                            showDividerBelow = true,
                            onActivate = {
                                activeMenuPreset = null
                                presetViewModel.editingPreset = menuTarget
                                onNavigateBack(menuTarget)
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = Icons.Default.Add,
                                label = addAppsLabel,
                                isHovered = isHovered,
                            )
                        },
                        GlassSlidingMenuEntry(
                            key = "share",
                            showDividerBelow = true,
                            onActivate = {
                                activeMenuPreset = null
                                presetViewModel.exportToClipboard(menuTarget)
                                platform.showMessage(presetCopiedText)
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = Icons.Default.Share,
                                label = shareLabel,
                                isHovered = isHovered,
                            )
                        },
                        GlassSlidingMenuEntry(
                            key = "delete",
                            showDividerBelow = false,
                            onActivate = {
                                activeMenuPreset = null
                                currentDialog = {
                                    DeletePresetConfirmDialog(
                                        preset = menuTarget,
                                        onDismiss = { currentDialog = null },
                                        onConfirm = {
                                            currentDialog = null
                                            presetViewModel.deletePreset(
                                                preset = menuTarget,
                                                onSuccess = { platform.showMessage(presetDeletedText) },
                                                onError = { platform.showMessage(presetDeleteErrorText) },
                                            )
                                        },
                                    )
                                }
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = Icons.Default.Delete,
                                label = deleteLabel,
                                isHovered = isHovered,
                                isDestructive = true,
                            )
                        },
                    ),
                )
            }

            overviewPresetUuid?.let { uuid ->
                presets.firstOrNull { it.uuid == uuid }?.let { livePreset ->
                    PresetOverviewDialog(
                        preset = livePreset,
                        allApps = appListViewModel.apps,
                        onDismiss = { overviewPresetUuid = null },
                        onRemoveApp = { pkg ->
                            presetViewModel.setPresetApps(
                                preset = livePreset,
                                newApps = livePreset.apps - pkg,
                                onSuccess = {},
                                onError = { platform.showMessage(presetSaveErrorText) },
                            )
                        },
                    )
                }
            }

            currentDialog?.let { it() }
        }
    }
}

@Composable
private fun ImportDialog(
    platform: CantaPlatform,
    hideDialog: () -> Unit,
    presetViewModel: PresetsViewModel,
) {
    val importFailedText = stringResource(Res.string.import_failed)
    val showError = { platform.showMessage(importFailedText) }
    ImportPresetDialog(
        onDismiss = hideDialog,
        onImportFromClipboard = { presetViewModel.importFromClipboard(onSuccess = hideDialog, onError = showError) },
        onImportFromText = { json -> presetViewModel.importFromJson(json, onSuccess = hideDialog, onError = showError) },
    )
}

@Composable
private fun DeletePresetConfirmDialog(
    preset: CantaPresetData,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.delete_preset_title),
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(stringResource(Res.string.delete))
            }
        },
    ) {
        Text(
            text = stringResource(Res.string.delete_preset_confirm, preset.name),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PresetOverviewDialog(
    preset: CantaPresetData,
    allApps: List<AppInfo>,
    onDismiss: () -> Unit,
    onRemoveApp: (String) -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val appsByPackage = remember(allApps) { allApps.associateBy { it.packageName } }
    val sortedPackages = remember(preset.apps, appsByPackage) {
        preset.apps.sortedBy { pkg -> (appsByPackage[pkg]?.name ?: pkg).lowercase() }
    }

    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.preset_overview_title),
        widthFraction = WIDE_DIALOG_WIDTH,
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.close))
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${preset.name} · ${pluralStringResource(Res.plurals.num_selected_apps, preset.apps.size, preset.apps.size)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (preset.description.isNotBlank()) {
                    Text(
                        text = preset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (sortedPackages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.preset_overview_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(sortedPackages, key = { it }) { pkg ->
                        val info = appsByPackage[pkg]
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
                            },
                            border = BorderStroke(
                                0.5.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.40f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val iconBitmap = info?.icon
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap,
                                            contentDescription = info.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(9.dp)),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Android,
                                            contentDescription = pkg,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.size(32.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = info?.name ?: pkg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = pkg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveApp(pkg) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(Res.string.remove_from_preset),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPresetsState(onCreateClick: () -> Unit, onImportClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(80.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(Res.string.presets),
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(Res.string.no_presets),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = stringResource(Res.string.presets_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onCreateClick, modifier = Modifier.fillMaxWidth()) {
                IconText(Icons.Default.Add, stringResource(Res.string.create_preset))
            }

            OutlinedButton(onClick = onImportClick, modifier = Modifier.fillMaxWidth()) {
                IconText(Icons.Default.Download, stringResource(Res.string.import_preset))
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: CantaPresetData,
    onApply: () -> Unit,
    onMenuClick: (anchorBottomEnd: Offset) -> Unit,
    formatDate: (Long) -> String
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var menuAnchor by remember { mutableStateOf(Offset.Zero) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (preset.description.isNotEmpty()) {
                        Text(
                            text = preset.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Apps,
                            contentDescription = stringResource(Res.string.selected_apps),
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = pluralStringResource(Res.plurals.num_selected_apps, preset.apps.size, preset.apps.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatDate(preset.createdDate),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = { onMenuClick(menuAnchor) },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        menuAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                    },
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringResource(Res.string.more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onApply,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                IconText(Icons.Default.PlayArrow, stringResource(Res.string.apply_preset))
            }
        }
    }
}
