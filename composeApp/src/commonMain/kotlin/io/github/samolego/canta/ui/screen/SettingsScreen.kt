package io.github.samolego.canta.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.BuildInfo
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.core.DeviceUser
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.data.AppThemeMode
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.advanced_settings
import io.github.samolego.canta.generated.resources.allow_unsafe_selections
import io.github.samolego.canta.generated.resources.allow_unsafe_uninstalls_description
import io.github.samolego.canta.generated.resources.app_version
import io.github.samolego.canta.generated.resources.auth_required
import io.github.samolego.canta.generated.resources.auth_required_description
import io.github.samolego.canta.generated.resources.auto_update_bloat_list
import io.github.samolego.canta.generated.resources.auto_update_bloat_list_description
import io.github.samolego.canta.generated.resources.bloat_list_url
import io.github.samolego.canta.generated.resources.bloat_list_url_description
import io.github.samolego.canta.generated.resources.click_to_expand
import io.github.samolego.canta.generated.resources.commits_url
import io.github.samolego.canta.generated.resources.commits_url_description
import io.github.samolego.canta.generated.resources.device_user
import io.github.samolego.canta.generated.resources.device_user_description
import io.github.samolego.canta.generated.resources.dhizuku_setting_title
import io.github.samolego.canta.generated.resources.dhizuku_status_active
import io.github.samolego.canta.generated.resources.dhizuku_status_not_authorized
import io.github.samolego.canta.generated.resources.dhizuku_status_not_available
import io.github.samolego.canta.generated.resources.dhizuku_status_not_running
import io.github.samolego.canta.generated.resources.require_auth_setting
import io.github.samolego.canta.generated.resources.require_auth_setting_desc
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.generated.resources.settings_group_advanced
import io.github.samolego.canta.generated.resources.settings_group_appearance
import io.github.samolego.canta.generated.resources.settings_group_privilege
import io.github.samolego.canta.generated.resources.theme_mode_dark
import io.github.samolego.canta.generated.resources.theme_mode_description
import io.github.samolego.canta.generated.resources.theme_mode_light
import io.github.samolego.canta.generated.resources.theme_mode_system
import io.github.samolego.canta.generated.resources.theme_mode_title
import io.github.samolego.canta.ui.component.ExpandIcon
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGroupDivider
import io.github.samolego.canta.ui.component.SaltRoundedGroup
import io.github.samolego.canta.ui.component.SaltSectionTitle
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.SettingsItem
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.SettingsTextItem
import io.github.samolego.canta.ui.component.SwitchSettingsItem
import io.github.samolego.canta.ui.menu.GlassMenuActionRow
import io.github.samolego.canta.ui.menu.GlassSlidingMenuEntry
import io.github.samolego.canta.ui.menu.LiquidGlassAnchoredMenu
import io.github.samolego.canta.ui.theme.GreenOk
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import org.jetbrains.compose.resources.stringResource

private const val CANTA_WEBSITE = "https://github.com/ZhangYikiier/CantaNeo"

