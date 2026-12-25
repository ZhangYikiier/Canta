package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.dhizuku_boost_section_title
import io.github.samolego.canta.generated.resources.dhizuku_permission_denied
import io.github.samolego.canta.generated.resources.dhizuku_requirement_description
import io.github.samolego.canta.generated.resources.enable_dhizuku_mode_in_app
import io.github.samolego.canta.generated.resources.enable_shizuku_mode_in_app
import io.github.samolego.canta.generated.resources.grant_dhizuku_permission_to_canta
import io.github.samolego.canta.generated.resources.grant_root_permission_to_canta
import io.github.samolego.canta.generated.resources.grant_shizuku_permission_to_canta
import io.github.samolego.canta.generated.resources.install_dhizuku
import io.github.samolego.canta.generated.resources.install_shizuku
import io.github.samolego.canta.generated.resources.open_settings
import io.github.samolego.canta.generated.resources.privilege_setup_in_app_hint
import io.github.samolego.canta.generated.resources.root_permission_denied
import io.github.samolego.canta.generated.resources.root_permission_granted
import io.github.samolego.canta.generated.resources.root_requirement_description
import io.github.samolego.canta.generated.resources.root_section_title
import io.github.samolego.canta.generated.resources.shizuku_required
import io.github.samolego.canta.generated.resources.shizuku_requirement_description
import io.github.samolego.canta.generated.resources.start_dhizuku_service
import io.github.samolego.canta.generated.resources.start_shizuku_service
import io.github.samolego.canta.generated.resources.take_action
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import io.github.samolego.canta.ui.theme.GreenOk
import io.github.samolego.canta.ui.theme.Orange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private const val SHIZUKU_PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api"
private const val SHIZUKU_GITHUB_URL = "https://github.com/RikkaApps/Shizuku/releases"
internal const val DHIZUKU_GITHUB_URL = "https://github.com/iamr0s/Dhizuku/releases"

/**
 * Walks the user through the Shizuku / Dhizuku setup. [onClose] with `true`
 * means "continue with authorization"; `false` means the user dismissed it.
 *
 * Android-only in practice (other targets pick a device instead of using
 * Shizuku), with Android-only steps filled in per target; see the actuals.
 */
@Composable
expect fun ShizukuRequirementDialog(
    onClose: (shouldProceed: Boolean) -> Unit,
    handler: CantaHandler,
    platform: CantaPlatform,
    onOpenSettings: () -> Unit = {},
    onEnableShizukuMode: () -> Unit = {},
    onEnableDhizukuMode: () -> Unit = {},
    onRootModeGranted: () -> Unit = {},
)

/**
 * The shared Shizuku / Dhizuku setup UI. [usbRequirementRow] is an Android-only
 * slot rendered first in the requirements list; other targets leave it empty.
 */
