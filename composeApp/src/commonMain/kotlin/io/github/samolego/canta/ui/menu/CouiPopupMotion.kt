package io.github.samolego.canta.ui.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Converts ColorOS `SpringData(damping, response)` into a Compose [SpringSpec],
 * matching `Costben/coui17` (`stiffness = (2π / response)²`).
 */
internal fun <T> couiFolmeSpring(
    damping: Float,
    response: Float,
    visibilityThreshold: T? = null,
): SpringSpec<T> {
    val stiffness = ((2.0 * PI / response) * (2.0 * PI / response)).toFloat()
    return spring(dampingRatio = damping, stiffness = stiffness, visibilityThreshold = visibilityThreshold)
}

/** Motion constants ported from `Costben/coui17` (`ListPopupDefaults` & `PopupGravityMotion`). */
internal object CouiPopupMotionDefaults {
    // Three independent waves per direction (path / scale / opacity).
    val PathEnterSpec: SpringSpec<Float> =
        couiFolmeSpring(damping = 0.935f, response = 0.29f, visibilityThreshold = 0.001f)
    val PathExitSpec: SpringSpec<Float> =
        couiFolmeSpring(damping = 1f, response = 0.26f, visibilityThreshold = 0.001f)

    val ScaleEnterSpec: SpringSpec<Float> =
        couiFolmeSpring(damping = 0.90f, response = 0.40f, visibilityThreshold = 0.001f)
    val ScaleExitSpec: SpringSpec<Float> =
        couiFolmeSpring(damping = 1f, response = 0.21f, visibilityThreshold = 0.001f)

    val AlphaEnterSpec: SpringSpec<Float> =
        couiFolmeSpring(damping = 1f, response = 0.27f, visibilityThreshold = 0.001f)
    val AlphaExitSpec: SpringSpec<Float> =
        couiFolmeSpring(damping = 1f, response = 0.23f, visibilityThreshold = 0.001f)

    val BackResetSpec: SpringSpec<Float> =
        couiFolmeSpring(damping = 0.90f, response = 0.30f, visibilityThreshold = 0.001f)

    const val ExitTouchPassThroughAlpha: Float = 0.1f

    // Shared drag-highlight mask springs (`COUITouchRecyclerView`).
    val ItemPressSpring: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 438.65f)
    val ItemMoveSpring: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 1754.6f)
    const val ItemPressMinVisibleProgress: Float = 0.7f

    // Hover tint matching `coui_color_hover` / `coui_color_hover_dark`.
    val ItemPressLight: Color = Color(0x14000000)
    val ItemPressDark: Color = Color(0x26FFFFFF)

    // Adaptive Bezier gravity arc parameters (`PopupGravityMotion.Default`).
    const val GravityDistanceMinPx: Float = 30f
    const val GravityDistanceMaxPx: Float = 400f
    const val GravityArcMaxPx: Float = 130f
    const val PathControlP1T: Float = 0.35f
    const val PathControlP2T: Float = 0.65f
}

/**
 * Cubic Bezier gravity arc evaluated by the popup path spring (`BezierGravityPathGeometry`).
 * The spring drives `t` from 0 to 1 (underdamped on entry, so `t` may slightly overshoot past 1).
 */
