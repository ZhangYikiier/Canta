package io.github.samolego.canta.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.telemetry.TelemetryCatalog
import io.github.samolego.canta.data.telemetry.TelemetryComponent
import io.github.samolego.canta.data.telemetry.TelemetryVendorFamily
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.action_disable_requires_shizuku
import io.github.samolego.canta.generated.resources.action_hide_requires_dhizuku
import io.github.samolego.canta.generated.resources.auth_required
import io.github.samolego.canta.generated.resources.auth_required_description
import io.github.samolego.canta.generated.resources.device_unreachable
import io.github.samolego.canta.generated.resources.telemetry_action_manage
import io.github.samolego.canta.generated.resources.telemetry_action_restore
import io.github.samolego.canta.generated.resources.telemetry_app_details
import io.github.samolego.canta.generated.resources.telemetry_bypass_hint
import io.github.samolego.canta.generated.resources.telemetry_cleaner_title
import io.github.samolego.canta.generated.resources.telemetry_clear_selection
import io.github.samolego.canta.generated.resources.telemetry_device_detected
import io.github.samolego.canta.generated.resources.telemetry_device_unknown
import io.github.samolego.canta.generated.resources.telemetry_filter_all
import io.github.samolego.canta.generated.resources.telemetry_filter_matched
import io.github.samolego.canta.generated.resources.telemetry_rescan
import io.github.samolego.canta.generated.resources.telemetry_rom_protected
import io.github.samolego.canta.generated.resources.telemetry_select_active
import io.github.samolego.canta.generated.resources.telemetry_source_hint
import io.github.samolego.canta.generated.resources.telemetry_status_active
import io.github.samolego.canta.generated.resources.telemetry_status_disabled
import io.github.samolego.canta.generated.resources.telemetry_status_hidden
import io.github.samolego.canta.generated.resources.telemetry_status_not_installed
import io.github.samolego.canta.generated.resources.telemetry_status_suspended
import io.github.samolego.canta.generated.resources.telemetry_status_uninstalled
import io.github.samolego.canta.generated.resources.telemetry_summary_counts
import io.github.samolego.canta.ui.AppAction
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.ExpressiveMotion
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGroupDivider
import io.github.samolego.canta.ui.component.SaltRoundedGroup
import io.github.samolego.canta.ui.component.SaltSectionTitle
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.SettingRowPosition
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassCardContainerColor
import io.github.samolego.canta.ui.dialog.AppActionDialog
import io.github.samolego.canta.ui.dialog.AppInfoDialog
import io.github.samolego.canta.ui.dialog.OperationIncompleteDialog
import io.github.samolego.canta.ui.dialog.ReinstallAppsDialog
import io.github.samolego.canta.ui.dialog.ShizukuRequirementDialog
import io.github.samolego.canta.ui.dialog.SuccessDialog
import io.github.samolego.canta.ui.dialog.UninstallAppsDialog
import io.github.samolego.canta.ui.theme.GreenOk
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private enum class TelemetryInstallStatus {
    ACTIVE,
    HIDDEN,
    DISABLED,
    SUSPENDED,
    UNINSTALLED,
    NOT_INSTALLED,
}

private sealed interface TelemetryDialog {
    data class ChooseAction(val appsType: AppsType, val appCount: Int) : TelemetryDialog
    data class ConfirmUninstall(val appCount: Int, val canResetToFactory: Boolean) : TelemetryDialog
    data class ConfirmReinstall(val appCount: Int) : TelemetryDialog
    data object ShizukuSetup : TelemetryDialog
    data class Success(val count: Int, val action: AppAction) : TelemetryDialog
    data class Incomplete(
        val succeeded: Int,
        val unconfirmedPackages: List<String>,
        val action: AppAction,
        val failureReasons: Map<String, String>,
    ) : TelemetryDialog
}

private val TelemetryInstallStatus.isPresent: Boolean
    get() = this != TelemetryInstallStatus.NOT_INSTALLED
private val TelemetryInstallStatus.isRestricted: Boolean
    get() = this == TelemetryInstallStatus.HIDDEN ||
        this == TelemetryInstallStatus.DISABLED ||
        this == TelemetryInstallStatus.SUSPENDED

