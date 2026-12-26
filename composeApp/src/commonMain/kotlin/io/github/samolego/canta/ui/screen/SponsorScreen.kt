package io.github.samolego.canta.ui.screen

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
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
import io.github.samolego.canta.ui.component.ExpressiveMotion
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.SegmentedPillSwitcher
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassCardContainerColor
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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
    val activeBackdrop = if (isExpressive || LocalReducedBlur.current) {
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
                                    SegmentedPillSwitcher(
                                        selectedIndex = if (selectedChannel == SponsorChannel.WECHAT) 0 else 1,
                                        labels = listOf(wechatLabel, alipayLabel),
                                        onSelect = {
                                            selectedChannel = if (it == 0) SponsorChannel.WECHAT else SponsorChannel.ALIPAY
                                        },
                                        height = 44.dp,
                                        isExpressive = isExpressive,
                                        isDark = isDark,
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
                                    SegmentedPillSwitcher(
                                        selectedIndex = if (selectedChannel == SponsorChannel.WECHAT) 0 else 1,
                                        labels = listOf(wechatLabel, alipayLabel),
                                        onSelect = {
                                            selectedChannel = if (it == 0) SponsorChannel.WECHAT else SponsorChannel.ALIPAY
                                        },
                                        height = 44.dp,
                                        isExpressive = isExpressive,
                                        isDark = isDark,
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
