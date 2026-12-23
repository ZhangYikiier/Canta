package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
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
import androidx.compose.runtime.derivedStateOf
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
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sign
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
): Modifier {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val defaultGlassTint = if (isDark) {
        Color(0xFF181818).copy(alpha = 0.38f)
    } else {
        Color(0xFFFCFCFC).copy(alpha = 0.34f)
    }
    val resolvedTint = if (tint.isSpecified) tint else defaultGlassTint
    val resolvedFallback = if (fallbackColor.isSpecified) {
        fallbackColor
    } else if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    return if (enabled && backdrop != null) {
        this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                if (blurRadius > 0.dp) {
                    blur(blurRadius.toPx())
                }
                lens(
                    refractionHeight = refractionHeight.toPx(),
                    refractionAmount = refractionAmount.toPx(),
                    depthEffect = true,
                    chromaticAberration = chromaticAberration,
                )
            },
            highlight = {
                Highlight.Default.copy(alpha = if (isDark) 0.55f else 0.92f)
            },
            shadow = {
                Shadow(
                    radius = 18.dp,
                    offset = DpOffset(0.dp, 5.dp),
                    color = Color.Black.copy(alpha = if (isDark) 0.30f else 0.10f),
                )
            },
            innerShadow = {
                InnerShadow(
                    radius = 6.dp,
                    offset = DpOffset(0.dp, 1.dp),
                    color = Color.White.copy(alpha = if (isDark) 0.10f else 0.35f),
                    alpha = 0.7f,
                )
            },
            onDrawSurface = {
                drawRect(resolvedTint)
            },
        )
    } else {
        this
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
    val offsetAnimation = remember { Animatable(0f) }

    var committedIndex by remember { mutableIntStateOf(selectedIndex) }
    var tabWidthPx by remember { mutableIntStateOf(1) }

    val drag = remember(animationScope, tabsCount) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..(tabsCount - 1).toFloat(),
            initialScale = 1f,
            pressedScale = 1.24f,
            onDragStarted = { pos ->
                val rawIndex = if (isLtr) {
                    (pos.x / tabWidthPx.toFloat())
                } else {
                    (tabsCount - pos.x / tabWidthPx.toFloat())
                }
                val tapped = (rawIndex.toInt()).fastCoerceIn(0, tabsCount - 1)
                if (tapped != committedIndex) {
                    updateValue(tapped.toFloat())
                }
            },
            onDrag = { _, dragAmount ->
                val delta = dragAmount.x / tabWidthPx.toFloat() * if (isLtr) 1f else -1f
                updateValue((targetValue + delta).fastCoerceIn(0f, (tabsCount - 1).toFloat()))
                animationScope.launch {
                    offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                }
            },
            onDragStopped = { totalDrag, tapPosition ->
                val targetIndex = if (abs(totalDrag.x) < 12f) {
                    val raw = if (isLtr) {
                        tapPosition.x / tabWidthPx.toFloat()
                    } else {
                        tabsCount - tapPosition.x / tabWidthPx.toFloat()
                    }
                    raw.toInt().fastCoerceIn(0, tabsCount - 1)
                } else {
                    targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                }
                committedIndex = targetIndex
                animateToValue(targetIndex.toFloat())
                onSelect(targetIndex)
                animationScope.launch {
                    offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                }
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
                val fractionOffset = offsetAnimation.value / size.width.coerceAtLeast(1f)
                val panelShift = with(density) {
                    4.dp.toPx() * fractionOffset.sign * EaseOut.transform(abs(fractionOffset).fastCoerceIn(0f, 1f))
                }
                val x = if (isLtr) {
                    (drag.value + 0.5f) * tabWidthPx + panelShift
                } else {
                    size.width - (drag.value + 0.5f) * tabWidthPx + panelShift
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
        val innerPadPx = with(density) { 4.dp.toPx() }
        val maxWidthPx = constraints.maxWidth.toFloat()
        val computedTabWidthPx = ((maxWidthPx - innerPadPx * 2f) / tabsCount).coerceAtLeast(1f)
        val tabWidthDp = with(density) { computedTabWidthPx.toDp() }
        tabWidthPx = computedTabWidthPx.toInt().coerceAtLeast(1)

        val panelOffset by remember(density, maxWidthPx) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / maxWidthPx.coerceAtLeast(1f)).fastCoerceIn(-1f, 1f)
                with(density) {
                    4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        // Layer 1: Clear refractive glass track holding the base tab items.
        Row(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = panelOffset }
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
                            layerBlock = {
                                val p = drag.pressProgress
                                val scale = lerp(1f, 1f + 10.dp.toPx() / size.width.coerceAtLeast(1f), p)
                                scaleX = scale
                                scaleY = scale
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

        // Layer 2: Hidden magnified & accent-tinted copy sampled by the sliding droplet lens.
        if (useRealGlass) {
            Row(
                modifier = Modifier
                    .clearAndSetSemantics { }
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsLayer { translationX = panelOffset }
                    .background(containerColor)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val scale = lerp(1f, 1.16f, drag.pressProgress)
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

        // Layer 3: Clean translucent pill at rest (never punches a hole in Layer 1's glass);
        // real refractive droplet lens activates smoothly only while pressing/dragging.
        val dropletProgress = drag.pressProgress
        val indicatorTranslationX = if (isLtr) {
            drag.value * computedTabWidthPx + panelOffset
        } else {
            (tabsCount - 1 - drag.value) * computedTabWidthPx + panelOffset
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
                    val v = drag.velocity / 10f
                    val stretch = (v * 0.6f).fastCoerceIn(-0.14f, 0.14f)
                    val squash = (v * 0.2f).fastCoerceIn(-0.14f, 0.14f)
                    scaleX = lerp(1f, 1.05f, dropletProgress) / (1f - stretch)
                    scaleY = lerp(1f, 1.05f, dropletProgress) * (1f - squash)
                }
                .clip(capsuleShape)
                .background(inactiveIndicatorColor.copy(alpha = inactiveIndicatorColor.alpha * (1f - dropletProgress * 0.5f)))
                .border(0.75.dp, indicatorBorderColor.copy(alpha = indicatorBorderColor.alpha * (1f - dropletProgress)), capsuleShape),
        )

        if (useRealGlass && dropletProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(tabWidthDp)
                    .height(56.dp)
                    .graphicsLayer {
                        translationX = indicatorTranslationX
                        alpha = dropletProgress
                    }
                    .drawBackdrop(
                        backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                        shape = { capsuleShape },
                        effects = {
                            vibrancy()
                            blur(2.dp.toPx())
                            lens(
                                refractionHeight = 6.dp.toPx() * dropletProgress,
                                refractionAmount = 10.dp.toPx() * dropletProgress,
                                depthEffect = true,
                                chromaticAberration = true,
                            )
                        },
                        highlight = { Highlight.Default.copy(alpha = dropletProgress * 0.9f) },
                        shadow = { Shadow(alpha = dropletProgress * 0.6f) },
                        innerShadow = {
                            InnerShadow(
                                radius = 6.dp * dropletProgress,
                                alpha = dropletProgress * 0.8f,
                            )
                        },
                        layerBlock = {
                            val v = drag.velocity / 10f
                            val stretch = (v * 0.65f).fastCoerceIn(-0.16f, 0.16f)
                            val squash = (v * 0.22f).fastCoerceIn(-0.16f, 0.16f)
                            scaleX = drag.scaleX / (1f - stretch)
                            scaleY = drag.scaleY * (1f - squash)
                        },
                        onDrawSurface = {
                            drawRect(Color.White.copy(alpha = if (isDark) 0.10f * dropletProgress else 0.18f * dropletProgress))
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
