package io.github.samolego.canta.ui.component

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import io.github.samolego.canta.ui.theme.LocalPredictiveBackEnabled
import kotlinx.coroutines.CancellationException

@Composable
actual fun PlatformPredictiveBackHandler(
    enabled: Boolean,
    onProgress: (progress: Float, swipeEdge: Int) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
) {
    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentOnCancel by rememberUpdatedState(onCancel)
    val currentOnBack by rememberUpdatedState(onBack)
    val predictiveEnabled = LocalPredictiveBackEnabled.current

    if (predictiveEnabled) {
        PredictiveBackHandler(enabled = enabled) { progressFlow ->
            try {
                progressFlow.collect { backEvent ->
                    currentOnProgress(backEvent.progress, backEvent.swipeEdge)
                }
                currentOnBack()
            } catch (_: CancellationException) {
                currentOnCancel()
            }
        }
    } else {
        BackHandler(enabled = enabled) {
            currentOnBack()
        }
    }
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(enabled = enabled, onBack = onBack)
}
