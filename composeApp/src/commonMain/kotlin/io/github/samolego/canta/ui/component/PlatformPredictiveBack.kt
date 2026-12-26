package io.github.samolego.canta.ui.component

import androidx.compose.runtime.Composable

/**
 * Multiplatform predictive back gesture hook.
 * On Android it forwards live [BackEventCompat] progress and swipe edge so
 * floating cards/bars can track the gesture smoothly before committing.
 */
@Composable
expect fun PlatformPredictiveBackHandler(
    enabled: Boolean,
    onProgress: (progress: Float, swipeEdge: Int) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
)

/** Standard non-predictive back handler used when predictive back animations are disabled. */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)
