package io.github.samolego.canta.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.sponsor_alipay
import io.github.samolego.canta.generated.resources.sponsor_alipay_caption
import io.github.samolego.canta.generated.resources.sponsor_alipay_hint
import io.github.samolego.canta.generated.resources.sponsor_headline
import io.github.samolego.canta.generated.resources.sponsor_qr_content_desc
import io.github.samolego.canta.generated.resources.sponsor_qr_save_failed
import io.github.samolego.canta.generated.resources.sponsor_qr_saved
import io.github.samolego.canta.generated.resources.sponsor_subtitle
import io.github.samolego.canta.generated.resources.sponsor_title
import io.github.samolego.canta.generated.resources.sponsor_wechat
import io.github.samolego.canta.generated.resources.sponsor_wechat_caption
import io.github.samolego.canta.generated.resources.sponsor_wechat_hint
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.DampedDragAnimation
import io.github.samolego.canta.ui.component.ExpressiveMotion
import io.github.samolego.canta.ui.component.LiquidInteractiveHighlight
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassCardContainerColor
import io.github.samolego.canta.ui.component.rememberUnclippedShadowElevation
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.tanh

private enum class SponsorChannel(
    val drawable: DrawableResource,
    val resourcePath: String,
    val fileName: String,
) {
    WECHAT(
        drawable = Res.drawable.sponsor_wechat,
        resourcePath = "drawable/sponsor_wechat.jpg",
        fileName = "CantaNeo_WeChat_Sponsor.jpg",
    ),
    ALIPAY(
        drawable = Res.drawable.sponsor_alipay,
        resourcePath = "drawable/sponsor_alipay.jpg",
        fileName = "CantaNeo_Alipay_Sponsor.jpg",
    ),
}

