package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import com.kyant.backdrop.RuntimeShader
import com.kyant.backdrop.asComposeShader
import com.kyant.backdrop.isRuntimeShaderSupported
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.util.currentTimeMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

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
                val delta = change.positionChangeIgnoreConsumed()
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
 * Damped spring drag controller ported from `zly2006/zhihu-plus-plus` /
 * `Kyant0/AndroidLiquidGlass` for silky, velocity-responsive glass droplets.
 */
class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float = 0.001f,
    val initialScale: Float = 1f,
    var pressedScaleX: Float = 78f / 56f,
    var pressedScaleY: Float = 78f / 56f,
    val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit = {},
    val onDragStopped: DampedDragAnimation.(totalDrag: Offset, tapPosition: Offset) -> Unit = { _, _ -> },
    val onDrag: DampedDragAnimation.(size: IntSize, position: Offset, dragAmount: Offset) -> Unit = { _, _, _ -> },
) {
    private val valueAnimationSpec = spring(1f, 1000f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.5f, 300f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, 1000f, 0.001f)
    private val scaleXAnimationSpec = spring(0.6f, 250f, 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, 250f, 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()
    private var pressReleaseJob: Job? = null

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    /** Velocity-driven horizontal stretch factor derived cleanly from [velocity]. */
    val jellyFactorX: Float
        get() {
            val normV = velocity / 10f
            return 1f / (1f - (normV * 0.75f).fastCoerceIn(-0.2f, 0.2f))
        }

    /** Velocity-driven vertical compression factor derived cleanly from [velocity]. */
    val jellyFactorY: Float
        get() {
            val normV = velocity / 10f
            return 1f - (normV * 0.25f).fastCoerceIn(-0.2f, 0.2f)
        }

    /** Magnitude of active velocity deformation (0f..0.25f). */
    val jellyAmount: Float get() = abs(velocity / 10f).fastCoerceIn(0f, 0.25f)

    /** Kept at rest for compatibility with callers such as the top action pill. */
    val tiltDegrees: Float get() = 0f

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        var downPosition = Offset.Zero
        inspectDragGestures(
            onDragStart = { down ->
                down.consume()
                downPosition = down.position
                onDragStarted(down.position)
                press()
            },
            onDragEnd = { lastChange, totalDrag ->
                lastChange.consume()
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
        velocityTracker.resetTracking()
        pressReleaseJob = animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScaleX, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScaleY, scaleYAnimationSpec) }
        }
    }

    fun release() {
        pressReleaseJob?.cancel()
        pressReleaseJob = animationScope.launch {
            withFrameNanos { }
            if (value != targetValue) {
                val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
                val threshold = span * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
            launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
        }
    }

    fun updateValue(newValue: Float) {
        val clamped = newValue.coerceIn(valueRange)
        animationScope.launch {
            valueAnimation.animateTo(clamped, valueAnimationSpec) { updateVelocity() }
        }
    }

    fun snapToValue(newValue: Float) {
        val clamped = newValue.coerceIn(valueRange)
        animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            valueAnimation.snapTo(clamped)
            velocityAnimation.snapTo(0f)
        }
    }

    fun animateToValue(newValue: Float, withPressPulse: Boolean = false) {
        val clamped = newValue.coerceIn(valueRange)
        animationScope.launch {
            if (withPressPulse) {
                mutatorMutex.mutate {
                    press()
                    launch { valueAnimation.animateTo(clamped, valueAnimationSpec) { updateVelocity() } }
                    if (velocity != 0f) {
                        launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                    }
                    release()
                }
            } else {
                valueAnimation.animateTo(clamped, valueAnimationSpec) { updateVelocity() }
            }
        }
    }

    private fun updateVelocity() {
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
        velocityTracker.addPosition(currentTimeMillis(), Offset(value, 0f))
        val targetVelocity = (velocityTracker.calculateVelocity().x / span).coerceIn(-10f, 10f)
        animationScope.launch { velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec) }
    }
}

/**
 * Finger-tracking specular highlight shader overlay for Liquid Glass capsules.
 * Falls back to a soft additive sheen when AGSL runtime shaders are unavailable.
 */
