package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import io.github.samolego.canta.generated.resources.disclaimer_scroll_to_bottom_countdown
import io.github.samolego.canta.generated.resources.disclaimer_section_scope_body
import io.github.samolego.canta.generated.resources.disclaimer_section_scope_title
import io.github.samolego.canta.generated.resources.never_show_again
import io.github.samolego.canta.generated.resources.proceed
import io.github.samolego.canta.generated.resources.proceed_at_own_risk
import io.github.samolego.canta.generated.resources.proceed_countdown
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.CheckboxRow
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val DISCLAIMER_COUNTDOWN_SECONDS = 5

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

/** Startup disclaimer; cancelling closes the app. Requires scrolling to bottom + 5s countdown before continuing. */
@Composable
fun NoWarrantyDialog(
    onProceed: (neverShowAgain: Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    var neverShowAgain by rememberSaveable { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    var hasReachedBottom by rememberSaveable { mutableStateOf(false) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(DISCLAIMER_COUNTDOWN_SECONDS) }

    val haptic = LocalHapticFeedback.current
    val atBottom by remember(scrollState) {
        derivedStateOf {
            val max = scrollState.maxValue
            max < Int.MAX_VALUE && (max == 0 || scrollState.value >= max - 8)
        }
    }
    LaunchedEffect(atBottom) {
        if (atBottom && !hasReachedBottom) {
            hasReachedBottom = true
            if (scrollState.maxValue > 0) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
    LaunchedEffect(hasReachedBottom) {
        if (!hasReachedBottom) return@LaunchedEffect
        while (remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
        }
    }

    val canProceed = hasReachedBottom && remainingSeconds == 0
    val proceedLabel = when {
        !hasReachedBottom -> stringResource(Res.string.disclaimer_scroll_to_bottom_countdown, DISCLAIMER_COUNTDOWN_SECONDS)
        remainingSeconds > 0 -> stringResource(Res.string.proceed_countdown, remainingSeconds)
        else -> stringResource(Res.string.proceed)
    }

    CantaDialog(
        onDismissRequest = onCancel,
        title = stringResource(Res.string.disclaimer),
        dismissible = false,
        scrollable = true,
        scrollState = scrollState,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.cancel),
                tone = LiquidButtonTone.Neutral,
                onClick = onCancel,
            )
            LiquidDialogButton(
                text = proceedLabel,
                tone = LiquidButtonTone.Primary,
                enabled = canProceed,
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
