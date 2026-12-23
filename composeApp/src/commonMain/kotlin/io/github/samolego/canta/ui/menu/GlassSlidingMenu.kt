package io.github.samolego.canta.ui.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.ui.component.LiquidInteractiveHighlight
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.liquidGlassSurface
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Shared responsive 2D elastic drag transform for Liquid Glass popover menus.
 * Keeps [LiquidInteractiveHighlight.gestureModifier] outside [graphicsLayer] so
 * card displacement never feeds back into pointer coordinates.
 */
internal fun Modifier.liquidMenuDragTransform(
    highlight: LiquidInteractiveHighlight,
    enterScale: Float,
    backProgress: Float,
    restTransformOrigin: TransformOrigin,
): Modifier = this
    .then(highlight.gestureModifier)
    .graphicsLayer {
        val offset = highlight.offset
        val p = highlight.pressProgress
        val maxOffset = 34.dp.toPx().coerceAtLeast(1f)
        val dragX = maxOffset * tanh(0.22f * offset.x / maxOffset)
        val dragY = maxOffset * tanh(0.22f * offset.y / maxOffset)
        val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
        val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))
        val stretchX = 0.022f * normX - 0.008f * normY
        val stretchY = 0.022f * normY - 0.008f * normX

        val baseScale = enterScale * (1f - 0.12f * backProgress)
        translationX = dragX
        translationY = dragY
        scaleX = baseScale * (1f + 0.018f * p + stretchX)
        scaleY = baseScale * (1f + 0.018f * p + stretchY)
        transformOrigin = if (enterScale < 0.999f || backProgress > 0.001f) {
            restTransformOrigin
        } else {
            TransformOrigin.Center
        }
    }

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

    val slideSpring = remember { spring<Float>(dampingRatio = 0.86f, stiffness = 1100f) }
    val alphaSpring = remember { spring<Float>(dampingRatio = 0.90f, stiffness = 900f) }
    val enterMarginPx = with(density) { 6.dp.toPx() }
    val exitMarginPx = with(density) { 14.dp.toPx() }

    fun hitTest(pos: Offset, boxSize: IntSize, count: Int, isCurrentlyInside: Boolean): Int? {
        if (count <= 0 || itemBounds.isEmpty()) return null
        val margin = if (isCurrentlyInside) exitMarginPx else enterMarginPx
        if (
            pos.x < -margin ||
            pos.x > boxSize.width + margin ||
            pos.y < -margin ||
            pos.y > boxSize.height + margin
        ) {
            return null
        }
        var nearestIdx: Int? = null
        var nearestDist = Float.MAX_VALUE
        for (i in 0 until count) {
            val bounds = itemBounds[i] ?: continue
            val top = bounds.first
            val bottom = top + bounds.second
            if (pos.y in top..bottom) return i
            val center = top + bounds.second * 0.5f
            val dist = abs(pos.y - center)
            if (dist < nearestDist) {
                nearestDist = dist
                nearestIdx = i
            }
        }
        return nearestIdx
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                val downPos = down.position
                val startIdx = hitTest(downPos, size, currentEntries.size, isCurrentlyInside = false)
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
                            change.consume()
                            if (finalIdx != null && finalIdx in currentEntries.indices) {
                                currentEntries[finalIdx].onActivate()
                            }
                            return@awaitEachGesture
                        }

                        val prevIdx = hoveredIndex
                        val nextIdx = hitTest(
                            change.position,
                            size,
                            currentEntries.size,
                            isCurrentlyInside = prevIdx != null,
                        )

                        if (nextIdx != prevIdx) {
                            hoveredIndex = nextIdx
                            if (nextIdx != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                itemBounds[nextIdx]?.let { (top, height) ->
                                    pillJob?.cancel()
                                    val shouldSnap = prevIdx == null && pillAlphaAnim.value < 0.08f
                                    pillJob = coroutineScope.launch {
                                        if (shouldSnap) {
                                            pillTopAnim.snapTo(top)
                                            pillHeightAnim.snapTo(height)
                                            pillAlphaAnim.animateTo(1f, alphaSpring)
                                        } else {
                                            launch { pillTopAnim.animateTo(top, slideSpring) }
                                            launch { pillHeightAnim.animateTo(height, slideSpring) }
                                            launch { pillAlphaAnim.animateTo(1f, alphaSpring) }
                                        }
                                    }
                                }
                            } else {
                                pillJob?.cancel()
                                pillJob = coroutineScope.launch {
                                    pillAlphaAnim.animateTo(0f, alphaSpring)
                                }
                            }
                        }

                        change.consume()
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
                        val pillScale = lerp(0.95f, 1f, pillAlphaAnim.value)
                        translationY = pillTopAnim.value
                        scaleX = pillScale
                        scaleY = pillScale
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