class LiquidInteractiveHighlight(
    private val animationScope: CoroutineScope,
    private val position: (size: Size, offset: Offset) -> Offset = { _, offset -> offset },
    private val ambientAlpha: Float = 0.05f,
    private val maxHighlightAlpha: Float = 0.16f,
    private val radiusScale: Float = 1.35f,
    private val maxRadius: Dp = 128.dp,
) {
    private val pressProgressAnimationSpec = spring(0.65f, 480f, 0.001f)
    private val releaseOffsetAnimationSpec = spring(0.66f, 420f, Offset.VisibilityThreshold)

    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val springOffsetAnimation = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero
    private var activeDragOffset by mutableStateOf(Offset.Zero)
    private var isPointerActive by mutableStateOf(false)
    private var pressJob: Job? = null
    private var releaseJob: Job? = null

    val pressProgress: Float get() = pressProgressAnimation.value
    val offset: Offset get() = if (isPointerActive) activeDragOffset else springOffsetAnimation.value

    private val shader by lazy(LazyThreadSafetyMode.NONE) {
        if (isRuntimeShaderSupported()) {
            RuntimeShader(
                """
uniform float2 size;
layout(color) uniform half4 color;
uniform float radius;
uniform float2 position;

half4 main(float2 coord) {
    float dist = distance(coord, position);
    float intensity = smoothstep(radius, radius * 0.22, dist);
    return color * intensity;
}"""
            )
        } else {
            null
        }
    }

    val modifier: Modifier = LiquidInteractiveHighlightElement(this)

    internal fun drawHighlight(scope: ContentDrawScope) {
        with(scope) {
            val progress = pressProgressAnimation.value
            if (progress > 0f) {
                val activeShader = shader
                if (activeShader != null) {
                    if (ambientAlpha > 0f) {
                        drawRect(Color.White.copy(alpha = ambientAlpha * progress), blendMode = BlendMode.Plus)
                    }
                    if (maxHighlightAlpha > 0f) {
                        activeShader.apply {
                            val pos = position(size, startPosition + offset)
                            setFloatUniform("size", size.width, size.height)
                            setColorUniform("color", Color.White.copy(alpha = maxHighlightAlpha * progress))
                            val effectiveRadius = minOf(size.minDimension * radiusScale, maxRadius.toPx()).coerceAtLeast(1f)
                            setFloatUniform("radius", effectiveRadius)
                            setFloatUniform(
                                "position",
                                pos.x.fastCoerceIn(0f, size.width),
                                pos.y.fastCoerceIn(0f, size.height),
                            )
                        }
                        drawRect(ShaderBrush(activeShader.asComposeShader()), blendMode = BlendMode.Plus)
                    }
                } else {
                    val fallbackAlpha = (ambientAlpha + maxHighlightAlpha * 0.70f).coerceAtMost(0.18f)
                    if (fallbackAlpha > 0f) {
                        drawRect(Color.White.copy(alpha = fallbackAlpha * progress), blendMode = BlendMode.Plus)
                    }
                }
            }
        }
    }

    val gestureModifier: Modifier = Modifier.pointerInput(animationScope) {
        inspectDragGestures(
            onDragStart = { down ->
                val existingOffset = if (isPointerActive) activeDragOffset else springOffsetAnimation.value
                releaseJob?.cancel()
                pressJob?.cancel()
                startPosition = down.position - existingOffset
                activeDragOffset = existingOffset
                isPointerActive = true
                pressJob = animationScope.launch {
                    pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec)
                }
            },
            onDragEnd = { _, _ ->
                val releaseStart = activeDragOffset
                releaseJob?.cancel()
                pressJob?.cancel()
                releaseJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    springOffsetAnimation.snapTo(releaseStart)
                    isPointerActive = false
                    springOffsetAnimation.animateTo(Offset.Zero, releaseOffsetAnimationSpec)
                }
                pressJob = animationScope.launch {
                    pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec)
                }
            },
            onDragCancel = {
                val releaseStart = activeDragOffset
                releaseJob?.cancel()
                pressJob?.cancel()
                releaseJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    springOffsetAnimation.snapTo(releaseStart)
                    isPointerActive = false
                    springOffsetAnimation.animateTo(Offset.Zero, releaseOffsetAnimationSpec)
                }
                pressJob = animationScope.launch {
                    pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec)
                }
            },
        ) { change, _ ->
            activeDragOffset = change.position - startPosition
        }
    }
}

private data class LiquidInteractiveHighlightElement(
    val highlight: LiquidInteractiveHighlight,
) : ModifierNodeElement<LiquidInteractiveHighlightNode>() {
    override fun create(): LiquidInteractiveHighlightNode =
        LiquidInteractiveHighlightNode(highlight)

    override fun update(node: LiquidInteractiveHighlightNode) {
        node.highlight = highlight
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "liquidInteractiveHighlight"
        properties["highlight"] = highlight
    }
}

private class LiquidInteractiveHighlightNode(
    var highlight: LiquidInteractiveHighlight,
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    override fun ContentDrawScope.draw() {
        if (!currentValueOf(LocalReducedBlur)) {
            highlight.drawHighlight(this)
        }
        drawContent()
    }
}
