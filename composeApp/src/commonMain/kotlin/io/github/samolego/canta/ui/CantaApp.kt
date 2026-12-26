package io.github.samolego.canta.ui

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.samolego.canta.core.CantaAppDependencies
import io.github.samolego.canta.core.DeviceUser
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.data.AppThemeMode
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.preset.PresetAppAction
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.dhizuku_permission_denied
import io.github.samolego.canta.generated.resources.dhizuku_permission_granted
import io.github.samolego.canta.generated.resources.dhizuku_status_not_available
import io.github.samolego.canta.generated.resources.dhizuku_status_not_running
import io.github.samolego.canta.generated.resources.preset_edit_saved_summary
import io.github.samolego.canta.generated.resources.preset_save_error
import io.github.samolego.canta.generated.resources.root_permission_denied
import io.github.samolego.canta.generated.resources.root_permission_granted
import io.github.samolego.canta.generated.resources.select_all_enabled
import io.github.samolego.canta.generated.resources.select_all_tip
import io.github.samolego.canta.generated.resources.shizuku_permission_denied
import io.github.samolego.canta.generated.resources.shizuku_permission_granted
import io.github.samolego.canta.generated.resources.shizuku_status_not_available
import io.github.samolego.canta.generated.resources.shizuku_status_not_running
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.PlatformBackHandler
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.dialog.DHIZUKU_GITHUB_URL
import io.github.samolego.canta.ui.navigation.Screen
import io.github.samolego.canta.ui.screen.AboutScreen
import io.github.samolego.canta.ui.screen.LogsScreen
import io.github.samolego.canta.ui.screen.MainScreen
import io.github.samolego.canta.ui.screen.OpenSourceLicensesScreen
import io.github.samolego.canta.ui.screen.PresetsScreen
import io.github.samolego.canta.ui.screen.SettingsScreen
import io.github.samolego.canta.ui.screen.SponsorScreen
import io.github.samolego.canta.ui.screen.TelemetryCleanerScreen
import io.github.samolego.canta.ui.theme.CantaTheme
import io.github.samolego.canta.ui.theme.LocalPredictiveBackEnabled
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.MainViewModel
import io.github.samolego.canta.ui.viewmodel.PresetsViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import kotlin.math.roundToInt

/** Taps on the version in settings that unlock "select all" for recommended apps. */
private const val SECRET_TAPS = 6

/** Taps after which the remaining count is hinted. */
private const val SECRET_TAPS_HINT_AFTER = 3

/** The app's root composable, shared by the Android, desktop and web entry points. */
@Composable
fun CantaApp(
    deps: CantaAppDependencies,
    closeApp: () -> Unit,
    onRootBack: () -> Unit = closeApp,
    onDarkThemeChanged: (Boolean) -> Unit = {},
    appViewModelStoreOwner: ViewModelStoreOwner? = null,
) {
    val themeMode by deps.settings.themeModeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
    val uiStyle by deps.settings.uiStyleFlow.collectAsStateWithLifecycle(initialValue = AppUiStyle.LIQUID_GLASS)
    val isPowerSaveMode by deps.platform.isPowerSaveMode.collectAsStateWithLifecycle()
    val predictiveBackEnabled by deps.settings.predictiveBackEnabledFlow.collectAsStateWithLifecycle(initialValue = true)
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    LaunchedEffect(darkTheme) {
        onDarkThemeChanged(darkTheme)
    }
    CantaTheme(
        darkTheme = darkTheme,
        uiStyle = uiStyle,
        reducedBlur = isPowerSaveMode,
        predictiveBackEnabled = predictiveBackEnabled,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = if (uiStyle == AppUiStyle.MATERIAL_EXPRESSIVE) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ) {
            CantaNavigation(deps, closeApp, onRootBack, uiStyle, appViewModelStoreOwner)
        }
    }
}

