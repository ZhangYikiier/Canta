package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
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
import io.github.samolego.canta.ui.AppsType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/** Provides the active screen's captured layer so in-window menus and dialogs can render real Liquid Glass. */
val LocalLiquidBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Whether the user has enabled real-time Liquid Glass effects in settings. */
val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }

/**
 * Applies a crisp, optically refractive Liquid Glass surface via `io.github.kyant0:backdrop`
 * (minimal blur, prominent lens refraction with chromatic aberration, rim highlight, and inner glow).
 * Falls back cleanly to a minimalist translucent surface when disabled.
 */
@Composable
fun Modifier.liquidGlassSurface(
    backdrop: Backdrop?,
    enabled: Boolean,
    shape: CornerBasedShape = RoundedCornerShape(percent = 50),
    blurRadius: Dp = 3.dp,
    refractionHeight: Dp = 8.dp,
    refractionAmount: Dp = 12.dp,
    tint: Color = Color.Unspecified,
    fallbackColor: Color = Color.Unspecified,
    chromaticAberration: Boolean = false,
    surfaceAlpha: Float = 1f,
): Modifier {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val clampedAlpha = surfaceAlpha.fastCoerceIn(0f, 1f)
    val defaultGlassTint = if (isDark) {
        Color(0xFF181818).copy(alpha = 0.38f)
    } else {
        Color(0xFFFCFCFC).copy(alpha = 0.34f)
    }
    val resolvedTint = (if (tint.isSpecified) tint else defaultGlassTint).let {
        it.copy(alpha = it.alpha * clampedAlpha)
    }
    val resolvedFallback = (if (fallbackColor.isSpecified) {
        fallbackColor
    } else if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }).let {
        it.copy(alpha = it.alpha * clampedAlpha)
    }
    val borderColor = (if (isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }).let {
        it.copy(alpha = it.alpha * clampedAlpha)
    }

    return if (enabled && backdrop != null) {
        this.drawBackdrop(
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
                Highlight.Default.copy(alpha = (if (isDark) 0.55f else 0.92f) * clampedAlpha)
            },
            shadow = {
                Shadow(
                    radius = 18.dp,
                    offset = DpOffset(0.dp, 5.dp),
                    color = Color.Black.copy(alpha = (if (isDark) 0.30f else 0.10f) * clampedAlpha),
                )
            },
            innerShadow = {
                InnerShadow(
                    radius = 6.dp,
                    offset = DpOffset(0.dp, 1.dp),
                    color = Color.White.copy(alpha = (if (isDark) 0.10f else 0.35f) * clampedAlpha),
                    alpha = 0.7f * clampedAlpha,
                )
            },
            layerBlock = if (clampedAlpha < 1f) {
                { alpha = clampedAlpha }
            } else {
                null
            },
            onDrawSurface = {
                drawRect(resolvedTint)
            },
        )
    } else {
        this
            .alpha(clampedAlpha)
            .shadow(
                elevation = if (isDark) 6.dp else 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.08f),
            )
            .clip(shape)
            .background(resolvedFallback)
            .border(0.75.dp, borderColor, shape)
    }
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
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tabs = AppsType.entries
    val tabsCount = tabs.size
    val capsuleShape = RoundedCornerShape(percent = 50)
    val accentColor = MaterialTheme.colorScheme.primary
    val containerColor = if (isDark) {
        Color(0xFF161616).copy(alpha = 0.40f)
    } else {
        Color(0xFFFAFAFA).copy(alpha = 0.36f)
    }
    val inactiveIndicatorColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    val useRealGlass = liquidGlassEnabled && backdrop != null
    val tabsBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()
    val innerPadPx = with(density) { 4.dp.toPx() }

    var committedIndex by remember { mutableIntStateOf(selectedIndex) }
    var tabWidthPx by remember { mutableIntStateOf(1) }

    fun fingerToSlot(x: Float): Float {
        val raw = (x - innerPadPx) / tabWidthPx.toFloat() - 0.5f
        val mapped = if (isLtr) raw else (tabsCount - 1) - raw
        return mapped.fastCoerceIn(0f, (tabsCount - 1).toFloat())
    }

    val drag = remember(animationScope, tabsCount) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..(tabsCount - 1).toFloat(),
            initialScale = 1f,
            pressedScaleX = 1.20f,
            pressedScaleY = 1.40f,
            onDragStarted = { pos ->
                animateToValue(fingerToSlot(pos.x))
            },
            onDrag = { _, pos, _ ->
                updateValue(fingerToSlot(pos.x))
            },
            onDragStopped = { totalDrag, tapPosition ->
                val targetIndex = if (abs(totalDrag.x) < 12f) {
                    val raw = if (isLtr) {
                        (tapPosition.x - innerPadPx) / tabWidthPx.toFloat()
                    } else {
                        tabsCount - (tapPosition.x - innerPadPx) / tabWidthPx.toFloat()
                    }
                    raw.toInt().fastCoerceIn(0, tabsCount - 1)
                } else {
                    targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                }
                committedIndex = targetIndex
                animateToValue(targetIndex.toFloat())
                onSelect(targetIndex)
            },
        )
    }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex != committedIndex) {
            committedIndex = selectedIndex
            drag.animateToValue(selectedIndex.toFloat())
        }
    }

    val interactiveHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(
            animationScope = animationScope,
            position = { size, _ ->
                val x = if (isLtr) {
                    innerPadPx + (drag.value + 0.5f) * tabWidthPx
                } else {
                    size.width - innerPadPx - (drag.value + 0.5f) * tabWidthPx
                }
                Offset(x, size.height / 2f)
            },
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .height(64.dp)
            .graphicsLayer {
                val offset = interactiveHighlight.offset
                val p = interactiveHighlight.pressProgress
                val maxOffset = size.minDimension.coerceAtLeast(1f)
                val dragX = maxOffset * tanh(0.05f * offset.x / maxOffset)
                val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                val maxDragScale = 4.dp.toPx() / size.height.coerceAtLeast(1f)
                val angle = atan2(offset.y, offset.x)

                translationX = dragX
                translationY = dragY
                scaleX = 1f + 0.025f * p + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (size.width / size.height.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                scaleY = 1f + 0.025f * p + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (size.height / size.width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat()
        val computedTabWidthPx = ((maxWidthPx - innerPadPx * 2f) / tabsCount).coerceAtLeast(1f)
        val tabWidthDp = with(density) { computedTabWidthPx.toDp() }
        tabWidthPx = computedTabWidthPx.toInt().coerceAtLeast(1)

        // Layer 1: Clear refractive glass track holding the base tab items.
        Row(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (useRealGlass) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { capsuleShape },
                            effects = {
                                vibrancy()
                                blur(3.5.dp.toPx())
                                lens(
                                    refractionHeight = 9.dp.toPx(),
                                    refractionAmount = 13.dp.toPx(),
                                    depthEffect = true,
                                    chromaticAberration = false,
                                )
                            },
                            highlight = { Highlight.Default.copy(alpha = if (isDark) 0.50f else 0.88f) },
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
                        Modifier.liquidGlassSurface(
                            backdrop = null,
                            enabled = false,
                            shape = capsuleShape,
                        )
                    }
                )
                .then(interactiveHighlight.modifier)
                .then(interactiveHighlight.gestureModifier)
                .then(drag.modifier)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex
                val contentColor = if (isSelected && !useRealGlass) accentColor else MaterialTheme.colorScheme.onSurface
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
                        tint = if (isSelected) accentColor else contentColor.copy(alpha = 0.78f),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(tab.label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) accentColor else contentColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Layer 2: Transparent magnified & accent-tinted copy sampled by the sliding glass sphere.
        if (useRealGlass) {
            Row(
                modifier = Modifier
                    .clearAndSetSemantics { }
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val scale = lerp(1f, 1.12f, drag.pressProgress)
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

        // Layer 3a: Clean translucent resting pill that fades out smoothly as the glass sphere rises.
        val dropletProgress = drag.pressProgress
        val restAlpha = (1f - dropletProgress * 1.5f).fastCoerceIn(0f, 1f)
        val indicatorTranslationX = if (isLtr) {
            drag.value * computedTabWidthPx
        } else {
            (tabsCount - 1 - drag.value) * computedTabWidthPx
        }
        val indicatorBorderColor = if (isDark) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.60f)
        }

        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .width(tabWidthDp)
                .height(56.dp)
                .graphicsLayer {
                    translationX = indicatorTranslationX
                    val v = drag.velocity / 12f
                    val stretch = (v * 0.50f).fastCoerceIn(-0.12f, 0.12f)
                    val squash = (v * 0.18f).fastCoerceIn(-0.12f, 0.12f)
                    scaleX = lerp(1f, 1.04f, dropletProgress) / (1f - stretch)
                    scaleY = lerp(1f, 1.04f, dropletProgress) * (1f - squash)
                }
                .clip(capsuleShape)
                .background(inactiveIndicatorColor.copy(alpha = inactiveIndicatorColor.alpha * restAlpha))
                .border(0.75.dp, indicatorBorderColor.copy(alpha = indicatorBorderColor.alpha * restAlpha), capsuleShape),
        )

        // Layer 3b: Permanently mounted, crystal-clear optical glass sphere (no mount/unmount hitch,
        // zero blur inside the lens, protrudes taller & wider than the track when pressed).
        if (useRealGlass) {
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
                                vibrancy()
                                lens(
                                    refractionHeight = 14.dp.toPx() * dropletProgress,
                                    refractionAmount = 22.dp.toPx() * dropletProgress,
                                    depthEffect = true,
                                    chromaticAberration = true,
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = dropletProgress * 0.95f) },
                        shadow = {
                            Shadow(
                                radius = 16.dp,
                                offset = DpOffset(0.dp, 4.dp),
                                color = Color.Black.copy(alpha = (if (isDark) 0.34f else 0.14f) * dropletProgress),
                            )
                        },
                        innerShadow = {
                            InnerShadow(
                                radius = 8.dp * dropletProgress,
                                offset = DpOffset(0.dp, 1.dp),
                                color = Color.White.copy(alpha = if (isDark) 0.20f else 0.55f),
                                alpha = dropletProgress * 0.85f,
                            )
                        },
                        layerBlock = {
                            alpha = dropletProgress
                            val v = drag.velocity / 12f
                            val stretch = (v * 0.55f).fastCoerceIn(-0.14f, 0.14f)
                            val squash = (v * 0.20f).fastCoerceIn(-0.14f, 0.14f)
                            scaleX = drag.scaleX / (1f - stretch)
                            scaleY = drag.scaleY * (1f - squash)
                        },
                        onDrawSurface = {
                            drawRect(Color.White.copy(alpha = (if (isDark) 0.04f else 0.05f) * dropletProgress))
                        },
                    ),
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
    liquidGlassEnabled: Boolean,
    predictiveBackProgress: Float = 0f,
    swipeEdge: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !isOperating) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "actionPillPressScale",
    )
    val shape = RoundedCornerShape(percent = 50)
    val direction = if (swipeEdge == 0) 1f else -1f

    Row(
        modifier = modifier
            .graphicsLayer {
                val backScale = 1f - 0.14f * predictiveBackProgress
                val p = interactiveHighlight.pressProgress
                val offset = interactiveHighlight.offset
                val maxOffset = size.minDimension.coerceAtLeast(1f)
                val maxDragScale = 4.dp.toPx() / size.height.coerceAtLeast(1f)
                val angle = atan2(offset.y, offset.x)
                val dragX = maxOffset * tanh(0.05f * offset.x / maxOffset)
                val dragY = maxOffset * tanh(0.05f * offset.y / maxOffset)

                scaleX = (pressScale + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (size.width / size.height.coerceAtLeast(1f)).fastCoerceAtMost(1f) + 0.04f * p) * backScale
                scaleY = (pressScale + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (size.height / size.width.coerceAtLeast(1f)).fastCoerceAtMost(1f) + 0.04f * p) * backScale
                alpha = 1f - 0.45f * predictiveBackProgress
                translationX = dragX + direction * 20.dp.toPx() * predictiveBackProgress
                translationY = dragY + 12.dp.toPx() * predictiveBackProgress
            }
            .height(50.dp)
            .liquidGlassSurface(
                backdrop = backdrop,
                enabled = liquidGlassEnabled,
                shape = shape,
                blurRadius = 3.dp,
                refractionHeight = 8.dp,
                refractionAmount = 12.dp,
                tint = tint.copy(alpha = 0.48f),
                fallbackColor = tint.copy(alpha = 0.94f),
                chromaticAberration = false,
            )
            .then(interactiveHighlight.modifier)
            .then(if (!isOperating) interactiveHighlight.gestureModifier else Modifier)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isOperating,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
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
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
        )
    }
}