@Immutable
internal data class CouiBezierGravityPath(
    val ax: Float,
    val ay: Float,
    val p1x: Float,
    val p1y: Float,
    val p2x: Float,
    val p2y: Float,
    val bx: Float,
    val by: Float,
) {
    fun pointAt(t: Float): Offset {
        val inv = 1f - t
        val inv2 = inv * inv
        val t2 = t * t
        val inv3 = inv2 * inv
        val t3 = t2 * t
        val w1 = inv2 * 3f * t
        val w2 = inv * 3f * t2
        return Offset(
            x = ax * inv3 + p1x * w1 + p2x * w2 + bx * t3,
            y = ay * inv3 + p1y * w1 + p2y * w2 + by * t3,
        )
    }

    companion object {
        val Zero = CouiBezierGravityPath(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    }
}

/**
 * Port of `BezierGravityPathMath.controlPoints`: builds an arc from [startOffsetFromCenter]
 * to `Offset.Zero` (the menu center) that sags downward proportionally to chord diagonalness.
 */
internal fun buildCouiGravityPath(startOffsetFromCenter: Offset): CouiBezierGravityPath {
    val dx = -startOffsetFromCenter.x
    val dy = -startOffsetFromCenter.y
    val len = sqrt(dx * dx + dy * dy)
    if (len < 1f) {
        return CouiBezierGravityPath(
            ax = startOffsetFromCenter.x,
            ay = startOffsetFromCenter.y,
            p1x = startOffsetFromCenter.x,
            p1y = startOffsetFromCenter.y,
            p2x = 0f,
            p2y = 0f,
            bx = 0f,
            by = 0f,
        )
    }

    val span = CouiPopupMotionDefaults.GravityDistanceMaxPx - CouiPopupMotionDefaults.GravityDistanceMinPx
    val distFraction = ((len - CouiPopupMotionDefaults.GravityDistanceMinPx) / span).coerceIn(0f, 1f)
    val absDx = abs(dx)
    val absDy = abs(dy)
    val gravity = CouiPopupMotionDefaults.GravityArcMaxPx * distFraction *
        (min(absDx, absDy) / (max(absDx, absDy) + 1e-4f))

    val invLen = 1f / len
    var normalX = -dy * invLen
    var normalY = invLen * dx
    if (normalY < 0f) {
        normalX = -normalX
        normalY = -normalY
    }
    val offsetX: Float
    val offsetY: Float
    if (abs(normalY) >= 0.001f) {
        offsetX = normalX * gravity
        offsetY = normalY * gravity
    } else {
        offsetX = 0f
        offsetY = gravity
    }

    val p1T = CouiPopupMotionDefaults.PathControlP1T
    val p2T = CouiPopupMotionDefaults.PathControlP2T
    return CouiBezierGravityPath(
        ax = startOffsetFromCenter.x,
        ay = startOffsetFromCenter.y,
        p1x = startOffsetFromCenter.x + p1T * dx + offsetX,
        p1y = startOffsetFromCenter.y + p1T * dy + offsetY,
        p2x = startOffsetFromCenter.x + p2T * dx + offsetX,
        p2y = startOffsetFromCenter.y + p2T * dy + offsetY,
        bx = 0f,
        by = 0f,
    )
}

/**
 * Holds the three independent ColorOS 17 popup motion waves (path, scale, alpha),
 * the predictive-back Animatable, and derived mount / touch pass-through flags.
 */
@Stable
internal class CouiPopupTransitionState(
    private val scope: CoroutineScope,
    private val visibleProvider: () -> Boolean,
) {
    val pathProgress = Animatable(0f)
    val scaleProgress = Animatable(0f)
    val alphaProgress = Animatable(0f)
    val backProgress = Animatable(0f)
    private var backJob: Job? = null
    var mounted by mutableStateOf(false)

    val isMounted: Boolean get() = visibleProvider() || mounted

    val passTouches: Boolean by derivedStateOf {
        !visibleProvider() || alphaProgress.value < CouiPopupMotionDefaults.ExitTouchPassThroughAlpha
    }

    val interactionEnabled: Boolean
        get() = visibleProvider() && backProgress.value == 0f

    val effectivePath: Float
        get() = pathProgress.value * (1f - backProgress.value).coerceIn(0f, 1f)

    val effectiveScale: Float
        get() = (scaleProgress.value * (1f - backProgress.value)).coerceAtLeast(0f)

    val effectiveAlpha: Float
        get() = (alphaProgress.value * (1f - backProgress.value)).coerceIn(0f, 1f)

    fun onBackProgress(progress: Float) {
        backJob?.cancel()
        val clamped = progress.coerceIn(0f, 1f)
        backJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            backProgress.snapTo(clamped)
        }
    }

    fun onBackCancel() {
        backJob?.cancel()
        backJob = scope.launch {
            backProgress.animateTo(0f, CouiPopupMotionDefaults.BackResetSpec)
        }
    }

    internal fun cancelBackJob() {
        backJob?.cancel()
        backJob = null
    }
}

/** Drives a [CouiPopupTransitionState] with COUI 17's three-wave open/close choreography. */
@Composable
internal fun rememberCouiPopupTransition(
    visible: Boolean,
): CouiPopupTransitionState {
    var latestVisible by remember { mutableStateOf(visible) }
    latestVisible = visible

    val scope = rememberCoroutineScope()
    val state = remember(scope) {
        CouiPopupTransitionState(
            scope = scope,
            visibleProvider = { latestVisible },
        )
    }

    LaunchedEffect(visible) {
        if (visible) {
            state.cancelBackJob()
            if (!state.mounted) {
                state.pathProgress.snapTo(0f)
                state.scaleProgress.snapTo(0f)
                state.alphaProgress.snapTo(0f)
                state.backProgress.snapTo(0f)
                state.mounted = true
            } else if (state.backProgress.value > 0f) {
                val remain = (1f - state.backProgress.value).coerceIn(0f, 1f)
                state.pathProgress.snapTo(state.pathProgress.value * remain)
                state.scaleProgress.snapTo(state.scaleProgress.value * remain)
                state.alphaProgress.snapTo(state.alphaProgress.value * remain)
                state.backProgress.snapTo(0f)
            }
            launch { state.pathProgress.animateTo(1f, CouiPopupMotionDefaults.PathEnterSpec) }
            launch { state.scaleProgress.animateTo(1f, CouiPopupMotionDefaults.ScaleEnterSpec) }
            launch { state.alphaProgress.animateTo(1f, CouiPopupMotionDefaults.AlphaEnterSpec) }
        } else {
            if (!state.mounted) return@LaunchedEffect
            state.cancelBackJob()
            // Bake committed backProgress into the three waves so exit continues monotonically with zero pop-back.
            val remain = (1f - state.backProgress.value).coerceIn(0f, 1f)
            if (remain < 0.999f) {
                state.pathProgress.snapTo(state.pathProgress.value * remain)
                state.scaleProgress.snapTo(state.scaleProgress.value * remain)
                state.alphaProgress.snapTo(state.alphaProgress.value * remain)
                state.backProgress.snapTo(0f)
            }
            launch { state.pathProgress.animateTo(0f, CouiPopupMotionDefaults.PathExitSpec) }
            launch { state.scaleProgress.animateTo(0f, CouiPopupMotionDefaults.ScaleExitSpec) }
            state.alphaProgress.animateTo(0f, CouiPopupMotionDefaults.AlphaExitSpec)
            state.pathProgress.snapTo(0f)
            state.scaleProgress.snapTo(0f)
            state.alphaProgress.snapTo(0f)
            state.backProgress.snapTo(0f)
            state.mounted = false
        }
    }

    return state
}
