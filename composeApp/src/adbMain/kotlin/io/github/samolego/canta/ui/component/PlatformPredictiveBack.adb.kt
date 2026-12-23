package io.github.samolego.canta.ui.component

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformPredictiveBackHandler(
    enabled: Boolean,
    onProgress: (progress: Float, swipeEdge: Int) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
) {
    // Predictive back gestures are Android-only; desktop and web are no-ops.
}
