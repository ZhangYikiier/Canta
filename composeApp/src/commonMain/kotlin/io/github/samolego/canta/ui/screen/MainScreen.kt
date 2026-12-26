package io.github.samolego.canta.ui.screen

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.app.Filter
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.fab_action_count
import io.github.samolego.canta.generated.resources.fab_reinstall_count
import io.github.samolego.canta.generated.resources.fab_unfreeze_count
import io.github.samolego.canta.generated.resources.loading_badges
import io.github.samolego.canta.generated.resources.operating_apps
import io.github.samolego.canta.generated.resources.preset_edit_added
import io.github.samolego.canta.generated.resources.preset_edit_removed
import io.github.samolego.canta.generated.resources.preset_edit_total
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.ui.component.AlphabetFastScroller
import io.github.samolego.canta.ui.component.AppList
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.CantaTopBar
import io.github.samolego.canta.ui.component.ExpressiveBottomNavBar
import io.github.samolego.canta.ui.component.ExpressiveVerticalNavRail
import io.github.samolego.canta.ui.component.LiquidActionPill
import io.github.samolego.canta.ui.component.LiquidBottomNavBar
import io.github.samolego.canta.ui.component.LiquidPullToRefreshIndicator
import io.github.samolego.canta.ui.component.LiquidVerticalNavRail
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGlassDefaults
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.component.fab.PresetEditFAB
import io.github.samolego.canta.ui.dialog.AppActionDialog
import io.github.samolego.canta.ui.dialog.AppInfoDialog
import io.github.samolego.canta.ui.dialog.AppInspectorPane
import io.github.samolego.canta.ui.dialog.DeviceChooserDialog
import io.github.samolego.canta.ui.dialog.ExplainBadgesDialog
import io.github.samolego.canta.ui.dialog.NoWarrantyDialog
import io.github.samolego.canta.ui.dialog.OperationIncompleteDialog
import io.github.samolego.canta.ui.dialog.ReinstallAppsDialog
import io.github.samolego.canta.ui.dialog.ShizukuRequirementDialog
import io.github.samolego.canta.ui.dialog.SuccessDialog
import io.github.samolego.canta.ui.dialog.UninstallAppsDialog
import io.github.samolego.canta.ui.menu.FiltersMenu
import io.github.samolego.canta.ui.menu.MoreOptionsMenu
import io.github.samolego.canta.ui.navigation.Screen
import io.github.samolego.canta.ui.theme.GreenOk
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.MainDialog
import io.github.samolego.canta.ui.viewmodel.MainViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private val FLOATING_TOP_BAR_HEIGHT = 64.dp
private val FLOATING_BOTTOM_NAV_CLEARANCE = 96.dp

