package io.github.samolego.canta.ui.dialog

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.are_you_sure_to_reinstall_apps
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.confirm
import io.github.samolego.canta.generated.resources.reinstall
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import org.jetbrains.compose.resources.stringResource

@Composable
fun ReinstallAppsDialog(
    appCount: Int,
    onDismiss: () -> Unit,
    onAgree: () -> Unit,
) {
    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.reinstall),
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.cancel),
                tone = LiquidButtonTone.Neutral,
                onClick = onDismiss,
            )
            LiquidDialogButton(
                text = stringResource(Res.string.confirm),
                tone = LiquidButtonTone.Primary,
                onClick = onAgree,
            )
        },
    ) {
        Text(stringResource(Res.string.are_you_sure_to_reinstall_apps, appCount))
    }
}
