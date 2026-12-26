package io.github.samolego.canta.ui.component

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.back
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Floating Liquid Glass header matching `CantaTopBar`:
 * a refractive back+title capsule with elastic 2D press-and-drag distortion.
 */
@Composable
fun ScreenTopBar(
    onNavigateBack: () -> Unit,
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val capsuleShape = CAPSULE_SHAPE
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    if (isExpressive) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val corner by animateDpAsState(
            targetValue = if (pressed) 14.dp else 22.dp,
            animationSpec = ExpressiveMotion.SpatialDpSpring,
            label = "expressiveBackCorner",
        )
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.92f else 1f,
            animationSpec = ExpressiveMotion.SpatialSpring,
            label = "expressiveBackScale",
        )
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val backShape = RoundedCornerShape(corner)
        Row(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                    shape = backShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.2f else 0.25f),
                    ),
                    shadowElevation = if (isDark) 2.dp else 3.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Button,
                                onClick = onNavigateBack,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CantaIcons.ArrowBack,
                            contentDescription = stringResource(Res.string.back),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                ProvideTextStyle(
                    MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    title()
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        return
    }
    val animationScope = rememberCoroutineScope()
    val useGlass = backdrop != null && !LocalReducedBlur.current
    val pillHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .horizontalSafeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val pillTransform: GraphicsLayerScope.() -> Unit = {
            val offset = pillHighlight.offset
            val p = pillHighlight.pressProgress
            val maxOffset = 18.dp.toPx().coerceAtLeast(1f)
            val dragX = maxOffset * tanh(0.10f * offset.x / maxOffset)
            val dragY = maxOffset * tanh(0.10f * offset.y / maxOffset)
            val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
            val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))

            translationX = dragX
            translationY = dragY
            scaleX = 1f + 0.03f * p + 0.020f * normX - 0.006f * normY
            scaleY = 1f + 0.03f * p + 0.020f * normY - 0.006f * normX
        }
        Row(
            modifier = Modifier
                .height(48.dp)
                .then(pillHighlight.gestureModifier)
                .then(if (!useGlass) Modifier.graphicsLayer(pillTransform) else Modifier)
                .liquidGlassSurface(
                    backdrop = backdrop,
                    shape = capsuleShape,
                    blurRadius = SaltGlassDefaults.RegularBlurRadius,
                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                    chromaticAberration = false,
                    layerTransform = pillTransform,
                )
                .clip(capsuleShape)
                .then(pillHighlight.modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onNavigateBack,
                )
                .padding(start = 14.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = CantaIcons.ArrowBack,
                contentDescription = stringResource(Res.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
            ProvideTextStyle(
                MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                title()
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}
