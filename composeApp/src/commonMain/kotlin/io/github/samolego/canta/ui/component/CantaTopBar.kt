package io.github.samolego.canta.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.kyant.backdrop.effects.blur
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
            searchActive = false
            appListViewModel.searchQuery = ""
        },
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        AnimatedContent(
            targetState = searchActive,
            transitionSpec = {
                (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f)) togetherWith
                    (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                        scaleOut(tween(160, easing = FastOutSlowInEasing), targetScale = 0.96f))
            },
            label = "topBarSearchTransition",
        ) { isSearching ->
            if (!isSearching) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        )
                    }

                    // Right draggable 3-icon Liquid Glass capsule (Search / Filter / More).
                    TopBarDraggableActionsPill(
                        backdrop = backdrop,
                        liquidGlassEnabled = liquidGlassEnabled,
                        activeMenuIndex = activeMenuIndex,
                        onActionSelected = { index ->
                            when (index) {
                                0 -> searchActive = true
                                1 -> onFilterClick()
                                2 -> onMoreClick()
                            }
                        },
                    )
                }
            } else {
                val direction = if (searchBackEdge == 0) 1f else -1f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .graphicsLayer {
                            val scale = 1f - 0.06f * searchBackProgress
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - 0.35f * searchBackProgress
                            translationX = direction * 18.dp.toPx() * searchBackProgress
                        }
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            enabled = liquidGlassEnabled,
                            shape = capsuleShape,
                            blurRadius = 3.dp,
                            refractionHeight = 8.dp,
                            refractionAmount = 12.dp,
                            chromaticAberration = false,
                        )
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconClickButton(
                        onClick = {
                            searchActive = false
                            appListViewModel.searchQuery = ""
                        },
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.back),
                    )

                    TextField(
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(searchFocusRequester),
                        value = appListViewModel.searchQuery,
                        onValueChange = { appListViewModel.searchQuery = it },
                        placeholder = { Text(stringResource(Res.string.search_apps)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {}),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            errorIndicatorColor = Color.Transparent,
                        ),
                    )

                    IconClickButton(
                        onClick = {
                            if (appListViewModel.searchQuery.isNotEmpty()) {
                                appListViewModel.searchQuery = ""
                            } else {
                                searchActive = false
                            }
                        },
                        icon = Icons.Default.Clear,
                        contentDescription = stringResource(Res.string.clear_search),
                    )
                }

                LaunchedEffect(Unit) {
                    searchFocusRequester.requestFocus()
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

    val drag = remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = (activeMenuIndex ?: 0).toFloat(),
            valueRange = 0f..(count - 1).toFloat(),
            initialScale = 1f,
            pressedScale = 1.24f,
            onDragStarted = { pos ->
                val raw = if (isLtr) pos.x / slotWidthPx else count - pos.x / slotWidthPx
                snapToValue(raw.toInt().fastCoerceIn(0, count - 1).toFloat())
            },
            onDrag = { _, dragAmount ->
                val delta = dragAmount.x / slotWidthPx * if (isLtr) 1f else -1f
                updateValue((targetValue + delta).fastCoerceIn(0f, (count - 1).toFloat()))
            },
            onDragStopped = { totalDrag, tapPosition ->
                val targetIndex = if (abs(totalDrag.x) < 10f) {
                    val raw = if (isLtr) tapPosition.x / slotWidthPx else count - tapPosition.x / slotWidthPx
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
    val showStaticHighlight = activeMenuIndex != null && dropletProgress <= 0.01f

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
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Layer 2: Magnified accent copy sampled by the moving droplet lens.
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
                    val scale = lerp(1f, 1.18f, drag.pressProgress)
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

        // Layer 3a: Clean translucent highlight while a menu is open without punching a hole in the glass.
        if (showStaticHighlight) {
            Box(
                modifier = Modifier
                    .padding(horizontal = pad)
                    .width(slotWidth)
                    .height(40.dp)
                    .graphicsLayer {
                        translationX = if (isLtr) {
                            (activeMenuIndex ?: 0) * slotWidthPx
                        } else {
                            (count - 1 - (activeMenuIndex ?: 0)) * slotWidthPx
                        }
                    }
                    .clip(capsuleShape)
                    .background(
                        if (isDark) Color.White.copy(alpha = 0.14f)
                        else Color.Black.copy(alpha = 0.08f)
                    ),
            )
        }

        // Layer 3b: Draggable liquid glass droplet lens active only while pressing/dragging.
        if (dropletProgress > 0.01f) {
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
                        alpha = dropletProgress
                    }
                    .then(
                        if (useRealGlass) {
                            Modifier.drawBackdrop(
                                backdrop = rememberCombinedBackdrop(backdrop, actionsBackdrop),
                                shape = { capsuleShape },
                                effects = {
                                    vibrancy()
                                    blur(2.dp.toPx())
                                    lens(
                                        refractionHeight = 6.dp.toPx() * dropletProgress,
                                        refractionAmount = 9.dp.toPx() * dropletProgress,
                                        depthEffect = true,
                                        chromaticAberration = true,
                                    )
                                },
                                highlight = { Highlight.Default.copy(alpha = dropletProgress * 0.9f) },
                                shadow = { Shadow(alpha = dropletProgress * 0.6f) },
                                innerShadow = {
                                    InnerShadow(
                                        radius = 5.dp * dropletProgress,
                                        alpha = dropletProgress * 0.8f,
                                    )
                                },
                                layerBlock = {
                                    val v = drag.velocity / 10f
                                    val stretch = (v * 0.65f).fastCoerceIn(-0.16f, 0.16f)
                                    val squash = (v * 0.22f).fastCoerceIn(-0.16f, 0.16f)
                                    scaleX = drag.scaleX / (1f - stretch)
                                    scaleY = drag.scaleY * (1f - squash)
                                },
                                onDrawSurface = {
                                    drawRect(
                                        if (isDark) Color.White.copy(alpha = 0.10f * dropletProgress)
                                        else Color.White.copy(alpha = 0.16f * dropletProgress)
                                    )
                                },
                            )
                        } else {
                            Modifier
                                .graphicsLayer {
                                    scaleX = drag.scaleX
                                    scaleY = drag.scaleY
                                }
                                .clip(capsuleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        }
                    ),
            )
        }
    }
}