@Composable
fun TelemetryCleanerScreen(
    platform: CantaPlatform,
    handler: CantaHandler,
    appListViewModel: AppListViewModel,
    settingsViewModel: SettingsViewModel,
    shizukuAuthorized: Boolean,
    dhizukuAuthorized: Boolean,
    rootAuthorized: Boolean,
    onNavigateBack: () -> Unit,
    onOpenSettings: () -> Unit = onNavigateBack,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageBg = if (isExpressive) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val activeBackdrop = if (isExpressive) {
        null
    } else {
        rememberLayerBackdrop {
            drawRect(pageBg)
            drawContent()
        }
    }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()
    val leftScrollState = rememberScrollState()
    val showTopBlur by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val detectedFamily = remember(platform.deviceBrand, platform.deviceManufacturer) {
        TelemetryCatalog.detectVendorFamily(platform.deviceBrand, platform.deviceManufacturer)
    }
    val deviceDisplayName = remember(platform.deviceBrand, platform.deviceManufacturer) {
        listOf(platform.deviceBrand.trim(), platform.deviceManufacturer.trim())
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .joinToString(" / ")
            .ifEmpty { "Android" }
    }

    var showAllVendors by rememberSaveable { mutableStateOf(detectedFamily == null) }
    val selectedPackages = remember { mutableStateSetOf<String>() }
    val expandedPackages = remember { mutableStateMapOf<String, Boolean>() }
    var inspectedApp by remember { mutableStateOf<AppInfo?>(null) }
    var activeDialog by remember { mutableStateOf<TelemetryDialog?>(null) }
    var afterConnect by remember { mutableStateOf<(suspend () -> Unit)?>(null) }

    val appsByPackage by remember(appListViewModel) {
        derivedStateOf {
            appListViewModel.apps.associateBy { it.packageName }
        }
    }

    fun statusOf(pkg: String): TelemetryInstallStatus {
        val app = appsByPackage[pkg] ?: return TelemetryInstallStatus.NOT_INSTALLED
        return when {
            app.isUninstalled -> TelemetryInstallStatus.UNINSTALLED
            app.isHidden -> TelemetryInstallStatus.HIDDEN
            app.isDisabled -> TelemetryInstallStatus.DISABLED
            app.isSuspended -> TelemetryInstallStatus.SUSPENDED
            else -> TelemetryInstallStatus.ACTIVE
        }
    }

    val activeCount by remember {
        derivedStateOf {
            TelemetryCatalog.all.count { statusOf(it.packageName) == TelemetryInstallStatus.ACTIVE }
        }
    }
    val restrictedCount by remember {
        derivedStateOf {
            TelemetryCatalog.all.count { statusOf(it.packageName).isRestricted }
        }
    }
    val uninstalledCount by remember {
        derivedStateOf {
            TelemetryCatalog.all.count { statusOf(it.packageName) == TelemetryInstallStatus.UNINSTALLED }
        }
    }
    val activePackages by remember {
        derivedStateOf {
            TelemetryCatalog.all
                .filter { statusOf(it.packageName) == TelemetryInstallStatus.ACTIVE }
                .map { it.packageName }
        }
    }

    // Prune selections if a rescan reports a package is no longer present.
    LaunchedEffect(appsByPackage) {
        val stale = selectedPackages.filter { !statusOf(it).isPresent }
        if (stale.isNotEmpty()) {
            selectedPackages.removeAll(stale.toSet())
        }
    }

    val orderedFamilies = remember(detectedFamily, showAllVendors, appsByPackage) {
        val baseOrder = buildList {
            add(TelemetryVendorFamily.CROSS_VENDOR)
            if (detectedFamily != null) add(detectedFamily)
            TelemetryVendorFamily.entries.forEach { if (it !in this) add(it) }
        }
        if (showAllVendors || detectedFamily == null) {
            baseOrder
        } else {
            baseOrder.filter { family ->
                family == TelemetryVendorFamily.CROSS_VENDOR ||
                    family == detectedFamily ||
                    TelemetryCatalog.byFamily[family].orEmpty().any { statusOf(it.packageName).isPresent }
            }
        }
    }

    val allSelectedUninstalled by remember {
        derivedStateOf {
            selectedPackages.isNotEmpty() && selectedPackages.all { statusOf(it) == TelemetryInstallStatus.UNINSTALLED }
        }
    }
    val anySelectedActive by remember {
        derivedStateOf {
            selectedPackages.any { statusOf(it) == TelemetryInstallStatus.ACTIVE }
        }
    }

    val runAction: suspend (List<String>, AppAction, Boolean) -> Unit = { targets, action, resetToFactory ->
        val summary = appListViewModel.applyActionToPackages(targets, action, resetToFactory)
        // Clear succeeded packages from local selection.
        val succeededSet = targets.toSet() - summary.unconfirmedPackages.toSet()
        selectedPackages.removeAll(succeededSet)
        activeDialog = when {
            summary.unconfirmedPackages.isNotEmpty() -> TelemetryDialog.Incomplete(
                succeeded = summary.succeeded,
                unconfirmedPackages = summary.unconfirmedPackages,
                action = action,
                failureReasons = summary.failureReasons,
            )
            summary.succeeded > 0 -> TelemetryDialog.Success(
                count = summary.succeeded,
                action = action,
            )
            else -> null
        }
    }

    val authEnabled by settingsViewModel.authEnabled.collectAsStateWithLifecycle()

    val authenticateAndRun: suspend (List<String>, AppAction, Boolean) -> Unit = { targets, action, resetToFactory ->
        if (authEnabled) {
            platform.requireBiometric(
                title = getString(Res.string.auth_required),
                subtitle = getString(Res.string.auth_required_description),
            ) {
                scope.launch { runAction(targets, action, resetToFactory) }
            }
        } else {
            runAction(targets, action, resetToFactory)
        }
    }

    val confirmAndRun: suspend (AppAction) -> Unit = { action ->
        val targets = selectedPackages.toList()
        if (targets.isNotEmpty()) {
            when (action) {
                AppAction.UNINSTALL -> {
                    activeDialog = TelemetryDialog.ConfirmUninstall(
                        appCount = targets.size,
                        canResetToFactory = targets.any { handler.canResetToFactory(it) },
                    )
                }
                AppAction.REINSTALL -> {
                    activeDialog = TelemetryDialog.ConfirmReinstall(appCount = targets.size)
                }
                else -> authenticateAndRun(targets, action, false)
            }
        }
    }

    val triggerPrimaryAction: () -> Unit = {
        scope.launch {
            if (appListViewModel.isOperating || selectedPackages.isEmpty()) return@launch
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val proceed: suspend () -> Unit = {
                when {
                    allSelectedUninstalled -> confirmAndRun(AppAction.REINSTALL)
                    handler.supportsAppControlModes -> {
                        val pickerType = if (anySelectedActive) AppsType.INSTALLED else AppsType.RESTRICTED
                        activeDialog = TelemetryDialog.ChooseAction(
                            appsType = pickerType,
                            appCount = selectedPackages.size,
                        )
                    }
                    else -> confirmAndRun(AppAction.UNINSTALL)
                }
            }
            if (handler.isAuthorized) {
                proceed()
            } else {
                afterConnect = proceed
                activeDialog = TelemetryDialog.ShizukuSetup
            }
        }
    }

    val filteredMatchedLabel = stringResource(Res.string.telemetry_filter_matched)
    val filteredAllLabel = stringResource(Res.string.telemetry_filter_all)

    var isTwoColumnLayout by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
        Box(modifier = Modifier.fillMaxSize().background(pageBg)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) {
                val isTwoColumn = maxWidth > maxHeight && maxWidth >= 640.dp
                LaunchedEffect(isTwoColumn) { isTwoColumnLayout = isTwoColumn }

                val overviewCard: @Composable (Dp) -> Unit = { horizontalPadding ->
                    val cardShape = RoundedCornerShape(if (isExpressive) 28.dp else 24.dp)
                    val cardColor = if (isExpressive) {
                        if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest
                    } else {
                        liquidGlassCardContainerColor()
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding),
                        shape = cardShape,
                        color = cardColor,
                        border = BorderStroke(
                            width = if (isExpressive) 0.5.dp else 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(
                                alpha = if (isExpressive) 0.18f else if (isDark) 0.30f else 0.45f,
                            ),
                        ),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(if (isExpressive) 14.dp else 11.dp))
                                        .background(Color(0xFF0EA5E9).copy(alpha = if (isDark) 0.22f else 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CleaningServices,
                                        contentDescription = null,
                                        tint = Color(0xFF0EA5E9),
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (detectedFamily != null) {
                                            stringResource(
                                                Res.string.telemetry_device_detected,
                                                deviceDisplayName,
                                                stringResource(detectedFamily.labelRes),
                                            )
                                        } else {
                                            stringResource(
                                                Res.string.telemetry_device_unknown,
                                                deviceDisplayName,
                                            )
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isExpressive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(
                                            Res.string.telemetry_summary_counts,
                                            activeCount,
                                            restrictedCount,
                                            uninstalledCount,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            TelemetrySegmentedSwitcher(
                                showAll = showAllVendors,
                                matchedLabel = filteredMatchedLabel,
                                allLabel = filteredAllLabel,
                                isExpressive = isExpressive,
                                isDark = isDark,
                                onSelect = { showAllVendors = it },
                            )

                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (activePackages.isNotEmpty()) {
                                    CompactPillButton(
                                        text = stringResource(Res.string.telemetry_select_active),
                                        isExpressive = isExpressive,
                                        isDark = isDark,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedPackages.addAll(activePackages)
                                        },
                                    )
                                }
                                if (selectedPackages.isNotEmpty()) {
                                    CompactPillButton(
                                        text = stringResource(Res.string.telemetry_clear_selection),
                                        isExpressive = isExpressive,
                                        isDark = isDark,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedPackages.clear()
                                        },
                                    )
                                }
                                CompactPillButton(
                                    text = stringResource(Res.string.telemetry_rescan),
                                    icon = Icons.Default.Update,
                                    isExpressive = isExpressive,
                                    isDark = isDark,
                                    onClick = {
                                        if (!appListViewModel.isLoading) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            appListViewModel.loadApps()
                                        }
                                    },
                                )
                            }

                            Text(
                                text = stringResource(Res.string.telemetry_bypass_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (isTwoColumn && selectedPackages.isNotEmpty()) {
                                LiquidDialogButton(
                                    text = stringResource(
                                        if (allSelectedUninstalled) Res.string.telemetry_action_restore
                                        else Res.string.telemetry_action_manage,
                                        selectedPackages.size,
                                    ),
                                    icon = if (allSelectedUninstalled) Icons.Default.Restore else Icons.Default.Bolt,
                                    tone = if (allSelectedUninstalled) LiquidButtonTone.Primary else LiquidButtonTone.Destructive,
                                    backdrop = null,
                                    onClick = triggerPrimaryAction,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Text(
                                text = stringResource(Res.string.telemetry_source_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            )
                        }
                    }
                }

                val checklistContent: @Composable (Dp, Dp) -> Unit = { groupHPad, titleHPad ->
                    if (appListViewModel.isLoading && appListViewModel.apps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp)
                        }
                    } else {
                        orderedFamilies.forEach { family ->
                            val items = TelemetryCatalog.byFamily[family].orEmpty()
                            if (items.isNotEmpty()) {
                                SaltSectionTitle(
                                    text = stringResource(family.labelRes),
                                    horizontalPadding = titleHPad,
                                )
                                SaltRoundedGroup(horizontalPadding = groupHPad) {
                                    items.forEachIndexed { index, component ->
                                        val status = statusOf(component.packageName)
                                        val isPresent = status.isPresent
                                        val isSelected = component.packageName in selectedPackages
                                        val isExpanded = expandedPackages[component.packageName] == true
                                        val position = when {
                                            items.size == 1 -> SettingRowPosition.SINGLE
                                            index == 0 -> SettingRowPosition.TOP
                                            index == items.lastIndex -> SettingRowPosition.BOTTOM
                                            else -> SettingRowPosition.MIDDLE
                                        }
                                        TelemetryComponentRow(
                                            component = component,
                                            status = status,
                                            isSelected = isSelected,
                                            isExpanded = isExpanded,
                                            position = position,
                                            isExpressive = isExpressive,
                                            isDark = isDark,
                                            onToggleExpand = {
                                                expandedPackages[component.packageName] = !isExpanded
                                            },
                                            onToggleSelect = { checked ->
                                                if (isPresent) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    if (checked) selectedPackages.add(component.packageName)
                                                    else selectedPackages.remove(component.packageName)
                                                }
                                            },
                                            onOpenDetails = {
                                                appsByPackage[component.packageName]?.let { inspectedApp = it }
                                            },
                                        )
                                        if (index < items.lastIndex) {
                                            SaltGroupDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isTwoColumn) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .horizontalSafeDrawingPadding()
                            .widthIn(max = 960.dp)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.84f)
                                .fillMaxHeight()
                                .verticalScroll(leftScrollState)
                                .padding(
                                    top = statusBarTop + 52.dp,
                                    bottom = navBottom + 24.dp,
                                ),
                        ) {
                            SaltSectionTitle(
                                text = " ",
                                horizontalPadding = 8.dp,
                                modifier = Modifier.alpha(0f).clearAndSetSemantics { },
                            )
                            overviewCard(0.dp)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1.16f)
                                .fillMaxHeight()
                                .verticalScroll(scrollState)
                                .padding(
                                    top = statusBarTop + 52.dp,
                                    bottom = navBottom + 28.dp,
                                ),
                        ) {
                            checklistContent(0.dp, 8.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .horizontalSafeDrawingPadding()
                            .padding(
                                top = statusBarTop + 76.dp,
                                bottom = navBottom + if (selectedPackages.isNotEmpty()) 96.dp else 36.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp),
                        ) {
                            overviewCard(16.dp)
                            checklistContent(16.dp, 24.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

            }

            // Portrait floating action bar rendered outside layerBackdrop for live Liquid Glass refraction.
            if (!isTwoColumnLayout && selectedPackages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .horizontalSafeDrawingPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiquidDialogButton(
                        text = stringResource(Res.string.telemetry_clear_selection),
                        icon = Icons.Default.Clear,
                        tone = LiquidButtonTone.Neutral,
                        backdrop = activeBackdrop,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedPackages.clear()
                        },
                    )
                    LiquidDialogButton(
                        text = stringResource(
                            if (allSelectedUninstalled) Res.string.telemetry_action_restore
                            else Res.string.telemetry_action_manage,
                            selectedPackages.size,
                        ),
                        icon = if (allSelectedUninstalled) Icons.Default.Restore else Icons.Default.Bolt,
                        tone = if (allSelectedUninstalled) LiquidButtonTone.Primary else LiquidButtonTone.Destructive,
                        backdrop = activeBackdrop,
                        onClick = triggerPrimaryAction,
                    )
                }
            }

            ProgressiveEdgeBlur(
                backdrop = activeBackdrop,
                isTop = true,
                tintColor = pageBg,
                visible = showTopBlur,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop + 76.dp),
            )
            ScreenTopBar(
                onNavigateBack = onNavigateBack,
                title = {
                    Text(
                        text = stringResource(Res.string.telemetry_cleaner_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                backdrop = activeBackdrop,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }

    inspectedApp?.let { info ->
        AppInfoDialog(
            appInfo = info,
            platform = platform,
            handler = handler,
            onDismiss = { inspectedApp = null },
            icon = appListViewModel.iconFor(info),
        )
    }

    when (val dialog = activeDialog) {
        is TelemetryDialog.ChooseAction -> {
            AppActionDialog(
                appsType = dialog.appsType,
                appCount = dialog.appCount,
                shizukuAuthorized = shizukuAuthorized,
                dhizukuAuthorized = dhizukuAuthorized,
                rootAuthorized = rootAuthorized,
                onSelect = { action ->
                    activeDialog = null
                    scope.launch {
                        if (action == AppAction.DISABLE && !handler.isShizukuActive && !handler.isRootActive) {
                            platform.showMessage(getString(Res.string.action_disable_requires_shizuku))
                            return@launch
                        }
                        if (action == AppAction.HIDE && !handler.isDhizukuActive && !handler.isRootActive) {
                            platform.showMessage(getString(Res.string.action_hide_requires_dhizuku))
                            return@launch
                        }
                        confirmAndRun(action)
                    }
                },
                onDismiss = { activeDialog = null },
            )
        }
        is TelemetryDialog.ConfirmUninstall -> {
            UninstallAppsDialog(
                appCount = dialog.appCount,
                canResetToFactory = dialog.canResetToFactory,
                onDismiss = { activeDialog = null },
                onAgree = { resetToFactory ->
                    val targets = selectedPackages.toList()
                    activeDialog = null
                    scope.launch { authenticateAndRun(targets, AppAction.UNINSTALL, resetToFactory) }
                },
            )
        }
        is TelemetryDialog.ConfirmReinstall -> {
            ReinstallAppsDialog(
                appCount = dialog.appCount,
                onDismiss = { activeDialog = null },
                onAgree = {
                    val targets = selectedPackages.toList()
                    activeDialog = null
                    scope.launch { authenticateAndRun(targets, AppAction.REINSTALL, false) }
                },
            )
        }
        TelemetryDialog.ShizukuSetup -> {
            ShizukuRequirementDialog(
                onClose = { shouldProceed ->
                    val pending = afterConnect
                    activeDialog = null
                    afterConnect = null
                    if (shouldProceed && pending != null) {
                        scope.launch {
                            if (!handler.isAuthorized) {
                                handler.requestAuthorization()
                            }
                            if (handler.isAuthorized) pending()
                            else platform.showMessage(getString(Res.string.device_unreachable))
                        }
                    }
                },
                handler = handler,
                platform = platform,
                onOpenSettings = {
                    activeDialog = null
                    afterConnect = null
                    onOpenSettings()
                },
                onEnableShizukuMode = {
                    scope.launch {
                        settingsViewModel.saveShizukuModeEnabled(true)
                        handler.setShizukuModeEnabled(true)
                        handler.refreshPrivilegeSnapshot()
                    }
                },
                onEnableDhizukuMode = {
                    scope.launch {
                        settingsViewModel.saveDhizukuModeEnabled(true)
                        handler.setDhizukuModeEnabled(true)
                        handler.refreshPrivilegeSnapshot()
                    }
                },
                onRootModeGranted = {
                    scope.launch {
                        settingsViewModel.saveRootModeEnabled(true)
                        handler.setRootModeEnabled(true)
                        handler.refreshPrivilegeSnapshot()
                    }
                },
            )
        }
        is TelemetryDialog.Success -> {
            SuccessDialog(
                count = dialog.count,
                action = dialog.action,
                onDismissRequest = { activeDialog = null },
            )
        }
        is TelemetryDialog.Incomplete -> {
            OperationIncompleteDialog(
                succeeded = dialog.succeeded,
                unconfirmedPackages = dialog.unconfirmedPackages,
                action = dialog.action,
                failureReasons = dialog.failureReasons,
                onDismissRequest = { activeDialog = null },
            )
        }
        null -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TelemetryComponentRow(
    component: TelemetryComponent,
    status: TelemetryInstallStatus,
    isSelected: Boolean,
    isExpanded: Boolean,
    position: SettingRowPosition,
    isExpressive: Boolean,
    isDark: Boolean,
    onToggleExpand: () -> Unit,
    onToggleSelect: (Boolean) -> Unit,
    onOpenDetails: () -> Unit,
) {
    val isPresent = status.isPresent
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (isPresent) 1f else 0.62f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = component.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = component.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TelemetryStatusBadge(status = status, isExpressive = isExpressive, isDark = isDark)
                        component.carriers.forEach { carrier ->
                            Surface(
                                shape = CAPSULE_SHAPE,
                                color = if (isExpressive) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.10f)
                                },
                            ) {
                                Text(
                                    text = stringResource(carrier.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isExpressive) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (component.protectedByRom) {
                            Surface(
                                shape = CAPSULE_SHAPE,
                                color = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.22f else 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = stringResource(Res.string.telemetry_rom_protected),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = onToggleSelect,
                        enabled = isPresent,
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary,
                            uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        ),
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Top,
                ) + fadeIn(tween(durationMillis = 150)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(tween(durationMillis = 90)),
            ) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(component.purposeRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isPresent) {
                        TextButton(
                            onClick = onOpenDetails,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.telemetry_app_details),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }

    if (isExpressive) {
        val shape = RoundedCornerShape(
            topStart = if (position == SettingRowPosition.SINGLE || position == SettingRowPosition.TOP) 24.dp else 4.dp,
            topEnd = if (position == SettingRowPosition.SINGLE || position == SettingRowPosition.TOP) 24.dp else 4.dp,
            bottomStart = if (position == SettingRowPosition.SINGLE || position == SettingRowPosition.BOTTOM) 24.dp else 4.dp,
            bottomEnd = if (position == SettingRowPosition.SINGLE || position == SettingRowPosition.BOTTOM) 24.dp else 4.dp,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            } else if (isDark) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
            border = BorderStroke(
                width = if (isSelected) 1.25.dp else 0.5.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.14f else 0.18f)
                },
            ),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            content()
        }
    } else {
        content()
    }
}

@Composable
private fun TelemetryStatusBadge(
    status: TelemetryInstallStatus,
    isExpressive: Boolean,
    isDark: Boolean,
) {
    val (labelRes, color) = when (status) {
        TelemetryInstallStatus.ACTIVE -> Res.string.telemetry_status_active to Color(0xFFEF4444)
        TelemetryInstallStatus.HIDDEN -> Res.string.telemetry_status_hidden to Color(0xFF0EA5E9)
        TelemetryInstallStatus.DISABLED -> Res.string.telemetry_status_disabled to Color(0xFFF59E0B)
        TelemetryInstallStatus.SUSPENDED -> Res.string.telemetry_status_suspended to Color(0xFF8B5CF6)
        TelemetryInstallStatus.UNINSTALLED -> Res.string.telemetry_status_uninstalled to GreenOk
        TelemetryInstallStatus.NOT_INSTALLED -> Res.string.telemetry_status_not_installed to Color(0xFF787880)
    }
    Surface(
        shape = CAPSULE_SHAPE,
        color = color.copy(alpha = if (isDark) 0.22f else 0.13f),
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.SemiBold,
            color = if (status == TelemetryInstallStatus.NOT_INSTALLED) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                color
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun CompactPillButton(
    text: String,
    isExpressive: Boolean,
    isDark: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    Surface(
        shape = CAPSULE_SHAPE,
        color = if (isExpressive) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color(0xFF787880).copy(alpha = if (isDark) 0.24f else 0.12f)
        },
        modifier = Modifier
            .clip(CAPSULE_SHAPE)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isExpressive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.Medium,
                color = if (isExpressive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TelemetrySegmentedSwitcher(
    showAll: Boolean,
    matchedLabel: String,
    allLabel: String,
    isExpressive: Boolean,
    isDark: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val labels = remember(matchedLabel, allLabel) { listOf(matchedLabel, allLabel) }
    val selectedIndex = if (showAll) 1 else 0

    if (!isExpressive) {
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val scope = rememberCoroutineScope()
        val innerPadPx = with(density) { 3.dp.toPx() }
        val tapSlopPx = with(density) { 10.dp.toPx() }
        val settleSpring = remember { spring<Float>(dampingRatio = 0.82f, stiffness = 520f) }

        val activeTextColor = if (isDark) Color.White else Color.Black
        val inactiveTextColor = if (isDark) Color(0xFF98989F) else Color(0xFF6C6C70)
        val trackColor = Color(0xFF787880).copy(alpha = if (isDark) 0.24f else 0.12f)
        val trackBorderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f)
        val pillColor = if (isDark) Color(0xFF48484A) else Color.White
        val pillBorderColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.05f)

        val position = remember { Animatable(selectedIndex.toFloat()) }
        var committedIndex by remember { mutableIntStateOf(selectedIndex) }
        var lastHapticSlot by remember { mutableIntStateOf(selectedIndex) }
        var tabWidthPx by remember { mutableFloatStateOf(1f) }
        val currentOnSelect by rememberUpdatedState(onSelect)

        fun fingerToSlot(x: Float): Float {
            val raw = (x - innerPadPx) / tabWidthPx.coerceAtLeast(1f) - 0.5f
            val mapped = if (isLtr) raw else 1f - raw
            return mapped.fastCoerceIn(0f, 1f)
        }

        LaunchedEffect(selectedIndex) {
            if (selectedIndex != committedIndex) {
                committedIndex = selectedIndex
                lastHapticSlot = selectedIndex
                position.animateTo(selectedIndex.toFloat(), settleSpring)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(CAPSULE_SHAPE)
                .background(trackColor)
                .border(0.75.dp, trackBorderColor, CAPSULE_SHAPE)
                .pointerInput(isLtr) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startX = down.position.x
                        var hasDragged = false
                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            pointerId = change.id
                            if (!change.pressed) break
                            if (!hasDragged && abs(change.position.x - startX) > tapSlopPx) {
                                hasDragged = true
                            }
                            if (hasDragged) {
                                change.consume()
                                val slot = fingerToSlot(change.position.x)
                                val rounded = slot.fastRoundToInt()
                                if (rounded != lastHapticSlot) {
                                    lastHapticSlot = rounded
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    position.snapTo(slot)
                                }
                            }
                        }
                        val targetIndex = if (!hasDragged) {
                            val raw = if (isLtr) {
                                (startX - innerPadPx) / tabWidthPx.coerceAtLeast(1f)
                            } else {
                                2f - (startX - innerPadPx) / tabWidthPx.coerceAtLeast(1f)
                            }
                            raw.toInt().fastCoerceIn(0, 1)
                        } else {
                            position.value.fastRoundToInt().fastCoerceIn(0, 1)
                        }
                        if (!hasDragged && targetIndex != committedIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        committedIndex = targetIndex
                        lastHapticSlot = targetIndex
                        scope.launch { position.animateTo(targetIndex.toFloat(), settleSpring) }
                        currentOnSelect(targetIndex == 1)
                    }
                }
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val computedTabWidthPx = (maxWidthPx / 2f).coerceAtLeast(1f)
            val halfWidthDp = with(density) { computedTabWidthPx.toDp() }
            tabWidthPx = computedTabWidthPx
            val indicatorX = if (isLtr) position.value * computedTabWidthPx else (1f - position.value) * computedTabWidthPx

            Surface(
                modifier = Modifier
                    .width(halfWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer { translationX = indicatorX },
                shape = CAPSULE_SHAPE,
                color = pillColor,
                border = BorderStroke(0.5.dp, pillBorderColor),
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 1.dp else 2.dp,
            ) {}

            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                labels.forEachIndexed { index, label ->
                    val activeWeight = (1f - abs(position.value - index)).fastCoerceIn(0f, 1f)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (activeWeight >= 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                            color = lerpColor(inactiveTextColor, activeTextColor, activeWeight),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        return
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val indicatorColor = MaterialTheme.colorScheme.secondaryContainer
    val activeTextColor = MaterialTheme.colorScheme.onSecondaryContainer
    val inactiveTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CAPSULE_SHAPE)
            .background(trackColor)
            .padding(3.dp),
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val halfWidthPx = totalWidthPx / 2f
        val halfWidthDp = with(density) { halfWidthPx.toDp() }
        val indicatorProgress by animateFloatAsState(
            targetValue = selectedIndex.toFloat(),
            animationSpec = ExpressiveMotion.SpatialSpring,
            label = "telemetryFilterIndicator",
        )
        Box(
            modifier = Modifier
                .width(halfWidthDp)
                .fillMaxHeight()
                .graphicsLayer { translationX = indicatorProgress * halfWidthPx }
                .clip(CAPSULE_SHAPE)
                .background(indicatorColor),
        )
        Row(modifier = Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                val isSelected = selectedIndex == index
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) activeTextColor else inactiveTextColor,
                    animationSpec = tween(durationMillis = 160),
                    label = "telemetryFilterTextColor",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CAPSULE_SHAPE)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (index != selectedIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index == 1)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
