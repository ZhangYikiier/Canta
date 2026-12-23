package io.github.samolego.canta.ui.component.fab

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.save
import io.github.samolego.canta.ui.component.LiquidActionPill
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import org.jetbrains.compose.resources.stringResource

@Composable
fun PresetEditFAB(
    onPresetEditFinish: () -> Unit,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    predictiveBackProgress: Float = 0f,
    swipeEdge: Int = 0,
    surfaceAlpha: Float = 1f,
    modifier: Modifier = Modifier,
) {
    LiquidActionPill(
        label = stringResource(Res.string.save),
        icon = Icons.Default.Save,
        isOperating = false,
        tint = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        backdrop = backdrop,
        predictiveBackProgress = predictiveBackProgress,
        swipeEdge = swipeEdge,
        surfaceAlpha = surfaceAlpha,
        onClick = onPresetEditFinish,
        modifier = modifier,
    )
}
