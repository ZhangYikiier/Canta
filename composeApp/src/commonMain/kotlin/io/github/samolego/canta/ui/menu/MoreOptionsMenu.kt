package io.github.samolego.canta.ui.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.material3.Surface
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.badge_info
import io.github.samolego.canta.generated.resources.logs
import io.github.samolego.canta.generated.resources.presets
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.ui.component.LiquidInteractiveHighlight
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.SaltGlassDefaults
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.component.rememberUnclippedShadowElevation
import io.github.samolego.canta.ui.navigation.Screen
import org.jetbrains.compose.resources.stringResource

/**
 * In-window Liquid Glass popover menu anchored below the top-right action pill.
 * Uses ColorOS 17 three-wave Bezier gravity open/close motion, shared drag-highlight
 * mask, and live predictive-back dismissal.
 */
@Composable
fun MoreOptionsMenu(
    showMenu: Boolean,
    showBadgeInfoDialog: () -> Unit,
    navigateToPage: (route: String) -> Unit,
    onDismiss: () -> Unit,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
) {
    val transition = rememberCouiPopupTransition(visible = showMenu)

    PlatformPredictiveBackHandler(
        enabled = showMenu,
        onProgress = { progress, _ -> transition.onBackProgress(progress) },
        onCancel = { transition.onBackCancel() },
        onBack = onDismiss,
    )

    if (!transition.isMounted) return

    val effectiveAlpha = transition.effectiveAlpha
    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.toPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    val gravityPath = remember(menuSize, gapPx) {
        if (menuSize.height <= 0) {
            CouiBezierGravityPath.Zero
        } else {
            val anchorOffsetFromCenter = Offset(
                x = menuSize.width * (0.90f - 0.5f),
                y = -menuSize.height * 0.5f - gapPx,
            )
            buildCouiGravityPath(anchorOffsetFromCenter)
        }
    }

    if (!transition.passTouches) {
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 600.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(top = if (isLandscape) 56.dp else 64.dp, end = 12.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
        run {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
            val shape = RoundedCornerShape(if (isExpressive) 24.dp else 22.dp)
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

            if (isExpressive) {
                val shadowElev = rememberUnclippedShadowElevation(8.dp, effectiveAlpha)
                Surface(
                    modifier = Modifier
                        .width(210.dp)
                        .onSizeChanged { menuSize = it }
                        .liquidMenuDragTransform(
                            highlight = menuHighlight,
                            transition = transition,
                            gravityPath = gravityPath,
                            restTransformOrigin = TransformOrigin(0.90f, 0f),
                            dragEnabled = false,
                            animateContainerOnBack = true,
                        )
                        .alpha(effectiveAlpha),
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.30f),
                    ),
                    shadowElevation = shadowElev,
                ) {
                    Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                        GlassSlidingMenuList(
                            entries = menuEntries,
                            dividerColor = dividerColor,
                            interactionEnabled = transition.interactionEnabled,
                        )
                    }
                }
            } else {
                val menuLayerTransform = buildLiquidMenuLayerTransform(
                    highlight = menuHighlight,
                    transition = transition,
                    gravityPath = gravityPath,
                    restTransformOrigin = TransformOrigin(0.90f, 0f),
                    dragEnabled = true,
                    animateContainerOnBack = true,
                )
                Box(
                    modifier = Modifier
                        .width(210.dp)
                        .onSizeChanged { menuSize = it }
                        .then(if (transition.interactionEnabled) menuHighlight.gestureModifier else Modifier)
                        .then(if (backdrop == null) Modifier.graphicsLayer(menuLayerTransform) else Modifier)
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            shape = shape,
                            blurRadius = SaltGlassDefaults.RegularBlurRadius,
                            refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                            refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                            chromaticAberration = false,
                            surfaceAlpha = effectiveAlpha,
                            layerTransform = menuLayerTransform,
                        )
                        .clip(shape)
                        .then(menuHighlight.modifier)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    Box(modifier = if (backdrop == null) Modifier.alpha(effectiveAlpha) else Modifier) {
                        GlassSlidingMenuList(
                            entries = menuEntries,
                            dividerColor = dividerColor,
                            interactionEnabled = transition.interactionEnabled,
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
