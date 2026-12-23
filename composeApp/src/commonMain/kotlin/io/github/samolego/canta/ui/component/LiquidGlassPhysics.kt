package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.fastCoerceIn
import com.kyant.backdrop.RuntimeShader
import com.kyant.backdrop.asComposeShader
import com.kyant.backdrop.isRuntimeShaderSupported
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Observes press/drag gestures without stealing simple taps from children when no drag happens.
 */
suspend fun PointerInputScope.inspectDragGestures(
    onDragStart: (down: PointerInputChange) -> Unit = {},
    onDragEnd: (lastChange: PointerInputChange, totalDrag: Offset) -> Unit = { _, _ -> },
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        onDragStart(down)
        var lastChange = down
        var totalDrag = Offset.Zero
        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.changedToUpIgnoreConsumed()) {
                    lastChange = change
                    onDragEnd(lastChange, totalDrag)
                    return@awaitEachGesture
                }
                val delta = change.positionChange()
                if (delta != Offset.Zero) {
                    totalDrag += delta
                    onDrag(change, delta)
                }
                lastChange = change
            }
            onDragCancel()
        } catch (_: Exception) {
            onDragCancel()
        }
    }
}

/**
 * Damped spring drag controller adapted from `Kyant0/AndroidLiquidGlass` for iOS-style
 * draggable Liquid Glass pill indicators across bottom nav tabs and top bar actions.
 */
class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float = 0.001f,
    val initialScale: Float = 1f,
    val pressedScaleX: Float = 1.22f,
    val pressedScaleY: Float = 1.38f,
    val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit = {},
    val onDragStopped: DampedDragAnimation.(totalDrag: Offset, tapPosition: Offset) -> Unit = { _, _ -> },
    val onDrag: DampedDragAnimation.(size: IntSize, position: Offset, dragAmount: Offset) -> Unit = { _, _, _ -> },
) {
    private val pressProgressAnimationSpec = spring(0.82f, 400f, 0.001f)
    private val scaleXAnimationSpec = spring(0.68f, 300f, 0.001f)
    private val scaleYAnimationSpec = spring(0.68f, 300f, 0.001f)

    private var targetPosition: Float = initialValue
    private var currentPosition by mutableFloatStateOf(initialValue)
    private var currentVelocity by mutableFloatStateOf(0f)
    private var springJob: Job? = null

    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private var pressReleaseJob: Job? = null

    val value: Float get() = currentPosition
    val targetValue: Float get() = targetPosition
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = currentVelocity

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        var downPosition = Offset.Zero
        inspectDragGestures(
            onDragStart = { down ->
                downPosition = down.position
                onDragStarted(down.position)
                press()
            },
            onDragEnd = { _, totalDrag ->
                onDragStopped(totalDrag, downPosition)
                release()
            },
            onDragCancel = {
                onDragStopped(Offset.Zero, downPosition)
                release()
            },
        ) { change, dragAmount ->
            if (abs(dragAmount.x) > 0f || abs(dragAmount.y) > 0f) {
                change.consume()
            }
            onDrag(size, change.position, dragAmount)
        }
    }

    fun press() {
        pressReleaseJob?.cancel()
        pressReleaseJob = animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScaleX, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScaleY, scaleYAnimationSpec) }
        }
    }

    fun release() {
        pressReleaseJob?.cancel()
        pressReleaseJob = animationScope.launch {
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun updateValue(newValue: Float) {
        targetPosition = newValue.coerceIn(valueRange)
        ensureSpringRunning()
    }

    fun snapToValue(newValue: Float) {
        springJob?.cancel()
        val clamped = newValue.coerceIn(valueRange)
        targetPosition = clamped
        currentPosition = clamped
        currentVelocity = 0f
    }

    fun animateToValue(newValue: Float) {
        targetPosition = newValue.coerceIn(valueRange)
        ensureSpringRunning()
    }

    private fun ensureSpringRunning() {
        if (springJob?.isActive == true) return
        springJob = animationScope.launch {
            val stiffness = 520f
            val dampingRatio = 0.84f
            val damping = 2f * dampingRatio * sqrt(stiffness)
            var lastNanos = 0L
            while (isActive) {
                val frameNanos = withFrameNanos { it }
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    continue
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
                lastNanos = frameNanos
                val subDt = dt * 0.5f
                var pos = currentPosition
                var vel = currentVelocity
                repeat(2) {
                    val force = -stiffness * (pos - targetPosition) - damping * vel
                    vel += force * subDt
                    pos += vel * subDt
                }
                currentPosition = pos.coerceIn(valueRange)
                currentVelocity = vel
                if (abs(currentPosition - targetPosition) < 0.0005f && abs(currentVelocity) < 0.005f) {
                    currentPosition = targetPosition
                    currentVelocity = 0f
                    break
                }
            }
        }
    }
}

/**
 * Finger-tracking specular highlight shader overlay for Liquid Glass capsules.
 * Falls back to a soft additive sheen when AGSL runtime shaders are unavailable.
 */
class LiquidInteractiveHighlight(
    private val animationScope: CoroutineScope,
    private val position: (size: Size, offset: Offset) -> Offset = { _, offset -> offset },
) {
    private val pressProgressAnimationSpec = spring(0.55f, 320f, 0.001f)
    private val positionAnimationSpec = spring(0.55f, 320f, Offset.VisibilityThreshold)

    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val positionAnimation = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero
    val pressProgress: Float get() = pressProgressAnimation.value
    val offset: Offset get() = positionAnimation.value - startPosition

    private val shader = if (isRuntimeShaderSupported()) {
        RuntimeShader(
            """
uniform float2 size;
layout(color) uniform half4 color;
uniform float radius;
uniform float2 position;

half4 main(float2 coord) {
    float dist = distance(coord, position);
    float intensity = smoothstep(radius, radius * 0.45, dist);
    return color * intensity;
}"""
        )
    } else {
        null
    }

    val modifier: Modifier = Modifier.drawWithContent {
        val progress = pressProgressAnimation.value
        if (progress > 0f) {
            if (shader != null) {
                drawRect(Color.White.copy(alpha = 0.08f * progress), blendMode = BlendMode.Plus)
                shader.apply {
                    val pos = position(size, positionAnimation.value)
                    setFloatUniform("size", size.width, size.height)
                    setColorUniform("color", Color.White.copy(alpha = 0.16f * progress))
                    setFloatUniform("radius", size.minDimension * 1.45f)
                    setFloatUniform(
                        "position",
                        pos.x.fastCoerceIn(0f, size.width),
                        pos.y.fastCoerceIn(0f, size.height),
                    )
                }
                drawRect(ShaderBrush(shader.asComposeShader()), blendMode = BlendMode.Plus)
            } else {
                drawRect(Color.White.copy(alpha = 0.22f * progress), blendMode = BlendMode.Plus)
            }
        }
        drawContent()
    }

    val gestureModifier: Modifier = Modifier.pointerInput(animationScope) {
        inspectDragGestures(
            onDragStart = { down ->
                startPosition = down.position
                animationScope.launch {
                    launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
                    launch { positionAnimation.snapTo(startPosition) }
                }
            },
            onDragEnd = { _, _ ->
                animationScope.launch {
                    launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                    launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
                }
            },
            onDragCancel = {
                animationScope.launch {
                    launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                    launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
                }
            },
        ) { change, _ ->
            animationScope.launch { positionAnimation.snapTo(change.position) }
        }
    }
}
