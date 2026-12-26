package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.tanh

/** Shared pill capsule shape reused across Liquid Glass bars, buttons and badges. */
internal val CAPSULE_SHAPE = RoundedCornerShape(percent = 50)

/** Adds horizontal display-cutout / safe-drawing padding so landscape content clears camera cutouts. */
@Composable
internal fun Modifier.horizontalSafeDrawingPadding(): Modifier =
    this.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))

/** Provides the active screen's captured layer so in-window menus and dialogs can render real Liquid Glass. */
val LocalLiquidBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * SaltUI `GlassEffect.Regular` optical parameters shared across Liquid Glass surfaces
 * so navigation bars, action pills, menus, and dialogs share one crisp standard glass look.
 */
internal object SaltGlassDefaults {
    val RegularBlurRadius: Dp = 2.5.dp
    val RegularRefractionHeight: Dp = 10.dp
    val RegularRefractionAmount: Dp = 18.dp
    val DialogBlurRadius: Dp = 3.5.dp

    // Pure achromatic iOS 26 / SaltUI Regular glass tints
    val RegularLightTint: Color = Color(0x75FFFFFF)
    val RegularDarkTint: Color = Color(0x47666666)

    // Readable modal dialog glass matching pure neutral grays
    val DialogLightTint: Color = Color(0xB8FFFFFF)
    val DialogDarkTint: Color = Color(0x99262628)

    // SaltUI regularSurface rimHighlight intensities
    const val RimHighlightLight: Float = 0.70f
    const val RimHighlightDark: Float = 0.25f
}

/**
 * Applies a crisp, optically refractive Liquid Glass surface matching SaltUI's
 * standard `GlassEffect.Regular` look via `io.github.kyant0:backdrop`.
 * Pass motion transforms via [layerTransform] so `drawBackdrop`'s inverse sampling
 * keeps the refracted background 100% stationary during predictive back or drag.
 */
@Composable
fun Modifier.liquidGlassSurface(
    backdrop: Backdrop?,
    shape: CornerBasedShape = RoundedCornerShape(percent = 50),
    blurRadius: Dp = SaltGlassDefaults.RegularBlurRadius,
    refractionHeight: Dp = SaltGlassDefaults.RegularRefractionHeight,
    refractionAmount: Dp = SaltGlassDefaults.RegularRefractionAmount,
    tint: Color = Color.Unspecified,
    chromaticAberration: Boolean = false,
    surfaceAlpha: Float = 1f,
    shadowRadius: Dp = 18.dp,
    shadowOffsetY: Dp = 5.dp,
    shadowAlphaScale: Float = 1f,
    layerScale: Float = 1f,
    layerTransform: (GraphicsLayerScope.() -> Unit)? = null,
): Modifier {
    if (backdrop == null || LocalReducedBlur.current) {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val clampedAlpha = surfaceAlpha.fastCoerceIn(0f, 1f)
        val fallbackFill = if (tint.isSpecified) {
            tint.copy(alpha = (tint.alpha * 1.15f).coerceAtMost(0.95f) * clampedAlpha)
        } else if (isDark) {
            Color(0xEB262628).copy(alpha = 0.92f * clampedAlpha)
        } else {
            Color(0xF0FFFFFF).copy(alpha = 0.94f * clampedAlpha)
        }
        val fallbackBorder = MaterialTheme.colorScheme.outlineVariant.copy(
            alpha = (if (isDark) 0.30f else 0.42f) * clampedAlpha,
        )
        return this
            .background(fallbackFill, shape)
            .border(0.75.dp, fallbackBorder, shape)
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val clampedAlpha = surfaceAlpha.fastCoerceIn(0f, 1f)
    val defaultGlassTint = if (isDark) {
        SaltGlassDefaults.RegularDarkTint
    } else {
        SaltGlassDefaults.RegularLightTint
    }
    val resolvedTint = (if (tint.isSpecified) tint else defaultGlassTint).let {
        it.copy(alpha = it.alpha * clampedAlpha)
    }
    val shadowAllowed = clampedAlpha >= 0.995f
    val smoothShadowAlpha by animateFloatAsState(
        targetValue = if (shadowAllowed) 1f else 0f,
        animationSpec = tween(durationMillis = if (shadowAllowed) 120 else 0),
        label = "liquidGlassShadowAlpha",
    )
    val effectiveShadowAlpha = if (shadowAllowed) smoothShadowAlpha else 0f

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (clampedAlpha > 0.01f) {
                vibrancy()
                if (blurRadius > 0.dp) {
                    blur(blurRadius.toPx() * clampedAlpha)
                }
                lens(
                    refractionHeight = refractionHeight.toPx() * clampedAlpha,
                    refractionAmount = refractionAmount.toPx() * clampedAlpha,
                    depthEffect = true,
                    chromaticAberration = chromaticAberration,
                )
            }
        },
        highlight = {
            val rimAlpha = if (isDark) SaltGlassDefaults.RimHighlightDark else SaltGlassDefaults.RimHighlightLight
            Highlight.Default.copy(alpha = rimAlpha * clampedAlpha)
        },
        shadow = {
            if (shadowAllowed && effectiveShadowAlpha > 0.005f) {
                Shadow(
                    radius = shadowRadius,
                    offset = DpOffset(0.dp, shadowOffsetY),
                    color = Color.Black.copy(alpha = (if (isDark) 0.30f else 0.10f) * shadowAlphaScale * effectiveShadowAlpha),
                )
            } else {
                null
            }
        },
        innerShadow = {
            InnerShadow(
                radius = 6.dp,
                offset = DpOffset(0.dp, 1.dp),
                color = Color.White.copy(alpha = (if (isDark) 0.10f else 0.35f) * clampedAlpha),
                alpha = 0.7f * clampedAlpha,
            )
        },
        layerBlock = if (!shadowAllowed || layerScale != 1f || layerTransform != null) {
            {
                layerTransform?.invoke(this)
                if (layerScale != 1f) {
                    scaleX *= layerScale
                    scaleY *= layerScale
                }
                if (!shadowAllowed) {
                    alpha = clampedAlpha
                }
            }
        } else {
            null
        },
        onDrawSurface = {
            drawRect(resolvedTint)
        },
    )
}

/**
 * iOS 26–style draggable Liquid Glass bottom capsule navigation bar.
 * Tap any tab or press-and-drag the refractive glass droplet lens smoothly between tabs.
 */