/**
 * Full-bleed edge-to-edge main screen with scrolling app cards passing behind
 * clear refractive Liquid Glass chrome, draggable top/bottom droplet bars,
 * in-window glass menus, and glass modal dialogs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    handler: CantaHandler,
    platform: CantaPlatform,
    pagerState: PagerState,
    gridStates: List<LazyGridState>,
    mainViewModel: MainViewModel,
    appListViewModel: AppListViewModel,
    settingsViewModel: SettingsViewModel,
    presetEditBaseline: Set<String>? = null,
    onPresetEditFinish: () -> Unit,
    onPresetEditCancel: () -> Unit = {},
    navigateToPage: (route: String) -> Unit,
    closeApp: () -> Unit,
    enableSelectAll: Boolean,
) {
    val presetEditMode = presetEditBaseline != null
    val selectedAppsType = AppsType.entries[pagerState.currentPage]
    val coroutineScope = rememberCoroutineScope()
    var pageScrollJob by remember { mutableStateOf<Job?>(null) }

    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val pageBg = if (isExpressive) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val activeBackdrop = if (isExpressive || isReducedBlur) {
        null
    } else {
        rememberLayerBackdrop {
            drawRect(pageBg)
            drawContent()
        }
    }
    val inspectorBackdrop = if (isExpressive || isReducedBlur) null else rememberLayerBackdrop()
    val combinedOverlayBackdrop = if (activeBackdrop != null && inspectorBackdrop != null) {
        rememberCombinedBackdrop(activeBackdrop, inspectorBackdrop)
    } else {
        activeBackdrop
    }

    var showFiltersMenu by remember { mutableStateOf(false) }
    var showMoreOptionsMenu by remember { mutableStateOf(false) }
    var selectedAppPackageName by rememberSaveable { mutableStateOf<String?>(null) }
    var lastInspectedApp by remember { mutableStateOf<AppInfo?>(null) }

    val inspectedApp by remember(appListViewModel) {
        derivedStateOf {
            selectedAppPackageName?.let { pkg ->
                appListViewModel.apps.firstOrNull { it.packageName == pkg }
            }
        }
    }
    LaunchedEffect(inspectedApp) {
        if (inspectedApp != null) {
            lastInspectedApp = inspectedApp
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val allowUnsafeUninstalls by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()

    var selectionBackProgress by remember { mutableFloatStateOf(0f) }
    var selectionBackEdge by remember { mutableIntStateOf(0) }
    var tabBackProgress by remember { mutableFloatStateOf(0f) }
    var tabBackEdge by remember { mutableIntStateOf(0) }
    var presetEditBackProgress by remember { mutableFloatStateOf(0f) }
    var presetEditBackEdge by remember { mutableIntStateOf(0) }
    var inspectorBackProgress by remember { mutableFloatStateOf(0f) }
    var inspectorBackEdge by remember { mutableIntStateOf(0) }

    val currentPresetEditMode by rememberUpdatedState(presetEditMode)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.drop(1).collect {
            appListViewModel.selectedFilter = Filter.any
            selectedAppPackageName = null
            if (!currentPresetEditMode) {
                appListViewModel.selectedApps.clear()
            }
        }
    }

    val switchToTab: (Int) -> Unit = { index ->
        pageScrollJob?.cancel()
        pageScrollJob = coroutineScope.launch {
            val currentGrid = gridStates[pagerState.currentPage]
            if (currentGrid.isScrollInProgress) {
                currentGrid.scrollToItem(
                    currentGrid.firstVisibleItemIndex,
                    currentGrid.firstVisibleItemScrollOffset,
                )
            }
            if (abs(pagerState.currentPage - index) > 1) {
                pagerState.scrollToPage(index)
            } else {
                pagerState.animateScrollToPage(index)
            }
        }
    }

    CompositionLocalProvider(
        LocalLiquidBackdrop provides activeBackdrop,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(pageBg)) {
            val isLandscapeLayout = maxWidth > maxHeight && maxWidth >= 600.dp
            val useSplitInspector = isLandscapeLayout && maxWidth >= 720.dp
            val inspectorWidth = (maxWidth * 0.38f).coerceIn(296.dp, 368.dp)
            val railStartClearance = if (isLandscapeLayout) 94.dp else 0.dp
            val animatedInspectorClearance by animateDpAsState(
                targetValue = if (useSplitInspector && inspectedApp != null) inspectorWidth + 12.dp else 0.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "inspectorClearance",
            )
            val inspectorClearance = animatedInspectorClearance.coerceAtLeast(0.dp)
            val currentCount = appListViewModel.selectedApps.size
            val actionPillVisible = presetEditMode || currentCount > 0 || appListViewModel.isOperating
            val topClearance = statusBarTop + if (isLandscapeLayout) 56.dp else FLOATING_TOP_BAR_HEIGHT
            val bottomClearance = if (isLandscapeLayout) {
                navBarBottom + if (actionPillVisible) 66.dp else 14.dp
            } else {
                navBarBottom + FLOATING_BOTTOM_NAV_CLEARANCE + if (actionPillVisible) 64.dp else 0.dp
            }
            val anyOverlayOpen = showFiltersMenu ||
                showMoreOptionsMenu ||
                inspectedApp != null ||
                mainViewModel.dialog != null

            // Predictive back dismisses the split inspector pane smoothly on wide landscape screens.
            PlatformPredictiveBackHandler(
                enabled = useSplitInspector &&
                    inspectedApp != null &&
                    !showFiltersMenu &&
                    !showMoreOptionsMenu &&
                    mainViewModel.dialog == null,
                onProgress = { progress, edge ->
                    inspectorBackProgress = progress
                    inspectorBackEdge = edge
                },
                onCancel = { inspectorBackProgress = 0f },
                onBack = {
                    inspectorBackProgress = 0f
                    selectedAppPackageName = null
                },
            )

            // Predictive back clears multi-selection cleanly without blocking system back when idle.
            PlatformPredictiveBackHandler(
                enabled = appListViewModel.selectedApps.isNotEmpty() &&
                    !appListViewModel.isOperating &&
                    !presetEditMode &&
                    !anyOverlayOpen,
                onProgress = { progress, edge ->
                    selectionBackProgress = progress
                    selectionBackEdge = edge
                },
                onCancel = { selectionBackProgress = 0f },
                onBack = {
                    selectionBackProgress = 0f
                    appListViewModel.selectedApps.clear()
                },
            )

            // On secondary tabs with no active selection/overlay, predictive back returns to the first tab.
            PlatformPredictiveBackHandler(
                enabled = pagerState.currentPage > 0 &&
                    appListViewModel.selectedApps.isEmpty() &&
                    !appListViewModel.isOperating &&
                    !presetEditMode &&
                    !anyOverlayOpen,
                onProgress = { progress, edge ->
                    tabBackProgress = progress
                    tabBackEdge = edge
                },
                onCancel = { tabBackProgress = 0f },
                onBack = {
                    tabBackProgress = 0f
                    switchToTab(0)
                },
            )

            // Pressing back during preset-add cancels edit mode and returns to Presets with live preview.
            PlatformPredictiveBackHandler(
                enabled = presetEditMode && !anyOverlayOpen,
                onProgress = { progress, edge ->
                    presetEditBackProgress = progress
                    presetEditBackEdge = edge
                },
                onCancel = { presetEditBackProgress = 0f },
                onBack = {
                    presetEditBackProgress = 0f
                    onPresetEditCancel()
                },
            )

            // Hoisted outside layerBackdrop so the Liquid Glass refresh droplet can refract content cleanly.
            val installedRefreshState = rememberPullToRefreshState()
            val restrictedRefreshState = rememberPullToRefreshState()
            val uninstalledRefreshState = rememberPullToRefreshState()
            val refreshStates = remember(installedRefreshState, restrictedRefreshState, uninstalledRefreshState) {
                listOf(installedRefreshState, restrictedRefreshState, uninstalledRefreshState)
            }

            var isPullRefreshing by remember { mutableStateOf(false) }
            LaunchedEffect(appListViewModel.isLoading) {
                if (!appListViewModel.isLoading) {
                    isPullRefreshing = false
                }
            }
            val showPullRefreshSpinner = appListViewModel.isLoading && (appListViewModel.apps.isNotEmpty() || isPullRefreshing)

            // Underlying scrollable content recorded into the Liquid Glass backdrop layer.
            val pageBackProgress = maxOf(tabBackProgress, presetEditBackProgress)
            val pageBackEdge = if (presetEditBackProgress >= tabBackProgress) presetEditBackEdge else tabBackEdge
            val pageBackDirection = if (pageBackEdge == 0) 1f else -1f
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f - 0.04f * pageBackProgress
                        scaleX = scale
                        scaleY = scale
                        translationX = pageBackDirection * 22.dp.toPx() * pageBackProgress
                    }
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) { page ->
                val refreshState = refreshStates[page]
                PullToRefreshBox(
                    isRefreshing = showPullRefreshSpinner,
                    onRefresh = {
                        isPullRefreshing = true
                        appListViewModel.loadApps()
                    },
                    state = refreshState,
                    indicator = {
                        if (isExpressive) {
                            PullToRefreshDefaults.Indicator(
                                state = refreshState,
                                isRefreshing = showPullRefreshSpinner,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(
                                        top = statusBarTop + if (isLandscapeLayout) 62.dp else 76.dp,
                                        start = railStartClearance,
                                        end = inspectorClearance,
                                    ),
                            )
                        }
                    },
                ) {
                    AppList(
                        appType = AppsType.entries[page],
                        appListModel = appListViewModel,
                        settingsViewModel = settingsViewModel,
                        platform = platform,
                        handler = handler,
                        enableSelectAll = enableSelectAll,
                        topContentPadding = topClearance,
                        bottomContentPadding = bottomClearance,
                        extraStartPadding = railStartClearance,
                        extraEndPadding = inspectorClearance,
                        inspectedPackageName = if (useSplitInspector) inspectedApp?.packageName else null,
                        gridState = gridStates[page],
                        isPullRefreshing = isPullRefreshing,
                        onAppClick = { selectedAppPackageName = it.packageName },
                    )
                }
            }

            // Progressive edge blur at the top (and bottom in portrait only).
            val activeGridState = gridStates[pagerState.currentPage]
            val showTopBlur by remember(activeGridState) {
                derivedStateOf { activeGridState.canScrollBackward }
            }
            val showBottomBlur by remember(activeGridState) {
                derivedStateOf { activeGridState.canScrollForward }
            }
            ProgressiveEdgeBlur(
                backdrop = activeBackdrop,
                isTop = true,
                tintColor = pageBg,
                visible = showTopBlur,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop + if (isLandscapeLayout) 62.dp else 76.dp),
            )
            if (!isLandscapeLayout) {
                ProgressiveEdgeBlur(
                    backdrop = activeBackdrop,
                    isTop = false,
                    tintColor = pageBg,
                    visible = showBottomBlur,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(navBarBottom + 88.dp),
                )
            }

            if (!isExpressive) {
                LiquidPullToRefreshIndicator(
                    state = refreshStates[pagerState.currentPage],
                    isRefreshing = showPullRefreshSpinner,
                    backdrop = activeBackdrop,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(
                            top = statusBarTop + if (isLandscapeLayout) 64.dp else 78.dp,
                            start = railStartClearance,
                            end = inspectorClearance,
                        ),
                )
            }

            // Right-edge alphabet fast-scroll rail placed outside layerBackdrop so the glass bubble refracts content cleanly.
            val currentAppType = AppsType.entries[pagerState.currentPage]
            val currentTabApps by remember(currentAppType, appListViewModel) {
                derivedStateOf { appListViewModel.appList.filter(currentAppType::matches) }
            }
            val currentHeaderCount by remember(currentAppType, enableSelectAll, appListViewModel) {
                derivedStateOf {
                    val showSelectAll = currentAppType == AppsType.RESTRICTED ||
                        currentAppType == AppsType.UNINSTALLED ||
                        (enableSelectAll && appListViewModel.selectedFilter.badgeInfo == AppBadgeInfo.RECOMMENDED)
                    val hasSelected = appListViewModel.selectedAppsSorted.any(currentAppType::matches)
                    (if (showSelectAll) 1 else 0) + (if (hasSelected) 1 else 0)
                }
            }
            AlphabetFastScroller(
                apps = currentTabApps,
                headerItemCount = currentHeaderCount,
                gridState = gridStates[pagerState.currentPage],
                backdrop = activeBackdrop,
                topPadding = topClearance,
                bottomPadding = bottomClearance,
                endPadding = inspectorClearance,
                visible = currentTabApps.isNotEmpty() && !anyOverlayOpen && !appListViewModel.isLoading,
                modifier = Modifier.align(Alignment.CenterEnd),
            )

            // Floating draggable Liquid Glass top bar.
            val anyTopMenuOpen = showFiltersMenu || showMoreOptionsMenu
            val operatingProgress by animateFloatAsState(
                targetValue = if (appListViewModel.isOperating) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                label = "operatingProgress",
            )
            val badgeLoadingProgress by animateFloatAsState(
                targetValue = if (appListViewModel.isLoadingBadges && !anyTopMenuOpen && !appListViewModel.isOperating) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                label = "badgeLoadingProgress",
            )
            Column(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CantaTopBar(
                    appListViewModel = appListViewModel,
                    onFilterClick = {
                        showMoreOptionsMenu = false
                        showFiltersMenu = !showFiltersMenu
                    },
                    onMoreClick = {
                        showFiltersMenu = false
                        showMoreOptionsMenu = !showMoreOptionsMenu
                    },
                    activeMenuIndex = when {
                        showFiltersMenu -> 1
                        showMoreOptionsMenu -> 2
                        else -> null
                    },
                    backdrop = activeBackdrop,
                    isLandscape = isLandscapeLayout,
                    onTitleDoubleTap = {
                        val targetGrid = gridStates[pagerState.currentPage]
                        coroutineScope.launch {
                            if (targetGrid.firstVisibleItemIndex > 12) {
                                targetGrid.scrollToItem(12)
                            }
                            targetGrid.animateScrollToItem(0)
                        }
                    },
                )
                if (operatingProgress > 0.005f) {
                    val pillShape = CAPSULE_SHAPE
                    val opTransform: GraphicsLayerScope.() -> Unit = {
                        val s = lerp(0.92f, 1f, operatingProgress)
                        scaleX = s
                        scaleY = s
                        translationY = -10.dp.toPx() * (1f - operatingProgress)
                    }
                    Row(
                        modifier = Modifier
                            .horizontalSafeDrawingPadding()
                            .padding(
                                top = 6.dp,
                                start = railStartClearance,
                                end = inspectorClearance,
                            )
                            .then(if (isExpressive || activeBackdrop == null) Modifier.graphicsLayer(opTransform) else Modifier)
                            .then(
                                if (isExpressive) {
                                    Modifier.background(MaterialTheme.colorScheme.secondaryContainer, pillShape)
                                } else {
                                    Modifier.liquidGlassSurface(
                                        backdrop = activeBackdrop,
                                        shape = pillShape,
                                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                                        chromaticAberration = false,
                                        surfaceAlpha = operatingProgress,
                                        layerTransform = opTransform,
                                    )
                                },
                            )
                            .clip(pillShape)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .then(if (isExpressive || activeBackdrop == null) Modifier.alpha(operatingProgress) else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = stringResource(Res.string.operating_apps),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                if (badgeLoadingProgress > 0.005f) {
                    val pillShape = CAPSULE_SHAPE
                    val badgeTransform: GraphicsLayerScope.() -> Unit = {
                        val s = lerp(0.92f, 1f, badgeLoadingProgress)
                        scaleX = s
                        scaleY = s
                        translationY = -10.dp.toPx() * (1f - badgeLoadingProgress)
                    }
                    Row(
                        modifier = Modifier
                            .horizontalSafeDrawingPadding()
                            .padding(
                                top = 6.dp,
                                start = railStartClearance,
                                end = inspectorClearance,
                            )
                            .then(if (isExpressive || activeBackdrop == null) Modifier.graphicsLayer(badgeTransform) else Modifier)
                            .then(
                                if (isExpressive) {
                                    Modifier.background(MaterialTheme.colorScheme.secondaryContainer, pillShape)
                                } else {
                                    Modifier.liquidGlassSurface(
                                        backdrop = activeBackdrop,
                                        shape = pillShape,
                                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                                        chromaticAberration = false,
                                        surfaceAlpha = badgeLoadingProgress,
                                        layerTransform = badgeTransform,
                                    )
                                },
                            )
                            .clip(pillShape)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .then(if (isExpressive || activeBackdrop == null) Modifier.alpha(badgeLoadingProgress) else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = stringResource(Res.string.loading_badges),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                val editBannerProgress by animateFloatAsState(
                    targetValue = if (presetEditMode && !anyTopMenuOpen && !appListViewModel.isOperating) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                    label = "presetEditBannerProgress",
                )
                if (editBannerProgress > 0.005f) {
                    val pillShape = CAPSULE_SHAPE
                    val totalSelected = appListViewModel.selectedApps.size
                    val baseline = presetEditBaseline.orEmpty()
                    val addedCount = appListViewModel.selectedApps.count { it !in baseline }
                    val removedCount = baseline.count { it !in appListViewModel.selectedApps }
                    val editBackDir = if (presetEditBackEdge == 0) 1f else -1f
                    val bannerAlpha = (editBannerProgress * (1f - 0.40f * presetEditBackProgress)).fastCoerceIn(0f, 1f)
                    val bannerTransform: GraphicsLayerScope.() -> Unit = {
                        val s = lerp(0.92f, 1f, editBannerProgress) * (1f - 0.06f * presetEditBackProgress)
                        scaleX = s
                        scaleY = s
                        translationX = editBackDir * 18.dp.toPx() * presetEditBackProgress
                        translationY = -10.dp.toPx() * (1f - editBannerProgress)
                    }
                    Row(
                        modifier = Modifier
                            .horizontalSafeDrawingPadding()
                            .padding(
                                top = 6.dp,
                                start = railStartClearance,
                                end = inspectorClearance,
                            )
                            .then(if (isExpressive || activeBackdrop == null) Modifier.graphicsLayer(bannerTransform) else Modifier)
                            .then(
                                if (isExpressive) {
                                    Modifier.background(MaterialTheme.colorScheme.secondaryContainer, pillShape)
                                } else {
                                    Modifier.liquidGlassSurface(
                                        backdrop = activeBackdrop,
                                        shape = pillShape,
                                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                                        chromaticAberration = false,
                                        surfaceAlpha = bannerAlpha,
                                        layerTransform = bannerTransform,
                                    )
                                },
                            )
                            .clip(pillShape)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .then(if (isExpressive || activeBackdrop == null) Modifier.alpha(bannerAlpha) else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.preset_edit_total, totalSelected),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(Res.string.preset_edit_added, addedCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (addedCount > 0) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (addedCount > 0) GreenOk else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(Res.string.preset_edit_removed, removedCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (removedCount > 0) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (removedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Floating Liquid Glass action pill (above bottom bar in portrait, bottom-right of grid in landscape).
            var lastActionCount by remember { mutableIntStateOf(currentCount) }
            if (currentCount > 0) {
                lastActionCount = currentCount
            }
            val actionPillProgress by animateFloatAsState(
                targetValue = if (actionPillVisible) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                label = "actionPillProgress",
            )
            if (actionPillProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .horizontalSafeDrawingPadding()
                        .padding(
                            end = 16.dp + inspectorClearance,
                            bottom = if (isLandscapeLayout) 14.dp else 86.dp,
                        )
                        .graphicsLayer {
                            val s = lerp(0.86f, 1f, actionPillProgress)
                            scaleX = s
                            scaleY = s
                            translationY = 20.dp.toPx() * (1f - actionPillProgress)
                        },
                ) {
                    if (presetEditMode) {
                        PresetEditFAB(
                            onPresetEditFinish = onPresetEditFinish,
                            backdrop = activeBackdrop,
                            predictiveBackProgress = presetEditBackProgress,
                            swipeEdge = presetEditBackEdge,
                            surfaceAlpha = actionPillProgress,
                        )
                    } else {
                        val displayCount = if (currentCount > 0) currentCount else lastActionCount
                        val (label, icon, tint, contentColor) = when (selectedAppsType) {
                            AppsType.INSTALLED -> PillStyle(
                                label = stringResource(Res.string.fab_action_count, displayCount),
                                icon = if (handler.supportsAppControlModes) CantaIcons.Tune else CantaIcons.Delete,
                                tint = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            AppsType.RESTRICTED -> PillStyle(
                                label = stringResource(Res.string.fab_unfreeze_count, displayCount),
                                icon = CantaIcons.Restore,
                                tint = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            AppsType.UNINSTALLED -> PillStyle(
                                label = stringResource(Res.string.fab_reinstall_count, displayCount),
                                icon = CantaIcons.InstallMobile,
                                tint = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        LiquidActionPill(
                            label = label,
                            icon = icon,
                            isOperating = appListViewModel.isOperating,
                            tint = tint,
                            contentColor = contentColor,
                            backdrop = activeBackdrop,
                            predictiveBackProgress = selectionBackProgress,
                            swipeEdge = selectionBackEdge,
                            surfaceAlpha = actionPillProgress,
                            onClick = { mainViewModel.onFabClicked(selectedAppsType) },
                        )
                    }
                }
            }

            // Navigation chrome: vertical rail on landscape, bottom capsule bar on portrait.
            if (isLandscapeLayout) {
                val railModifier = Modifier
                    .align(Alignment.CenterStart)
                    .horizontalSafeDrawingPadding()
                    .padding(
                        start = 12.dp,
                        top = statusBarTop + 58.dp,
                        bottom = navBarBottom + 8.dp,
                    )
                if (isExpressive) {
                    ExpressiveVerticalNavRail(
                        selectedIndex = pagerState.targetPage,
                        onSelect = switchToTab,
                        modifier = railModifier,
                    )
                } else {
                    LiquidVerticalNavRail(
                        selectedIndex = pagerState.targetPage,
                        onSelect = switchToTab,
                        backdrop = activeBackdrop,
                        modifier = railModifier,
                    )
                }
            } else {
                val barModifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .horizontalSafeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
                if (isExpressive) {
                    ExpressiveBottomNavBar(
                        selectedIndex = pagerState.targetPage,
                        onSelect = switchToTab,
                        modifier = barModifier,
                    )
                } else {
                    LiquidBottomNavBar(
                        selectedIndex = pagerState.targetPage,
                        onSelect = switchToTab,
                        backdrop = activeBackdrop,
                        modifier = barModifier,
                    )
                }
            }

            // Wide landscape Master-Detail Liquid Glass side inspector pane.
            val inspectorOpenProgress by animateFloatAsState(
                targetValue = if (useSplitInspector && inspectedApp != null) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                label = "inspectorOpenProgress",
            )
            val isInspectorVisible = useSplitInspector && inspectorOpenProgress > 0.005f && lastInspectedApp != null
            if (isInspectorVisible) {
                val displayApp = inspectedApp ?: lastInspectedApp!!
                val inspectorBackDir = if (inspectorBackEdge == 0) 1f else -1f
                val inspectorAlpha = (inspectorOpenProgress * (1f - 0.45f * inspectorBackProgress)).fastCoerceIn(0f, 1f)
                val selectionEnabled = displayApp.badgeInfo != AppBadgeInfo.UNSAFE || allowUnsafeUninstalls
                val inspectorLayerTransform: GraphicsLayerScope.() -> Unit = {
                    val slidePx = (inspectorWidth.toPx() + 24.dp.toPx()) * (1f - inspectorOpenProgress)
                    translationX = slidePx + inspectorBackDir * 24.dp.toPx() * inspectorBackProgress
                    val backScale = 1f - 0.06f * inspectorBackProgress
                    scaleX = backScale
                    scaleY = backScale
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (inspectorBackdrop != null) Modifier.layerBackdrop(inspectorBackdrop) else Modifier),
                ) {
                    AppInspectorPane(
                        appInfo = displayApp,
                        icon = appListViewModel.iconFor(displayApp),
                        isSelected = displayApp.packageName in appListViewModel.selectedApps,
                        selectionEnabled = selectionEnabled,
                        onToggleSelect = { checked ->
                            if (checked) {
                                appListViewModel.selectedApps.add(displayApp.packageName)
                            } else {
                                appListViewModel.selectedApps.remove(displayApp.packageName)
                            }
                        },
                        platform = platform,
                        handler = handler,
                        backdrop = activeBackdrop,
                        surfaceAlpha = inspectorAlpha,
                        layerTransform = inspectorLayerTransform,
                        onClose = { selectedAppPackageName = null },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .horizontalSafeDrawingPadding()
                            .padding(top = 56.dp, bottom = 12.dp, end = 12.dp)
                            .width(inspectorWidth)
                            .fillMaxHeight(),
                    )
                }
            }

            // Include the split inspector pane in the backdrop sampled by overlays above it.
            val overlayBackdrop = if (isInspectorVisible) combinedOverlayBackdrop else activeBackdrop

            // In-window Liquid Glass popover menus (outside layerBackdrop to prevent recursive capture).
            FiltersMenu(
                showMenu = showFiltersMenu,
                onDismiss = { showFiltersMenu = false },
                appListViewModel = appListViewModel,
                backdrop = overlayBackdrop,
            )

            MoreOptionsMenu(
                showMenu = showMoreOptionsMenu,
                showBadgeInfoDialog = mainViewModel::showBadgesExplanation,
                navigateToPage = navigateToPage,
                onDismiss = { showMoreOptionsMenu = false },
                backdrop = overlayBackdrop,
            )

            // On portrait or narrower landscape screens, show AppInfoDialog modally.
            val modalApp = inspectedApp
            if (!useSplitInspector && modalApp != null) {
                AppInfoDialog(
                    appInfo = modalApp,
                    platform = platform,
                    handler = handler,
                    onDismiss = { selectedAppPackageName = null },
                    icon = appListViewModel.iconFor(modalApp),
                )
            }

            CompositionLocalProvider(LocalLiquidBackdrop provides overlayBackdrop) {
                MainDialogs(
                    handler = handler,
                    platform = platform,
                    mainViewModel = mainViewModel,
                    settingsViewModel = settingsViewModel,
                    closeApp = closeApp,
                    onNavigateToLogs = { navigateToPage(Screen.Logs.route) },
                    onNavigateToSettings = { navigateToPage(Screen.Settings.route) },
                )
            }
        }
    }
}

private data class PillStyle(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color,
    val contentColor: Color,
)

/** Renders [MainViewModel.dialog] (once, outside the pager) and the startup disclaimer. */
@Composable
private fun MainDialogs(
    handler: CantaHandler,
    platform: CantaPlatform,
    mainViewModel: MainViewModel,
    settingsViewModel: SettingsViewModel,
    closeApp: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    val showRiskDialog by settingsViewModel.showRiskDialog.collectAsStateWithLifecycle()

    if (showRiskDialog) {
        NoWarrantyDialog(onProceed = settingsViewModel::acceptRiskDialog, onCancel = closeApp)
    }

    when (val dialog = mainViewModel.dialog) {
        null -> {}
        is MainDialog.ChooseAction -> {
            val privilegeSnapshot by handler.privilegeSnapshot.collectAsStateWithLifecycle()
            LaunchedEffect(dialog) {
                handler.refreshPrivilegeSnapshot()
            }
            AppActionDialog(
                appsType = dialog.appsType,
                appCount = dialog.appCount,
                shizukuAuthorized = privilegeSnapshot.isShizukuActive,
                dhizukuAuthorized = privilegeSnapshot.isDhizukuActive,
                rootAuthorized = privilegeSnapshot.isRootActive,
                onSelect = mainViewModel::onActionSelected,
                onDismiss = mainViewModel::dismissDialog,
            )
        }
        is MainDialog.ConfirmUninstall -> UninstallAppsDialog(
            appCount = dialog.appCount,
            canResetToFactory = dialog.canResetToFactory,
            onDismiss = mainViewModel::dismissDialog,
            onAgree = mainViewModel::onUninstallConfirmed,
        )
        is MainDialog.ConfirmReinstall -> ReinstallAppsDialog(
            appCount = dialog.appCount,
            onDismiss = mainViewModel::dismissDialog,
            onAgree = mainViewModel::onReinstallConfirmed,
        )
        is MainDialog.Success -> SuccessDialog(
            count = dialog.count,
            action = dialog.action,
            customMessage = dialog.customMessage,
            onDismissRequest = mainViewModel::dismissDialog,
        )
        is MainDialog.OperationIncomplete -> OperationIncompleteDialog(
            succeeded = dialog.succeeded,
            unconfirmedPackages = dialog.unconfirmedPackages,
            action = dialog.action,
            failureReasons = dialog.failureReasons,
            customTitle = dialog.customTitle,
            customSuccessMessage = dialog.customSuccessMessage,
            onViewLogs = {
                mainViewModel.dismissDialog()
                onNavigateToLogs()
            },
            onDismissRequest = mainViewModel::dismissDialog,
        )
        MainDialog.ShizukuSetup -> ShizukuRequirementDialog(
            onClose = mainViewModel::onShizukuSetupClosed,
            handler = handler,
            platform = platform,
            onOpenSettings = {
                mainViewModel.dismissDialog()
                onNavigateToSettings()
            },
            onEnableShizukuMode = {
                settingsViewModel.saveShizukuModeEnabled(true)
                handler.setShizukuModeEnabled(true)
            },
            onEnableDhizukuMode = {
                settingsViewModel.saveDhizukuModeEnabled(true)
                handler.setDhizukuModeEnabled(true)
            },
            onRootModeGranted = {
                settingsViewModel.saveRootModeEnabled(true)
                handler.setRootModeEnabled(true)
            },
        )
        MainDialog.ExplainBadges -> ExplainBadgesDialog(onDismissRequest = mainViewModel::dismissDialog)
        is MainDialog.DeviceChooser -> DeviceChooserDialog(
            devices = dialog.devices,
            isLoading = dialog.isLoading,
            discovery = handler.deviceDiscovery,
            connectionSupported = handler.connectionSupported,
            onRefresh = mainViewModel::refreshDevices,
            onSystemPick = mainViewModel::pickSystemDevice,
            onSelect = mainViewModel::selectDevice,
            onDismiss = mainViewModel::dismissDialog,
        )
    }
}