/**
 * Vertically scrollable menu list used in landscape FiltersMenu so tall popovers
 * stay fully reachable without clipping against the viewport edge.
 * Adds generous iOS-style rubber-band overscroll padding top & bottom (no text
 * stretching) and applies padding *after* [verticalScroll] for edge-to-edge motion.
 */
@Composable
fun GlassScrollableMenuList(
    entries: List<GlassSlidingMenuEntry>,
    modifier: Modifier = Modifier,
    dividerColor: Color = Color.Unspecified,
    verticalSpacing: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val resolvedDividerColor = if (dividerColor != Color.Unspecified) {
        dividerColor
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
    }

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val maxPullPx = with(density) { 160.dp.toPx() }
    val overscrollOffset = remember { Animatable(0f) }
    var rawPullPx by remember { mutableFloatStateOf(0f) }

    val bounceSpec = remember {
        spring<Float>(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
    }

    val overscrollConnection = remember(scope, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f || rawPullPx == 0f) {
                    return Offset.Zero
                }
                val sameDirection = (rawPullPx > 0f && available.y > 0f) || (rawPullPx < 0f && available.y < 0f)
                return if (sameDirection) {
                    rawPullPx += available.y * 0.85f
                    scope.launch { overscrollOffset.snapTo(maxPullPx * tanh(rawPullPx / maxPullPx)) }
                    Offset(0f, available.y)
                } else {
                    val consumedY = if (abs(available.y) >= abs(rawPullPx)) {
                        val back = -rawPullPx
                        rawPullPx = 0f
                        back
                    } else {
                        rawPullPx += available.y
                        available.y
                    }
                    scope.launch { overscrollOffset.snapTo(maxPullPx * tanh(rawPullPx / maxPullPx)) }
                    Offset(0f, consumedY)
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) {
                    return Offset.Zero
                }
                rawPullPx += available.y * 0.85f
                scope.launch { overscrollOffset.snapTo(maxPullPx * tanh(rawPullPx / maxPullPx)) }
                // Consume remaining overscroll to prevent native Android stretch distortion.
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawPullPx != 0f || overscrollOffset.value != 0f) {
                    rawPullPx = 0f
                    scope.launch { overscrollOffset.animateTo(0f, bounceSpec) }
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (abs(available.y) > 250f && rawPullPx == 0f && overscrollOffset.value == 0f) {
                    val impulse = (available.y * 0.04f).coerceIn(-maxPullPx * 0.45f, maxPullPx * 0.45f)
                    scope.launch {
                        overscrollOffset.animateTo(
                            targetValue = impulse,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                        )
                        overscrollOffset.animateTo(0f, bounceSpec)
                    }
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .nestedScroll(overscrollConnection),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = overscrollOffset.value }
                .verticalScroll(scrollState)
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            entries.forEach { entry ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = entry.onActivate),
                ) {
                    entry.content(false)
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

/**
 * In-window Liquid Glass popover menu anchored below an arbitrary root coordinate
 * (`anchorBottomEnd`), matching `MoreOptionsMenu` / `FiltersMenu` with elastic 2D drag,
 * vertical sliding highlight (clears selection when dragged outside), spring expansion, and predictive back.
 */
@Composable
fun LiquidGlassAnchoredMenu(
    visible: Boolean,
    anchorBottomEnd: Offset,
    onDismiss: () -> Unit,
    entries: List<GlassSlidingMenuEntry>,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    width: Dp = 196.dp,
) {
    var backProgress by remember { mutableFloatStateOf(0f) }

    PlatformPredictiveBackHandler(
        enabled = visible,
        onProgress = { progress, _ -> backProgress = progress },
        onCancel = { backProgress = 0f },
        onBack = {
            backProgress = 0f
            onDismiss()
        },
    )

    val menuProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium),
        label = "anchoredMenuProgress",
    )
    if (!visible && menuProgress <= 0.005f) return

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeHorizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val safeStartPx = with(density) { safeHorizontal.calculateStartPadding(layoutDirection).roundToPx() }
    val safeEndPx = with(density) { safeHorizontal.calculateEndPadding(layoutDirection).roundToPx() }
    val statusBarTopPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().roundToPx() }
    val navBottomPx = with(density) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val gapPx = with(density) { 4.dp.roundToPx() }
    val defaultWidthPx = with(density) { width.roundToPx() }

    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassTint = if (isDark) {
        Color(0xFF181818).copy(alpha = 0.48f)
    } else {
        Color(0xFFFCFCFC).copy(alpha = 0.42f)
    }
    val shape = RoundedCornerShape(22.dp)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
    val effectiveAlpha = (menuProgress * (1f - 0.45f * backProgress)).fastCoerceIn(0f, 1f)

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
            .fillMaxSize()
            .onSizeChanged { rootSize = it },
    ) {
        if (visible) {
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
                .offset {
                    val menuW = if (menuSize.width > 0) menuSize.width else defaultWidthPx
                    val menuH = menuSize.height
                    val minX = safeStartPx + marginPx
                    val maxX = (rootSize.width - menuW - safeEndPx - marginPx).coerceAtLeast(minX)
                    val topMarginPx = statusBarTopPx + marginPx
                    val bottomMarginPx = navBottomPx + marginPx
                    val maxY = (rootSize.height - menuH - bottomMarginPx).coerceAtLeast(topMarginPx)
                    val x = (anchorBottomEnd.x.roundToInt() - menuW).coerceIn(minX, maxX)
                    val y = (anchorBottomEnd.y.roundToInt() + gapPx).coerceIn(topMarginPx, maxY)
                    IntOffset(x, y)
                }
                .width(width)
                .onSizeChanged { menuSize = it }
                .liquidMenuDragTransform(
                    highlight = menuHighlight,
                    enterScale = lerp(0.76f, 1f, menuProgress),
                    backProgress = backProgress,
                    restTransformOrigin = TransformOrigin(0.92f, 0f),
                )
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
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            Box(modifier = Modifier.alpha(effectiveAlpha)) {
                GlassSlidingMenuList(
                    entries = entries,
                    dividerColor = dividerColor,
                )
            }
        }
    }
}

/**
 * Standard menu row for [LiquidGlassAnchoredMenu] with subtle hover scale and
 * optional destructive error styling or trailing checkmark icon.
 */
@Composable
fun GlassMenuActionRow(
    icon: ImageVector?,
    label: String,
    isHovered: Boolean,
    isDestructive: Boolean = false,
    trailingIcon: ImageVector? = null,
) {
    val itemScale by animateFloatAsState(
        targetValue = if (isHovered) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 850f),
        label = "anchoredMenuItemHoverScale",
    )
    val accentColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val textColor = when {
        isDestructive -> MaterialTheme.colorScheme.error
        isHovered -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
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
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isHovered) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            modifier = Modifier.weight(1f),
        )
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