@Composable
fun LiquidBottomNavBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tabs = AppsType.entries
    val tabsCount = tabs.size
    val capsuleShape = CAPSULE_SHAPE
    val accentColor = MaterialTheme.colorScheme.primary
    val containerColor = if (isDark) {
        SaltGlassDefaults.RegularDarkTint
    } else {
        SaltGlassDefaults.RegularLightTint
    }
    val inactiveIndicatorColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    val isReducedBlur = LocalReducedBlur.current
    val useGlass = backdrop != null && !isReducedBlur
    val tabsBackdrop = if (useGlass) rememberLayerBackdrop() else null
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val innerPadPx = with(density) { 4.dp.toPx() }
    val tapSlopPx = with(density) { 12.dp.toPx() }

    var committedIndex by remember { mutableIntStateOf(selectedIndex) }
    var lastHapticSlot by remember { mutableIntStateOf(selectedIndex) }
    var tabWidthPx by remember { mutableIntStateOf(1) }
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    val overPullX = remember { Animatable(0f) }
    var overPullJob by remember { mutableStateOf<Job?>(null) }
    val currentOnSelect by rememberUpdatedState(onSelect)

    fun fingerToSlot(x: Float): Float {
        val raw = (x - innerPadPx) / tabWidthPx.toFloat() - 0.5f
        val mapped = if (isLtr) raw else (tabsCount - 1) - raw
        return mapped.fastCoerceIn(0f, (tabsCount - 1).toFloat())
    }

    val barDrag = remember(animationScope, tabsCount, isLtr) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..(tabsCount - 1).toFloat(),
            initialScale = 1f,
            pressedScaleX = 78f / 56f,
            pressedScaleY = 78f / 56f,
            onDragStarted = { pos ->
                overPullJob?.cancel()
                overPullJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    overPullX.snapTo(0f)
                }
                val target = fingerToSlot(pos.x)
                val startSlot = target.fastRoundToInt()
                if (startSlot != lastHapticSlot) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    lastHapticSlot = startSlot
                }
                if (startSlot != committedIndex) {
                    animateToValue(target)
                }
            },
            onDrag = { _, pos, _ ->
                val rawOver = when {
                    pos.x < 0f -> pos.x
                    pos.x > barWidthPx -> pos.x - barWidthPx
                    else -> 0f
                }
                overPullJob?.cancel()
                overPullJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    overPullX.snapTo(rawOver)
                }
                val slot = fingerToSlot(pos.x)
                val rounded = slot.fastRoundToInt()
                if (rounded != lastHapticSlot) {
                    lastHapticSlot = rounded
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                updateValue(slot)
            },
            onDragStopped = { totalDrag, tapPosition ->
                overPullJob?.cancel()
                overPullJob = animationScope.launch {
                    overPullX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f))
                }
                val isTap = abs(totalDrag.x) < tapSlopPx
                val targetIndex = if (isTap) {
                    val raw = if (isLtr) {
                        (tapPosition.x - innerPadPx) / tabWidthPx.toFloat()
                    } else {
                        tabsCount - (tapPosition.x - innerPadPx) / tabWidthPx.toFloat()
                    }
                    raw.toInt().fastCoerceIn(0, tabsCount - 1)
                } else {
                    targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                }
                if (isTap && targetIndex != committedIndex) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                committedIndex = targetIndex
                lastHapticSlot = targetIndex
                animateToValue(targetIndex.toFloat())
                currentOnSelect(targetIndex)
            },
        )
    }

    val interactiveHighlight = remember(animationScope, barDrag) {
        LiquidInteractiveHighlight(
            animationScope = animationScope,
            position = { size, _ ->
                val x = if (isLtr) {
                    innerPadPx + (barDrag.value + 0.5f) * tabWidthPx
                } else {
                    size.width - innerPadPx - (barDrag.value + 0.5f) * tabWidthPx
                }
                Offset(x, size.height / 2f)
            },
        )
    }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex != committedIndex) {
            committedIndex = selectedIndex
            lastHapticSlot = selectedIndex
            barDrag.animateToValue(selectedIndex.toFloat(), withPressPulse = true)
        }
    }

    val horizontalExpansionPx = with(density) { 34.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .height(64.dp)
            .then(interactiveHighlight.gestureModifier)
            .graphicsLayer {
                val offset = interactiveHighlight.offset
                val maxOffset = size.minDimension.coerceAtLeast(1f)
                val maxLean = 6.dp.toPx()
                val normSlot = if (tabsCount > 1) (barDrag.value / (tabsCount - 1).toFloat()) * 2f - 1f else 0f
                val mappedSlot = if (isLtr) normSlot else -normSlot
                translationX = mappedSlot * barDrag.pressProgress * maxLean +
                    4.dp.toPx() * tanh(overPullX.value / 48.dp.toPx())
                translationY = maxOffset * tanh(0.06f * offset.y / maxOffset)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat()
        barWidthPx = maxWidthPx.coerceAtLeast(1f)
        val computedTabWidthPx = ((maxWidthPx - innerPadPx * 2f) / tabsCount).coerceAtLeast(1f)
        val tabWidthDp = with(density) { computedTabWidthPx.toDp() }
        tabWidthPx = computedTabWidthPx.toInt().coerceAtLeast(1)
        barDrag.pressedScaleX = 1f + (horizontalExpansionPx / computedTabWidthPx).fastCoerceIn(0.16f, 0.42f)
        barDrag.pressedScaleY = 78f / 56f

        // Layer 1: Clear refractive glass track holding the base tab items (blur/lens/colors unchanged).
        Row(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null && !LocalReducedBlur.current) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { capsuleShape },
                            effects = {
                                vibrancy()
                                blur(SaltGlassDefaults.RegularBlurRadius.toPx())
                                lens(
                                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight.toPx(),
                                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount.toPx(),
                                    depthEffect = true,
                                    chromaticAberration = false,
                                )
                            },
                            highlight = {
                                Highlight.Default.copy(
                                    alpha = if (isDark) SaltGlassDefaults.RimHighlightDark else SaltGlassDefaults.RimHighlightLight,
                                )
                            },
                            shadow = {
                                Shadow(
                                    radius = 18.dp,
                                    offset = DpOffset(0.dp, 6.dp),
                                    color = Color.Black.copy(alpha = if (isDark) 0.30f else 0.12f),
                                )
                            },
                            innerShadow = {
                                InnerShadow(
                                    radius = 6.dp,
                                    offset = DpOffset(0.dp, 1.dp),
                                    color = Color.White.copy(alpha = if (isDark) 0.12f else 0.40f),
                                    alpha = 0.7f,
                                )
                            },
                            onDrawSurface = { drawRect(containerColor) },
                        )
                    } else {
                        val fallbackFill = if (isDark) Color(0xEB262628) else Color(0xF0FFFFFF)
                        val fallbackBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.42f)
                        Modifier
                            .shadow(
                                elevation = if (isDark) 6.dp else 4.dp,
                                shape = capsuleShape,
                                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.12f),
                                spotColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.12f),
                            )
                            .background(fallbackFill, capsuleShape)
                            .border(0.75.dp, fallbackBorder, capsuleShape)
                    }
                )
                .clip(capsuleShape)
                .then(interactiveHighlight.modifier)
                .then(barDrag.modifier)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val contentColor = MaterialTheme.colorScheme.onSurface
                val activeWeight = (1f - abs(barDrag.value - index) / 0.65f).fastCoerceIn(0f, 1f)
                val itemColor = lerpColor(contentColor.copy(alpha = 0.78f), accentColor, activeWeight)
                val isVisuallySelected = barDrag.value.fastRoundToInt() == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(capsuleShape),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = itemColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(tab.label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isVisuallySelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = itemColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        val dropletProgress = barDrag.pressProgress
        val isDropletActive = useGlass && tabsBackdrop != null && dropletProgress > 0.005f

        // Layer 2: zhihu-plus-plus concentric 56dp inner capsule backdrop (4dp top/bottom step-in
        // with crisp Highlight.Default rim) so the glass sphere refracts the inner bar and leaves
        // a balanced transparent crystal rim around all 4 sides.
        if (isDropletActive) {
            Row(
                modifier = Modifier
                    .clearAndSetSemantics { }
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { capsuleShape },
                        effects = {
                            val progress = barDrag.pressProgress
                            vibrancy()
                            blur(SaltGlassDefaults.RegularBlurRadius.toPx())
                            if (progress > 0.005f) {
                                lens(
                                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight.toPx() * progress,
                                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount.toPx() * progress,
                                    depthEffect = true,
                                    chromaticAberration = false,
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = barDrag.pressProgress) },
                        onDrawSurface = { drawRect(containerColor) },
                    )
                    .then(interactiveHighlight.modifier)
                    .height(56.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val scale = lerp(1f, 1.18f, barDrag.pressProgress)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(tab.label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Layer 3: Unified zhihu-plus-plus liquid glass sphere (resting pill seamlessly transforms
        // into an oversized, nearly-transparent optical lens droplet on press/drag).
        val indicatorTranslationX = if (isLtr) {
            barDrag.value * computedTabWidthPx
        } else {
            (tabsCount - 1 - barDrag.value) * computedTabWidthPx
        }

        if (isDropletActive) {
            val combinedBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(tabWidthDp)
                    .height(56.dp)
                    .graphicsLayer {
                        translationX = indicatorTranslationX
                    }
                    .drawBackdrop(
                        backdrop = combinedBackdrop,
                        shape = { capsuleShape },
                        effects = {
                            if (dropletProgress > 0.005f) {
                                lens(
                                    refractionHeight = 10f.dp.toPx() * dropletProgress,
                                    refractionAmount = 14f.dp.toPx() * dropletProgress,
                                    chromaticAberration = true,
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = dropletProgress) },
                        shadow = {
                            Shadow(
                                radius = 24.dp,
                                offset = DpOffset(0.dp, 4.dp),
                                color = Color.Black.copy(alpha = (if (isDark) 0.24f else 0.10f) * dropletProgress),
                            )
                        },
                        innerShadow = {
                            InnerShadow(
                                radius = 8.dp * dropletProgress,
                                offset = DpOffset(0.dp, 1.dp),
                                color = Color.Black.copy(alpha = if (isDark) 0.20f else 0.12f),
                                alpha = dropletProgress,
                            )
                        },
                        layerBlock = {
                            scaleX = barDrag.scaleX
                            scaleY = barDrag.scaleY
                            val velocity = barDrag.velocity / 10f
                            scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val progress = barDrag.pressProgress
                            drawRect(inactiveIndicatorColor, alpha = (1f - progress).fastCoerceIn(0f, 1f))
                            drawRect(
                                if (isDark) Color.White.copy(alpha = 0.03f * progress)
                                else Color.Black.copy(alpha = 0.03f * progress),
                            )
                        },
                    ),
            )
        } else {
            val restAlpha = (1f - dropletProgress).fastCoerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(tabWidthDp)
                    .height(56.dp)
                    .graphicsLayer {
                        translationX = indicatorTranslationX
                        scaleX = barDrag.scaleX
                        scaleY = barDrag.scaleY
                    }
                    .clip(capsuleShape)
                    .background(inactiveIndicatorColor.copy(alpha = inactiveIndicatorColor.alpha * restAlpha)),
            )
        }
    }
}

/**
 * Floating vertical Liquid Glass capsule navigation rail for landscape screens.
 * Vertical counterpart of [LiquidBottomNavBar] using the same damped drag physics,
 * concentric double-capsule refraction, and balanced 4-side transparent glass rim.
 */
@Composable
fun LiquidVerticalNavRail(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tabs = AppsType.entries
    val tabsCount = tabs.size
    val capsuleShape = CAPSULE_SHAPE
    val accentColor = MaterialTheme.colorScheme.primary
    val containerColor = if (isDark) {
        SaltGlassDefaults.RegularDarkTint
    } else {
        SaltGlassDefaults.RegularLightTint
    }
    val inactiveIndicatorColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    val isReducedBlur = LocalReducedBlur.current
    val useGlass = backdrop != null && !isReducedBlur
    val railBackdrop = if (useGlass) rememberLayerBackdrop() else null
    val density = LocalDensity.current
    val animationScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val innerPadPx = with(density) { 4.dp.toPx() }
    val tapSlopPx = with(density) { 12.dp.toPx() }
    val verticalExpansionPx = with(density) { 30.dp.toPx() }

    var committedIndex by remember { mutableIntStateOf(selectedIndex) }
    var lastHapticSlot by remember { mutableIntStateOf(selectedIndex) }
    var slotHeightPx by remember { mutableIntStateOf(1) }
    var railHeightPx by remember { mutableFloatStateOf(1f) }
    val overPullY = remember { Animatable(0f) }
    var overPullJob by remember { mutableStateOf<Job?>(null) }
    val currentOnSelect by rememberUpdatedState(onSelect)

    fun fingerToSlot(y: Float): Float {
        val raw = (y - innerPadPx) / slotHeightPx.toFloat() - 0.5f
        return raw.fastCoerceIn(0f, (tabsCount - 1).toFloat())
    }

    val railDrag = remember(animationScope, tabsCount) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..(tabsCount - 1).toFloat(),
            initialScale = 1f,
            pressedScaleX = 88f / 66f,
            pressedScaleY = 103.33f / 73.33f,
            onDragStarted = { pos ->
                overPullJob?.cancel()
                overPullJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    overPullY.snapTo(0f)
                }
                val target = fingerToSlot(pos.y)
                val startSlot = target.fastRoundToInt()
                if (startSlot != lastHapticSlot) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    lastHapticSlot = startSlot
                }
                if (startSlot != committedIndex) {
                    animateToValue(target)
                }
            },
            onDrag = { _, pos, _ ->
                val rawOver = when {
                    pos.y < 0f -> pos.y
                    pos.y > railHeightPx -> pos.y - railHeightPx
                    else -> 0f
                }
                overPullJob?.cancel()
                overPullJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    overPullY.snapTo(rawOver)
                }
                val slot = fingerToSlot(pos.y)
                val rounded = slot.fastRoundToInt()
                if (rounded != lastHapticSlot) {
                    lastHapticSlot = rounded
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                updateValue(slot)
            },
            onDragStopped = { totalDrag, tapPosition ->
                overPullJob?.cancel()
                overPullJob = animationScope.launch {
                    overPullY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f))
                }
                val isTap = abs(totalDrag.y) < tapSlopPx
                val targetIndex = if (isTap) {
                    ((tapPosition.y - innerPadPx) / slotHeightPx.toFloat())
                        .toInt()
                        .fastCoerceIn(0, tabsCount - 1)
                } else {
                    targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                }
                if (isTap && targetIndex != committedIndex) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                committedIndex = targetIndex
                lastHapticSlot = targetIndex
                animateToValue(targetIndex.toFloat())
                currentOnSelect(targetIndex)
            },
        )
    }

    val interactiveHighlight = remember(animationScope, railDrag) {
        LiquidInteractiveHighlight(
            animationScope = animationScope,
            position = { size, _ ->
                Offset(
                    size.width / 2f,
                    innerPadPx + (railDrag.value + 0.5f) * slotHeightPx,
                )
            },
        )
    }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex != committedIndex) {
            committedIndex = selectedIndex
            lastHapticSlot = selectedIndex
            railDrag.animateToValue(selectedIndex.toFloat(), withPressPulse = true)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .width(74.dp)
            .height(228.dp)
            .then(interactiveHighlight.gestureModifier)
            .graphicsLayer {
                val offset = interactiveHighlight.offset
                val maxOffset = size.minDimension.coerceAtLeast(1f)
                val maxLean = 6.dp.toPx()
                val normSlot = if (tabsCount > 1) (railDrag.value / (tabsCount - 1).toFloat()) * 2f - 1f else 0f
                translationX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                translationY = normSlot * railDrag.pressProgress * maxLean +
                    4.dp.toPx() * tanh(overPullY.value / 48.dp.toPx())
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        val maxHeightPx = constraints.maxHeight.toFloat()
        railHeightPx = maxHeightPx.coerceAtLeast(1f)
        val computedSlotHeightPx = ((maxHeightPx - innerPadPx * 2f) / tabsCount).coerceAtLeast(1f)
        val slotHeightDp = with(density) { computedSlotHeightPx.toDp() }
        slotHeightPx = computedSlotHeightPx.toInt().coerceAtLeast(1)
        railDrag.pressedScaleX = 88f / 66f
        railDrag.pressedScaleY = 1f + (verticalExpansionPx / computedSlotHeightPx).fastCoerceIn(0.25f, 0.50f)

        // Layer 1: Clear vertical refractive glass track holding the base tab items.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null && !LocalReducedBlur.current) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { capsuleShape },
                            effects = {
                                vibrancy()
                                blur(SaltGlassDefaults.RegularBlurRadius.toPx())
                                lens(
                                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight.toPx(),
                                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount.toPx(),
                                    depthEffect = true,
                                    chromaticAberration = false,
                                )
                            },
                            highlight = {
                                Highlight.Default.copy(
                                    alpha = if (isDark) SaltGlassDefaults.RimHighlightDark else SaltGlassDefaults.RimHighlightLight,
                                )
                            },
                            shadow = {
                                Shadow(
                                    radius = 18.dp,
                                    offset = DpOffset(0.dp, 6.dp),
                                    color = Color.Black.copy(alpha = if (isDark) 0.30f else 0.12f),
                                )
                            },
                            innerShadow = {
                                InnerShadow(
                                    radius = 6.dp,
                                    offset = DpOffset(0.dp, 1.dp),
                                    color = Color.White.copy(alpha = if (isDark) 0.12f else 0.40f),
                                    alpha = 0.7f,
                                )
                            },
                            onDrawSurface = { drawRect(containerColor) },
                        )
                    } else {
                        val fallbackFill = if (isDark) Color(0xEB262628) else Color(0xF0FFFFFF)
                        val fallbackBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.42f)
                        Modifier
                            .shadow(
                                elevation = if (isDark) 6.dp else 4.dp,
                                shape = capsuleShape,
                                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.12f),
                                spotColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.12f),
                            )
                            .background(fallbackFill, capsuleShape)
                            .border(0.75.dp, fallbackBorder, capsuleShape)
                    }
                )
                .clip(capsuleShape)
                .then(interactiveHighlight.modifier)
                .then(railDrag.modifier)
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            tabs.forEachIndexed { index, tab ->
                val contentColor = MaterialTheme.colorScheme.onSurface
                val activeWeight = (1f - abs(railDrag.value - index) / 0.65f).fastCoerceIn(0f, 1f)
                val itemColor = lerpColor(contentColor.copy(alpha = 0.78f), accentColor, activeWeight)
                val isVisuallySelected = railDrag.value.fastRoundToInt() == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(capsuleShape),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = itemColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(tab.label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isVisuallySelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = itemColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        val dropletProgress = railDrag.pressProgress
        val isDropletActive = useGlass && railBackdrop != null && dropletProgress > 0.005f

        // Layer 2: Concentric 66dp inner capsule backdrop (4dp left/right step-in with Highlight.Default rim).
        if (isDropletActive) {
            Column(
                modifier = Modifier
                    .clearAndSetSemantics { }
                    .alpha(0f)
                    .layerBackdrop(railBackdrop)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { capsuleShape },
                        effects = {
                            val progress = railDrag.pressProgress
                            vibrancy()
                            blur(SaltGlassDefaults.RegularBlurRadius.toPx())
                            if (progress > 0.005f) {
                                lens(
                                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight.toPx() * progress,
                                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount.toPx() * progress,
                                    depthEffect = true,
                                    chromaticAberration = false,
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = railDrag.pressProgress) },
                        onDrawSurface = { drawRect(containerColor) },
                    )
                    .then(interactiveHighlight.modifier)
                    .width(66.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                tabs.forEach { tab ->
                    val scale = lerp(1f, 1.16f, railDrag.pressProgress)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(tab.label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Layer 3: Unified vertical liquid glass droplet lens.
        val indicatorTranslationY = railDrag.value * computedSlotHeightPx

        if (isDropletActive) {
            val combinedBackdrop = rememberCombinedBackdrop(backdrop, railBackdrop)
            Box(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .width(66.dp)
                    .height(slotHeightDp)
                    .graphicsLayer {
                        translationY = indicatorTranslationY
                    }
                    .drawBackdrop(
                        backdrop = combinedBackdrop,
                        shape = { capsuleShape },
                        effects = {
                            if (dropletProgress > 0.005f) {
                                lens(
                                    refractionHeight = 10f.dp.toPx() * dropletProgress,
                                    refractionAmount = 14f.dp.toPx() * dropletProgress,
                                    chromaticAberration = true,
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = dropletProgress) },
                        shadow = {
                            Shadow(
                                radius = 24.dp,
                                offset = DpOffset(0.dp, 4.dp),
                                color = Color.Black.copy(alpha = (if (isDark) 0.24f else 0.10f) * dropletProgress),
                            )
                        },
                        innerShadow = {
                            InnerShadow(
                                radius = 8.dp * dropletProgress,
                                offset = DpOffset(0.dp, 1.dp),
                                color = Color.Black.copy(alpha = if (isDark) 0.20f else 0.12f),
                                alpha = dropletProgress,
                            )
                        },
                        layerBlock = {
                            scaleX = railDrag.scaleX
                            scaleY = railDrag.scaleY
                            val velocity = railDrag.velocity / 10f
                            scaleY /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                            scaleX *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val progress = railDrag.pressProgress
                            drawRect(inactiveIndicatorColor, alpha = (1f - progress).fastCoerceIn(0f, 1f))
                            drawRect(
                                if (isDark) Color.White.copy(alpha = 0.03f * progress)
                                else Color.Black.copy(alpha = 0.03f * progress),
                            )
                        },
                    ),
            )
        } else {
            val restAlpha = (1f - dropletProgress).fastCoerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .width(66.dp)
                    .height(slotHeightDp)
                    .graphicsLayer {
                        translationY = indicatorTranslationY
                        scaleX = railDrag.scaleX
                        scaleY = railDrag.scaleY
                    }
                    .clip(capsuleShape)
                    .background(inactiveIndicatorColor.copy(alpha = inactiveIndicatorColor.alpha * restAlpha)),
            )
        }
    }
}

/**
 * Floating clear Liquid Glass action pill with finger-tracking specular highlight
 * and elastic press-and-drag deformation.
 */
@Composable
fun LiquidActionPill(
    label: String,
    icon: ImageVector,
    isOperating: Boolean,
    tint: Color,
    contentColor: Color,
    backdrop: Backdrop?,
    predictiveBackProgress: Float = 0f,
    swipeEdge: Int = 0,
    surfaceAlpha: Float = 1f,
    height: Dp = 50.dp,
    horizontalPadding: Dp = 18.dp,
    maxDragOffset: Dp = 14.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val direction = if (swipeEdge == 0) 1f else -1f
    val effectiveAlpha = (surfaceAlpha * (1f - 0.45f * predictiveBackProgress)).fastCoerceIn(0f, 1f)

    if (isExpressive) {
        val pressScale by animateFloatAsState(
            targetValue = if (pressed && !isOperating) 0.95f else 1f,
            animationSpec = ExpressiveMotion.SpatialSpring,
            label = "expressiveActionPillScale",
        )
        val corner by animateDpAsState(
            targetValue = if (pressed && !isOperating) 14.dp else 20.dp,
            animationSpec = ExpressiveMotion.SpatialDpSpring,
            label = "expressiveActionPillCorner",
        )
        val expressiveShape = RoundedCornerShape(corner)
        val expressiveShadow = rememberUnclippedShadowElevation(6.dp, effectiveAlpha)
        Surface(
            modifier = modifier
                .height(height)
                .graphicsLayer {
                    val backScale = 1f - 0.14f * predictiveBackProgress
                    scaleX = pressScale * backScale
                    scaleY = pressScale * backScale
                    translationX = direction * 20.dp.toPx() * predictiveBackProgress
                    translationY = 12.dp.toPx() * predictiveBackProgress
                    alpha = effectiveAlpha
                },
            shape = expressiveShape,
            color = tint,
            contentColor = contentColor,
            shadowElevation = expressiveShadow,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = !isOperating,
                        role = Role.Button,
                        onClick = onClick,
                    )
                    .padding(horizontal = horizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isOperating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.2.dp,
                        color = contentColor,
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
        return
    }

    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !isOperating) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "actionPillPressScale",
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = CAPSULE_SHAPE
    val actionTransform: GraphicsLayerScope.() -> Unit = {
        val backScale = 1f - 0.14f * predictiveBackProgress
        val p = interactiveHighlight.pressProgress
        val offset = interactiveHighlight.offset
        val maxOffset = maxDragOffset.toPx().coerceAtLeast(1f)
        val dragX = maxOffset * tanh(0.10f * offset.x / maxOffset)
        val dragY = maxOffset * tanh(0.10f * offset.y / maxOffset)
        val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
        val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))

        scaleX = (pressScale + 0.025f * p + 0.018f * normX - 0.006f * normY) * backScale
        scaleY = (pressScale + 0.025f * p + 0.018f * normY - 0.006f * normX) * backScale
        translationX = dragX + direction * 20.dp.toPx() * predictiveBackProgress
        translationY = dragY + 12.dp.toPx() * predictiveBackProgress
    }
    val useGlass = backdrop != null && !LocalReducedBlur.current
    val childAlphaModifier = if (!useGlass) Modifier.alpha(effectiveAlpha) else Modifier

    Row(
        modifier = modifier
            .then(if (!isOperating) interactiveHighlight.gestureModifier else Modifier)
            .then(if (!useGlass) Modifier.graphicsLayer(actionTransform) else Modifier)
            .height(height)
            .liquidGlassSurface(
                backdrop = backdrop,
                shape = shape,
                blurRadius = SaltGlassDefaults.RegularBlurRadius,
                refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                tint = tint.copy(alpha = if (isDark) 0.56f else 0.72f),
                chromaticAberration = false,
                surfaceAlpha = effectiveAlpha,
                layerTransform = actionTransform,
            )
            .clip(shape)
            .then(interactiveHighlight.modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isOperating,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isOperating) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp).then(childAlphaModifier),
                strokeWidth = 2.2.dp,
                color = contentColor,
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(19.dp).then(childAlphaModifier),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            modifier = childAlphaModifier,
        )
    }
}

/** Semantic emphasis tone for unified pill/dialog buttons across Canta. */
enum class LiquidButtonTone {
    Neutral,
    Primary,
    Destructive,
}

/**
 * Unified Liquid Glass pill button used in dialog action bars and card CTAs.
 * Pass `backdrop = null` when rendered inside a `layerBackdrop` container to avoid
 * self-sampling cycles — it gracefully falls back to a crisp tinted pill with border.
 */
@Composable
fun LiquidDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: LiquidButtonTone = LiquidButtonTone.Neutral,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 42.dp,
    horizontalPadding: Dp = 16.dp,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val effectiveAlpha = if (enabled) 1f else 0.42f
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    if (isExpressive) {
        val bgColor = when (tone) {
            LiquidButtonTone.Neutral -> MaterialTheme.colorScheme.surfaceContainerHighest
            LiquidButtonTone.Primary -> MaterialTheme.colorScheme.primary
            LiquidButtonTone.Destructive -> MaterialTheme.colorScheme.error
        }
        val fgColor = when (tone) {
            LiquidButtonTone.Neutral -> MaterialTheme.colorScheme.onSurface
            LiquidButtonTone.Primary -> MaterialTheme.colorScheme.onPrimary
            LiquidButtonTone.Destructive -> MaterialTheme.colorScheme.onError
        }
        val corner by animateDpAsState(
            targetValue = if (pressed && enabled) 12.dp else 24.dp,
            animationSpec = ExpressiveMotion.SpatialDpSpring,
            label = "expressiveBtnCorner",
        )
        val scale by animateFloatAsState(
            targetValue = if (pressed && enabled) 0.95f else 1f,
            animationSpec = ExpressiveMotion.SpatialSpring,
            label = "expressiveBtnScale",
        )
        val btnShape = RoundedCornerShape(corner)
        Surface(
            modifier = modifier
                .height(height)
                .alpha(effectiveAlpha)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(btnShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            shape = btnShape,
            color = bgColor,
            contentColor = fgColor,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = horizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    val pillShape = CAPSULE_SHAPE

    val tint: Color
    val contentColor: Color
    val fallbackBorder: Color
    when (tone) {
        LiquidButtonTone.Neutral -> {
            tint = if (isDark) Color(0xFF3A3A3C).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.80f)
            contentColor = MaterialTheme.colorScheme.onSurface
            fallbackBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f)
        }
        LiquidButtonTone.Primary -> {
            tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.72f else 0.80f)
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            fallbackBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        }
        LiquidButtonTone.Destructive -> {
            tint = MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.72f else 0.82f)
            contentColor = MaterialTheme.colorScheme.onErrorContainer
            fallbackBorder = MaterialTheme.colorScheme.error.copy(alpha = 0.30f)
        }
    }

    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "dialogButtonPressScale",
    )

    val buttonTransform: GraphicsLayerScope.() -> Unit = {
        val p = interactiveHighlight.pressProgress
        val offset = interactiveHighlight.offset
        val maxOffset = 10.dp.toPx().coerceAtLeast(1f)
        val dragX = maxOffset * tanh(0.10f * offset.x / maxOffset)
        val dragY = maxOffset * tanh(0.10f * offset.y / maxOffset)
        val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
        val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))

        scaleX = pressScale + 0.025f * p + 0.018f * normX - 0.006f * normY
        scaleY = pressScale + 0.025f * p + 0.018f * normY - 0.006f * normX
        translationX = dragX
        translationY = dragY
    }
    val useGlass = backdrop != null && !LocalReducedBlur.current
    val childAlphaModifier = if (!useGlass) Modifier.alpha(effectiveAlpha) else Modifier

    Row(
        modifier = modifier
            .then(if (enabled) interactiveHighlight.gestureModifier else Modifier)
            .then(if (!useGlass) Modifier.graphicsLayer(buttonTransform) else Modifier)
            .height(height)
            .then(
                if (useGlass) {
                    Modifier.liquidGlassSurface(
                        backdrop = backdrop,
                        shape = pillShape,
                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                        refractionHeight = 7.dp,
                        refractionAmount = 12.dp,
                        tint = tint,
                        chromaticAberration = false,
                        surfaceAlpha = effectiveAlpha,
                        shadowRadius = 10.dp,
                        shadowOffsetY = 3.dp,
                        shadowAlphaScale = 0.55f,
                        layerTransform = buttonTransform,
                    )
                } else {
                    Modifier
                        .background(tint.copy(alpha = tint.alpha * effectiveAlpha), pillShape)
                        .border(0.75.dp, fallbackBorder.copy(alpha = fallbackBorder.alpha * effectiveAlpha), pillShape)
                }
            )
            .clip(pillShape)
            .then(if (useGlass) interactiveHighlight.modifier else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp).then(childAlphaModifier),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = childAlphaModifier,
        )
    }
}

