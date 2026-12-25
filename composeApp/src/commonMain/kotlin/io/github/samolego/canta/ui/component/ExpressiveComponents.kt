package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import io.github.samolego.canta.ui.AppsType
import org.jetbrains.compose.resources.stringResource

/** Shared physics-based springs inspired by Material 3 Expressive motion tokens. */
object ExpressiveMotion {
    val SpatialSpring = spring<Float>(dampingRatio = 0.64f, stiffness = 420f)
    val SpatialDpSpring = spring<Dp>(dampingRatio = 0.66f, stiffness = 420f)
    val EffectsSpring = spring<Float>(dampingRatio = 0.90f, stiffness = 600f)
}

/**
 * Suppresses HWUI drop shadows while a layer is semi-transparent so the offscreen
 * alpha buffer never clips rounded-corner shadows into hard rectangular boxes.
 */
@Composable
internal fun rememberUnclippedShadowElevation(
    targetElevation: Dp,
    alpha: Float,
): Dp {
    val canDrawShadow = alpha >= 0.995f
    val animated by animateDpAsState(
        targetValue = if (canDrawShadow) targetElevation else 0.dp,
        animationSpec = tween(durationMillis = if (canDrawShadow) 120 else 0),
        label = "unclippedShadowElevation",
    )
    return if (canDrawShadow) animated else 0.dp
}

