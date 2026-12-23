package io.github.samolego.canta.ui.dialog

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.confirm
import io.github.samolego.canta.generated.resources.success
import io.github.samolego.canta.generated.resources.success_disabled
import io.github.samolego.canta.generated.resources.success_frozen
import io.github.samolego.canta.generated.resources.success_hidden
import io.github.samolego.canta.generated.resources.success_reinstalled
import io.github.samolego.canta.generated.resources.success_suspended
import io.github.samolego.canta.generated.resources.success_unfrozen
import io.github.samolego.canta.generated.resources.success_uninstalled
import io.github.samolego.canta.ui.AppAction
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SuccessDialog(
    count: Int,
    action: AppAction = AppAction.UNINSTALL,
    customMessage: String? = null,
    onDismissRequest: () -> Unit,
) {
    val messagePlural = when (action) {
        AppAction.UNINSTALL -> Res.plurals.success_uninstalled
        AppAction.HIDE -> Res.plurals.success_hidden
        AppAction.DISABLE -> Res.plurals.success_disabled
        AppAction.SUSPEND -> Res.plurals.success_suspended
        AppAction.FREEZE -> Res.plurals.success_frozen
        AppAction.UNFREEZE -> Res.plurals.success_unfrozen
        AppAction.REINSTALL -> Res.plurals.success_reinstalled
    }
    CantaDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(Res.string.success, "🎉"),
        dismissible = false,
        scrollable = true,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.confirm),
                tone = LiquidButtonTone.Primary,
                onClick = onDismissRequest,
            )
        },
    ) {
        Text(
            text = customMessage ?: pluralStringResource(messagePlural, count, count),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
