package io.github.samolego.canta.ui.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.badge_info
import io.github.samolego.canta.generated.resources.logs
import io.github.samolego.canta.generated.resources.presets
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.LocalLiquidGlassEnabled
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.navigation.Screen
import org.jetbrains.compose.resources.stringResource

/**
 * In-window Liquid Glass popover menu anchored below the top-right action pill.
 * Uses spring scale-from-corner expansion and supports live predictive-back dismissal.
 */
@Composable
fun MoreOptionsMenu(
    showMenu: Boolean,
    showBadgeInfoDialog: () -> Unit,
    navigateToPage: (route: String) -> Unit,
    onDismiss: () -> Unit,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    liquidGlassEnabled: Boolean = LocalLiquidGlassEnabled.current,
) {
    var backProgress by remember { mutableFloatStateOf(0f) }

    PlatformPredictiveBackHandler(
        enabled = showMenu,
        onProgress = { progress, _ -> backProgress = progress },
        onCancel = { backProgress = 0f },
        onBack = {
            backProgress = 0f
            onDismiss()
        },
    )

    if (showMenu) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 64.dp, end = 12.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        AnimatedVisibility(
            visible = showMenu,
            enter = scaleIn(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                initialScale = 0.76f,
                transformOrigin = TransformOrigin(0.92f, 0f),
            ) + fadeIn(tween(170)),
            exit = scaleOut(
                animationSpec = tween(140),
                targetScale = 0.84f,
                transformOrigin = TransformOrigin(0.92f, 0f),
            ) + fadeOut(tween(120)),
        ) {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val glassTint = if (isDark) {
                Color(0xFF181818).copy(alpha = 0.56f)
            } else {
                Color(0xFFFCFCFC).copy(alpha = 0.52f)
            }
            val shape = RoundedCornerShape(22.dp)
            val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)

            Column(
                modifier = Modifier
                    .width(210.dp)
                    .graphicsLayer {
                        val s = 1f - 0.12f * backProgress
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.45f * backProgress
                        transformOrigin = TransformOrigin(0.92f, 0f)
                    }
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        enabled = liquidGlassEnabled,
                        shape = shape,
                        blurRadius = 4.dp,
                        refractionHeight = 8.dp,
                        refractionAmount = 12.dp,
                        tint = glassTint,
                        chromaticAberration = false,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(vertical = 6.dp),
            ) {
                GlassMenuItem(
                    icon = Icons.Default.Info,
                    label = stringResource(Res.string.badge_info),
                    onClick = {
                        showBadgeInfoDialog()
                        onDismiss()
                    },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 0.5.dp,
                    color = dividerColor,
                )
                GlassMenuItem(
                    icon = Icons.Default.Description,
                    label = stringResource(Res.string.logs),
                    onClick = {
                        navigateToPage(Screen.Logs.route)
                        onDismiss()
                    },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 0.5.dp,
                    color = dividerColor,
                )
                GlassMenuItem(
                    icon = Icons.Default.Settings,
                    label = stringResource(Res.string.settings),
                    onClick = {
                        navigateToPage(Screen.Settings.route)
                        onDismiss()
                    },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 0.5.dp,
                    color = dividerColor,
                )
                GlassMenuItem(
                    icon = Icons.Default.Tune,
                    label = stringResource(Res.string.presets),
                    onClick = {
                        navigateToPage(Screen.Presets.route)
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun GlassMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
