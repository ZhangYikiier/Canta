package io.github.samolego.canta.ui.dialog

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.action_disable
import io.github.samolego.canta.generated.resources.action_disable_desc
import io.github.samolego.canta.generated.resources.action_freeze
import io.github.samolego.canta.generated.resources.action_freeze_desc
import io.github.samolego.canta.generated.resources.action_hide
import io.github.samolego.canta.generated.resources.action_hide_desc
import io.github.samolego.canta.generated.resources.action_need_any_channel
import io.github.samolego.canta.generated.resources.action_need_dhizuku_or_root
import io.github.samolego.canta.generated.resources.action_need_shizuku_or_root
import io.github.samolego.canta.generated.resources.action_suspend
import io.github.samolego.canta.generated.resources.action_suspend_desc
import io.github.samolego.canta.generated.resources.action_unfreeze
import io.github.samolego.canta.generated.resources.action_unfreeze_desc
import io.github.samolego.canta.generated.resources.action_uninstall
import io.github.samolego.canta.generated.resources.action_uninstall_desc
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.choose_action_title
import io.github.samolego.canta.ui.AppAction
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.ExpressiveMotion
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.modeStyle
import org.jetbrains.compose.resources.stringResource

/**
 * Action picker ordered strictly by cleanliness/thoroughness:
 * Installed tab: Uninstall -> Hide -> Disable -> Suspend | Smart Freeze.
 * Restricted tab: Unfreeze | Uninstall -> Hide -> Disable -> Suspend.
 */
@Composable
fun AppActionDialog(
    appsType: AppsType,
    appCount: Int,
    shizukuAuthorized: Boolean,
    dhizukuAuthorized: Boolean,
    rootAuthorized: Boolean = false,
    onSelect: (AppAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val actions = when (appsType) {
        AppsType.RESTRICTED -> AppAction.RESTRICTED_TAB_ACTIONS
        else -> AppAction.INSTALLED_TAB_ACTIONS
    }
    val anyAuthorized = shizukuAuthorized || dhizukuAuthorized || rootAuthorized

    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.choose_action_title, appCount),
        widthFraction = WIDE_DIALOG_WIDTH,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.cancel),
                tone = LiquidButtonTone.Neutral,
                onClick = onDismiss,
            )
        },
    ) {
        val hintFor: @Composable (AppAction) -> String? = { action ->
            when (action) {
                AppAction.HIDE -> if (!dhizukuAuthorized && !rootAuthorized) stringResource(Res.string.action_need_dhizuku_or_root) else null
                AppAction.DISABLE -> if (!shizukuAuthorized && !rootAuthorized) stringResource(Res.string.action_need_shizuku_or_root) else null
                AppAction.UNINSTALL, AppAction.SUSPEND, AppAction.FREEZE, AppAction.UNFREEZE ->
                    if (!anyAuthorized) stringResource(Res.string.action_need_any_channel) else null
                AppAction.REINSTALL -> null
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumns = maxWidth >= 480.dp
            if (useTwoColumns) {
                val primaryActions = actions.filter { it != AppAction.FREEZE && it != AppAction.UNFREEZE }
                val specialAction = actions.firstOrNull { it == AppAction.FREEZE || it == AppAction.UNFREEZE }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (appsType == AppsType.RESTRICTED && specialAction != null) {
                        ActionOptionRow(
                            action = specialAction,
                            requirementHint = hintFor(specialAction),
                            onClick = { onSelect(specialAction) },
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    }
                    primaryActions.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { action ->
                                Box(modifier = Modifier.weight(1f)) {
                                    ActionOptionRow(
                                        action = action,
                                        requirementHint = hintFor(action),
                                        onClick = { onSelect(action) },
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (appsType != AppsType.RESTRICTED && specialAction != null) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        ActionOptionRow(
                            action = specialAction,
                            requirementHint = hintFor(specialAction),
                            onClick = { onSelect(specialAction) },
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    actions.forEachIndexed { index, action ->
                        if (appsType == AppsType.INSTALLED && action == AppAction.FREEZE) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                        if (appsType == AppsType.RESTRICTED && index == 1) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                        ActionOptionRow(
                            action = action,
                            requirementHint = hintFor(action),
                            onClick = { onSelect(action) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionOptionRow(
    action: AppAction,
    requirementHint: String?,
    onClick: () -> Unit,
) {
    val icon: ImageVector
    val title: String
    val description: String

    when (action) {
        AppAction.UNINSTALL -> {
            icon = CantaIcons.Delete
            title = stringResource(Res.string.action_uninstall)
            description = stringResource(Res.string.action_uninstall_desc)
        }
        AppAction.HIDE -> {
            icon = CantaIcons.VisibilityOff
            title = stringResource(Res.string.action_hide)
            description = stringResource(Res.string.action_hide_desc)
        }
        AppAction.DISABLE -> {
            icon = CantaIcons.DisabledByDefault
            title = stringResource(Res.string.action_disable)
            description = stringResource(Res.string.action_disable_desc)
        }
        AppAction.SUSPEND -> {
            icon = CantaIcons.PauseCircle
            title = stringResource(Res.string.action_suspend)
            description = stringResource(Res.string.action_suspend_desc)
        }
        AppAction.FREEZE -> {
            icon = CantaIcons.AcUnit
            title = stringResource(Res.string.action_freeze)
            description = stringResource(Res.string.action_freeze_desc)
        }
        AppAction.UNFREEZE, AppAction.REINSTALL -> {
            icon = CantaIcons.Restore
            title = stringResource(Res.string.action_unfreeze)
            description = stringResource(Res.string.action_unfreeze_desc)
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val modeStyle = action.modeStyle(isDark)
    val available = requirementHint == null
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) (if (isExpressive) 0.965f else 0.98f) else 1f,
        animationSpec = if (isExpressive) ExpressiveMotion.SpatialSpring else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "actionOptionScale",
    )
    val optionShape = if (isExpressive) {
        val corner by animateDpAsState(
            targetValue = if (pressed) 16.dp else 22.dp,
            animationSpec = ExpressiveMotion.SpatialDpSpring,
            label = "actionOptionCorner",
        )
        RoundedCornerShape(corner)
    } else {
        RoundedCornerShape(18.dp)
    }
    val containerColor = if (isExpressive) {
        val base = if (isDark) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLowest
        if (available) base else base.copy(alpha = 0.55f)
    } else if (isDark) {
        Color(0xFF2C2C2E).copy(alpha = if (available) 0.72f else 0.42f)
    } else {
        Color(0xFFF5F5F7).copy(alpha = if (available) 0.88f else 0.52f)
    }
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = when {
            isExpressive && isDark -> 0.16f
            isExpressive -> 0.22f
            isDark -> 0.26f
            else -> 0.40f
        },
    )
    Surface(
        shape = optionShape,
        color = containerColor,
        border = BorderStroke(if (isExpressive) 0.5.dp else 0.75.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (available) 1f else 0.65f)
            .then(
                if (scale != 1f) {
                    Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(if (isExpressive) 13.dp else 11.dp))
                    .background(modeStyle.bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = modeStyle.fg,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (requirementHint != null) {
                        Text(
                            text = requirementHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
