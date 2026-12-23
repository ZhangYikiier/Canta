package io.github.samolego.canta.ui.component

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
}
