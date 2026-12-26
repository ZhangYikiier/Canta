package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.about_disclaimer_footer
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.disclaimer
import io.github.samolego.canta.generated.resources.disclaimer_section_backup_body
import io.github.samolego.canta.generated.resources.disclaimer_section_backup_title
import io.github.samolego.canta.generated.resources.disclaimer_section_liability_body
import io.github.samolego.canta.generated.resources.disclaimer_section_liability_title
import io.github.samolego.canta.generated.resources.disclaimer_section_list_body
import io.github.samolego.canta.generated.resources.disclaimer_section_list_title
import io.github.samolego.canta.generated.resources.disclaimer_section_risk_body
import io.github.samolego.canta.generated.resources.disclaimer_section_risk_title
import io.github.samolego.canta.generated.resources.disclaimer_section_scope_body
import io.github.samolego.canta.generated.resources.disclaimer_section_scope_title
import io.github.samolego.canta.generated.resources.never_show_again
import io.github.samolego.canta.generated.resources.proceed
import io.github.samolego.canta.generated.resources.proceed_at_own_risk
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.CheckboxRow
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Shared structured disclaimer body used by both startup and About dialogs. */
@Composable
private fun DisclaimerBody() {
    val sections: List<Pair<StringResource, StringResource>> = listOf(
        Res.string.disclaimer_section_scope_title to Res.string.disclaimer_section_scope_body,
        Res.string.disclaimer_section_risk_title to Res.string.disclaimer_section_risk_body,
        Res.string.disclaimer_section_list_title to Res.string.disclaimer_section_list_body,
        Res.string.disclaimer_section_backup_title to Res.string.disclaimer_section_backup_body,
        Res.string.disclaimer_section_liability_title to Res.string.disclaimer_section_liability_body,
    )
    sections.forEachIndexed { index, (titleRes, bodyRes) ->
        if (index > 0) {
            Spacer(modifier = Modifier.height(12.dp))
        }
        Column {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(bodyRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Startup disclaimer; cancelling closes the app. */
@Composable
fun NoWarrantyDialog(
    onProceed: (neverShowAgain: Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    var neverShowAgain by rememberSaveable { mutableStateOf(false) }

    CantaDialog(
        onDismissRequest = onCancel,
        title = stringResource(Res.string.disclaimer),
        dismissible = false,
        scrollable = true,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.cancel),
                tone = LiquidButtonTone.Neutral,
                onClick = onCancel,
            )
            LiquidDialogButton(
                text = stringResource(Res.string.proceed),
                tone = LiquidButtonTone.Primary,
                onClick = { onProceed(neverShowAgain) },
            )
        },
    ) {
        DisclaimerBody()
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(Res.string.proceed_at_own_risk),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(modifier = Modifier.height(12.dp))
        CheckboxRow(
            checked = neverShowAgain,
            onCheckedChange = { neverShowAgain = it },
            label = stringResource(Res.string.never_show_again),
        )
    }
}

/** Dismissible disclaimer dialog shown from Settings → About. */
@Composable
fun AboutDisclaimerDialog(
    onDismiss: () -> Unit,
) {
    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.disclaimer),
        scrollable = true,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.close),
                tone = LiquidButtonTone.Primary,
                onClick = onDismiss,
            )
        },
    ) {
        DisclaimerBody()
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(Res.string.about_disclaimer_footer),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error,
        )
    }
}
