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
    selectedCount: Int = 0,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    surfaceAlpha: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val saveLabel = stringResource(Res.string.save)
    LiquidActionPill(
        label = if (selectedCount > 0) "$saveLabel (+$selectedCount)" else saveLabel,
        icon = Icons.Default.Save,
        isOperating = false,
        tint = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        backdrop = backdrop,
        surfaceAlpha = surfaceAlpha,
        onClick = onPresetEditFinish,
        modifier = modifier,
    )
}
