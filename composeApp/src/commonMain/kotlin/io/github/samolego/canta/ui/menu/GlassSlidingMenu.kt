package io.github.samolego.canta.ui.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Entry rendered inside [GlassSlidingMenuList], supporting both instant taps and
 * vertical press-and-slide selection with a spring-animated floating highlight pill.
 */
data class GlassSlidingMenuEntry(
    val key: String,
    val onActivate: () -> Unit,
    val showDividerBelow: Boolean = false,
    val content: @Composable (isHovered: Boolean) -> Unit,
)

/**
 * Reusable popup menu container providing iOS / ColorOS–style vertical finger-sliding
 * highlight selection with haptic feedback and a smooth spring highlight pill.
 */
@Composable
fun GlassSlidingMenuList(
    entries: List<GlassSlidingMenuEntry>,
    modifier: Modifier = Modifier,
    verticalSpacing: Dp = 0.dp,
    dividerColor: Color = Color.Unspecified,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val currentEntries by rememberUpdatedState(entries)

    val itemBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var hoveredIndex by remember { mutableStateOf<Int?>(null) }

    val pillTopAnim = remember { Animatable(0f) }
    val pillHeightAnim = remember { Animatable(0f) }
    val pillAlphaAnim = remember { Animatable(0f) }
    var pillJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(entries.size) {
        val staleKeys = itemBounds.keys.filter { it >= entries.size }
        staleKeys.forEach { itemBounds.remove(it) }
        if (hoveredIndex != null && (hoveredIndex ?: 0) >= entries.size) {
            hoveredIndex = null
            pillAlphaAnim.animateTo(0f, spring(0.90f, 600f))
        }
    }

    val pillShape = RoundedCornerShape(14.dp)
    val pillFillColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.14f)
    val pillBorderColor = Color.White.copy(alpha = if (isDark) 0.18f else 0.65f)
    val resolvedDividerColor = if (dividerColor != Color.Unspecified) {
        dividerColor
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
    }

    val slideSpring = remember { spring<Float>(dampingRatio = 0.82f, stiffness = 540f) }
    val alphaSpring = remember { spring<Float>(dampingRatio = 0.90f, stiffness = 600f) }

    fun hitTest(y: Float, count: Int): Int? {
        for (i in 0 until count) {
            val bounds = itemBounds[i] ?: continue
            val top = bounds.first
            val bottom = top + bounds.second
            if (y in top..bottom) return i
        }
        return null
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val downPos = down.position
                val startIdx = hitTest(downPos.y, currentEntries.size)
                hoveredIndex = startIdx

                if (startIdx != null) {
                    itemBounds[startIdx]?.let { (top, height) ->
                        pillJob?.cancel()
                        pillJob = coroutineScope.launch {
                            pillTopAnim.snapTo(top)
                            pillHeightAnim.snapTo(height)
                            pillAlphaAnim.animateTo(1f, alphaSpring)
                        }
                    }
                }

                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            val finalIdx = hoveredIndex
                            hoveredIndex = null
                            pillJob?.cancel()
                            pillJob = coroutineScope.launch {
                                pillAlphaAnim.animateTo(0f, alphaSpring)
                            }
                            if (finalIdx != null && finalIdx in currentEntries.indices) {
                                change.consume()
                                currentEntries[finalIdx].onActivate()
                            }
                            return@awaitEachGesture
                        }

                        val inHorizontalBounds = change.position.x in -24f..(size.width + 24f)
                        val nextIdx = if (inHorizontalBounds) {
                            hitTest(change.position.y, currentEntries.size)
                        } else {
                            null
                        }

                        if (nextIdx != hoveredIndex) {
                            hoveredIndex = nextIdx
                            if (nextIdx != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                itemBounds[nextIdx]?.let { (top, height) ->
                                    pillJob?.cancel()
                                    pillJob = coroutineScope.launch {
                                        launch { pillTopAnim.animateTo(top, slideSpring) }
                                        launch { pillHeightAnim.animateTo(height, slideSpring) }
                                        launch { pillAlphaAnim.animateTo(1f, alphaSpring) }
                                    }
                                }
                            } else {
                                pillJob?.cancel()
                                pillJob = coroutineScope.launch {
                                    pillAlphaAnim.animateTo(0f, alphaSpring)
                                }
                            }
                        }

                        val dx = abs(change.position.x - downPos.x)
                        val dy = abs(change.position.y - downPos.y)
                        if (dx > 4f || dy > 4f) {
                            change.consume()
                        }
                    }
                    hoveredIndex = null
                    pillJob?.cancel()
                    pillJob = coroutineScope.launch {
                        pillAlphaAnim.animateTo(0f, alphaSpring)
                    }
                } catch (_: Exception) {
                    hoveredIndex = null
                    pillJob?.cancel()
                    pillJob = coroutineScope.launch {
                        pillAlphaAnim.animateTo(0f, alphaSpring)
                    }
                }
            }
        },
    ) {
        // Sliding rounded highlight pill underneath hovered item.
        if (pillHeightAnim.value > 0f || pillAlphaAnim.value > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(with(density) { pillHeightAnim.value.coerceAtLeast(0f).toDp() })
                    .graphicsLayer {
                        translationY = pillTopAnim.value
                        alpha = pillAlphaAnim.value
                    }
                    .background(pillFillColor, pillShape)
                    .border(0.75.dp, pillBorderColor, pillShape),
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            entries.forEachIndexed { index, entry ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            itemBounds[index] = coords.positionInParent().y to coords.size.height.toFloat()
                        },
                ) {
                    entry.content(hoveredIndex == index)
                }
                if (entry.showDividerBelow) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        thickness = 0.5.dp,
                        color = resolvedDividerColor,
                    )
                }
            }
        }
    }
}
