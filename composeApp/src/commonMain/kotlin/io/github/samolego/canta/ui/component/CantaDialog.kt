package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Width of dialogs with rich content (lists, requirement steps), as a fraction of the window. */
const val WIDE_DIALOG_WIDTH = 0.9f

/**
 * Modern dialog scaffold shared across Canta.
 * When a screen provides [LocalLiquidBackdrop], renders as an in-window refractive
 * Liquid Glass card with crisp prism rim highlights, spring enter pop, and live
 * predictive-back dismissal. Otherwise falls back to a clean translucent modal dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CantaDialog(
    onDismissRequest: () -> Unit,
    title: String? = null,
    widthFraction: Float? = null,
    dismissible: Boolean = true,
    contentPadding: Dp = 24.dp,
    scrollable: Boolean = contentPadding > 0.dp,
    progressiveEdgeBlur: Boolean = false,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scale = remember { Animatable(0.88f) }
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(16f) }
    val backProgress = remember { Animatable(0f) }
    val backScope = rememberCoroutineScope()
    var backJob by remember { mutableStateOf<Job?>(null) }
    var backEdge by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
            )
        }
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            )
        }
        launch {
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    PlatformPredictiveBackHandler(
        enabled = dismissible,
        onProgress = { progress, edge ->
            backJob?.cancel()
            val clamped = progress.coerceIn(0f, 1f)
            backJob = backScope.launch(start = CoroutineStart.UNDISPATCHED) {
                backProgress.snapTo(clamped)
            }
            backEdge = edge
        },
        onCancel = {
            backJob?.cancel()
            backJob = backScope.launch {
                backProgress.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium))
            }
        },
        onBack = onDismissRequest,
    )

    val backdrop = LocalLiquidBackdrop.current
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(if (isExpressive) 32.dp else 28.dp)
    val direction = if (backEdge == 0) 1f else -1f

    val scrollState = rememberScrollState()
    val canScroll by remember { derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE } }

    val cardBody: @Composable ColumnScope.() -> Unit = {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
        if (scrollable) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState, enabled = canScroll),
                content = content,
            )
        } else {
            content()
        }
        if (buttons != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                content = buttons,
            )
        }
    }

    val bp = backProgress.value
    val cardAlpha = (alpha.value * (1f - 0.48f * bp)).coerceIn(0f, 1f)
    val baseMotionModifier = Modifier.graphicsLayer {
        val currentBp = backProgress.value
        val backScale = 1f - 0.12f * currentBp
        scaleX = scale.value * backScale
        scaleY = scale.value * backScale
        translationX = direction * 24.dp.toPx() * currentBp
        translationY = offsetY.value.dp.toPx()
    }
    val motionModifier = baseMotionModifier.graphicsLayer {
        this.alpha = cardAlpha
    }

    if (backdrop != null || isExpressive) {
        val glassTint = if (isDark) {
            SaltGlassDefaults.DialogDarkTint
        } else {
            SaltGlassDefaults.DialogLightTint
        }
        val scrimAlpha = alpha.value * (1f - 0.55f * bp) * if (isDark) 0.44f else 0.24f

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (dismissible) onDismissRequest() },
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .horizontalSafeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            val isLandscape = maxWidth > maxHeight
            val verticalMargin = if (isLandscape) 14.dp else 24.dp
            val maxCardHeight = (maxHeight - verticalMargin * 2).coerceAtLeast(180.dp).coerceAtMost(680.dp)
            val cardSizeModifier = Modifier
                .padding(horizontal = if (widthFraction != null) 18.dp else 28.dp, vertical = verticalMargin)
                .then(
                    if (widthFraction != null) {
                        Modifier.widthIn(max = if (isLandscape) 660.dp else 520.dp).fillMaxWidth()
                    } else {
                        Modifier.widthIn(min = 280.dp, max = 420.dp).fillMaxWidth()
                    }
                )
                .heightIn(max = maxCardHeight)
            val cardInner: @Composable (Modifier) -> Unit = { innerModifier ->
                val innerHPadding = if (isLandscape && contentPadding >= 20.dp) 20.dp else contentPadding
                val innerVPadding = if (isLandscape && contentPadding >= 20.dp) 18.dp else contentPadding
                if (scrollable && progressiveEdgeBlur) {
                    val density = LocalDensity.current
                    var titleHeightPx by remember { mutableIntStateOf(0) }
                    var buttonsHeightPx by remember { mutableIntStateOf(0) }
                    val topContentPad = if (title == null) {
                        innerVPadding
                    } else if (titleHeightPx > 0) {
                        with(density) { titleHeightPx.toDp() }
                    } else {
                        innerVPadding + 46.dp
                    }
                    val bottomContentPad = if (buttons == null) {
                        innerVPadding
                    } else if (buttonsHeightPx > 0) {
                        with(density) { buttonsHeightPx.toDp() }
                    } else {
                        innerVPadding + 56.dp
                    }

                    val edgeTint = if (isExpressive) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else if (isDark) {
                        Color(0xFF262628)
                    } else {
                        Color(0xFFFFFFFF)
                    }
                    val innerDialogBackdrop = if (isExpressive) {
                        rememberLayerBackdrop {
                            drawRect(edgeTint)
                            drawContent()
                        }
                    } else {
                        rememberLayerBackdrop {
                            drawContent()
                        }
                    }
                    val showTopBlur by remember { derivedStateOf { scrollState.canScrollBackward } }
                    val showBottomBlur by remember { derivedStateOf { scrollState.canScrollForward } }
                    val topEdgeAlpha by animateFloatAsState(
                        targetValue = if (showTopBlur) 1f else 0f,
                        animationSpec = tween(durationMillis = 180),
                        label = "dialogTopEdgeAlpha",
                    )
                    val bottomEdgeAlpha by animateFloatAsState(
                        targetValue = if (showBottomBlur) 1f else 0f,
                        animationSpec = tween(durationMillis = 180),
                        label = "dialogBottomEdgeAlpha",
                    )

                    val scrollFadeModifier = if (!isExpressive && (topEdgeAlpha > 0.005f || bottomEdgeAlpha > 0.005f)) {
                        Modifier
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                if (topEdgeAlpha > 0.005f) {
                                    val topFadeH = minOf((topContentPad + 8.dp).toPx(), size.height * 0.45f)
                                    val topBrush = Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 1f - topEdgeAlpha),
                                        0.72f to Color.Black.copy(alpha = 1f - 0.55f * topEdgeAlpha),
                                        1.0f to Color.Black,
                                        startY = 0f,
                                        endY = topFadeH,
                                    )
                                    drawRect(
                                        brush = topBrush,
                                        size = Size(size.width, topFadeH),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                                if (bottomEdgeAlpha > 0.005f) {
                                    val bottomFadeH = minOf((bottomContentPad + 8.dp).toPx(), size.height * 0.45f)
                                    val startY = size.height - bottomFadeH
                                    val bottomBrush = Brush.verticalGradient(
                                        0.0f to Color.Black,
                                        0.28f to Color.Black.copy(alpha = 1f - 0.55f * bottomEdgeAlpha),
                                        1.0f to Color.Black.copy(alpha = 1f - bottomEdgeAlpha),
                                        startY = startY,
                                        endY = size.height,
                                    )
                                    drawRect(
                                        brush = bottomBrush,
                                        topLeft = Offset(0f, startY),
                                        size = Size(size.width, bottomFadeH),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                            }
                    } else {
                        Modifier
                    }

                    Box(modifier = innerModifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().then(scrollFadeModifier)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .layerBackdrop(innerDialogBackdrop),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(scrollState, enabled = canScroll)
                                        .padding(
                                            start = innerHPadding,
                                            end = innerHPadding,
                                            top = topContentPad,
                                            bottom = bottomContentPad,
                                        ),
                                    content = content,
                                )
                            }
                        }

                        if (title != null) {
                            ProgressiveEdgeBlur(
                                backdrop = innerDialogBackdrop,
                                isTop = true,
                                tintColor = edgeTint,
                                visible = showTopBlur,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(topContentPad + 14.dp),
                            )
                        }
                        if (buttons != null) {
                            ProgressiveEdgeBlur(
                                backdrop = innerDialogBackdrop,
                                isTop = false,
                                tintColor = edgeTint,
                                visible = showBottomBlur,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(bottomContentPad + 14.dp),
                            )
                        }

                        if (title != null) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .fillMaxWidth()
                                    .onSizeChanged { titleHeightPx = it.height }
                                    .padding(
                                        start = innerHPadding,
                                        end = innerHPadding,
                                        top = innerVPadding,
                                        bottom = 14.dp,
                                    ),
                            )
                        }
                        if (buttons != null) {
                            CompositionLocalProvider(
                                LocalLiquidBackdrop provides if (isExpressive) null else innerDialogBackdrop,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .fillMaxWidth()
                                        .onSizeChanged { buttonsHeightPx = it.height }
                                        .padding(
                                            start = innerHPadding,
                                            end = innerHPadding,
                                            top = 14.dp,
                                            bottom = innerVPadding,
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                                    content = buttons,
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = innerModifier
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.86f,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                            )
                            .then(
                                if (isLandscape && contentPadding >= 20.dp) {
                                    Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                                } else {
                                    Modifier.padding(contentPadding)
                                }
                            ),
                        content = cardBody,
                    )
                }
            }
            if (isExpressive) {
                val m3eShadow = rememberUnclippedShadowElevation(
                    targetElevation = 10.dp,
                    alpha = cardAlpha,
                )
                Surface(
                    modifier = cardSizeModifier
                        .then(motionModifier)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.30f),
                    ),
                    shadowElevation = m3eShadow,
                ) {
                    cardInner(Modifier)
                }
            } else {
                val glassLayerTransform: GraphicsLayerScope.() -> Unit = {
                    val currentBp = backProgress.value
                    val backScale = 1f - 0.12f * currentBp
                    scaleX = scale.value * backScale
                    scaleY = scale.value * backScale
                    translationX = direction * 24.dp.toPx() * currentBp
                    translationY = offsetY.value.dp.toPx()
                }
                Box(
                    modifier = cardSizeModifier
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            shape = shape,
                            blurRadius = SaltGlassDefaults.DialogBlurRadius,
                            refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                            refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                            tint = glassTint,
                            chromaticAberration = false,
                            surfaceAlpha = cardAlpha,
                            layerTransform = glassLayerTransform,
                        )
                        .clip(shape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    cardInner(Modifier)
                }
            }
        }
    } else {
        val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.45f)
        val fallbackShadow = rememberUnclippedShadowElevation(
            targetElevation = if (isDark) 12.dp else 8.dp,
            alpha = cardAlpha,
        )
        BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = if (widthFraction != null) Modifier.fillMaxWidth(widthFraction) else Modifier,
            properties = DialogProperties(
                dismissOnBackPress = dismissible,
                dismissOnClickOutside = dismissible,
                usePlatformDefaultWidth = widthFraction == null,
            ),
        ) {
            Surface(
                modifier = motionModifier,
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.75.dp, borderColor),
                tonalElevation = 0.dp,
                shadowElevation = fallbackShadow,
            ) {
                Column(
                    modifier = Modifier
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                        )
                        .padding(contentPadding),
                    content = cardBody,
                )
            }
        }
    }
}