@Composable
fun SettingsScreen(
    platform: CantaPlatform,
    onNavigateBack: () -> Unit,
    settingsViewModel: SettingsViewModel,
    onVersionTap: () -> Unit,
    deviceUsers: List<DeviceUser> = emptyList(),
    selectedUserId: Int? = null,
    onUserSelected: (Int) -> Unit = {},
    supportsDhizuku: Boolean = false,
    dhizukuStatus: PrivilegeStatus = PrivilegeStatus.NOT_AVAILABLE,
    onDhizukuClick: () -> Unit = {},
) {
    val autoUpdateBloatList by settingsViewModel.autoUpdateBloatList.collectAsStateWithLifecycle()
    val allowUnsafe by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()
    val authEnabled by settingsViewModel.authEnabled.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val bloatListUrl by settingsViewModel.bloatListUrl.collectAsStateWithLifecycle()
    val commitsUrl by settingsViewModel.commitsUrl.collectAsStateWithLifecycle()
    var advancedSettingsExpanded by rememberSaveable { mutableStateOf(false) }
    var advancedBackProgress by remember { mutableFloatStateOf(0f) }
    var showUserMenu by remember { mutableStateOf(false) }
    var userMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    var showThemeMenu by remember { mutableStateOf(false) }
    var themeMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    val authRequiredTitle = stringResource(Res.string.auth_required)
    val authRequiredSubtitle = stringResource(Res.string.auth_required_description)

    // Predictive back collapses the expanded advanced section first before leaving settings.
    PlatformPredictiveBackHandler(
        enabled = advancedSettingsExpanded && !showUserMenu && !showThemeMenu,
        onProgress = { progress, _ -> advancedBackProgress = progress },
        onCancel = { advancedBackProgress = 0f },
        onBack = {
            advancedBackProgress = 0f
            advancedSettingsExpanded = false
        },
    )

    val pageBg = MaterialTheme.colorScheme.surfaceContainerLow
    val settingsBackdrop = rememberLayerBackdrop {
        drawRect(pageBg)
        drawContent()
    }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()
    val showTopBlur by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }

    CompositionLocalProvider(LocalLiquidBackdrop provides settingsBackdrop) {
        Box(modifier = Modifier.fillMaxSize().background(pageBg)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .layerBackdrop(settingsBackdrop),
            ) {
                val isTwoColumn = maxWidth > maxHeight && maxWidth >= 640.dp
                val hasPrivilegeGroup = supportsDhizuku || deviceUsers.size > 1
                val groupHPad = if (isTwoColumn) 0.dp else 16.dp
                val titleHPad = if (isTwoColumn) 8.dp else 24.dp

                val privilegeSection: @Composable () -> Unit = {
                    SaltSectionTitle(stringResource(Res.string.settings_group_privilege), horizontalPadding = titleHPad)
                    SaltRoundedGroup(horizontalPadding = groupHPad) {
                        if (deviceUsers.size > 1) {
                            DeviceUserItem(
                                users = deviceUsers,
                                selectedId = selectedUserId,
                                onOpenMenu = { anchor ->
                                    userMenuAnchor = anchor
                                    showUserMenu = true
                                },
                            )
                            if (supportsDhizuku) {
                                SaltGroupDivider()
                            }
                        }
                        if (supportsDhizuku) {
                            val dhizukuDescription = stringResource(
                                when (dhizukuStatus) {
                                    PrivilegeStatus.ACTIVE -> Res.string.dhizuku_status_active
                                    PrivilegeStatus.NOT_AUTHORIZED -> Res.string.dhizuku_status_not_authorized
                                    PrivilegeStatus.NOT_RUNNING -> Res.string.dhizuku_status_not_running
                                    PrivilegeStatus.NOT_AVAILABLE -> Res.string.dhizuku_status_not_available
                                }
                            )
                            SettingsItem(
                                title = stringResource(Res.string.dhizuku_setting_title),
                                description = dhizukuDescription,
                                icon = Icons.Default.Security,
                                onClick = onDhizukuClick,
                                trailing = {
                                    if (dhizukuStatus == PrivilegeStatus.ACTIVE) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = GreenOk,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                val appearanceSection: @Composable () -> Unit = {
                    SaltSectionTitle(stringResource(Res.string.settings_group_appearance), horizontalPadding = titleHPad)
                    SaltRoundedGroup(horizontalPadding = groupHPad) {
                        ThemeModeItem(
                            selectedMode = themeMode,
                            onOpenMenu = { anchor ->
                                showUserMenu = false
                                themeMenuAnchor = anchor
                                showThemeMenu = true
                            },
                        )
                        SaltGroupDivider()
                        SwitchSettingsItem(
                            title = stringResource(Res.string.auto_update_bloat_list),
                            description = stringResource(Res.string.auto_update_bloat_list_description),
                            icon = Icons.Default.Update,
                            checked = autoUpdateBloatList,
                            onCheckedChange = settingsViewModel::saveAutoUpdateBloatList,
                        )
                        SaltGroupDivider()
                        SwitchSettingsItem(
                            title = stringResource(Res.string.require_auth_setting),
                            description = stringResource(Res.string.require_auth_setting_desc),
                            icon = Icons.Default.Lock,
                            checked = authEnabled,
                            onCheckedChange = { enabled ->
                                platform.requireBiometric(title = authRequiredTitle, subtitle = authRequiredSubtitle) {
                                    settingsViewModel.saveAuthEnabled(enabled)
                                }
                            },
                        )
                    }
                }

                val advancedSection: @Composable () -> Unit = {
                    SaltSectionTitle(stringResource(Res.string.settings_group_advanced), horizontalPadding = titleHPad)
                    SaltRoundedGroup(
                        horizontalPadding = groupHPad,
                        modifier = Modifier.graphicsLayer {
                            val scale = 1f - 0.03f * advancedBackProgress
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - 0.25f * advancedBackProgress
                        },
                    ) {
                        SettingsItem(
                            title = stringResource(Res.string.advanced_settings),
                            description = stringResource(Res.string.click_to_expand),
                            icon = Icons.Default.Settings,
                            onClick = { advancedSettingsExpanded = !advancedSettingsExpanded },
                            trailing = { ExpandIcon(advancedSettingsExpanded) },
                        )

                        AnimatedVisibility(
                            visible = advancedSettingsExpanded,
                            enter = expandVertically(
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                            ) + fadeIn(),
                            exit = shrinkVertically(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
                            ) + fadeOut(),
                        ) {
                            Column {
                                SaltGroupDivider()
                                SwitchSettingsItem(
                                    title = stringResource(Res.string.allow_unsafe_selections),
                                    description = stringResource(Res.string.allow_unsafe_uninstalls_description),
                                    icon = Icons.Default.Close,
                                    checked = allowUnsafe,
                                    onCheckedChange = settingsViewModel::saveAllowUnsafeUninstalls,
                                )
                                SaltGroupDivider()
                                SettingsTextItem(
                                    title = stringResource(Res.string.bloat_list_url),
                                    description = stringResource(Res.string.bloat_list_url_description),
                                    icon = Icons.Default.Link,
                                    keyboardType = KeyboardType.Uri,
                                    storedValue = bloatListUrl,
                                    onCommit = settingsViewModel::saveBloatListUrl,
                                )
                                SaltGroupDivider()
                                SettingsTextItem(
                                    title = stringResource(Res.string.commits_url),
                                    description = stringResource(Res.string.commits_url_description),
                                    icon = Icons.Default.Link,
                                    keyboardType = KeyboardType.Uri,
                                    storedValue = commitsUrl,
                                    onCommit = settingsViewModel::saveCommitsUrl,
                                )
                            }
                        }
                    }
                }

                val footerSection: @Composable () -> Unit = {
                    Spacer(modifier = Modifier.height(24.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.app_version, BuildInfo.VERSION_NAME),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable(onClick = onVersionTap),
                        )
                        Text(
                            text = CANTA_WEBSITE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.clickable { platform.openUrl(CANTA_WEBSITE) },
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .horizontalSafeDrawingPadding()
                        .padding(
                            top = statusBarTop + if (isTwoColumn) 60.dp else 68.dp,
                            bottom = navBottom + if (isTwoColumn) 28.dp else 44.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (isTwoColumn) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 960.dp)
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (hasPrivilegeGroup) {
                                    privilegeSection()
                                    advancedSection()
                                    footerSection()
                                } else {
                                    appearanceSection()
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (hasPrivilegeGroup) {
                                    appearanceSection()
                                } else {
                                    advancedSection()
                                    footerSection()
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (hasPrivilegeGroup) {
                                privilegeSection()
                            }
                            appearanceSection()
                            advancedSection()
                            footerSection()
                        }
                    }
                }
            }
            ProgressiveEdgeBlur(
                backdrop = settingsBackdrop,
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
                title = { Text(stringResource(Res.string.settings)) },
                backdrop = settingsBackdrop,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            val themeSystemLabel = stringResource(Res.string.theme_mode_system)
            val themeLightLabel = stringResource(Res.string.theme_mode_light)
            val themeDarkLabel = stringResource(Res.string.theme_mode_dark)
            LiquidGlassAnchoredMenu(
                visible = showThemeMenu,
                anchorBottomEnd = themeMenuAnchor,
                onDismiss = { showThemeMenu = false },
                backdrop = settingsBackdrop,
                width = 196.dp,
                entries = listOf(
                    AppThemeMode.SYSTEM to (Icons.Default.BrightnessAuto to themeSystemLabel),
                    AppThemeMode.LIGHT to (Icons.Default.LightMode to themeLightLabel),
                    AppThemeMode.DARK to (Icons.Default.DarkMode to themeDarkLabel),
                ).mapIndexed { index, (mode, iconAndLabel) ->
                    val isSelected = mode == themeMode
                    GlassSlidingMenuEntry(
                        key = "theme_${mode.name}",
                        showDividerBelow = index < 2,
                        onActivate = {
                            showThemeMenu = false
                            if (!isSelected) settingsViewModel.saveThemeMode(mode)
                        },
                    ) { isHovered ->
                        GlassMenuActionRow(
                            icon = iconAndLabel.first,
                            label = iconAndLabel.second,
                            isHovered = isHovered,
                            trailingIcon = if (isSelected) Icons.Default.Check else null,
                        )
                    }
                },
            )
            if (deviceUsers.size > 1) {
                LiquidGlassAnchoredMenu(
                    visible = showUserMenu,
                    anchorBottomEnd = userMenuAnchor,
                    onDismiss = { showUserMenu = false },
                    backdrop = settingsBackdrop,
                    width = 210.dp,
                    entries = deviceUsers.mapIndexed { index, user ->
                        val isSelected = user.id == selectedUserId
                        GlassSlidingMenuEntry(
                            key = "user_${user.id}",
                            showDividerBelow = index < deviceUsers.lastIndex,
                            onActivate = {
                                showUserMenu = false
                                if (!isSelected) onUserSelected(user.id)
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = Icons.Default.AccountCircle,
                                label = user.label(),
                                isHovered = isHovered,
                                trailingIcon = if (isSelected) Icons.Default.Check else null,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun AppThemeMode.displayLabel(): String = stringResource(
    when (this) {
        AppThemeMode.SYSTEM -> Res.string.theme_mode_system
        AppThemeMode.LIGHT -> Res.string.theme_mode_light
        AppThemeMode.DARK -> Res.string.theme_mode_dark
    }
)

/** The "appearance" row: shows the active theme mode and opens a Liquid Glass anchored menu. */
@Composable
private fun ThemeModeItem(
    selectedMode: AppThemeMode,
    onOpenMenu: (anchorBottomEnd: Offset) -> Unit,
) {
    var menuAnchor by remember { mutableStateOf(Offset.Zero) }
    val icon = when (selectedMode) {
        AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
        AppThemeMode.LIGHT -> Icons.Default.LightMode
        AppThemeMode.DARK -> Icons.Default.DarkMode
    }
    SettingsItem(
        title = stringResource(Res.string.theme_mode_title),
        description = stringResource(Res.string.theme_mode_description),
        icon = icon,
        onClick = { onOpenMenu(menuAnchor) },
        trailing = {
            Text(
                text = selectedMode.displayLabel(),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    menuAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                },
            )
        },
    )
}

/** The "device user" row: the selected user, with a Liquid Glass anchored menu to switch to another one. */
@Composable
private fun DeviceUserItem(
    users: List<DeviceUser>,
    selectedId: Int?,
    onOpenMenu: (anchorBottomEnd: Offset) -> Unit,
) {
    var menuAnchor by remember { mutableStateOf(Offset.Zero) }
    SettingsItem(
        title = stringResource(Res.string.device_user),
        description = stringResource(Res.string.device_user_description),
        icon = Icons.Default.AccountCircle,
        onClick = { onOpenMenu(menuAnchor) },
        trailing = {
            Text(
                text = users.firstOrNull { it.id == selectedId }?.label().orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    menuAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                },
            )
        },
    )
}

/** "Name (id)", or just the id when the user has no name. */
private fun DeviceUser.label() = if (name.isBlank()) "$id" else "$name ($id)"
