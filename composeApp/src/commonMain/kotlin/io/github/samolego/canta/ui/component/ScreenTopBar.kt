package io.github.samolego.canta.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.back
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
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
    val capsuleShape = RoundedCornerShape(percent = 50)
    val animationScope = rememberCoroutineScope()
    val pillHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .graphicsLayer {
                    val offset = pillHighlight.offset
                    val p = pillHighlight.pressProgress
                    val maxOffset = size.minDimension.coerceAtLeast(1f)
                    val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                    val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                    val maxDragScale = 4.dp.toPx() / size.height.coerceAtLeast(1f)
                    val angle = atan2(offset.y, offset.x)

                    translationX = dragX
                    translationY = dragY
                    scaleX = 1f + 0.04f * p + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (size.width / size.height.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                    scaleY = 1f + 0.04f * p + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (size.height / size.width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                }
                .liquidGlassSurface(
                    backdrop = backdrop,
                    shape = capsuleShape,
                    blurRadius = 3.dp,
                    refractionHeight = 8.dp,
                    refractionAmount = 12.dp,
                    chromaticAberration = false,
                )
                .clip(capsuleShape)
                .then(pillHighlight.modifier)
                .then(pillHighlight.gestureModifier)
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
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