/**
 * Circular floating Liquid Glass action button with elastic 2D press-and-drag
 * distortion and localized specular sheen, matching `LiquidActionPill` and `ScreenTopBar`.
 */
@Composable
fun LiquidGlassFab(
    icon: ImageVector,
    contentDescription: String?,
    backdrop: Backdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    iconSize: Dp = 24.dp,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    surfaceAlpha: Float = 1f,
    iconRotation: Float = 0f,
    maxDragOffset: Dp = 12.dp,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val shape = CAPSULE_SHAPE
    val clampedAlpha = surfaceAlpha.fastCoerceIn(0f, 1f)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    if (isExpressive) {
        val isPrimaryFab = size >= 48.dp
        val bgColor = if (isPrimaryFab) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
        val fgColor = if (isPrimaryFab) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        }
        val corner by animateDpAsState(
            targetValue = if (pressed || abs(iconRotation) > 2f) size / 2 else (size * 0.30f),
            animationSpec = ExpressiveMotion.SpatialDpSpring,
            label = "expressiveFabCorner",
        )
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.92f else 1f,
            animationSpec = ExpressiveMotion.SpatialSpring,
            label = "expressiveFabScale",
        )
        val fabShape = RoundedCornerShape(corner)
        val fabShadow = rememberUnclippedShadowElevation(
            targetElevation = if (isPrimaryFab) 5.dp else 0.dp,
            alpha = clampedAlpha,
        )
        Surface(
            modifier = modifier
                .size(size)
                .alpha(clampedAlpha)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            shape = fabShape,
            color = bgColor,
            contentColor = fgColor,
            shadowElevation = fabShadow,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = fgColor,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer { rotationZ = iconRotation },
                )
            }
        }
        return
    }

    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "liquidFabPressScale",
    )
    val fallbackFill = if (isDark) {
        Color(0xFF2C2C2E).copy(alpha = 0.72f * clampedAlpha)
    } else {
        Color.White.copy(alpha = 0.88f * clampedAlpha)
    }
    val fallbackBorder = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.08f),
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.95f),
                    Color.Black.copy(alpha = 0.08f),
                )
            )
        }
    }

    val fabTransform: GraphicsLayerScope.() -> Unit = {
        val p = interactiveHighlight.pressProgress
        val offset = interactiveHighlight.offset
        val maxOffset = maxDragOffset.toPx().coerceAtLeast(1f)
        val dragX = maxOffset * tanh(0.12f * offset.x / maxOffset)
        val dragY = maxOffset * tanh(0.12f * offset.y / maxOffset)
        val normX = tanh(abs(offset.x) / (this.size.width.coerceAtLeast(1f) * 1.4f))
        val normY = tanh(abs(offset.y) / (this.size.height.coerceAtLeast(1f) * 1.4f))

        translationX = dragX
        translationY = dragY
        scaleX = pressScale + 0.03f * p + 0.020f * normX - 0.006f * normY
        scaleY = pressScale + 0.03f * p + 0.020f * normY - 0.006f * normX
    }

    val useGlass = backdrop != null && !LocalReducedBlur.current

    Box(
        modifier = modifier
            .then(interactiveHighlight.gestureModifier)
            .then(if (!useGlass) Modifier.graphicsLayer(fabTransform) else Modifier)
            .size(size)
            .then(
                if (useGlass) {
                    Modifier.liquidGlassSurface(
                        backdrop = backdrop,
                        shape = shape,
                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                        chromaticAberration = false,
                        surfaceAlpha = clampedAlpha,
                        layerTransform = fabTransform,
                    )
                } else {
                    Modifier
                        .shadow(
                            elevation = 4.dp * clampedAlpha,
                            shape = shape,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.14f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.14f),
                        )
                        .background(fallbackFill, shape)
                        .border(0.9.dp, fallbackBorder, shape)
                }
            )
            .clip(shape)
            .then(interactiveHighlight.modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier
                .size(iconSize)
                .then(if (!useGlass) Modifier.alpha(clampedAlpha) else Modifier)
                .graphicsLayer { rotationZ = iconRotation },
        )
    }
}

