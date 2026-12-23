package io.github.samolego.canta.ui.menu

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.badge_info
import io.github.samolego.canta.generated.resources.logs
import io.github.samolego.canta.generated.resources.presets
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.ui.component.LiquidInteractiveHighlight
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.navigation.Screen
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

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

    val menuProgress by animateFloatAsState(
        targetValue = if (showMenu) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium),
        label = "moreOptionsMenuProgress",
    )
    if (!showMenu && menuProgress <= 0.005f) return

    val effectiveAlpha = (menuProgress * (1f - 0.45f * backProgress)).fastCoerceIn(0f, 1f)
    val appearScale = lerp(0.82f, 1f, menuProgress)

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

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val isLandscape = maxWidth > maxHeight
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val maxMenuHeight = (maxHeight - statusBarTop - navBottom - 80.dp).coerceAtLeast(140.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 64.dp, end = 12.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
        run {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val glassTint = if (isDark) {
                Color(0xFF181818).copy(alpha = 0.48f)
            } else {
                Color(0xFFFCFCFC).copy(alpha = 0.42f)
            }
            val shape = RoundedCornerShape(22.dp)
            val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)

            val badgeInfoLabel = stringResource(Res.string.badge_info)
            val logsLabel = stringResource(Res.string.logs)
            val settingsLabel = stringResource(Res.string.settings)
            val presetsLabel = stringResource(Res.string.presets)

            val menuEntries = listOf(
                GlassSlidingMenuEntry(
                    key = "badge_info",
                    showDividerBelow = true,
                    onActivate = {
                        showBadgeInfoDialog()
                        onDismiss()
                    },
                ) { isHovered ->
                    GlassMenuItemContent(
                        icon = Icons.Default.Info,
                        label = badgeInfoLabel,
                        isHovered = isHovered,
                    )
                },
                GlassSlidingMenuEntry(
                    key = "logs",
                    showDividerBelow = true,
                    onActivate = {
                        navigateToPage(Screen.Logs.route)
                        onDismiss()
                    },
                ) { isHovered ->
                    GlassMenuItemContent(
                        icon = Icons.Default.Description,
                        label = logsLabel,
                        isHovered = isHovered,
                    )
                },
                GlassSlidingMenuEntry(
                    key = "settings",
                    showDividerBelow = true,
                    onActivate = {
                        navigateToPage(Screen.Settings.route)
                        onDismiss()
                    },
                ) { isHovered ->
                    GlassMenuItemContent(
                        icon = Icons.Default.Settings,
                        label = settingsLabel,
                        isHovered = isHovered,
                    )
                },
                GlassSlidingMenuEntry(
                    key = "presets",
                    showDividerBelow = false,
                    onActivate = {
                        navigateToPage(Screen.Presets.route)
                        onDismiss()
                    },
                ) { isHovered ->
                    GlassMenuItemContent(
                        icon = Icons.Default.Tune,
                        label = presetsLabel,
                        isHovered = isHovered,
                    )
                },
            )

            val animationScope = rememberCoroutineScope()
            val menuHighlight = remember(animationScope, isDark) {
                LiquidInteractiveHighlight(
                    animationScope = animationScope,
                    ambientAlpha = 0f,
                    maxHighlightAlpha = if (isDark) 0.10f else 0.04f,
                )
            }

            Box(
                modifier = Modifier
                    .width(210.dp)
                    .then(if (isLandscape) Modifier.heightIn(max = maxMenuHeight) else Modifier)
                    .graphicsLayer {
                        val offset = menuHighlight.offset
                        val p = menuHighlight.pressProgress
                        val maxOffset = 72.dp.toPx().coerceAtLeast(1f)
                        val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                        val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                        val maxDragScale = 4.dp.toPx() / size.minDimension.coerceAtLeast(1f)
                        val angle = atan2(offset.y, offset.x)

                        val backScale = (1f - 0.12f * backProgress) * appearScale
                        translationX = dragX
                        translationY = dragY
                        scaleX = backScale * (1f + 0.02f * p + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (size.width / size.height.coerceAtLeast(1f)).fastCoerceAtMost(1f))
                        scaleY = backScale * (1f + 0.02f * p + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (size.height / size.width.coerceAtLeast(1f)).fastCoerceAtMost(1f))
                        transformOrigin = TransformOrigin(0.92f, 0f)
                    }
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        shape = shape,
                        blurRadius = 4.dp,
                        refractionHeight = 8.dp,
                        refractionAmount = 12.dp,
                        tint = glassTint,
                        chromaticAberration = false,
                        surfaceAlpha = effectiveAlpha,
                    )
                    .clip(shape)
                    .then(menuHighlight.modifier)
                    .then(if (!isLandscape) menuHighlight.gestureModifier else Modifier)
                    .then(if (!isLandscape) Modifier.padding(horizontal = 6.dp, vertical = 6.dp) else Modifier),
            ) {
                Box(modifier = Modifier.alpha(effectiveAlpha)) {
                    if (isLandscape) {
                        GlassScrollableMenuList(
                            entries = menuEntries,
                            dividerColor = dividerColor,
                            contentPadding = PaddingValues(6.dp),
                        )
                    } else {
                        GlassSlidingMenuList(
                            entries = menuEntries,
                            dividerColor = dividerColor,
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun GlassMenuItemContent(
    icon: ImageVector,
    label: String,
    isHovered: Boolean,
) {
    val itemScale by animateFloatAsState(
        targetValue = if (isHovered) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "menuItemHoverScale",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = itemScale
                scaleY = itemScale
            }
            .padding(horizontal = 12.dp, vertical = 12.dp),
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
            fontWeight = if (isHovered) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isHovered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
