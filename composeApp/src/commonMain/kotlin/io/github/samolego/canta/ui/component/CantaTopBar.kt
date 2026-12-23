package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.back
import io.github.samolego.canta.generated.resources.clear_search
import io.github.samolego.canta.generated.resources.filter
import io.github.samolego.canta.generated.resources.more_options
import io.github.samolego.canta.generated.resources.search
import io.github.samolego.canta.generated.resources.search_apps
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Floating clear Liquid Glass top bar.
 * - Left `Canta` capsule supports elastic press-and-drag distortion with specular highlight.
 * - Right 3-icon capsule (Search / Filter / More) supports tap AND press-and-drag droplet lens selection.
 * - Search bar expands smoothly and collapses with live predictive-back tracking.
 */
@Composable
fun CantaTopBar(
    appListViewModel: AppListViewModel,
    onFilterClick: () -> Unit,
    onMoreClick: () -> Unit,
    activeMenuIndex: Int? = null,
    backdrop: Backdrop? = null,
    liquidGlassEnabled: Boolean = true,
) {
    var searchActive by remember { mutableStateOf(false) }
    var searchBackProgress by remember { mutableFloatStateOf(0f) }
    var searchBackEdge by remember { mutableIntStateOf(0) }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val capsuleShape = RoundedCornerShape(percent = 50)
    val animationScope = rememberCoroutineScope()

    PlatformPredictiveBackHandler(
        enabled = searchActive,
        onProgress = { progress, edge ->
            searchBackProgress = progress
            searchBackEdge = edge
        },
        onCancel = { searchBackProgress = 0f },
        onBack = {
            searchBackProgress = 0f
            keyboardController?.hide()
            searchActive = false
            appListViewModel.searchQuery = ""
        },
    )

    val searchProgress by animateFloatAsState(
        targetValue = if (searchActive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
        label = "topBarSearchProgress",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (searchProgress < 0.995f) {
            val topBarAlpha = (1f - searchProgress).fastCoerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val s = lerp(1f, 0.96f, searchProgress)
                        scaleX = s
                        scaleY = s
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left title pill with elastic press-and-drag deformation & specular highlight.
                val titleHighlight = remember(animationScope) {
                    LiquidInteractiveHighlight(animationScope = animationScope)
                }
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .graphicsLayer {
                            val offset = titleHighlight.offset
                            val p = titleHighlight.pressProgress
                            val maxOffset = size.minDimension.coerceAtLeast(1f)
                            val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                            val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                            val maxDragScale = 4.dp.toPx() / size.height.coerceAtLeast(1f)
                            val angle = atan2(offset.y, offset.x)

                            translationX = dragX
                            translationY = dragY
                            scaleX = 1f + 0.04f * p + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (size.width / size.height.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                            scaleY = 1f + 0.04f * p + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (size.height / size.width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                        }
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            enabled = liquidGlassEnabled,
                            shape = capsuleShape,
                            blurRadius = 3.dp,
                            refractionHeight = 8.dp,
                            refractionAmount = 12.dp,
                            chromaticAberration = false,
                            surfaceAlpha = topBarAlpha,
                        )
                        .then(titleHighlight.modifier)
                        .then(titleHighlight.gestureModifier)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = APP_NAME,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.alpha(topBarAlpha),
                    )
                }

                // Right draggable 3-icon Liquid Glass capsule (Search / Filter / More).
                TopBarDraggableActionsPill(
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlassEnabled,
                    activeMenuIndex = activeMenuIndex,
                    surfaceAlpha = topBarAlpha,
                    onActionSelected = { index ->
                        if (!searchActive) {
                            when (index) {
                                0 -> searchActive = true
                                1 -> onFilterClick()
                                2 -> onMoreClick()
                            }
                        }
                    },
                )
            }
        }

        if (searchProgress > 0.005f) {
            LaunchedEffect(searchActive) {
                if (searchActive) {
                    withFrameNanos { }
                    runCatching { searchFocusRequester.requestFocus() }
                    keyboardController?.show()
                } else {
                    keyboardController?.hide()
                }
            }

            val direction = if (searchBackEdge == 0) 1f else -1f
            val searchAlpha = (searchProgress * (1f - 0.35f * searchBackProgress)).fastCoerceIn(0f, 1f)
            val searchHighlight = remember(animationScope) {
                LiquidInteractiveHighlight(animationScope = animationScope)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .graphicsLayer {
                        val offset = searchHighlight.offset
                        val p = searchHighlight.pressProgress
                        val maxOffset = size.minDimension.coerceAtLeast(1f)
                        val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                        val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                        val maxDragScale = 4.dp.toPx() / size.height.coerceAtLeast(1f)
                        val angle = atan2(offset.y, offset.x)

                        val baseScale = lerp(0.95f, 1f, searchProgress) * (1f - 0.06f * searchBackProgress)
                        translationX = dragX + direction * 18.dp.toPx() * searchBackProgress
                        translationY = dragY
                        scaleX = baseScale * (1f + 0.025f * p + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (size.width / size.height.coerceAtLeast(1f)).fastCoerceAtMost(1f))
                        scaleY = baseScale * (1f + 0.04f * p + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (size.height / size.width.coerceAtLeast(1f)).fastCoerceAtMost(1f))
                    }
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        enabled = liquidGlassEnabled,
                        shape = capsuleShape,
                        blurRadius = 3.dp,
                        refractionHeight = 8.dp,
                        refractionAmount = 12.dp,
                        chromaticAberration = false,
                        surfaceAlpha = searchAlpha,
                    )
                    .then(searchHighlight.modifier)
                    .then(searchHighlight.gestureModifier)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.alpha(searchAlpha)) {
                    IconClickButton(
                        onClick = {
                            keyboardController?.hide()
                            searchActive = false
                            appListViewModel.searchQuery = ""
                        },
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.back),
                    )
                }

                BasicTextField(
                    value = appListViewModel.searchQuery,
                    onValueChange = { appListViewModel.searchQuery = it },
                    modifier = Modifier
                        .weight(1f)
                        .alpha(searchAlpha)
                        .focusRequester(searchFocusRequester),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {}),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (appListViewModel.searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.search_apps),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            innerTextField()
                        }
                    },
                )

                Box(modifier = Modifier.alpha(searchAlpha)) {
                    IconClickButton(
                        onClick = {
                            if (appListViewModel.searchQuery.isNotEmpty()) {
                                appListViewModel.searchQuery = ""
                            } else {
                                keyboardController?.hide()
                                searchActive = false
                            }
                        },
                        icon = Icons.Default.Clear,
                        contentDescription = stringResource(Res.string.clear_search),
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBarDraggableActionsPill(
    backdrop: Backdrop?,
    liquidGlassEnabled: Boolean,
    activeMenuIndex: Int?,
    surfaceAlpha: Float = 1f,
    onActionSelected: (Int) -> Unit,
) {
    val items = listOf(
        Icons.Default.Search to stringResource(Res.string.search),
        Icons.Default.FilterAlt to stringResource(Res.string.filter),
        Icons.Default.MoreVert to stringResource(Res.string.more_options),
    )
    val count = items.size
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accentColor = MaterialTheme.colorScheme.primary
    val capsuleShape = RoundedCornerShape(percent = 50)
    val useRealGlass = liquidGlassEnabled && backdrop != null
    val actionsBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()

    val slotWidth = 48.dp
    val pad = 4.dp
    val pillWidth = slotWidth * count + pad * 2
    val slotWidthPx = with(density) { slotWidth.toPx() }
    val padPx = with(density) { pad.toPx() }

    fun fingerToSlot(x: Float): Float {
        val raw = (x - padPx) / slotWidthPx - 0.5f
        val mapped = if (isLtr) raw else (count - 1) - raw
        return mapped.fastCoerceIn(0f, (count - 1).toFloat())
    }

    val drag = remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = (activeMenuIndex ?: 0).toFloat(),
            valueRange = 0f..(count - 1).toFloat(),
            initialScale = 1f,
            pressedScaleX = 1.28f,
            pressedScaleY = 1.46f,
            onDragStarted = { pos ->
                val target = fingerToSlot(pos.x)
                if (activeMenuIndex != null) {
                    animateToValue(target)
                } else {
                    snapToValue(target)
                }
            },
            onDrag = { _, pos, _ ->
                updateValue(fingerToSlot(pos.x))
            },
            onDragStopped = { totalDrag, tapPosition ->
                val targetIndex = if (abs(totalDrag.x) < 10f) {
                    val raw = if (isLtr) {
                        (tapPosition.x - padPx) / slotWidthPx
                    } else {
                        count - (tapPosition.x - padPx) / slotWidthPx
                    }
                    raw.toInt().fastCoerceIn(0, count - 1)
                } else {
                    targetValue.fastRoundToInt().fastCoerceIn(0, count - 1)
                }
                animateToValue(targetIndex.toFloat())
                onActionSelected(targetIndex)
            },
        )
    }

    LaunchedEffect(activeMenuIndex) {
        if (activeMenuIndex != null) {
            drag.animateToValue(activeMenuIndex.toFloat())
        }
    }

    val actionsHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val dropletProgress = drag.pressProgress
    val staticHighlightAlpha = (1f - dropletProgress * 1.5f).fastCoerceIn(0f, 1f) * surfaceAlpha

    Box(
        modifier = Modifier
            .width(pillWidth)
            .height(48.dp)
            .graphicsLayer {
                val offset = actionsHighlight.offset
                val p = actionsHighlight.pressProgress
                val maxOffset = size.minDimension.coerceAtLeast(1f)
                val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                val maxDragScale = 4.dp.toPx() / size.height.coerceAtLeast(1f)
                val angle = atan2(offset.y, offset.x)

                translationX = dragX
                translationY = dragY
                scaleX = 1f + 0.04f * p + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (size.width / size.height.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                scaleY = 1f + 0.04f * p + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (size.height / size.width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Layer 1: Clear Liquid Glass pill housing the 3 top bar icons.
        Row(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassSurface(
                    backdrop = backdrop,
                    enabled = liquidGlassEnabled,
                    shape = capsuleShape,
                    blurRadius = 3.dp,
                    refractionHeight = 8.dp,
                    refractionAmount = 12.dp,
                    chromaticAberration = false,
                    surfaceAlpha = surfaceAlpha,
                )
                .then(actionsHighlight.modifier)
                .then(actionsHighlight.gestureModifier)
                .then(drag.modifier)
                .padding(horizontal = pad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, (icon, desc) ->
                val highlighted = activeMenuIndex == index
                Box(
                    modifier = Modifier
                        .width(slotWidth)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = desc,
                        tint = if (highlighted) accentColor else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .size(22.dp)
                            .alpha(surfaceAlpha),
                    )
                }
            }
        }

        // Layer 2: Transparent magnified accent copy sampled by the moving droplet lens.
        if (useRealGlass) {
            Row(
                modifier = Modifier
                    .clearAndSetSemantics { }
                    .alpha(0f)
                    .layerBackdrop(actionsBackdrop)
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = pad),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { (icon, _) ->
                    val scale = lerp(1f, 1.14f, drag.pressProgress)
                    Box(
                        modifier = Modifier
                            .width(slotWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        // Layer 3a: Clean translucent highlight while a menu is open, crossfading out when pressed.
        if (activeMenuIndex != null && staticHighlightAlpha > 0.005f) {
            val baseHighlightColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            Box(
                modifier = Modifier
                    .padding(horizontal = pad)
                    .width(slotWidth)
                    .height(40.dp)
                    .graphicsLayer {
                        translationX = if (isLtr) {
                            activeMenuIndex * slotWidthPx
                        } else {
                            (count - 1 - activeMenuIndex) * slotWidthPx
                        }
                    }
                    .clip(capsuleShape)
                    .background(baseHighlightColor.copy(alpha = baseHighlightColor.alpha * staticHighlightAlpha)),
            )
        }

        // Layer 3b: Permanently mounted, crystal-clear oversized optical glass droplet lens.
        if (useRealGlass) {
            val combinedBackdrop = rememberCombinedBackdrop(backdrop, actionsBackdrop)
            val lensAlpha = (dropletProgress * surfaceAlpha).fastCoerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .padding(horizontal = pad)
                    .width(slotWidth)
                    .height(40.dp)
                    .graphicsLayer {
                        translationX = if (isLtr) {
                            drag.value * slotWidthPx
                        } else {
                            (count - 1 - drag.value) * slotWidthPx
                        }
                    }
                    .drawBackdrop(
                        backdrop = combinedBackdrop,
                        shape = { capsuleShape },
                        effects = {
                            if (lensAlpha > 0.005f) {
                                vibrancy()
                                lens(
                                    refractionHeight = 12.dp.toPx() * lensAlpha,
                                    refractionAmount = 18.dp.toPx() * lensAlpha,
                                    depthEffect = true,
                                    chromaticAberration = true,
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = lensAlpha * 0.95f) },
                        shadow = {
                            Shadow(
                                radius = 14.dp,
                                offset = DpOffset(0.dp, 4.dp),
                                color = Color.Black.copy(alpha = (if (isDark) 0.34f else 0.14f) * lensAlpha),
                            )
                        },
                        innerShadow = {
                            InnerShadow(
                                radius = 6.dp * lensAlpha,
                                offset = DpOffset(0.dp, 1.dp),
                                color = Color.White.copy(alpha = if (isDark) 0.20f else 0.55f),
                                alpha = lensAlpha * 0.85f,
                            )
                        },
                        layerBlock = {
                            alpha = lensAlpha
                            val v = drag.velocity / 12f
                            val stretch = (v * 0.55f).fastCoerceIn(-0.14f, 0.14f)
                            val squash = (v * 0.20f).fastCoerceIn(-0.14f, 0.14f)
                            scaleX = drag.scaleX / (1f - stretch)
                            scaleY = drag.scaleY * (1f - squash)
                        },
                        onDrawSurface = {
                            drawRect(Color.White.copy(alpha = (if (isDark) 0.04f else 0.05f) * lensAlpha))
                        },
                    ),
            )
        } else if (dropletProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .padding(horizontal = pad)
                    .width(slotWidth)
                    .height(40.dp)
                    .graphicsLayer {
                        translationX = if (isLtr) {
                            drag.value * slotWidthPx
                        } else {
                            (count - 1 - drag.value) * slotWidthPx
                        }
                        alpha = dropletProgress * surfaceAlpha
                        scaleX = drag.scaleX
                        scaleY = drag.scaleY
                    }
                    .clip(capsuleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            )
        }
    }
}