@Composable
internal fun ShizukuRequirementDialogContent(
    onClose: (shouldProceed: Boolean) -> Unit,
    handler: CantaHandler,
    platform: CantaPlatform,
    onOpenSettings: () -> Unit = {},
    onEnableShizukuMode: () -> Unit = {},
    onEnableDhizukuMode: () -> Unit = {},
    onRootModeGranted: () -> Unit = {},
    usbRequirementRow: @Composable () -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    // Re-read on resume: the user fixes these steps in Shizuku / Dhizuku and comes back.
    var status by remember { mutableStateOf(PrivilegeStatus.NOT_AVAILABLE) }
    var dhizukuStatus by remember { mutableStateOf(PrivilegeStatus.NOT_AVAILABLE) }
    var rootStatus by remember { mutableStateOf(PrivilegeStatus.NOT_AVAILABLE) }
    var shizukuActive by remember { mutableStateOf(false) }
    var dhizukuActive by remember { mutableStateOf(false) }
    var isAuthorized by remember { mutableStateOf(false) }
    LifecycleResumeEffect(handler) {
        coroutineScope.launch {
            val (shizuku, dhizuku, root, szActive, dhActive, auth) = withContext(Dispatchers.IO) {
                listOf(
                    handler.privilegeStatus,
                    handler.dhizukuStatus,
                    handler.rootStatus,
                    handler.isShizukuActive,
                    handler.isDhizukuActive,
                    handler.isAuthorized,
                )
            }
            status = shizuku as PrivilegeStatus
            dhizukuStatus = dhizuku as PrivilegeStatus
            rootStatus = root as PrivilegeStatus
            shizukuActive = szActive as Boolean
            dhizukuActive = dhActive as Boolean
            isAuthorized = auth as Boolean
        }
        onPauseOrDispose {}
    }

    CantaDialog(
        onDismissRequest = { onClose(false) },
        title = stringResource(Res.string.shizuku_required),
        widthFraction = WIDE_DIALOG_WIDTH,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.open_settings),
                tone = LiquidButtonTone.Primary,
                onClick = onOpenSettings,
            )
            LiquidDialogButton(
                text = stringResource(Res.string.close),
                tone = LiquidButtonTone.Neutral,
                onClick = { onClose(false) },
            )
        },
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(Res.string.privilege_setup_in_app_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        val shizukuColumn: @Composable () -> Unit = {
            Column {
                Text(
                    text = stringResource(Res.string.shizuku_requirement_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    usbRequirementRow()
                    RequirementItem(
                        text = stringResource(Res.string.install_shizuku),
                        isCompleted = status != PrivilegeStatus.NOT_AVAILABLE,
                        onActionClick = { platform.openUrl(SHIZUKU_PLAY_STORE_URL) },
                    )
                    RequirementItem(
                        text = stringResource(Res.string.start_shizuku_service),
                        isCompleted = status == PrivilegeStatus.ACTIVE || status == PrivilegeStatus.NOT_AUTHORIZED,
                        onActionClick = {
                            if (!platform.openShizukuApp()) {
                                platform.openUrl(SHIZUKU_GITHUB_URL)
                            }
                        },
                    )
                    RequirementItem(
                        text = stringResource(Res.string.grant_shizuku_permission_to_canta),
                        isCompleted = status == PrivilegeStatus.ACTIVE || (isAuthorized && !handler.supportsDhizuku),
                        onActionClick = { onClose(true) },
                    )
                    if (handler.supportsShizuku) {
                        RequirementItem(
                            text = stringResource(Res.string.enable_shizuku_mode_in_app),
                            isCompleted = shizukuActive,
                            onActionClick = {
                                if (status == PrivilegeStatus.ACTIVE) {
                                    onEnableShizukuMode()
                                    shizukuActive = true
                                    isAuthorized = true
                                    onClose(true)
                                } else {
                                    onOpenSettings()
                                }
                            },
                        )
                    }
                }
            }
        }
        val dhizukuColumn: @Composable () -> Unit = {
            Column {
                Text(
                    text = stringResource(Res.string.dhizuku_boost_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = stringResource(Res.string.dhizuku_requirement_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RequirementItem(
                        text = stringResource(Res.string.install_dhizuku),
                        isCompleted = dhizukuStatus != PrivilegeStatus.NOT_AVAILABLE,
                        onActionClick = {
                            if (!platform.openDhizukuApp()) {
                                platform.openUrl(DHIZUKU_GITHUB_URL)
                            }
                        },
                    )
                    RequirementItem(
                        text = stringResource(Res.string.start_dhizuku_service),
                        isCompleted = dhizukuStatus == PrivilegeStatus.ACTIVE || dhizukuStatus == PrivilegeStatus.NOT_AUTHORIZED,
                        onActionClick = {
                            if (!platform.openDhizukuApp()) {
                                platform.openUrl(DHIZUKU_GITHUB_URL)
                            }
                        },
                    )
                    RequirementItem(
                        text = stringResource(Res.string.grant_dhizuku_permission_to_canta),
                        isCompleted = dhizukuStatus == PrivilegeStatus.ACTIVE,
                        onActionClick = {
                            coroutineScope.launch {
                                val granted = handler.requestDhizukuAuthorization()
                                val (refreshedDhizuku, refreshedActive, refreshedAuth) = withContext(Dispatchers.IO) {
                                    Triple(handler.dhizukuStatus, handler.isDhizukuActive, handler.isAuthorized)
                                }
                                dhizukuStatus = refreshedDhizuku
                                dhizukuActive = refreshedActive
                                isAuthorized = refreshedAuth
                                if (granted) {
                                    onEnableDhizukuMode()
                                    onClose(true)
                                } else {
                                    platform.showMessage(getString(Res.string.dhizuku_permission_denied))
                                }
                            }
                        },
                    )
                    RequirementItem(
                        text = stringResource(Res.string.enable_dhizuku_mode_in_app),
                        isCompleted = dhizukuActive,
                        onActionClick = {
                            if (dhizukuStatus == PrivilegeStatus.ACTIVE) {
                                onEnableDhizukuMode()
                                dhizukuActive = true
                                isAuthorized = true
                                onClose(true)
                            } else {
                                onOpenSettings()
                            }
                        },
                    )
                }
            }
        }

        val rootBlock: @Composable () -> Unit = {
            Column {
                Text(
                    text = stringResource(Res.string.root_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = stringResource(Res.string.root_requirement_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                RequirementItem(
                    text = stringResource(Res.string.grant_root_permission_to_canta),
                    isCompleted = rootStatus == PrivilegeStatus.ACTIVE,
                    onActionClick = {
                        coroutineScope.launch {
                            val granted = handler.requestRootAuthorization()
                            rootStatus = handler.rootStatus
                            isAuthorized = handler.isAuthorized
                            if (granted) {
                                onRootModeGranted()
                                platform.showMessage(getString(Res.string.root_permission_granted))
                                onClose(true)
                            } else {
                                platform.showMessage(getString(Res.string.root_permission_denied))
                            }
                        }
                    },
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 520.dp && handler.supportsDhizuku) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) { shizukuColumn() }
                        Column(modifier = Modifier.weight(1f)) { dhizukuColumn() }
                    }
                    if (handler.supportsRoot) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))
                        rootBlock()
                    }
                }
            } else {
                Column {
                    shizukuColumn()
                    if (handler.supportsDhizuku) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        dhizukuColumn()
                    }
                    if (handler.supportsRoot) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        rootBlock()
                    }
                }
            }
        }
    }
}

@Composable
internal fun RequirementItem(
    text: String,
    isCompleted: Boolean,
    enabled: Boolean = true,
    onActionClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.4f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (isCompleted) Icons.Default.Check else Icons.Default.Circle,
            contentDescription = null,
            tint = if (isCompleted) GreenOk else Orange,
            modifier = Modifier.size(16.dp)
        )

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color =
            if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (isCompleted) TextDecoration.LineThrough else null,
            modifier = Modifier.weight(1f)
        )

        if (!isCompleted) {
            IconButton(onClick = onActionClick, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Default.ArrowForward,
                    contentDescription = stringResource(Res.string.take_action),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
