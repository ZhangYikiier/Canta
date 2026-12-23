package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.confirm
import io.github.samolego.canta.generated.resources.disable_incomplete
import io.github.samolego.canta.generated.resources.failure_reason_prefix
import io.github.samolego.canta.generated.resources.freeze_incomplete
import io.github.samolego.canta.generated.resources.hide_incomplete
import io.github.samolego.canta.generated.resources.reinstall_incomplete
import io.github.samolego.canta.generated.resources.success_disabled
import io.github.samolego.canta.generated.resources.success_frozen
import io.github.samolego.canta.generated.resources.success_hidden
import io.github.samolego.canta.generated.resources.success_reinstalled
import io.github.samolego.canta.generated.resources.success_suspended
import io.github.samolego.canta.generated.resources.success_unfrozen
import io.github.samolego.canta.generated.resources.success_uninstalled
import io.github.samolego.canta.generated.resources.suspend_incomplete
import io.github.samolego.canta.generated.resources.unconfirmed_packages
import io.github.samolego.canta.generated.resources.unfreeze_incomplete
import io.github.samolego.canta.generated.resources.uninstall_incomplete
import io.github.samolego.canta.generated.resources.view_logs
import io.github.samolego.canta.ui.AppAction
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun OperationIncompleteDialog(
    succeeded: Int,
    unconfirmedPackages: List<String>,
    action: AppAction,
    failureReasons: Map<String, String> = emptyMap(),
    customTitle: String? = null,
    customSuccessMessage: String? = null,
    onViewLogs: (() -> Unit)? = null,
    onDismissRequest: () -> Unit,
) {
    val titleRes = when (action) {
        AppAction.UNINSTALL -> Res.string.uninstall_incomplete
        AppAction.HIDE -> Res.string.hide_incomplete
        AppAction.DISABLE -> Res.string.disable_incomplete
        AppAction.SUSPEND -> Res.string.suspend_incomplete
        AppAction.FREEZE -> Res.string.freeze_incomplete
        AppAction.UNFREEZE -> Res.string.unfreeze_incomplete
        AppAction.REINSTALL -> Res.string.reinstall_incomplete
    }
    val successPlural = when (action) {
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
        title = customTitle ?: stringResource(titleRes),
        scrollable = true,
        buttons = {
            if (onViewLogs != null) {
                LiquidDialogButton(
                    text = stringResource(Res.string.view_logs),
                    tone = LiquidButtonTone.Neutral,
                    onClick = onViewLogs,
                )
            }
            LiquidDialogButton(
                text = stringResource(Res.string.confirm),
                tone = LiquidButtonTone.Primary,
                onClick = onDismissRequest,
            )
        },
    ) {
        if (succeeded > 0) {
            Text(
                text = customSuccessMessage ?: pluralStringResource(successPlural, succeeded, succeeded),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        Text(text = stringResource(Res.string.unconfirmed_packages), style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(8.dp))
        unconfirmedPackages.forEachIndexed { index, pkg ->
            val reason = failureReasons[pkg]?.takeIf { it.isNotBlank() }
            Text(
                text = if (reason != null) {
                    "$pkg\n  ${stringResource(Res.string.failure_reason_prefix, reason)}"
                } else {
                    pkg
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (index < unconfirmedPackages.lastIndex) {
                Spacer(modifier = Modifier.height(if (reason != null) 6.dp else 2.dp))
            }
        }
    }
}
