package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.got_it
import io.github.samolego.canta.ui.component.AppBadge
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import org.jetbrains.compose.resources.stringResource

/** Explains what each bloat-list badge means, disabling vertical scroll when all rows fit on screen. */
@Composable
fun ExplainBadgesDialog(
    onDismissRequest: () -> Unit
) {
    CantaDialog(
        onDismissRequest = onDismissRequest,
        widthFraction = WIDE_DIALOG_WIDTH,
        contentPadding = 0.dp,
        scrollable = false,
    ) {
        val scrollState = rememberScrollState()
        val canScroll by remember { derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE } }

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
        ) {
            val isLandscape = maxWidth > maxHeight
            val entries = AppBadgeInfo.entries

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = canScroll)
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = if (isLandscape) 16.dp else 20.dp,
                        bottom = if (isLandscape) 18.dp else 64.dp,
                    ),
            ) {
                entries.forEachIndexed { index, badgeInfo ->
                    val isLast = index == entries.lastIndex
                    Row(
                        modifier = Modifier
                            .padding(vertical = if (isLandscape) 6.dp else 8.dp)
                            .fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.weight(2f)) { AppBadge(type = badgeInfo) }
                        Text(
                            badgeInfo.description,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .weight(3f)
                                .then(if (isLandscape && isLast) Modifier.padding(end = 88.dp) else Modifier),
                        )
                    }
                }
            }

            LiquidDialogButton(
                text = stringResource(Res.string.got_it),
                tone = LiquidButtonTone.Primary,
                onClick = onDismissRequest,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}
