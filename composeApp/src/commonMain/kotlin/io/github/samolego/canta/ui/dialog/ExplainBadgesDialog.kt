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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.got_it
import io.github.samolego.canta.ui.component.AppBadge
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import org.jetbrains.compose.resources.stringResource

/** Explains what each bloat-list badge means, enabling progressive edge blur automatically when scrollable. */
@Composable
fun ExplainBadgesDialog(
    onDismissRequest: () -> Unit
) {
    CantaDialog(
        onDismissRequest = onDismissRequest,
        widthFraction = WIDE_DIALOG_WIDTH,
        contentPadding = 20.dp,
        scrollable = true,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.got_it),
                tone = LiquidButtonTone.Primary,
                onClick = onDismissRequest,
            )
        },
    ) {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
        val cardShape = RoundedCornerShape(if (isExpressive) 22.dp else 18.dp)
        val cardColor = if (isExpressive) {
            if (isDark) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLowest
        } else if (isDark) {
            Color(0xFF2C2C2E).copy(alpha = 0.72f)
        } else {
            Color(0xFFF5F5F7).copy(alpha = 0.88f)
        }
        val cardBorder = BorderStroke(
            width = if (isExpressive) 0.5.dp else 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(
                alpha = when {
                    isExpressive && isDark -> 0.16f
                    isExpressive -> 0.22f
                    isDark -> 0.26f
                    else -> 0.40f
                },
            ),
        )

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
        ) {
            val useTwoColumns = maxWidth >= 480.dp
            val entries = AppBadgeInfo.entries

            Column(
                modifier = Modifier.fillMaxWidth(),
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
                                    shape = cardShape,
                                    color = cardColor,
                                    border = cardBorder,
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
        }
    }
}
