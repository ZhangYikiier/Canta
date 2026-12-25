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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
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
import io.github.samolego.canta.data.AppUiStyle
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
import io.github.samolego.canta.generated.resources.dhizuku_status_disabled
import io.github.samolego.canta.generated.resources.dhizuku_status_not_authorized
import io.github.samolego.canta.generated.resources.dhizuku_status_not_available
import io.github.samolego.canta.generated.resources.dhizuku_status_not_running
import io.github.samolego.canta.generated.resources.require_auth_setting
import io.github.samolego.canta.generated.resources.require_auth_setting_desc
import io.github.samolego.canta.generated.resources.root_mode_title
import io.github.samolego.canta.generated.resources.root_status_active
import io.github.samolego.canta.generated.resources.root_status_available
import io.github.samolego.canta.generated.resources.root_status_not_available
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.generated.resources.settings_group_advanced
import io.github.samolego.canta.generated.resources.settings_group_appearance
import io.github.samolego.canta.generated.resources.settings_group_privilege
import io.github.samolego.canta.generated.resources.shizuku_mode_title
import io.github.samolego.canta.generated.resources.shizuku_status_active
import io.github.samolego.canta.generated.resources.shizuku_status_disabled
import io.github.samolego.canta.generated.resources.shizuku_status_not_authorized
import io.github.samolego.canta.generated.resources.shizuku_status_not_available
import io.github.samolego.canta.generated.resources.shizuku_status_not_running
import io.github.samolego.canta.generated.resources.theme_mode_dark
import io.github.samolego.canta.generated.resources.theme_mode_light
import io.github.samolego.canta.generated.resources.theme_mode_system
import io.github.samolego.canta.generated.resources.theme_mode_title
import io.github.samolego.canta.generated.resources.ui_style_liquid_glass
import io.github.samolego.canta.generated.resources.ui_style_material_expressive
import io.github.samolego.canta.generated.resources.ui_style_title
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.ExpandIcon
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGroupDivider
import io.github.samolego.canta.ui.component.SaltRoundedGroup
import io.github.samolego.canta.ui.component.SaltSectionTitle
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.SettingRowPosition
import io.github.samolego.canta.ui.component.SettingsItem
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.SettingsTextItem
import io.github.samolego.canta.ui.component.SwitchSettingsItem
import io.github.samolego.canta.ui.menu.GlassMenuActionRow
import io.github.samolego.canta.ui.menu.GlassSlidingMenuEntry
import io.github.samolego.canta.ui.menu.LiquidGlassAnchoredMenu
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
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
    supportsRoot: Boolean = false,
    rootStatus: PrivilegeStatus = PrivilegeStatus.NOT_AVAILABLE,
    onRootModeToggle: (Boolean) -> Unit = {},
    supportsShizuku: Boolean = false,
    shizukuStatus: PrivilegeStatus = PrivilegeStatus.NOT_AVAILABLE,
    onShizukuModeToggle: (Boolean) -> Unit = {},
    supportsDhizuku: Boolean = false,
    dhizukuStatus: PrivilegeStatus = PrivilegeStatus.NOT_AVAILABLE,
    onDhizukuModeToggle: (Boolean) -> Unit = {},
) {
    val autoUpdateBloatList by settingsViewModel.autoUpdateBloatList.collectAsStateWithLifecycle()
    val allowUnsafe by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()
    val authEnabled by settingsViewModel.authEnabled.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val uiStyle by settingsViewModel.uiStyle.collectAsStateWithLifecycle()
    val rootModeEnabled by settingsViewModel.rootModeEnabled.collectAsStateWithLifecycle()
    val shizukuModeEnabled by settingsViewModel.shizukuModeEnabled.collectAsStateWithLifecycle()
    val dhizukuModeEnabled by settingsViewModel.dhizukuModeEnabled.collectAsStateWithLifecycle()
    val bloatListUrl by settingsViewModel.bloatListUrl.collectAsStateWithLifecycle()
    val commitsUrl by settingsViewModel.commitsUrl.collectAsStateWithLifecycle()
    var advancedSettingsExpanded by rememberSaveable { mutableStateOf(false) }
    var advancedBackProgress by remember { mutableFloatStateOf(0f) }
    var showUserMenu by remember { mutableStateOf(false) }
    var userMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    var showThemeMenu by remember { mutableStateOf(false) }
    var themeMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    var showUiStyleMenu by remember { mutableStateOf(false) }
    var uiStyleMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    val authRequiredTitle = stringResource(Res.string.auth_required)
    val authRequiredSubtitle = stringResource(Res.string.auth_required_description)

    // Predictive back collapses the expanded advanced section first before leaving settings.
    PlatformPredictiveBackHandler(
        enabled = advancedSettingsExpanded && !showUserMenu && !showThemeMenu && !showUiStyleMenu,
        onProgress = { progress, _ -> advancedBackProgress = progress },
        onCancel = { advancedBackProgress = 0f },
        onBack = {
            advancedBackProgress = 0f
            advancedSettingsExpanded = false
        },
    )

    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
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
    val showTopBlur by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }

    CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
        Box(modifier = Modifier.fillMaxSize().background(pageBg)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) {
                val isTwoColumn = maxWidth > maxHeight && maxWidth >= 640.dp
                val hasPrivilegeGroup = supportsRoot || supportsShizuku || supportsDhizuku || deviceUsers.size > 1
                val groupHPad = if (isTwoColumn) 0.dp else 16.dp
                val titleHPad = if (isTwoColumn) 8.dp else 24.dp

                val privilegeSection: @Composable () -> Unit = {
                    val privKeys = buildList {
                        if (deviceUsers.size > 1) add("user")
                        if (supportsRoot) add("root")
                        if (supportsShizuku) add("shizuku")
                        if (supportsDhizuku) add("dhizuku")
                    }
                    fun privPos(key: String): SettingRowPosition {
                        if (privKeys.size <= 1) return SettingRowPosition.SINGLE
                        val idx = privKeys.indexOf(key)
                        return when (idx) {
                            0 -> SettingRowPosition.TOP
                            privKeys.lastIndex -> SettingRowPosition.BOTTOM
                            else -> SettingRowPosition.MIDDLE
                        }
                    }

                    SaltSectionTitle(stringResource(Res.string.settings_group_privilege), horizontalPadding = titleHPad)
                    SaltRoundedGroup(horizontalPadding = groupHPad) {
                        if (deviceUsers.size > 1) {
                            DeviceUserItem(
                                users = deviceUsers,
                                selectedId = selectedUserId,
                                position = privPos("user"),
                                onOpenMenu = { anchor ->
                                    showThemeMenu = false
                                    showUiStyleMenu = false
                                    userMenuAnchor = anchor
                                    showUserMenu = true
                                },
                            )
                            if (supportsRoot || supportsShizuku || supportsDhizuku) {
                                SaltGroupDivider()
                            }
                        }
                        if (supportsRoot) {
                            val rootDescription = stringResource(
                                when (rootStatus) {
                                    PrivilegeStatus.ACTIVE -> Res.string.root_status_active
                                    PrivilegeStatus.NOT_AVAILABLE -> Res.string.root_status_not_available
                                    else -> Res.string.root_status_available
                                }
                            )
                            SwitchSettingsItem(
                                title = stringResource(Res.string.root_mode_title),
                                description = rootDescription,
                                icon = Icons.Default.Terminal,
                                iconTint = Color(0xFF10B981),
                                position = privPos("root"),
                                checked = rootModeEnabled && rootStatus == PrivilegeStatus.ACTIVE,
                                onCheckedChange = onRootModeToggle,
                            )
                            if (supportsShizuku || supportsDhizuku) {
                                SaltGroupDivider()
                            }
                        }
                        if (supportsShizuku) {
                            val shizukuDescription = stringResource(
                                if (!shizukuModeEnabled && shizukuStatus == PrivilegeStatus.ACTIVE) {
                                    Res.string.shizuku_status_disabled
                                } else {
                                    when (shizukuStatus) {
                                        PrivilegeStatus.ACTIVE -> Res.string.shizuku_status_active
                                        PrivilegeStatus.NOT_AUTHORIZED -> Res.string.shizuku_status_not_authorized
                                        PrivilegeStatus.NOT_RUNNING -> Res.string.shizuku_status_not_running
                                        PrivilegeStatus.NOT_AVAILABLE -> Res.string.shizuku_status_not_available
                                    }
                                }
                            )
                            SwitchSettingsItem(
                                title = stringResource(Res.string.shizuku_mode_title),
                                description = shizukuDescription,
                                icon = Icons.Default.Bolt,
                                iconTint = Color(0xFF3B82F6),
                                position = privPos("shizuku"),
                                checked = shizukuModeEnabled && shizukuStatus == PrivilegeStatus.ACTIVE,
                                onCheckedChange = onShizukuModeToggle,
                            )
                            if (supportsDhizuku) {
                                SaltGroupDivider()
                            }
                        }
                        if (supportsDhizuku) {
                            val dhizukuDescription = stringResource(
                                if (!dhizukuModeEnabled && dhizukuStatus == PrivilegeStatus.ACTIVE) {
                                    Res.string.dhizuku_status_disabled
                                } else {
                                    when (dhizukuStatus) {
                                        PrivilegeStatus.ACTIVE -> Res.string.dhizuku_status_active
                                        PrivilegeStatus.NOT_AUTHORIZED -> Res.string.dhizuku_status_not_authorized
                                        PrivilegeStatus.NOT_RUNNING -> Res.string.dhizuku_status_not_running
                                        PrivilegeStatus.NOT_AVAILABLE -> Res.string.dhizuku_status_not_available
                                    }
                                }
                            )
                            SwitchSettingsItem(
                                title = stringResource(Res.string.dhizuku_setting_title),
                                description = dhizukuDescription,
                                icon = Icons.Default.Security,
                                iconTint = Color(0xFF6366F1),
                                position = privPos("dhizuku"),
                                checked = dhizukuModeEnabled && dhizukuStatus == PrivilegeStatus.ACTIVE,
                                onCheckedChange = onDhizukuModeToggle,
                            )
                        }
                    }
                }

                val appearanceSection: @Composable () -> Unit = {
                    SaltSectionTitle(stringResource(Res.string.settings_group_appearance), horizontalPadding = titleHPad)
                    SaltRoundedGroup(horizontalPadding = groupHPad) {
                        UiStyleItem(
                            selectedStyle = uiStyle,
                            position = SettingRowPosition.TOP,
                            onOpenMenu = { anchor ->
                                showUserMenu = false
                                showThemeMenu = false
                                uiStyleMenuAnchor = anchor
                                showUiStyleMenu = true
                            },
                        )
                        SaltGroupDivider()
                        ThemeModeItem(
                            selectedMode = themeMode,
                            position = SettingRowPosition.MIDDLE,
                            onOpenMenu = { anchor ->
                                showUserMenu = false
                                showUiStyleMenu = false
                                themeMenuAnchor = anchor
                                showThemeMenu = true
                            },
                        )
                        SaltGroupDivider()
                        SwitchSettingsItem(
                            title = stringResource(Res.string.auto_update_bloat_list),
                            description = stringResource(Res.string.auto_update_bloat_list_description),
                            icon = Icons.Default.Update,
                            iconTint = Color(0xFF3B82F6),
                            position = SettingRowPosition.MIDDLE,
                            checked = autoUpdateBloatList,
                            onCheckedChange = settingsViewModel::saveAutoUpdateBloatList,
                        )
                        SaltGroupDivider()
                        SwitchSettingsItem(
                            title = stringResource(Res.string.require_auth_setting),
                            description = stringResource(Res.string.require_auth_setting_desc),
                            icon = Icons.Default.Lock,
                            iconTint = Color(0xFFEF4444),
                            position = SettingRowPosition.BOTTOM,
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
                            iconTint = Color(0xFF64748B),
                            position = if (advancedSettingsExpanded) SettingRowPosition.TOP else SettingRowPosition.SINGLE,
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
                            Column(
                                verticalArrangement = Arrangement.spacedBy(if (isExpressive) 2.dp else 0.dp),
                            ) {
                                SaltGroupDivider()
                                SwitchSettingsItem(
                                    title = stringResource(Res.string.allow_unsafe_selections),
                                    description = stringResource(Res.string.allow_unsafe_uninstalls_description),
                                    icon = Icons.Default.Close,
                                    iconTint = Color(0xFFEF4444),
                                    position = SettingRowPosition.MIDDLE,
                                    checked = allowUnsafe,
                                    onCheckedChange = settingsViewModel::saveAllowUnsafeUninstalls,
                                )
                                SaltGroupDivider()
                                SettingsTextItem(
                                    title = stringResource(Res.string.bloat_list_url),
                                    description = stringResource(Res.string.bloat_list_url_description),
                                    icon = Icons.Default.Link,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    position = SettingRowPosition.MIDDLE,
                                    keyboardType = KeyboardType.Uri,
                                    storedValue = bloatListUrl,
                                    onCommit = settingsViewModel::saveBloatListUrl,
                                )
                                SaltGroupDivider()
                                SettingsTextItem(
                                    title = stringResource(Res.string.commits_url),
                                    description = stringResource(Res.string.commits_url_description),
                                    icon = Icons.Default.Link,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    position = SettingRowPosition.BOTTOM,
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
                    if (isExpressive) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = groupHPad),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.app_version, BuildInfo.VERSION_NAME),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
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
                        }
                    } else {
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
                title = { Text(stringResource(Res.string.settings)) },
                backdrop = activeBackdrop,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            val uiStyleGlassLabel = stringResource(Res.string.ui_style_liquid_glass)
            val uiStyleExpressiveLabel = stringResource(Res.string.ui_style_material_expressive)
            LiquidGlassAnchoredMenu(
                visible = showUiStyleMenu,
                anchorBottomEnd = uiStyleMenuAnchor,
                onDismiss = { showUiStyleMenu = false },
                backdrop = activeBackdrop,
                width = 236.dp,
                entries = listOf(
                    AppUiStyle.LIQUID_GLASS to (Icons.Default.AutoAwesome to uiStyleGlassLabel),
                    AppUiStyle.MATERIAL_EXPRESSIVE to (Icons.Default.Palette to uiStyleExpressiveLabel),
                ).mapIndexed { index, (style, iconAndLabel) ->
                    val isSelected = style == uiStyle
                    GlassSlidingMenuEntry(
                        key = "ui_style_${style.name}",
                        showDividerBelow = index == 0,
                        onActivate = {
                            showUiStyleMenu = false
                            if (!isSelected) settingsViewModel.saveUiStyle(style)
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
            val themeSystemLabel = stringResource(Res.string.theme_mode_system)
            val themeLightLabel = stringResource(Res.string.theme_mode_light)
            val themeDarkLabel = stringResource(Res.string.theme_mode_dark)
            LiquidGlassAnchoredMenu(
                visible = showThemeMenu,
                anchorBottomEnd = themeMenuAnchor,
                onDismiss = { showThemeMenu = false },
                backdrop = activeBackdrop,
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
                    backdrop = activeBackdrop,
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
private fun AppUiStyle.displayLabel(): String = stringResource(
    when (this) {
        AppUiStyle.LIQUID_GLASS -> Res.string.ui_style_liquid_glass
        AppUiStyle.MATERIAL_EXPRESSIVE -> Res.string.ui_style_material_expressive
    }
)

/** Style-matched trailing value badge for dropdown setting rows. */
@Composable
private fun SettingValueTrailing(
    text: String,
    modifier: Modifier = Modifier,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    if (isExpressive) {
        Surface(
            modifier = modifier,
            shape = CAPSULE_SHAPE,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** The "interface style" row: switches between Liquid Glass and Material 3 Expressive. */
@Composable
private fun UiStyleItem(
    selectedStyle: AppUiStyle,
    position: SettingRowPosition = SettingRowPosition.TOP,
    onOpenMenu: (anchorBottomEnd: Offset) -> Unit,
) {
    var menuAnchor by remember { mutableStateOf(Offset.Zero) }
    val icon = when (selectedStyle) {
        AppUiStyle.LIQUID_GLASS -> Icons.Default.AutoAwesome
        AppUiStyle.MATERIAL_EXPRESSIVE -> Icons.Default.Palette
    }
    SettingsItem(
        title = stringResource(Res.string.ui_style_title),
        description = null,
        icon = icon,
        iconTint = Color(0xFF8B5CF6),
        position = position,
        onClick = { onOpenMenu(menuAnchor) },
        trailing = {
            SettingValueTrailing(
                text = selectedStyle.displayLabel(),
                modifier = Modifier.onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    menuAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                },
            )
        },
    )
}

@Composable
private fun AppThemeMode.displayLabel(): String = stringResource(
    when (this) {
        AppThemeMode.SYSTEM -> Res.string.theme_mode_system
        AppThemeMode.LIGHT -> Res.string.theme_mode_light
        AppThemeMode.DARK -> Res.string.theme_mode_dark
    }
)

/** The "theme selection" row: shows the active theme mode and opens a style-matched anchored menu. */
@Composable
private fun ThemeModeItem(
    selectedMode: AppThemeMode,
    position: SettingRowPosition = SettingRowPosition.MIDDLE,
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
        description = null,
        icon = icon,
        iconTint = Color(0xFFF59E0B),
        position = position,
        onClick = { onOpenMenu(menuAnchor) },
        trailing = {
            SettingValueTrailing(
                text = selectedMode.displayLabel(),
                modifier = Modifier.onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    menuAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                },
            )
        },
    )
}

/** The "device user" row: the selected user, with a style-matched anchored menu to switch to another one. */
@Composable
private fun DeviceUserItem(
    users: List<DeviceUser>,
    selectedId: Int?,
    position: SettingRowPosition = SettingRowPosition.TOP,
    onOpenMenu: (anchorBottomEnd: Offset) -> Unit,
) {
    var menuAnchor by remember { mutableStateOf(Offset.Zero) }
    SettingsItem(
        title = stringResource(Res.string.device_user),
        description = stringResource(Res.string.device_user_description),
        icon = Icons.Default.AccountCircle,
        iconTint = Color(0xFF0EA5E9),
        position = position,
        onClick = { onOpenMenu(menuAnchor) },
        trailing = {
            SettingValueTrailing(
                text = users.firstOrNull { it.id == selectedId }?.label().orEmpty(),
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
