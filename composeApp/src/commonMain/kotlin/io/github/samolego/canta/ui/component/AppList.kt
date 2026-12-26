package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.data.app.Filter
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.app_list_permission_hint
import io.github.samolego.canta.generated.resources.clear_selected_apps
import io.github.samolego.canta.generated.resources.loading_apps
import io.github.samolego.canta.generated.resources.no_apps_found
import io.github.samolego.canta.generated.resources.num_selected_apps
import io.github.samolego.canta.generated.resources.open_app_permission_settings
import io.github.samolego.canta.generated.resources.pull_to_refresh_hint
import io.github.samolego.canta.generated.resources.select_all
import io.github.samolego.canta.generated.resources.selected_apps
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.ui.dialog.AppInfoDialog
import io.github.samolego.canta.ui.icon.CantaIcons
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Space below the last row so the FAB never covers it. */
private val FAB_CLEARANCE = 64.dp

/** Narrowest app tile; wider windows get more columns. */
private val MIN_TILE_WIDTH = 300.dp

/** Shared comparator sorting restricted apps by cleanliness: hidden -> disabled -> suspended. */
private val RESTRICTED_APP_COMPARATOR: Comparator<AppInfo> =
    compareBy({ it.restrictionRank }, { it.nameLower })

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppList(
    appType: AppsType = AppsType.INSTALLED,
    appListModel: AppListViewModel,
    settingsViewModel: SettingsViewModel,
    platform: CantaPlatform,
    handler: CantaHandler,
    enableSelectAll: Boolean = false,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = FAB_CLEARANCE,
    extraStartPadding: Dp = 0.dp,
    extraEndPadding: Dp = 0.dp,
    inspectedPackageName: String? = null,
    gridState: LazyGridState = rememberLazyGridState(),
    isPullRefreshing: Boolean = false,
    onAppClick: ((AppInfo) -> Unit)? = null,
) {
    var showAppDialog by remember { mutableStateOf<AppInfo?>(null) }
    val openAppInfo: (AppInfo) -> Unit = { info ->
        if (onAppClick != null) onAppClick(info) else showAppDialog = info
    }

    val layoutDirection = LocalLayoutDirection.current
    val safeHorizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val safeStart = safeHorizontal.calculateStartPadding(layoutDirection)
    val safeEnd = safeHorizontal.calculateEndPadding(layoutDirection)
    val safeTopPadding = topContentPadding.coerceAtLeast(0.dp)
    val safeBottomPadding = bottomContentPadding.coerceAtLeast(0.dp)
    val safeExtraStart = extraStartPadding.coerceAtLeast(0.dp)
    val safeExtraEnd = extraEndPadding.coerceAtLeast(0.dp)

    val appList by remember(appType, appListModel) {
        derivedStateOf {
            val filtered = appListModel.appList.filter(appType::matches)
            if (appType == AppsType.RESTRICTED) {
                // Strictly sort restricted apps by cleanliness: hidden -> disabled -> suspended.
                filtered.sortedWith(RESTRICTED_APP_COMPARATOR)
            } else {
                filtered
            }
        }
    }
    val selectedAppList by remember(appType, appListModel) {
        derivedStateOf {
            val filtered = appListModel.selectedAppsSorted.filter(appType::matches)
            if (appType == AppsType.RESTRICTED) {
                filtered.sortedWith(RESTRICTED_APP_COMPARATOR)
            } else {
                filtered
            }
        }
    }
    val allowUnsafeUninstalls by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val allSelected by remember(appType, appListModel) {
        derivedStateOf {
            appList.isNotEmpty() && appList.all { it.packageName in appListModel.selectedApps }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
    ) {
        if (onAppClick == null && showAppDialog != null) {
            val info = showAppDialog!!
            AppInfoDialog(
                appInfo = info,
                platform = platform,
                handler = handler,
                onDismiss = { showAppDialog = null },
                icon = appListModel.iconFor(info),
            )
        }

        if (appListModel.isLoading && appListModel.apps.isEmpty() && !isPullRefreshing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = safeStart + safeExtraStart,
                        end = safeEnd + safeExtraEnd,
                        top = safeTopPadding,
                        bottom = safeBottomPadding,
                    ),
            ) {
                LoadingAppsInfo()
            }
        } else {
            val showSelectAll = appType == AppsType.RESTRICTED ||
                appType == AppsType.UNINSTALLED ||
                (enableSelectAll && appListModel.selectedFilter.badgeInfo == AppBadgeInfo.RECOMMENDED)

            if (appList.isNotEmpty()) {
                // Adaptive columns: single column on phone portrait, multiple
                // tiles per row on tablets, desktop and wide browser windows.
                // Headers (loading badges, Select All, selected apps dropdown) live inside
                // the grid so all tabs scroll cleanly underneath the top progressive blur.
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = MIN_TILE_WIDTH),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp + safeStart + safeExtraStart,
                        end = 12.dp + safeEnd + safeExtraEnd,
                        top = safeTopPadding + 4.dp,
                        bottom = safeBottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (showSelectAll) {
                        item(
                            key = "header_select_all",
                            contentType = "header_select_all",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            SelectAllOption(
                                checked = allSelected,
                                onCheckedChange = { selectAll ->
                                    if (selectAll) {
                                        appListModel.selectedApps.addAll(appList.map { it.packageName })
                                    } else {
                                        appListModel.selectedApps.removeAll(appList.map { it.packageName }.toSet())
                                    }
                                }
                            )
                        }
                    }
                    if (selectedAppList.isNotEmpty()) {
                        item(
                            key = "header_selected_apps",
                            contentType = "header_selected_apps",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            Dropdown(
                                title = stringResource(Res.string.selected_apps),
                                subtitle = pluralStringResource(
                                    Res.plurals.num_selected_apps,
                                    selectedAppList.size,
                                    selectedAppList.size
                                ),
                                content = {
                                    LazyColumn(
                                        modifier = Modifier.heightIn(max = 260.dp),
                                    ) {
                                        item {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().padding(all = 8.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                LiquidDialogButton(
                                                    text = pluralStringResource(
                                                        Res.plurals.clear_selected_apps,
                                                        selectedAppList.size,
                                                        selectedAppList.size
                                                    ),
                                                    tone = LiquidButtonTone.Neutral,
                                                    backdrop = null,
                                                    onClick = {
                                                        appListModel.selectedApps.removeAll(selectedAppList.map { it.packageName }.toSet())
                                                    },
                                                )
                                            }
                                        }
                                        items(
                                            selectedAppList,
                                            key = { it.packageName },
                                            contentType = { "selected_app_tile" },
                                        ) { appInfo ->
                                            Box(
                                                modifier = Modifier.padding(vertical = 3.dp, horizontal = 12.dp)
                                            ) {
                                                SelectedAppTile(
                                                    appInfo = appInfo,
                                                    isDark = isDark,
                                                    iconProvider = { appListModel.iconFor(appInfo) },
                                                    onCheckChanged = {
                                                        appListModel.selectedApps.remove(appInfo.packageName)
                                                    },
                                                    onShowDialog = { openAppInfo(appInfo) },
                                                )
                                            }
                                        }
                                        item {
                                            Spacer(modifier = Modifier.height(12.dp))
                                        }
                                    }
                                }
                            )
                        }
                    }
                    items(
                        appList,
                        key = { it.packageName },
                        contentType = { "app_tile" },
                    ) { appInfo ->
                        AppTile(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(durationMillis = 220),
                                fadeOutSpec = tween(durationMillis = 180),
                                placementSpec = spring(
                                    dampingRatio = 0.85f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ),
                            appInfo = appInfo,
                            isSelected = appListModel.selectedApps.contains(appInfo.packageName),
                            isInspected = appInfo.packageName == inspectedPackageName,
                            enabled = appInfo.badgeInfo != AppBadgeInfo.UNSAFE || allowUnsafeUninstalls,
                            isDark = isDark,
                            iconProvider = { appListModel.iconFor(appInfo) },
                            onCheckChanged = { checked ->
                                if (checked) {
                                    appListModel.selectedApps.add(appInfo.packageName)
                                } else {
                                    appListModel.selectedApps.remove(appInfo.packageName)
                                }
                            },
                            onShowDialog = { openAppInfo(appInfo) }
                        )
                    }
                    item(
                        contentType = "footer_spacer",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            } else {
                val showAppListPermissionHint =
                    (appType == AppsType.INSTALLED &&
                        appListModel.searchQuery.isEmpty() &&
                        appListModel.selectedFilter == Filter.any) ||
                        appListModel.apps.none { it.isSystemApp }
                val scope = rememberCoroutineScope()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = safeStart + safeExtraStart,
                            end = safeEnd + safeExtraEnd,
                            top = safeTopPadding,
                            bottom = safeBottomPadding,
                        ),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.no_apps_found))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(Res.string.pull_to_refresh_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (showAppListPermissionHint) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(Res.string.app_list_permission_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 28.dp),
                        )
                        if (handler.supportsShizuku) {
                            Spacer(modifier = Modifier.height(14.dp))
                            LiquidDialogButton(
                                text = stringResource(Res.string.open_app_permission_settings),
                                icon = CantaIcons.Settings,
                                tone = LiquidButtonTone.Primary,
                                backdrop = null,
                                onClick = { scope.launch { handler.openAppDetails(CANTA_PACKAGE_NAME) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelectAllOption(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (isExpressive) 24.dp else 18.dp),
        color = when {
            isExpressive && isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
            isDark -> MaterialTheme.colorScheme.surfaceContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            if (isExpressive) 0.5.dp else 0.75.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.35f),
        ),
    ) {
        CheckboxRow(
            checked = checked,
            onCheckedChange = onCheckedChange,
            label = stringResource(Res.string.select_all),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
            textStyle = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
fun LoadingAppsInfo() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(), contentAlignment = Alignment.Center
    ) {
        Column {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.size(16.dp))
            Text(stringResource(Res.string.loading_apps))
        }
    }
}