/**
 * Multi-stage masked progressive backdrop blur for the top and bottom screen edges.
 * Gradually transitions from full optical blur near the edge to crystal-sharp content inward
 * without hard seams, while keeping touch input 100% pass-through.
 * When [visible] is false (e.g. list is at the edge or fits on screen), fades out and skips
 * all offscreen blur passes completely.
 */
@Composable
fun ProgressiveEdgeBlur(
    backdrop: Backdrop?,
    isTop: Boolean,
    tintColor: Color,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    if (LocalReducedBlur.current) return
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val blurAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "progressiveEdgeBlurAlpha",
    )
    if (blurAlpha <= 0.005f) return

    if (backdrop == null) {
        val scrimBrush = remember(isTop, tintColor) {
            if (isTop) {
                Brush.verticalGradient(
                    0.0f to tintColor.copy(alpha = 0.94f),
                    0.55f to tintColor.copy(alpha = 0.55f),
                    1.0f to Color.Transparent,
                )
            } else {
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.45f to tintColor.copy(alpha = 0.55f),
                    1.0f to tintColor.copy(alpha = 0.94f),
                )
            }
        }
        Box(
            modifier = modifier.drawBehind {
                drawRect(brush = scrimBrush, alpha = blurAlpha)
            },
        )
        return
    }

    val wideMask = remember(isTop) {
        if (isTop) {
            Brush.verticalGradient(
                0.0f to Color.Black,
                0.48f to Color.Black.copy(alpha = 0.75f),
                0.80f to Color.Black.copy(alpha = 0.22f),
                1.0f to Color.Transparent,
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.20f to Color.Black.copy(alpha = 0.22f),
                0.52f to Color.Black.copy(alpha = 0.75f),
                1.0f to Color.Black,
            )
        }
    }
    val edgeMask = remember(isTop) {
        if (isTop) {
            Brush.verticalGradient(
                0.0f to Color.Black,
                0.65f to Color.Black.copy(alpha = 0.55f),
                1.0f to Color.Transparent,
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.35f to Color.Black.copy(alpha = 0.55f),
                1.0f to Color.Black,
            )
        }
    }
    val tintBrush = remember(isTop, tintColor, isExpressive) {
        val edgeAlpha = if (isExpressive) 0.78f else 0.45f
        val midAlpha = if (isExpressive) 0.34f else 0.14f
        if (isTop) {
            Brush.verticalGradient(
                0.0f to tintColor.copy(alpha = edgeAlpha),
                0.55f to tintColor.copy(alpha = midAlpha),
                1.0f to Color.Transparent,
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.45f to tintColor.copy(alpha = midAlpha),
                1.0f to tintColor.copy(alpha = edgeAlpha),
            )
        }
    }
    val wideBlurDp = if (isExpressive) 4.dp else 5.dp
    val deepBlurDp = if (isExpressive) 10.dp else 14.dp

    Box(modifier = modifier) {
        // Stage 1: Full-height wide feathered soft blur.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = wideMask, alpha = blurAlpha, blendMode = BlendMode.DstIn)
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RectangleShape },
                    effects = { blur(wideBlurDp.toPx() * blurAlpha) },
                    highlight = { null },
                    shadow = { null },
                    innerShadow = { null },
                ),
        )

        // Stage 2: Deep blur hugging the outer status/navigation edge.
        Box(
            modifier = Modifier
                .align(if (isTop) Alignment.TopCenter else Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.62f)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = edgeMask, alpha = blurAlpha, blendMode = BlendMode.DstIn)
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RectangleShape },
                    effects = { blur(deepBlurDp.toPx() * blurAlpha) },
                    highlight = { null },
                    shadow = { null },
                    innerShadow = { null },
                ),
        )

        // Stage 3: Subtle atmospheric tint wash for status/nav bar legibility.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(brush = tintBrush, alpha = blurAlpha)
                },
        )
    }
}