@Composable
private fun CantaNavigation(
    deps: CantaAppDependencies,
    closeApp: () -> Unit,
    onRootBack: () -> Unit,
    uiStyle: AppUiStyle,
    appViewModelStoreOwner: ViewModelStoreOwner? = null,
) {
    val handler = deps.handler
    val platform = deps.platform

    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val vmOwner = appViewModelStoreOwner ?: checkNotNull(LocalViewModelStoreOwner.current)

    val appListViewModel: AppListViewModel = viewModel(viewModelStoreOwner = vmOwner) {
        AppListViewModel(handler, deps.bloatRepository)
    }
    val settingsViewModel: SettingsViewModel = viewModel(viewModelStoreOwner = vmOwner) {
        SettingsViewModel(deps.settings)
    }
    val presetViewModel: PresetsViewModel = viewModel(viewModelStoreOwner = vmOwner) {
        PresetsViewModel(deps.presetStore, handler, platform)
    }
    val mainViewModel: MainViewModel = viewModel(viewModelStoreOwner = vmOwner) {
        MainViewModel(handler, platform, deps.settings, appListViewModel)
    }
    val privilegeSnapshot by handler.privilegeSnapshot.collectAsStateWithLifecycle()
    LifecycleResumeEffect(handler) {
        handler.refreshPrivilegeSnapshot()
        onPauseOrDispose {}
    }
    LaunchedEffect(platform, appListViewModel) {
        platform.memoryTrimEvents.collect {
            appListViewModel.trimIconCache(keepMax = 0)
        }
    }
    LaunchedEffect(platform, appListViewModel) {
        platform.appListRefreshEvents.collect {
            appListViewModel.loadApps()
        }
    }

    // Hoisted so preset-applying reads the current tab on demand without recomposing NavHost on swipe,
    // and each tab preserves its scroll position across tab switches and secondary page navigation.
    val pagerState = rememberPagerState(pageCount = { AppsType.entries.size })
    val installedGridState = rememberLazyGridState()
    val restrictedGridState = rememberLazyGridState()
    val uninstalledGridState = rememberLazyGridState()
    val gridStates = remember(installedGridState, restrictedGridState, uninstalledGridState) {
        listOf(installedGridState, restrictedGridState, uninstalledGridState)
    }
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val isMainRoute = currentBackStackEntry?.destination?.route == Screen.Main.route

    var versionTapCounter by rememberSaveable { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(platform) {
        platform.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscapeLayout = maxWidth > maxHeight && maxWidth >= 600.dp
        NavHost(
            navController = navController,
            startDestination = Screen.Main.route,
            enterTransition = {
                slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { (it * 0.16f).roundToInt() } +
                    fadeIn(tween(240, easing = FastOutSlowInEasing))
            },
            exitTransition = {
                scaleOut(tween(320, easing = FastOutSlowInEasing), targetScale = 0.94f) +
                    fadeOut(tween(220, easing = FastOutSlowInEasing))
            },
            popEnterTransition = {
                scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.92f) +
                    fadeIn(tween(260, easing = FastOutSlowInEasing))
            },
            popExitTransition = {
                scaleOut(tween(300, easing = FastOutSlowInEasing), targetScale = 0.86f) +
                    slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { (it * 0.16f).roundToInt() } +
                    fadeOut(tween(220, easing = FastOutSlowInEasing))
            },
        ) {
            composable(Screen.Main.route) {
                PlatformBackHandler(
                    enabled = !LocalPredictiveBackEnabled.current,
                    onBack = onRootBack,
                )
                MainScreen(
                    handler = handler,
                    platform = platform,
                    pagerState = pagerState,
                    gridStates = gridStates,
                    mainViewModel = mainViewModel,
                    appListViewModel = appListViewModel,
                    settingsViewModel = settingsViewModel,
                    presetEditBaseline = presetViewModel.editingPreset?.apps,
                    onPresetEditFinish = {
                        val preset = presetViewModel.editingPreset ?: return@MainScreen
                        val newApps = appListViewModel.selectedApps.toSet()
                        val byPackage = appListViewModel.apps.associateBy { it.packageName }
                        val mergedActions = newApps.associateWith { pkg ->
                            if (pkg in preset.apps) {
                                preset.actionFor(pkg)
                            } else {
                                byPackage[pkg]?.currentControlState ?: PresetAppAction.UNINSTALL
                            }
                        }
                        val addedCount = newApps.count { it !in preset.apps }
                        val removedCount = preset.apps.count { it !in newApps }
                        presetViewModel.setPresetApps(
                            preset = preset,
                            newApps = newApps,
                            newAppActions = mergedActions,
                            onSuccess = {
                                appListViewModel.selectedApps.clear()
                                presetViewModel.editingPreset = null
                                coroutineScope.launch {
                                    platform.showMessage(
                                        getString(Res.string.preset_edit_saved_summary, newApps.size, addedCount, removedCount)
                                    )
                                }
                                navController.navigate(Screen.Presets.route) { launchSingleTop = true }
                            },
                            onError = {
                                coroutineScope.launch { platform.showMessage(getString(Res.string.preset_save_error)) }
                            },
                        )
                    },
                    onPresetEditCancel = {
                        appListViewModel.selectedApps.clear()
                        presetViewModel.editingPreset = null
                        navController.navigate(Screen.Presets.route) { launchSingleTop = true }
                    },
                    navigateToPage = { navController.navigate(it) { launchSingleTop = true } },
                    closeApp = closeApp,
                    enableSelectAll = versionTapCounter >= SECRET_TAPS,
                )
            }
            composable(route = Screen.Logs.route) {
                PredictiveBackRoundedPage(onNavigateBack = { navController.navigateUp() }) {
                    LogsScreen(
                        platform = platform,
                        onNavigateBack = { navController.navigateUp() },
                    )
                }
            }
            composable(route = Screen.Settings.route) {
                var deviceUsers by remember { mutableStateOf(emptyList<DeviceUser>()) }
                var selectedUserId by remember { mutableStateOf(handler.selectedUserId) }
                LaunchedEffect(Unit) {
                    if (handler.isAuthorized) {
                        deviceUsers = handler.availableUsers()
                        selectedUserId = handler.selectedUserId
                    }
                }
                PredictiveBackRoundedPage(onNavigateBack = { navController.navigateUp() }) {
                    SettingsScreen(
                        platform = platform,
                        onNavigateBack = { navController.navigateUp() },
                        onNavigateToAbout = {
                            navController.navigate(Screen.About.route) { launchSingleTop = true }
                        },
                        onNavigateToTelemetryCleaner = {
                            navController.navigate(Screen.TelemetryCleaner.route) { launchSingleTop = true }
                        },
                        settingsViewModel = settingsViewModel,
                        deviceUsers = deviceUsers,
                        selectedUserId = selectedUserId,
                        supportsRoot = handler.supportsRoot,
                        rootStatus = privilegeSnapshot.rootStatus,
                        onRootModeToggle = { enabled ->
                            coroutineScope.launch {
                                if (enabled) {
                                    val granted = handler.requestRootAuthorization()
                                    settingsViewModel.saveRootModeEnabled(granted)
                                    handler.setRootModeEnabled(granted)
                                    handler.refreshPrivilegeSnapshot()
                                    if (granted) {
                                        appListViewModel.loadApps()
                                    }
                                    platform.showMessage(
                                        getString(
                                            if (granted) Res.string.root_permission_granted
                                            else Res.string.root_permission_denied
                                        )
                                    )
                                } else {
                                    settingsViewModel.saveRootModeEnabled(false)
                                    handler.setRootModeEnabled(false)
                                    handler.refreshPrivilegeSnapshot()
                                    appListViewModel.loadApps()
                                }
                            }
                        },
                        supportsShizuku = handler.supportsShizuku,
                        shizukuStatus = privilegeSnapshot.shizukuStatus,
                        onShizukuModeToggle = { enabled ->
                            coroutineScope.launch {
                                if (enabled) {
                                    val current = withContext(Dispatchers.IO) { handler.privilegeStatus }
                                    handler.refreshPrivilegeSnapshot()
                                    when (current) {
                                        PrivilegeStatus.ACTIVE -> {
                                            settingsViewModel.saveShizukuModeEnabled(true)
                                            handler.setShizukuModeEnabled(true)
                                            appListViewModel.loadApps()
                                            platform.showMessage(getString(Res.string.shizuku_permission_granted))
                                        }
                                        PrivilegeStatus.NOT_AUTHORIZED -> {
                                            val granted = handler.requestShizukuAuthorization()
                                            if (granted) {
                                                settingsViewModel.saveShizukuModeEnabled(true)
                                                handler.setShizukuModeEnabled(true)
                                                appListViewModel.loadApps()
                                            }
                                            handler.refreshPrivilegeSnapshot()
                                            platform.showMessage(
                                                getString(
                                                    if (granted) Res.string.shizuku_permission_granted
                                                    else Res.string.shizuku_permission_denied
                                                )
                                            )
                                        }
                                        PrivilegeStatus.NOT_RUNNING -> {
                                            platform.showMessage(getString(Res.string.shizuku_status_not_running))
                                            if (!platform.openShizukuApp()) {
                                                platform.openUrl("https://github.com/RikkaApps/Shizuku")
                                            }
                                        }
                                        PrivilegeStatus.NOT_AVAILABLE -> {
                                            platform.showMessage(getString(Res.string.shizuku_status_not_available))
                                        }
                                    }
                                } else {
                                    settingsViewModel.saveShizukuModeEnabled(false)
                                    handler.setShizukuModeEnabled(false)
                                    handler.refreshPrivilegeSnapshot()
                                    appListViewModel.loadApps()
                                }
                            }
                        },
                        supportsDhizuku = handler.supportsDhizuku,
                        dhizukuStatus = privilegeSnapshot.dhizukuStatus,
                        onDhizukuModeToggle = { enabled ->
                            coroutineScope.launch {
                                if (enabled) {
                                    val current = withContext(Dispatchers.IO) { handler.dhizukuStatus }
                                    handler.refreshPrivilegeSnapshot()
                                    when (current) {
                                        PrivilegeStatus.ACTIVE -> {
                                            settingsViewModel.saveDhizukuModeEnabled(true)
                                            handler.setDhizukuModeEnabled(true)
                                            appListViewModel.loadApps()
                                            platform.showMessage(getString(Res.string.dhizuku_permission_granted))
                                        }
                                        PrivilegeStatus.NOT_AUTHORIZED -> {
                                            val granted = handler.requestDhizukuAuthorization()
                                            if (granted) {
                                                settingsViewModel.saveDhizukuModeEnabled(true)
                                                handler.setDhizukuModeEnabled(true)
                                                appListViewModel.loadApps()
                                            }
                                            handler.refreshPrivilegeSnapshot()
                                            platform.showMessage(
                                                getString(
                                                    if (granted) Res.string.dhizuku_permission_granted
                                                    else Res.string.dhizuku_permission_denied
                                                )
                                            )
                                        }
                                        PrivilegeStatus.NOT_RUNNING -> {
                                            platform.showMessage(getString(Res.string.dhizuku_status_not_running))
                                            if (!platform.openDhizukuApp()) {
                                                platform.openUrl(DHIZUKU_GITHUB_URL)
                                            }
                                        }
                                        PrivilegeStatus.NOT_AVAILABLE -> {
                                            platform.showMessage(getString(Res.string.dhizuku_status_not_available))
                                            if (!platform.openDhizukuApp()) {
                                                platform.openUrl(DHIZUKU_GITHUB_URL)
                                            }
                                        }
                                    }
                                } else {
                                    settingsViewModel.saveDhizukuModeEnabled(false)
                                    handler.setDhizukuModeEnabled(false)
                                    handler.refreshPrivilegeSnapshot()
                                    appListViewModel.loadApps()
                                }
                            }
                        },
                        onUserSelected = { id ->
                            coroutineScope.launch {
                                handler.selectUser(id)
                                selectedUserId = handler.selectedUserId
                                appListViewModel.selectedApps.clear()
                                appListViewModel.loadApps()
                            }
                        },
                        onVersionTap = {
                            versionTapCounter += 1
                            coroutineScope.launch {
                                when {
                                    versionTapCounter == SECRET_TAPS ->
                                        platform.showMessage(getString(Res.string.select_all_enabled))
                                    versionTapCounter in (SECRET_TAPS_HINT_AFTER + 1)..<SECRET_TAPS ->
                                        platform.showMessage(getString(Res.string.select_all_tip, SECRET_TAPS - versionTapCounter))
                                }
                            }
                        },
                    )
                }
            }
            composable(route = Screen.About.route) {
                PredictiveBackRoundedPage(onNavigateBack = { navController.navigateUp() }) {
                    AboutScreen(
                        platform = platform,
                        onNavigateBack = { navController.navigateUp() },
                        onNavigateToLicenses = {
                            navController.navigate(Screen.OpenSourceLicenses.route) { launchSingleTop = true }
                        },
                        onNavigateToSponsor = {
                            navController.navigate(Screen.Sponsor.route) { launchSingleTop = true }
                        },
                        onVersionTap = {
                            versionTapCounter += 1
                            coroutineScope.launch {
                                when {
                                    versionTapCounter == SECRET_TAPS ->
                                        platform.showMessage(getString(Res.string.select_all_enabled))
                                    versionTapCounter in (SECRET_TAPS_HINT_AFTER + 1)..<SECRET_TAPS ->
                                        platform.showMessage(getString(Res.string.select_all_tip, SECRET_TAPS - versionTapCounter))
                                }
                            }
                        },
                    )
                }
            }
            composable(route = Screen.OpenSourceLicenses.route) {
                PredictiveBackRoundedPage(onNavigateBack = { navController.navigateUp() }) {
                    OpenSourceLicensesScreen(
                        platform = platform,
                        onNavigateBack = { navController.navigateUp() },
                    )
                }
            }
            composable(route = Screen.Sponsor.route) {
                PredictiveBackRoundedPage(onNavigateBack = { navController.navigateUp() }) {
                    SponsorScreen(
                        platform = platform,
                        onNavigateBack = { navController.navigateUp() },
                    )
                }
            }
            composable(route = Screen.TelemetryCleaner.route) {
                PredictiveBackRoundedPage(onNavigateBack = { navController.navigateUp() }) {
                    TelemetryCleanerScreen(
                        platform = platform,
                        handler = handler,
                        appListViewModel = appListViewModel,
                        settingsViewModel = settingsViewModel,
                        shizukuAuthorized = privilegeSnapshot.isShizukuActive,
                        dhizukuAuthorized = privilegeSnapshot.isDhizukuActive,
                        rootAuthorized = privilegeSnapshot.isRootActive,
                        onNavigateBack = { navController.navigateUp() },
                        onOpenSettings = {
                            navController.popBackStack(Screen.Settings.route, inclusive = false)
                        },
                        onNavigateToLogs = {
                            navController.navigate(Screen.Logs.route) { launchSingleTop = true }
                        },
                    )
                }
            }
            composable(route = Screen.Presets.route) {
                PredictiveBackRoundedPage(onNavigateBack = { navController.navigateUp() }) {
                    PresetsScreen(
                        platform = platform,
                        presetViewModel = presetViewModel,
                        shizukuAuthorized = privilegeSnapshot.isShizukuActive,
                        dhizukuAuthorized = privilegeSnapshot.isDhizukuActive,
                        rootAuthorized = privilegeSnapshot.isRootActive,
                        onApplyPresetDiffs = { diffs ->
                            navController.navigateUp()
                            mainViewModel.applyPresetDiffs(diffs)
                        },
                        onNavigateBack = { appliedPreset ->
                            val editing = presetViewModel.editingPreset
                            if (editing != null) {
                                appListViewModel.selectedApps.clear()
                                appListViewModel.selectedApps.addAll(editing.apps)
                            } else {
                                appliedPreset?.let { preset ->
                                    val currentAppsType = AppsType.entries[pagerState.currentPage]
                                    val byPackage = appListViewModel.apps.associateBy { it.packageName }
                                    appListViewModel.selectedApps.clear()
                                    appListViewModel.selectedApps.addAll(
                                        preset.apps.filter { pkg ->
                                            byPackage[pkg]?.let { currentAppsType.matches(it) } == true
                                        }
                                    )
                                }
                            }
                            navController.navigateUp()
                        },
                        appListViewModel = appListViewModel,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = if (isMainRoute && !isLandscapeLayout) 84.dp else 16.dp),
        ) { data ->
            val isExpressive = uiStyle == AppUiStyle.MATERIAL_EXPRESSIVE
            Surface(
                shape = if (isExpressive) RoundedCornerShape(18.dp) else CAPSULE_SHAPE,
                color = if (isExpressive) {
                    MaterialTheme.colorScheme.inverseSurface
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
                },
                border = if (isExpressive) {
                    null
                } else {
                    BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                },
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(
                        start = 18.dp,
                        end = if (data.visuals.actionLabel != null) 8.dp else 18.dp,
                        top = 10.dp,
                        bottom = 10.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isExpressive) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    val actionLabel = data.visuals.actionLabel
                    if (actionLabel != null) {
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isExpressive) MaterialTheme.colorScheme.inversePrimary else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clips secondary pages with smooth rounded corners and a subtle drop shadow
 * during enter/exit transitions and live predictive-back gestures.
 */
@Composable
private fun AnimatedContentScope.PredictiveBackRoundedPage(
    onNavigateBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val predictiveBackEnabled = LocalPredictiveBackEnabled.current
    // Placed before content() so overlays inside the page still win back presses via LIFO.
    PlatformBackHandler(
        enabled = !predictiveBackEnabled,
        onBack = onNavigateBack,
    )
    val isTransitioning = predictiveBackEnabled &&
        (transition.currentState != EnterExitState.Visible ||
            transition.targetState != EnterExitState.Visible)
    Box(
        modifier = if (isTransitioning) {
            val shape = RoundedCornerShape(32.dp)
            Modifier
                .fillMaxSize()
                .shadow(elevation = 18.dp, shape = shape, clip = false)
                .clip(shape)
        } else {
            Modifier.fillMaxSize()
        },
    ) {
        content()
    }
}
