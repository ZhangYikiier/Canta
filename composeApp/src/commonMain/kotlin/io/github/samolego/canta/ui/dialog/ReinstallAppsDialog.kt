package io.github.samolego.canta.ui.dialog

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.are_you_sure_to_reinstall_apps
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.confirm
import io.github.samolego.canta.generated.resources.reinstall
import io.github.samolego.canta.ui.component.CantaDialog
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
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
            TextButton(onClick = onAgree) { Text(stringResource(Res.string.confirm)) }
        },
    ) {
        Text(stringResource(Res.string.are_you_sure_to_reinstall_apps, appCount))
    }
}