/**
 * Fades the scrollable content copy near the top/bottom edges via `BlendMode.DstIn`
 * so translucent Liquid Glass edge blurs never show crisp ghosting or tint seams.
 * Uses [drawWithCache] so gradient brushes are never reallocated across frames.
 */
fun Modifier.progressiveScrollEdgeFade(
    topEdgeAlpha: Float,
    bottomEdgeAlpha: Float,
    topFadeHeight: Dp,
    bottomFadeHeight: Dp,
): Modifier {
    val topAlpha = topEdgeAlpha.fastCoerceIn(0f, 1f)
    val bottomAlpha = bottomEdgeAlpha.fastCoerceIn(0f, 1f)
    if (topAlpha <= 0.005f && bottomAlpha <= 0.005f) return this
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            val topFadeH = if (topAlpha > 0.005f) minOf(topFadeHeight.toPx(), size.height * 0.45f) else 0f
            val topBrush = if (topFadeH > 0f) {
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 1f - topAlpha),
                    0.72f to Color.Black.copy(alpha = 1f - 0.55f * topAlpha),
                    1.0f to Color.Black,
                    startY = 0f,
                    endY = topFadeH,
                )
            } else {
                null
            }
            val bottomFadeH = if (bottomAlpha > 0.005f) minOf(bottomFadeHeight.toPx(), size.height * 0.45f) else 0f
            val bottomStartY = size.height - bottomFadeH
            val bottomBrush = if (bottomFadeH > 0f) {
                Brush.verticalGradient(
                    0.0f to Color.Black,
                    0.28f to Color.Black.copy(alpha = 1f - 0.55f * bottomAlpha),
                    1.0f to Color.Black.copy(alpha = 1f - bottomAlpha),
                    startY = bottomStartY,
                    endY = size.height,
                )
            } else {
                null
            }
            onDrawWithContent {
                drawContent()
                if (topBrush != null) {
                    drawRect(
                        brush = topBrush,
                        size = Size(size.width, topFadeH),
                        blendMode = BlendMode.DstIn,
                    )
                }
                if (bottomBrush != null) {
                    drawRect(
                        brush = bottomBrush,
                        topLeft = Offset(0f, bottomStartY),
                        size = Size(size.width, bottomFadeH),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
        }
}

/**
 * Optically refractive Liquid Glass pull-to-refresh droplet indicator.
 * Emerges smoothly from beneath the top bar with teardrop over-pull stretch,
 * chromatic-aberration lens refraction, subtle haptic threshold feedback, and a
 * rounded progress arc that transitions into an indeterminate spinner while loading.
 *
 * Must be placed *outside* the sampled `layerBackdrop` container to avoid self-sampling cycles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidPullToRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    val distanceFraction = state.distanceFraction.coerceAtLeast(0f)
    if (!isRefreshing && distanceFraction <= 0.005f) return

    val thresholdReached = !isRefreshing && distanceFraction >= 1f
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(thresholdReached) {
        if (thresholdReached) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val pullProgress = if (isRefreshing) 1f else distanceFraction.coerceIn(0f, 1f)
    val overPull = if (isRefreshing) 0f else (distanceFraction - 1f).coerceAtLeast(0f)
    val dropletAlpha = if (isRefreshing) 1f else (distanceFraction / 0.35f).coerceIn(0f, 1f)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val baseScale = lerp(0.56f, 1f, pullProgress)
    val stretchFactor = tanh(overPull * 0.85f)
    val scaleXVal = baseScale * (1f - 0.07f * stretchFactor)
    val scaleYVal = baseScale * (1f + 0.14f * stretchFactor)

    val accentColor = MaterialTheme.colorScheme.primary
    val restingIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
    val orbTint = if (isDark) {
        Color(0xFF1A1A1E).copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.26f)
    }
    val fallbackBorder = if (isDark) {
        Color.White.copy(alpha = 0.22f * dropletAlpha)
    } else {
        Color.White.copy(alpha = 0.82f * dropletAlpha)
    }
    val shadowAllowed = dropletAlpha >= 0.995f
    val smoothShadowAlpha by animateFloatAsState(
        targetValue = if (shadowAllowed) 1f else 0f,
        animationSpec = tween(durationMillis = if (shadowAllowed) 100 else 0),
        label = "ptrShadowAlpha",
    )
    val effectiveShadowAlpha = if (shadowAllowed) smoothShadowAlpha else 0f

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = lerp(-26.dp.toPx(), 0f, pullProgress) +
                    22.dp.toPx() * tanh(overPull * 0.7f)
            }
            .size(46.dp)
            .then(
                if (backdrop != null && !LocalReducedBlur.current) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { CAPSULE_SHAPE },
                        effects = {
                            if (dropletAlpha > 0.01f) {
                                vibrancy()
                                blur(2.5.dp.toPx() * dropletAlpha)
                                lens(
                                    refractionHeight = 10.dp.toPx() * dropletAlpha,
                                    refractionAmount = 14.dp.toPx() * dropletAlpha,
                                    depthEffect = true,
                                    chromaticAberration = true,
                                )
                            }
                        },
                        highlight = {
                            Highlight.Default.copy(alpha = (if (isDark) 0.60f else 0.95f) * dropletAlpha)
                        },
                        shadow = {
                            if (shadowAllowed && effectiveShadowAlpha > 0.005f) {
                                Shadow(
                                    radius = 18.dp,
                                    offset = DpOffset(0.dp, 6.dp),
                                    color = Color.Black.copy(alpha = (if (isDark) 0.30f else 0.12f) * effectiveShadowAlpha),
                                )
                            } else {
                                null
                            }
                        },
                        innerShadow = {
                            InnerShadow(
                                radius = 7.dp,
                                offset = DpOffset(0.dp, 1.dp),
                                color = Color.White.copy(alpha = (if (isDark) 0.14f else 0.45f) * dropletAlpha),
                                alpha = 0.75f * dropletAlpha,
                            )
                        },
                        layerBlock = {
                            alpha = if (shadowAllowed) 1f else dropletAlpha
                            scaleX = scaleXVal
                            scaleY = scaleYVal
                        },
                        onDrawSurface = {
                            drawRect(orbTint.copy(alpha = orbTint.alpha * dropletAlpha))
                        },
                    )
                } else {
                    Modifier
                        .graphicsLayer {
                            alpha = dropletAlpha
                            scaleX = scaleXVal
                            scaleY = scaleYVal
                        }
                        .shadow(
                            elevation = if (shadowAllowed) 8.dp * effectiveShadowAlpha else 0.dp,
                            shape = CAPSULE_SHAPE,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.14f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.14f),
                        )
                        .background(orbTint.copy(alpha = (if (isDark) 0.72f else 0.88f) * dropletAlpha), CAPSULE_SHAPE)
                        .border(0.85.dp, fallbackBorder, CAPSULE_SHAPE)
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isRefreshing) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp).alpha(dropletAlpha),
                strokeWidth = 2.4.dp,
                strokeCap = StrokeCap.Round,
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.16f),
            )
        } else {
            val arcTintFraction = ((distanceFraction - 0.85f) / 0.15f).coerceIn(0f, 1f)
            val arcColor = lerpColor(restingIconColor, accentColor, arcTintFraction)
            Canvas(modifier = Modifier.size(20.dp)) {
                val strokeWidthPx = 2.4.dp.toPx()
                drawCircle(
                    color = restingIconColor.copy(alpha = 0.14f * dropletAlpha),
                    style = Stroke(width = strokeWidthPx),
                )
                drawArc(
                    color = arcColor.copy(alpha = arcColor.alpha * dropletAlpha),
                    startAngle = -90f + distanceFraction * 165f,
                    sweepAngle = pullProgress * 285f,
                    useCenter = false,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                )
            }
        }
    }
}