@Composable
fun SponsorScreen(
    platform: CantaPlatform,
    onNavigateBack: () -> Unit,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageBg = if (isExpressive) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val activeBackdrop = if (isExpressive) {
        null
    } else {
        rememberLayerBackdrop {
            drawRect(pageBg)
            drawContent()
        }
    }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()
    val showTopBlur by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var selectedChannel by rememberSaveable { mutableStateOf(SponsorChannel.WECHAT) }
    var isSaving by remember { mutableStateOf(false) }

    val savedMessage = stringResource(Res.string.sponsor_qr_saved)
    val saveFailedMessage = stringResource(Res.string.sponsor_qr_save_failed)
    val wechatLabel = stringResource(Res.string.sponsor_wechat)
    val alipayLabel = stringResource(Res.string.sponsor_alipay)

    CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
        Box(modifier = Modifier.fillMaxSize().background(pageBg)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) {
                val isTwoColumn = maxWidth > maxHeight && maxWidth >= 640.dp
                val canScroll by remember(scrollState) { derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE } }
                val cardShape = RoundedCornerShape(if (isExpressive) 32.dp else 28.dp)
                val cardColor = if (isExpressive) {
                    if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest
                } else {
                    liquidGlassCardContainerColor()
                }
                val cardBorder = BorderStroke(
                    width = if (isExpressive) 0.5.dp else 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = when {
                            isExpressive && isDark -> 0.16f
                            isExpressive -> 0.20f
                            isDark -> 0.30f
                            else -> 0.45f
                        },
                    ),
                )

                val onSaveQrLongClick: () -> Unit = {
                    if (!isSaving) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val channel = selectedChannel
                        isSaving = true
                        scope.launch {
                            try {
                                val bytes = Res.readBytes(channel.resourcePath)
                                val saved = platform.saveImageToGallery(
                                    fileName = channel.fileName,
                                    mimeType = "image/jpeg",
                                    bytes = bytes,
                                )
                                platform.showMessage(if (saved) savedMessage else saveFailedMessage)
                            } catch (_: Exception) {
                                platform.showMessage(saveFailedMessage)
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                }

                val captionContent: @Composable (Alignment.Horizontal, TextAlign) -> Unit = { align, textAlign ->
                    AnimatedContent(
                        targetState = selectedChannel,
                        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                        label = "sponsorCaptionSwitch",
                    ) { channel ->
                        Column(
                            horizontalAlignment = align,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (channel == SponsorChannel.WECHAT) {
                                        Res.string.sponsor_wechat_caption
                                    } else {
                                        Res.string.sponsor_alipay_caption
                                    },
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isExpressive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = textAlign,
                            )
                            Text(
                                text = stringResource(
                                    if (channel == SponsorChannel.WECHAT) {
                                        Res.string.sponsor_wechat_hint
                                    } else {
                                        Res.string.sponsor_alipay_hint
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = textAlign,
                            )
                        }
                    }
                }

                if (isTwoColumn) {
                    val availableHeight = (maxHeight - statusBarTop - navBottom - 72.dp).coerceAtLeast(180.dp)
                    val landscapeQrSize = (availableHeight - 36.dp).coerceIn(160.dp, 250.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState, enabled = canScroll)
                            .horizontalSafeDrawingPadding()
                            .padding(
                                top = statusBarTop + 56.dp,
                                bottom = navBottom + 16.dp,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 880.dp)
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(28.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start,
                            ) {
                                Text(
                                    text = stringResource(Res.string.sponsor_headline),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = if (isExpressive) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(Res.string.sponsor_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Box(modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp)) {
                                    SponsorSegmentedSwitcher(
                                        selectedChannel = selectedChannel,
                                        wechatLabel = wechatLabel,
                                        alipayLabel = alipayLabel,
                                        isExpressive = isExpressive,
                                        isDark = isDark,
                                        surfaceBackgroundColor = pageBg,
                                        onSelect = { selectedChannel = it },
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                captionContent(Alignment.Start, TextAlign.Start)
                            }
                            Box(
                                modifier = Modifier.weight(0.9f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = cardShape,
                                    color = cardColor,
                                    border = cardBorder,
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp,
                                ) {
                                    Box(modifier = Modifier.padding(14.dp)) {
                                        SponsorQrFrame(
                                            selectedChannel = selectedChannel,
                                            wechatLabel = wechatLabel,
                                            alipayLabel = alipayLabel,
                                            isExpressive = isExpressive,
                                            isDark = isDark,
                                            onLongClick = onSaveQrLongClick,
                                            modifier = Modifier.size(landscapeQrSize),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .horizontalSafeDrawingPadding()
                            .padding(
                                top = statusBarTop + 72.dp,
                                bottom = navBottom + 36.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 480.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.sponsor_headline),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = if (isExpressive) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(Res.string.sponsor_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 440.dp)
                                    .padding(horizontal = 16.dp),
                                shape = cardShape,
                                color = cardColor,
                                border = cardBorder,
                                tonalElevation = 0.dp,
                                shadowElevation = 0.dp,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    SponsorSegmentedSwitcher(
                                        selectedChannel = selectedChannel,
                                        wechatLabel = wechatLabel,
                                        alipayLabel = alipayLabel,
                                        isExpressive = isExpressive,
                                        isDark = isDark,
                                        surfaceBackgroundColor = cardColor,
                                        onSelect = { selectedChannel = it },
                                    )
                                    Spacer(modifier = Modifier.height(22.dp))
                                    SponsorQrFrame(
                                        selectedChannel = selectedChannel,
                                        wechatLabel = wechatLabel,
                                        alipayLabel = alipayLabel,
                                        isExpressive = isExpressive,
                                        isDark = isDark,
                                        onLongClick = onSaveQrLongClick,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 260.dp)
                                            .aspectRatio(1f),
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                    captionContent(Alignment.CenterHorizontally, TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }

            ProgressiveEdgeBlur(
                backdrop = activeBackdrop,
                isTop = true,
                tintColor = pageBg,
                visible = showTopBlur,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop + 76.dp),
            )
            ScreenTopBar(
                onNavigateBack = onNavigateBack,
                title = {
                    Text(
                        text = stringResource(Res.string.sponsor_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                backdrop = activeBackdrop,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun SponsorQrFrame(
    selectedChannel: SponsorChannel,
    wechatLabel: String,
    alipayLabel: String,
    isExpressive: Boolean,
    isDark: Boolean,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val qrInteraction = remember { MutableInteractionSource() }
    val qrPressed by qrInteraction.collectIsPressedAsState()
    val qrScale by animateFloatAsState(
        targetValue = if (qrPressed) 0.965f else 1f,
        animationSpec = if (isExpressive) ExpressiveMotion.SpatialSpring else spring(
            dampingRatio = 0.76f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "sponsorQrScale",
    )
    val qrFrameShape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = qrScale
            scaleY = qrScale
        },
        shape = qrFrameShape,
        // Always keep pure white behind QR codes so scanners work reliably in dark mode.
        color = Color.White,
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFE5E5EA),
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(qrFrameShape)
                .combinedClickable(
                    interactionSource = qrInteraction,
                    indication = null,
                    onClick = {},
                    onLongClick = onLongClick,
                )
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = selectedChannel,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.96f)) togetherWith
                        (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.96f))
                },
                label = "sponsorQrSwitch",
            ) { channel ->
                val channelName = if (channel == SponsorChannel.WECHAT) wechatLabel else alipayLabel
                Image(
                    painter = painterResource(channel.drawable),
                    contentDescription = stringResource(
                        Res.string.sponsor_qr_content_desc,
                        channelName,
                    ),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun SponsorSegmentedSwitcher(
    selectedChannel: SponsorChannel,
    wechatLabel: String,
    alipayLabel: String,
    isExpressive: Boolean,
    isDark: Boolean,
    surfaceBackgroundColor: Color,
    onSelect: (SponsorChannel) -> Unit,
) {
    val density = LocalDensity.current
    if (!isExpressive) {
        val channels = remember(wechatLabel, alipayLabel) {
            listOf(
                SponsorChannel.WECHAT to wechatLabel,
                SponsorChannel.ALIPAY to alipayLabel,
            )
        }
        val tabsCount = channels.size
        val selectedIndex = if (selectedChannel == SponsorChannel.WECHAT) 0 else 1
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val haptic = LocalHapticFeedback.current
        val animationScope = rememberCoroutineScope()
        val innerPadPx = with(density) { 4.dp.toPx() }
        val tapSlopPx = with(density) { 12.dp.toPx() }

        val activeTextColor = if (isDark) Color.White else Color.Black
        val inactiveTextColor = if (isDark) Color(0xFF98989F) else Color(0xFF6C6C70)
        val trackColor = Color(0xFF787880).copy(alpha = if (isDark) 0.24f else 0.12f)
        val trackBorderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f)
        val restPillBg = if (isDark) Color(0xFF48484A) else Color.White
        val restPillBorderColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.04f)

        var committedIndex by remember { mutableIntStateOf(selectedIndex) }
        var lastHapticSlot by remember { mutableIntStateOf(selectedIndex) }
        var tabWidthPx by remember { mutableFloatStateOf(1f) }
        var barWidthPx by remember { mutableFloatStateOf(1f) }
        val overPullX = remember { Animatable(0f) }
        var overPullJob by remember { mutableStateOf<Job?>(null) }
        val currentOnSelect by rememberUpdatedState(onSelect)

        fun fingerToSlot(x: Float): Float {
            val raw = (x - innerPadPx) / tabWidthPx.coerceAtLeast(1f) - 0.5f
            val mapped = if (isLtr) raw else (tabsCount - 1) - raw
            return mapped.fastCoerceIn(0f, (tabsCount - 1).toFloat())
        }

        val drag = remember(animationScope, tabsCount, isLtr) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedIndex.toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                initialScale = 1f,
                pressedScaleX = 1.14f,
                pressedScaleY = 50f / 38f,
                onDragStarted = { pos ->
                    overPullJob?.cancel()
                    overPullJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        overPullX.snapTo(0f)
                    }
                    val target = fingerToSlot(pos.x)
                    lastHapticSlot = target.fastRoundToInt()
                    if (target.fastRoundToInt() != committedIndex) {
                        animateToValue(target)
                    }
                },
                onDrag = { _, pos, _ ->
                    val rawOver = when {
                        pos.x < 0f -> pos.x
                        pos.x > barWidthPx -> pos.x - barWidthPx
                        else -> 0f
                    }
                    overPullJob?.cancel()
                    overPullJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        overPullX.snapTo(rawOver)
                    }
                    val slot = fingerToSlot(pos.x)
                    val rounded = slot.fastRoundToInt()
                    if (rounded != lastHapticSlot) {
                        lastHapticSlot = rounded
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    updateValue(slot)
                },
                onDragStopped = { totalDrag, tapPosition ->
                    overPullJob?.cancel()
                    overPullJob = animationScope.launch {
                        overPullX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f))
                    }
                    val isTap = abs(totalDrag.x) < tapSlopPx
                    val targetIndex = if (isTap) {
                        val raw = if (isLtr) {
                            (tapPosition.x - innerPadPx) / tabWidthPx.coerceAtLeast(1f)
                        } else {
                            tabsCount - (tapPosition.x - innerPadPx) / tabWidthPx.coerceAtLeast(1f)
                        }
                        raw.toInt().fastCoerceIn(0, tabsCount - 1)
                    } else {
                        targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    }
                    if (isTap && targetIndex != committedIndex) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    committedIndex = targetIndex
                    lastHapticSlot = targetIndex
                    animateToValue(targetIndex.toFloat())
                    currentOnSelect(if (targetIndex == 0) SponsorChannel.WECHAT else SponsorChannel.ALIPAY)
                },
            )
        }

        val interactiveHighlight = remember(animationScope, drag) {
            LiquidInteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    val x = if (isLtr) {
                        innerPadPx + (drag.value + 0.5f) * tabWidthPx
                    } else {
                        size.width - innerPadPx - (drag.value + 0.5f) * tabWidthPx
                    }
                    Offset(x, size.height / 2f)
                },
            )
        }

        LaunchedEffect(selectedIndex) {
            if (selectedIndex != committedIndex) {
                committedIndex = selectedIndex
                lastHapticSlot = selectedIndex
                drag.animateToValue(selectedIndex.toFloat(), withPressPulse = true)
            }
        }

        val surfaceBackdrop = rememberCanvasBackdrop {
            drawRect(surfaceBackgroundColor)
        }
        val trackBackdrop = rememberLayerBackdrop()
        val combinedBackdrop = rememberCombinedBackdrop(surfaceBackdrop, trackBackdrop)
        val dropletProgress = drag.pressProgress

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .then(interactiveHighlight.gestureModifier)
                .graphicsLayer {
                    val offset = interactiveHighlight.offset
                    val maxOffset = size.minDimension.coerceAtLeast(1f)
                    val maxLean = 4.dp.toPx()
                    val normSlot = (drag.value / (tabsCount - 1).toFloat()) * 2f - 1f
                    val mappedSlot = if (isLtr) normSlot else -normSlot
                    translationX = mappedSlot * drag.pressProgress * maxLean +
                        3.dp.toPx() * tanh(overPullX.value / 36.dp.toPx())
                    translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            barWidthPx = maxWidthPx
            val computedTabWidthPx = ((maxWidthPx - innerPadPx * 2f) / tabsCount).coerceAtLeast(1f)
            val halfWidthDp = with(density) { computedTabWidthPx.toDp() }
            tabWidthPx = computedTabWidthPx

            val indicatorTranslationX = if (isLtr) {
                drag.value * computedTabWidthPx
            } else {
                (tabsCount - 1 - drag.value) * computedTabWidthPx
            }
            val restPillAlpha = (1f - dropletProgress).fastCoerceIn(0f, 1f)

            // Layer 1: Pure neutral recessed track with base labels whose colors track the droplet position.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CAPSULE_SHAPE)
                    .background(trackColor, CAPSULE_SHAPE)
                    .border(0.75.dp, trackBorderColor, CAPSULE_SHAPE)
                    .then(interactiveHighlight.modifier)
                    .then(drag.modifier)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                channels.forEachIndexed { index, (_, label) ->
                    val activeWeight = (1f - abs(drag.value - index) / 0.65f).fastCoerceIn(0f, 1f)
                    val itemColor = lerpColor(inactiveTextColor, activeTextColor, activeWeight)
                    val isVisuallySelected = drag.value.fastRoundToInt() == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isVisuallySelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = itemColor,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Layer 2: Permanently mounted hidden concentric inner capsule backdrop sampled by Layer 3.
            Box(
                modifier = Modifier
                    .clearAndSetSemantics { }
                    .alpha(0f)
                    .layerBackdrop(trackBackdrop)
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(trackColor, CAPSULE_SHAPE)
                    .then(
                        if (dropletProgress > 0.005f) {
                            Modifier.border(
                                width = 0.75.dp,
                                color = Color.White.copy(alpha = (if (isDark) 0.25f else 0.75f) * dropletProgress),
                                shape = CAPSULE_SHAPE,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .width(halfWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = indicatorTranslationX
                        }
                        .background(restPillBg.copy(alpha = restPillBg.alpha * restPillAlpha), CAPSULE_SHAPE),
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    channels.forEach { (_, label) ->
                        val labelScale = lerp(1f, 1.12f, dropletProgress)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = labelScale
                                    scaleY = labelScale
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = activeTextColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Layer 3: Permanently mounted optical Liquid Glass droplet lens (alpha stays 1f -> zero shadow clipping).
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(halfWidthDp)
                    .height(38.dp)
                    .graphicsLayer {
                        translationX = indicatorTranslationX
                    }
                    .drawBackdrop(
                        backdrop = combinedBackdrop,
                        shape = { CAPSULE_SHAPE },
                        effects = {
                            if (dropletProgress > 0.005f) {
                                lens(
                                    refractionHeight = 12f.dp.toPx() * dropletProgress,
                                    refractionAmount = 16f.dp.toPx() * dropletProgress,
                                    depthEffect = true,
                                    chromaticAberration = true,
                                )
                            }
                        },
                        highlight = {
                            Highlight.Default.copy(
                                alpha = lerp(if (isDark) 0.20f else 0.40f, 1f, dropletProgress),
                            )
                        },
                        shadow = {
                            val restAlpha = if (isDark) 0.20f else 0.08f
                            val dragAlpha = if (isDark) 0.28f else 0.14f
                            Shadow(
                                radius = lerp(6f, 18f, dropletProgress).dp,
                                offset = DpOffset(0.dp, lerp(2f, 4f, dropletProgress).dp),
                                color = Color.Black.copy(alpha = lerp(restAlpha, dragAlpha, dropletProgress)),
                            )
                        },
                        innerShadow = {
                            InnerShadow(
                                radius = 7.dp * dropletProgress,
                                offset = DpOffset(0.dp, 1.dp),
                                color = Color.Black.copy(alpha = if (isDark) 0.22f else 0.12f),
                                alpha = dropletProgress,
                            )
                        },
                        layerBlock = {
                            scaleX = drag.scaleX
                            scaleY = drag.scaleY
                            val velocity = drag.velocity / 10f
                            scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val progress = drag.pressProgress
                            drawRect(
                                Color.White.copy(alpha = (if (isDark) 0.10f else 0.24f) * progress),
                            )
                        },
                    ),
            )
        }
        return
    }

    val haptic = LocalHapticFeedback.current
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val indicatorColor = MaterialTheme.colorScheme.secondaryContainer
    val activeTextColor = MaterialTheme.colorScheme.onSecondaryContainer
    val inactiveTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CAPSULE_SHAPE)
            .background(trackColor)
            .padding(4.dp),
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val halfWidthPx = totalWidthPx / 2f
        val halfWidthDp = with(density) { halfWidthPx.toDp() }
        val targetIndex = if (selectedChannel == SponsorChannel.WECHAT) 0f else 1f
        val indicatorProgress by animateFloatAsState(
            targetValue = targetIndex,
            animationSpec = ExpressiveMotion.SpatialSpring,
            label = "sponsorTabIndicator",
        )

        Box(
            modifier = Modifier
                .width(halfWidthDp)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = indicatorProgress * halfWidthPx
                }
                .clip(CAPSULE_SHAPE)
                .background(indicatorColor),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            listOf(
                SponsorChannel.WECHAT to wechatLabel,
                SponsorChannel.ALIPAY to alipayLabel,
            ).forEach { (channel, label) ->
                val isSelected = selectedChannel == channel
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) activeTextColor else inactiveTextColor,
                    animationSpec = tween(durationMillis = 160),
                    label = "sponsorTabTextColor",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CAPSULE_SHAPE)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (channel != selectedChannel) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(channel)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