/** An item inside an [ExpressiveConnectedButtonGroup]. */
data class ExpressiveConnectedAction(
    val icon: ImageVector,
    val contentDescription: String,
    val active: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Material 3 Expressive floating capsule bottom navigation bar.
 * Features a solid elevated tonal container, bouncy spring sliding active pill,
 * and tap-or-drag tab switching.
 */
@Composable
fun ExpressiveBottomNavBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = AppsType.entries
    val tabsCount = tabs.size
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerShape = RoundedCornerShape(32.dp)
    val pad = 5.dp
    val density = LocalDensity.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .height(64.dp),
        shape = containerShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            0.75.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.30f),
        ),
        shadowElevation = if (isDark) 4.dp else 6.dp,
        tonalElevation = 3.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentAlignment = Alignment.CenterStart,
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val slotWidthPx = totalWidthPx / tabsCount
            val slotWidthDp = with(density) { slotWidthPx.toDp() }
            val haptic = LocalHapticFeedback.current
            var dragSlot by remember { mutableFloatStateOf(-1f) }
            val indicatorTarget = if (dragSlot >= 0f) dragSlot else selectedIndex.toFloat()
            val indicatorPosition by animateFloatAsState(
                targetValue = indicatorTarget,
                animationSpec = if (dragSlot >= 0f) spring(dampingRatio = 0.85f, stiffness = 900f) else ExpressiveMotion.SpatialSpring,
                label = "expressiveBottomNavIndicator",
            )

            // Sliding vibrant active indicator capsule.
            Box(
                modifier = Modifier
                    .width(slotWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = indicatorPosition * slotWidthPx
                    }
                    .clip(CAPSULE_SHAPE)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tabsCount, slotWidthPx) {
                        var lastHapticSlot = -1
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val slot = (offset.x / slotWidthPx - 0.5f).coerceIn(0f, (tabsCount - 1).toFloat())
                                dragSlot = slot
                                lastHapticSlot = slot.fastRoundToInt()
                            },
                            onDragEnd = {
                                if (dragSlot >= 0f) {
                                    onSelect(dragSlot.fastRoundToInt().coerceIn(0, tabsCount - 1))
                                }
                                dragSlot = -1f
                                lastHapticSlot = -1
                            },
                            onDragCancel = {
                                dragSlot = -1f
                                lastHapticSlot = -1
                            },
                        ) { change, _ ->
                            change.consume()
                            val slot = (change.position.x / slotWidthPx - 0.5f).coerceIn(0f, (tabsCount - 1).toFloat())
                            dragSlot = slot
                            val rounded = slot.fastRoundToInt()
                            if (rounded != lastHapticSlot) {
                                lastHapticSlot = rounded
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val activeIdx = if (dragSlot >= 0f) dragSlot.fastRoundToInt() else selectedIndex
                    val isSelected = index == activeIdx
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 160),
                        label = "expressiveBottomTabColor",
                    )
                    val bounceScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1f,
                        animationSpec = ExpressiveMotion.SpatialSpring,
                        label = "expressiveBottomTabScale",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CAPSULE_SHAPE)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (index != selectedIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(index)
                                    }
                                },
                            )
                            .graphicsLayer {
                                scaleX = bounceScale
                                scaleY = bounceScale
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(tab.label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Material 3 Expressive floating vertical navigation rail for landscape screens.
 */
@Composable
fun ExpressiveVerticalNavRail(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = AppsType.entries
    val tabsCount = tabs.size
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerShape = RoundedCornerShape(36.dp)
    val pad = 5.dp
    val density = LocalDensity.current

    Surface(
        modifier = modifier
            .width(76.dp)
            .height(232.dp),
        shape = containerShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            0.75.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.30f),
        ),
        shadowElevation = if (isDark) 4.dp else 6.dp,
        tonalElevation = 3.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentAlignment = Alignment.TopCenter,
        ) {
            val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val slotHeightPx = totalHeightPx / tabsCount
            val slotHeightDp = with(density) { slotHeightPx.toDp() }
            val haptic = LocalHapticFeedback.current
            var dragSlot by remember { mutableFloatStateOf(-1f) }
            val indicatorTarget = if (dragSlot >= 0f) dragSlot else selectedIndex.toFloat()
            val indicatorPosition by animateFloatAsState(
                targetValue = indicatorTarget,
                animationSpec = if (dragSlot >= 0f) spring(dampingRatio = 0.85f, stiffness = 900f) else ExpressiveMotion.SpatialSpring,
                label = "expressiveRailIndicator",
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(slotHeightDp)
                    .graphicsLayer {
                        translationY = indicatorPosition * slotHeightPx
                    }
                    .clip(CAPSULE_SHAPE)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tabsCount, slotHeightPx) {
                        var lastHapticSlot = -1
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                val slot = (offset.y / slotHeightPx - 0.5f).coerceIn(0f, (tabsCount - 1).toFloat())
                                dragSlot = slot
                                lastHapticSlot = slot.fastRoundToInt()
                            },
                            onDragEnd = {
                                if (dragSlot >= 0f) {
                                    onSelect(dragSlot.fastRoundToInt().coerceIn(0, tabsCount - 1))
                                }
                                dragSlot = -1f
                                lastHapticSlot = -1
                            },
                            onDragCancel = {
                                dragSlot = -1f
                                lastHapticSlot = -1
                            },
                        ) { change, _ ->
                            change.consume()
                            val slot = (change.position.y / slotHeightPx - 0.5f).coerceIn(0f, (tabsCount - 1).toFloat())
                            dragSlot = slot
                            val rounded = slot.fastRoundToInt()
                            if (rounded != lastHapticSlot) {
                                lastHapticSlot = rounded
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val activeIdx = if (dragSlot >= 0f) dragSlot.fastRoundToInt() else selectedIndex
                    val isSelected = index == activeIdx
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 160),
                        label = "expressiveRailTabColor",
                    )
                    val bounceScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1f,
                        animationSpec = ExpressiveMotion.SpatialSpring,
                        label = "expressiveRailTabScale",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(CAPSULE_SHAPE)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (index != selectedIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(index)
                                    }
                                },
                            )
                            .graphicsLayer {
                                scaleX = bounceScale
                                scaleY = bounceScale
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(tab.label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Material 3 Expressive connected button group with outer full-round ends and
 * inner corners that morph organically on press or active selection.
 */
@Composable
fun ExpressiveConnectedButtonGroup(
    items: List<ExpressiveConnectedAction>,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    itemWidth: Dp = 46.dp,
    shadowAlpha: Float = 1f,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val outerCorner = height / 2
    val itemShadow = rememberUnclippedShadowElevation(
        targetElevation = if (isDark) 2.dp else 3.dp,
        alpha = shadowAlpha,
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, action ->
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val innerCorner by animateDpAsState(
                targetValue = if (action.active || pressed) 16.dp else 6.dp,
                animationSpec = ExpressiveMotion.SpatialDpSpring,
                label = "connectedCorner",
            )
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.94f else 1f,
                animationSpec = ExpressiveMotion.SpatialSpring,
                label = "connectedScale",
            )
            val shape = RoundedCornerShape(
                topStart = if (index == 0) outerCorner else innerCorner,
                bottomStart = if (index == 0) outerCorner else innerCorner,
                topEnd = if (index == items.lastIndex) outerCorner else innerCorner,
                bottomEnd = if (index == items.lastIndex) outerCorner else innerCorner,
            )
            val bgColor by animateColorAsState(
                targetValue = when {
                    action.active -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = tween(durationMillis = 160),
                label = "connectedBg",
            )
            val fgColor by animateColorAsState(
                targetValue = when {
                    action.active -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                },
                animationSpec = tween(durationMillis = 160),
                label = "connectedFg",
            )
            Surface(
                modifier = Modifier
                    .width(itemWidth)
                    .height(height)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                shape = shape,
                color = bgColor,
                border = if (action.active) {
                    null
                } else {
                    BorderStroke(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.28f),
                    )
                },
                shadowElevation = itemShadow,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = action.onClick,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = action.contentDescription,
                        tint = fgColor,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}
