package io.github.samolego.canta.ui.component.fab

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.ui.component.LiquidGlassFab
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler

/**
 * Liquid Glass expandable FAB that first reveals a secondary (top) import action;
 * tapping the primary button again while expanded runs the primary (bottom) create action.
 * Predictive back smoothly collapses the expanded state before leaving the screen.
 */
@Composable
fun ExpandableFAB(
    onBottomClick: () -> Unit,
    bottomDescription: String,
    onTopClick: () -> Unit,
    topDescription: String,
    expandDescription: String,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
) {
    var isExpanded by remember { mutableStateOf(false) }
    var collapseBackProgress by remember { mutableFloatStateOf(0f) }

    PlatformPredictiveBackHandler(
        enabled = isExpanded,
        onProgress = { progress, _ -> collapseBackProgress = progress },
        onCancel = { collapseBackProgress = 0f },
        onBack = {
            collapseBackProgress = 0f
            isExpanded = false
        },
    )

    val expandProgress by animateFloatAsState(
        targetValue = if (isExpanded) (1f - collapseBackProgress).coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium),
        label = "expandFabProgress",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (expandProgress > 0.005f) {
            LiquidGlassFab(
                icon = Icons.Default.Download,
                contentDescription = topDescription,
                backdrop = backdrop,
                size = 48.dp,
                surfaceAlpha = expandProgress,
                onClick = {
                    onTopClick()
                    isExpanded = false
                },
                modifier = Modifier.graphicsLayer {
                    val s = lerp(0.75f, 1f, expandProgress)
                    scaleX = s
                    scaleY = s
                    translationY = 18.dp.toPx() * (1f - expandProgress)
                },
            )
        }

        LiquidGlassFab(
            icon = Icons.Default.Add,
            contentDescription = if (isExpanded) bottomDescription else expandDescription,
            backdrop = backdrop,
            size = 56.dp,
            iconRotation = 45f * expandProgress,
            onClick = {
                if (isExpanded) {
                    onBottomClick()
                }
                isExpanded = !isExpanded
            },
        )
    }
}
