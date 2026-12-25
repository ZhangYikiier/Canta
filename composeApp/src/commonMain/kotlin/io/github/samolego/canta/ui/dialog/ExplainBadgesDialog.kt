package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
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
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
        ) {
            val useTwoColumns = maxWidth >= 480.dp
            val entries = AppBadgeInfo.entries

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = canScroll)
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = if (useTwoColumns) 16.dp else 20.dp,
                        bottom = 64.dp,
                    ),
                verticalArrangement = if (useTwoColumns) Arrangement.spacedBy(10.dp) else Arrangement.Top,
            ) {
                if (useTwoColumns) {
                    entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { badgeInfo ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.46f),
                                    border = BorderStroke(
                                        0.5.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.38f),
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AppBadge(type = badgeInfo)
                                        Text(
                                            text = badgeInfo.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    entries.forEach { badgeInfo ->
                        Row(
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.weight(2f)) { AppBadge(type = badgeInfo) }
                            Text(
                                badgeInfo.description,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(3f),
                            )
                        }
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
