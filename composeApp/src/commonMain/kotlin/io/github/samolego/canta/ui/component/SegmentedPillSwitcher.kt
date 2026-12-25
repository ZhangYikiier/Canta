package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Shared dual-style pill segmented switcher:
 * - **Liquid Glass**: solid pure-white (dark `#48484A`) sliding capsule on a neutral
 *   recessed track with tap + horizontal drag, spring physics, and haptic feedback.
 * - **Material 3 Expressive**: tonal pill indicator with expressive spring motion.
 */
@Composable
fun SegmentedPillSwitcher(
    selectedIndex: Int,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    isExpressive: Boolean = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
) {
    if (labels.isEmpty()) return
    val tabsCount = labels.size
    val maxIndex = (tabsCount - 1).coerceAtLeast(1)
    val clampedSelected = selectedIndex.fastCoerceIn(0, tabsCount - 1)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    if (!isExpressive) {
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val scope = rememberCoroutineScope()
        val innerPadPx = with(density) { 3.dp.toPx() }
        val tapSlopPx = with(density) { 10.dp.toPx() }
        val settleSpring = remember { spring<Float>(dampingRatio = 0.82f, stiffness = 520f) }

        val activeTextColor = if (isDark) Color.White else Color.Black
        val inactiveTextColor = if (isDark) Color(0xFF98989F) else Color(0xFF6C6C70)
        val trackColor = Color(0xFF787880).copy(alpha = if (isDark) 0.24f else 0.12f)
        val trackBorderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f)
        val pillColor = if (isDark) Color(0xFF48484A) else Color.White
        val pillBorderColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.05f)

        val position = remember { Animatable(clampedSelected.toFloat()) }
        var committedIndex by remember { mutableIntStateOf(clampedSelected) }
        var lastHapticSlot by remember { mutableIntStateOf(clampedSelected) }
        var tabWidthPx by remember { mutableFloatStateOf(1f) }
        val currentOnSelect by rememberUpdatedState(onSelect)

        fun fingerToSlot(x: Float): Float {
            val raw = (x - innerPadPx) / tabWidthPx.coerceAtLeast(1f) - 0.5f
            val mapped = if (isLtr) raw else (tabsCount - 1) - raw
            return mapped.fastCoerceIn(0f, maxIndex.toFloat())
        }

        LaunchedEffect(clampedSelected) {
            if (clampedSelected != committedIndex) {
                committedIndex = clampedSelected
                lastHapticSlot = clampedSelected
                position.animateTo(clampedSelected.toFloat(), settleSpring)
            }
        }

        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(CAPSULE_SHAPE)
                .background(trackColor)
                .border(0.75.dp, trackBorderColor, CAPSULE_SHAPE)
                .pointerInput(isLtr, tabsCount) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startX = down.position.x
                        var hasDragged = false
                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            pointerId = change.id
                            if (!change.pressed) break
                            if (!hasDragged && abs(change.position.x - startX) > tapSlopPx) {
                                hasDragged = true
                            }
                            if (hasDragged) {
                                change.consume()
                                val slot = fingerToSlot(change.position.x)
                                val rounded = slot.fastRoundToInt()
                                if (rounded != lastHapticSlot) {
                                    lastHapticSlot = rounded
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    position.snapTo(slot)
                                }
                            }
                        }
                        val targetIndex = if (!hasDragged) {
                            val raw = if (isLtr) {
                                (startX - innerPadPx) / tabWidthPx.coerceAtLeast(1f)
                            } else {
                                tabsCount - (startX - innerPadPx) / tabWidthPx.coerceAtLeast(1f)
                            }
                            raw.toInt().fastCoerceIn(0, tabsCount - 1)
                        } else {
                            position.value.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                        }
                        if (!hasDragged && targetIndex != committedIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        committedIndex = targetIndex
                        lastHapticSlot = targetIndex
                        scope.launch { position.animateTo(targetIndex.toFloat(), settleSpring) }
                        currentOnSelect(targetIndex)
                    }
                }
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val computedTabWidthPx = (maxWidthPx / tabsCount).coerceAtLeast(1f)
            val tabWidthDp = with(density) { computedTabWidthPx.toDp() }
            tabWidthPx = computedTabWidthPx

            val indicatorX = if (isLtr) {
                position.value * computedTabWidthPx
            } else {
                (tabsCount - 1 - position.value) * computedTabWidthPx
            }

            Surface(
                modifier = Modifier
                    .width(tabWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer { translationX = indicatorX },
                shape = CAPSULE_SHAPE,
                color = pillColor,
                border = BorderStroke(0.5.dp, pillBorderColor),
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 1.dp else 2.dp,
            ) {}

            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                labels.forEachIndexed { index, label ->
                    val activeWeight = (1f - abs(position.value - index)).fastCoerceIn(0f, 1f)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (activeWeight >= 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                            color = lerpColor(inactiveTextColor, activeTextColor, activeWeight),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        return
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val indicatorColor = MaterialTheme.colorScheme.secondaryContainer
    val activeTextColor = MaterialTheme.colorScheme.onSecondaryContainer
    val inactiveTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CAPSULE_SHAPE)
            .background(trackColor)
            .padding(3.dp),
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val tabWidthPx = totalWidthPx / tabsCount
        val tabWidthDp = with(density) { tabWidthPx.toDp() }
        val indicatorProgress by animateFloatAsState(
            targetValue = clampedSelected.toFloat(),
            animationSpec = ExpressiveMotion.SpatialSpring,
            label = "segmentedPillIndicator",
        )

        Box(
            modifier = Modifier
                .width(tabWidthDp)
                .fillMaxHeight()
                .graphicsLayer { translationX = indicatorProgress * tabWidthPx }
                .clip(CAPSULE_SHAPE)
                .background(indicatorColor),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                val isSelected = clampedSelected == index
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) activeTextColor else inactiveTextColor,
                    animationSpec = tween(durationMillis = 160),
                    label = "segmentedPillTextColor",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CAPSULE_SHAPE)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (index != clampedSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
