package io.github.samolego.canta.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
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
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassCardContainerColor
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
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

                val statementBlock: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isTwoColumn) 4.dp else 20.dp),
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
                }

                val sponsorCard: @Composable () -> Unit = {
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

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 440.dp)
                            .padding(horizontal = if (isTwoColumn) 0.dp else 16.dp),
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
                                onSelect = { selectedChannel = it },
                            )

                            Spacer(modifier = Modifier.height(22.dp))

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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 260.dp)
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        scaleX = qrScale
                                        scaleY = qrScale
                                    },
                                shape = qrFrameShape,
                                // Always keep pure white behind QR codes so scanners work reliably in dark mode.
                                color = Color.White,
                                border = BorderStroke(
                                    width = 0.75.dp,
                                    color = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFE2E7F0),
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
                                            onLongClick = {
                                                if (isSaving) return@combinedClickable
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
                                            },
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

                            Spacer(modifier = Modifier.height(18.dp))

                            AnimatedContent(
                                targetState = selectedChannel,
                                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                                label = "sponsorCaptionSwitch",
                            ) { channel ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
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
                                        textAlign = TextAlign.Center,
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
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .horizontalSafeDrawingPadding()
                        .padding(
                            top = statusBarTop + if (isTwoColumn) 64.dp else 72.dp,
                            bottom = navBottom + 36.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (isTwoColumn) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 900.dp)
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(0.85f)) {
                                statementBlock()
                            }
                            Box(
                                modifier = Modifier.weight(1.15f),
                                contentAlignment = Alignment.Center,
                            ) {
                                sponsorCard()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 480.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            statementBlock()
                            sponsorCard()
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
private fun SponsorSegmentedSwitcher(
    selectedChannel: SponsorChannel,
    wechatLabel: String,
    alipayLabel: String,
    isExpressive: Boolean,
    isDark: Boolean,
    onSelect: (SponsorChannel) -> Unit,
) {
    val density = LocalDensity.current
    val trackColor = when {
        isExpressive -> MaterialTheme.colorScheme.surfaceContainerHighest
        isDark -> Color(0xFF232A38)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val indicatorColor = when {
        isExpressive -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val activeTextColor = when {
        isExpressive -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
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
            animationSpec = if (isExpressive) ExpressiveMotion.SpatialSpring else spring(
                dampingRatio = 0.82f,
                stiffness = 480f,
            ),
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
                            onClick = { onSelect(channel) },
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
