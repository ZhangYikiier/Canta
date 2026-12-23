package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import io.github.samolego.canta.ui.AppsType
import org.jetbrains.compose.resources.stringResource

/**
 * Applies a real-time Liquid Glass refraction surface via `io.github.kyant0:backdrop`
 * when [enabled] is true and a [backdrop] is provided; gracefully degrades to a clean
 * SaltUI-inspired translucent capsule otherwise.
 */
@Composable
fun Modifier.liquidGlassSurface(
    backdrop: Backdrop?,
    enabled: Boolean,
    shape: CornerBasedShape = RoundedCornerShape(percent = 50),
    blurRadius: Dp = 14.dp,
    refractionHeight: Dp = 10.dp,
    refractionAmount: Dp = 20.dp,
    tint: Color = Color.Unspecified,
    fallbackColor: Color = Color.Unspecified,
): Modifier {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val defaultSurfaceTint = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f)
    } else {
        Color.White.copy(alpha = 0.48f)
    }
    val resolvedTint = if (tint.isSpecified) tint else defaultSurfaceTint
    val resolvedFallback = if (fallbackColor.isSpecified) {
        fallbackColor
    } else if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
    } else {
        Color.White.copy(alpha = 0.88f)
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    return if (enabled && backdrop != null) {
        this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(blurRadius.toPx())
                lens(
                    refractionHeight = refractionHeight.toPx(),
                    refractionAmount = refractionAmount.toPx(),
                    depthEffect = true,
                )
            },
            highlight = {
                Highlight.Default.copy(alpha = if (isDark) 0.42f else 0.72f)
            },
            shadow = {
                Shadow(
                    radius = 16.dp,
                    offset = DpOffset(0.dp, 4.dp),
                    color = Color.Black.copy(alpha = if (isDark) 0.30f else 0.10f),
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
 * Floating bottom capsule navigation bar combining `AndroidLiquidGlass` refraction
 * with SaltUI's `FloatingBottomBar` proportions and a spring-animated active pill.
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
    val capsuleShape = RoundedCornerShape(percent = 50)
    val indicatorColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .height(64.dp)
            .liquidGlassSurface(
                backdrop = backdrop,
                enabled = liquidGlassEnabled,
                shape = capsuleShape,
            )
            .padding(5.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "bottomNavIndicatorOffset",
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(capsuleShape)
                    .background(indicatorColor),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == selectedIndex
                    val tint by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "bottomNavTint",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.72f,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "bottomNavIconScale",
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(capsuleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(tab.label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint,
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
 * Floating Liquid Glass action pill shown above the bottom bar when apps are selected.
 * Responds to press feedback and live predictive-back gesture progress.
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !isOperating) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = 0.7f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "actionPillPressScale",
    )
    val shape = RoundedCornerShape(percent = 50)
    val direction = if (swipeEdge == 0) 1f else -1f

    Row(
        modifier = modifier
            .graphicsLayer {
                val backScale = 1f - 0.14f * predictiveBackProgress
                scaleX = pressScale * backScale
                scaleY = pressScale * backScale
                alpha = 1f - 0.45f * predictiveBackProgress
                translationX = direction * 20.dp.toPx() * predictiveBackProgress
                translationY = 12.dp.toPx() * predictiveBackProgress
            }
            .height(50.dp)
            .liquidGlassSurface(
                backdrop = backdrop,
                enabled = liquidGlassEnabled,
                shape = shape,
                blurRadius = 14.dp,
                refractionHeight = 10.dp,
                refractionAmount = 18.dp,
                tint = tint.copy(alpha = 0.68f),
                fallbackColor = tint.copy(alpha = 0.95f),
            )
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
