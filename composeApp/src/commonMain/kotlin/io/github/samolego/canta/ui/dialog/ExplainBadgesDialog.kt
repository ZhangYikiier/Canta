package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.got_it
import io.github.samolego.canta.ui.component.AppBadge
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import org.jetbrains.compose.resources.stringResource

/** Explains what each bloat-list badge means, with content scrolling behind a soft progressive blur. */
@Composable
fun ExplainBadgesDialog(
    onDismissRequest: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val edgeTint = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFAF9FC)
    val listBackdrop = rememberLayerBackdrop {
        drawRect(edgeTint)
        drawContent()
    }
    val listState = rememberLazyListState()

    CantaDialog(
        onDismissRequest = onDismissRequest,
        widthFraction = WIDE_DIALOG_WIDTH,
        contentPadding = 0.dp,
        scrollable = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp, max = 500.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .layerBackdrop(listBackdrop),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 20.dp,
                        bottom = 78.dp,
                    ),
                ) {
                    items(AppBadgeInfo.entries) { badgeInfo ->
                        Row(modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth()) {
                            Box(modifier = Modifier.weight(2f)) { AppBadge(type = badgeInfo) }
                            Text(
                                badgeInfo.description,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(3f)
                            )
                        }
                    }
                }
            }

            ProgressiveEdgeBlur(
                backdrop = listBackdrop,
                isTop = true,
                tintColor = edgeTint,
                visible = listState.canScrollBackward,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(48.dp),
            )
            ProgressiveEdgeBlur(
                backdrop = listBackdrop,
                isTop = false,
                tintColor = edgeTint,
                visible = listState.canScrollForward,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(78.dp),
            )

            LiquidDialogButton(
                text = stringResource(Res.string.got_it),
                tone = LiquidButtonTone.Primary,
                backdrop = listBackdrop,
                onClick = onDismissRequest,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}
