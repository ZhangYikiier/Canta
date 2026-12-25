package io.github.samolego.canta.ui.dialog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.material3.Surface
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.app_icon
import io.github.samolego.canta.generated.resources.app_settings
import io.github.samolego.canta.generated.resources.app_size
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.copy_package_name_to_clipboard
import io.github.samolego.canta.generated.resources.inspector_select
import io.github.samolego.canta.generated.resources.inspector_selected
import io.github.samolego.canta.generated.resources.no_description_available
import io.github.samolego.canta.generated.resources.package_name_copied
import io.github.samolego.canta.ui.component.AppBadge
import io.github.samolego.canta.ui.component.AppIconImage
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.CantaBadge
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.DisabledBadge
import io.github.samolego.canta.ui.component.HiddenBadge
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGlassDefaults
import io.github.samolego.canta.ui.component.SuspendedBadge
import io.github.samolego.canta.ui.component.SystemBadge
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.component.rememberUnclippedShadowElevation
import io.github.samolego.canta.ui.component.text.UrlText
import io.github.samolego.canta.util.formatFileSize
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppInfoDialog(
    appInfo: AppInfo,
    platform: CantaPlatform,
    handler: CantaHandler,
    onDismiss: () -> Unit,
    icon: ImageBitmap? = appInfo.icon,
) {
    val scope = rememberCoroutineScope()
    val packageNameCopiedText = stringResource(Res.string.package_name_copied)
    CantaDialog(
        onDismissRequest = onDismiss,
        widthFraction = WIDE_DIALOG_WIDTH,
        buttons = {
            if (appInfo.isUninstalled) {
                LiquidDialogButton(
                    text = stringResource(Res.string.close),
                    icon = Icons.Default.Close,
                    tone = LiquidButtonTone.Neutral,
                    onClick = onDismiss,
                )
            } else {
                LiquidDialogButton(
                    text = stringResource(Res.string.app_settings),
                    icon = Icons.Default.Settings,
                    tone = LiquidButtonTone.Primary,
                    onClick = { scope.launch { handler.openAppDetails(appInfo.packageName) } },
                )
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumns = maxWidth >= 460.dp
            if (useTwoColumns) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.width(200.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconImage(
                                appIconImage = icon,
                                contentDescription = stringResource(Res.string.app_icon, appInfo.name),
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Column {
                                Text(
                                    text = appInfo.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = appInfo.versionName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                appInfo.apkSize?.let { size ->
                                    Text(
                                        text = stringResource(Res.string.app_size, formatFileSize(size)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        PackageNameChip(
                            packageName = appInfo.packageName,
                            onClick = {
                                platform.copyToClipboard(appInfo.packageName)
                                platform.showMessage(packageNameCopiedText)
                            },
                        )
                        AppBadgesFlow(appInfo = appInfo)
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SelectionContainer {
                            UrlText(
                                text = appInfo.description ?: stringResource(Res.string.no_description_available),
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row {
                            AppIconImage(
                                appIconImage = icon,
                                contentDescription = stringResource(Res.string.app_icon, appInfo.name),
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                                Text(
                                    text = appInfo.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = appInfo.versionName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                appInfo.apkSize?.let { size ->
                                    Text(
                                        text = stringResource(Res.string.app_size, formatFileSize(size)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.size(10.dp))
                        PackageNameChip(
                            packageName = appInfo.packageName,
                            onClick = {
                                platform.copyToClipboard(appInfo.packageName)
                                platform.showMessage(packageNameCopiedText)
                            },
                        )
                    }
                    Spacer(modifier = Modifier.size(16.dp))
                    SelectionContainer {
                        UrlText(
                            text = appInfo.description ?: stringResource(Res.string.no_description_available),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating Liquid Glass side inspector pane used in wide landscape mode (Master-Detail layout).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppInspectorPane(
    appInfo: AppInfo,
    icon: ImageBitmap?,
    isSelected: Boolean,
    selectionEnabled: Boolean,
    onToggleSelect: (Boolean) -> Unit,
    platform: CantaPlatform,
    handler: CantaHandler,
    backdrop: Backdrop?,
    surfaceAlpha: Float,
    layerTransform: (GraphicsLayerScope.() -> Unit)? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val packageNameCopiedText = stringResource(Res.string.package_name_copied)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val shape = RoundedCornerShape(if (isExpressive) 28.dp else 24.dp)
    val glassTint = if (isDark) {
        SaltGlassDefaults.DialogDarkTint
    } else {
        SaltGlassDefaults.DialogLightTint
    }

    val containerContent: @Composable () -> Unit = {
        AnimatedContent(
            targetState = appInfo,
            contentKey = { it.packageName },
            transitionSpec = {
                fadeIn(tween(durationMillis = 160)) togetherWith fadeOut(tween(durationMillis = 110))
            },
            label = "inspectorContentSwitch",
            modifier = Modifier
                .fillMaxSize()
                .then(if (isExpressive || backdrop == null) Modifier.alpha(surfaceAlpha) else Modifier),
        ) { targetApp ->
            val scrollState = rememberScrollState()
            val canScroll by remember { derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE } }
            val showTopBlur by remember { derivedStateOf { scrollState.canScrollBackward } }
            val showBottomBlur by remember { derivedStateOf { scrollState.canScrollForward } }
            val topEdgeAlpha by animateFloatAsState(
                targetValue = if (showTopBlur) 1f else 0f,
                animationSpec = tween(durationMillis = 180),
                label = "inspectorTopEdgeAlpha",
            )
            val bottomEdgeAlpha by animateFloatAsState(
                targetValue = if (showBottomBlur) 1f else 0f,
                animationSpec = tween(durationMillis = 180),
                label = "inspectorBottomEdgeAlpha",
            )
            val edgeTint = if (isExpressive) {
                if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest
            } else if (isDark) {
                Color(0xFF262628)
            } else {
                Color(0xFFFFFFFF)
            }
            val innerInspectorBackdrop = if (isExpressive) {
                rememberLayerBackdrop {
                    drawRect(edgeTint)
                    drawContent()
                }
            } else {
                rememberLayerBackdrop {
                    drawContent()
                }
            }
            val scrollFadeModifier = if (!isExpressive && (topEdgeAlpha > 0.005f || bottomEdgeAlpha > 0.005f)) {
                Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (topEdgeAlpha > 0.005f) {
                            val topFadeH = minOf(42.dp.toPx(), size.height * 0.45f)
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
                            val bottomFadeH = minOf(68.dp.toPx(), size.height * 0.45f)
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
            val metaText = targetApp.apkSize?.let { size ->
                "${targetApp.versionName} · ${stringResource(Res.string.app_size, formatFileSize(size))}"
            } ?: targetApp.versionName
            val hasBadges = targetApp.badgeInfo != null ||
                targetApp.isSystemApp ||
                targetApp.isHidden ||
                targetApp.isDisabled ||
                targetApp.isSuspended ||
                targetApp.packageName == CANTA_PACKAGE_NAME

            Box(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxSize().then(scrollFadeModifier)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(innerInspectorBackdrop),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState, enabled = canScroll)
                                .padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 14.dp,
                                    bottom = 64.dp,
                                ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 36.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AppIconImage(
                                    appIconImage = if (targetApp.packageName == appInfo.packageName) icon else targetApp.icon,
                                    contentDescription = stringResource(Res.string.app_icon, targetApp.name),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = targetApp.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = metaText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            PackageNameChip(
                                packageName = targetApp.packageName,
                                onClick = {
                                    platform.copyToClipboard(targetApp.packageName)
                                    platform.showMessage(packageNameCopiedText)
                                },
                            )

                            if (hasBadges) {
                                Spacer(modifier = Modifier.height(6.dp))
                                AppBadgesFlow(appInfo = targetApp)
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.42f),
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            SelectionContainer {
                                UrlText(
                                    text = targetApp.description ?: stringResource(Res.string.no_description_available),
                                )
                            }
                        }
                    }
                }

                ProgressiveEdgeBlur(
                    backdrop = innerInspectorBackdrop,
                    isTop = true,
                    tintColor = edgeTint,
                    visible = showTopBlur,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(46.dp),
                )
                ProgressiveEdgeBlur(
                    backdrop = innerInspectorBackdrop,
                    isTop = false,
                    tintColor = edgeTint,
                    visible = showBottomBlur,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(74.dp),
                )

                val closeBgColor = if (isExpressive) {
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                } else if (isDark) {
                    Color(0xFF3A3A3C).copy(alpha = 0.65f)
                } else {
                    Color.White.copy(alpha = 0.78f)
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .size(32.dp)
                        .clip(CAPSULE_SHAPE)
                        .background(closeBgColor),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiquidDialogButton(
                        text = stringResource(if (isSelected) Res.string.inspector_selected else Res.string.inspector_select),
                        icon = if (isSelected) Icons.Default.Check else Icons.Default.CheckBoxOutlineBlank,
                        tone = if (isSelected) LiquidButtonTone.Primary else LiquidButtonTone.Neutral,
                        enabled = selectionEnabled,
                        height = 40.dp,
                        horizontalPadding = 12.dp,
                        backdrop = if (isExpressive) null else innerInspectorBackdrop,
                        modifier = Modifier.weight(1f),
                        onClick = { onToggleSelect(!isSelected) },
                    )
                    if (!targetApp.isUninstalled) {
                        LiquidDialogButton(
                            text = stringResource(Res.string.app_settings),
                            icon = Icons.Default.Settings,
                            tone = LiquidButtonTone.Neutral,
                            height = 40.dp,
                            horizontalPadding = 12.dp,
                            backdrop = if (isExpressive) null else innerInspectorBackdrop,
                            modifier = Modifier.weight(1f),
                            onClick = { scope.launch { handler.openAppDetails(targetApp.packageName) } },
                        )
                    }
                }
            }
        }
    }

    if (isExpressive) {
        val m3eShadow = rememberUnclippedShadowElevation(
            targetElevation = if (isDark) 2.dp else 3.dp,
            alpha = surfaceAlpha,
        )
        Surface(
            modifier = modifier
                .then(if (layerTransform != null) Modifier.graphicsLayer(layerTransform) else Modifier)
                .alpha(surfaceAlpha),
            shape = shape,
            color = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                0.75.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.30f),
            ),
            shadowElevation = m3eShadow,
        ) {
            containerContent()
        }
    } else {
        Box(
            modifier = modifier
                .then(if (backdrop == null && layerTransform != null) Modifier.graphicsLayer(layerTransform) else Modifier)
                .liquidGlassSurface(
                    backdrop = backdrop,
                    shape = shape,
                    blurRadius = SaltGlassDefaults.DialogBlurRadius,
                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                    tint = glassTint,
                    chromaticAberration = false,
                    surfaceAlpha = surfaceAlpha,
                    layerTransform = layerTransform,
                )
                .clip(shape),
        ) {
            containerContent()
        }
    }
}

@Composable
private fun PackageNameChip(
    packageName: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CAPSULE_SHAPE)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Default.ContentCopy,
            modifier = Modifier.size(13.dp),
            contentDescription = stringResource(Res.string.copy_package_name_to_clipboard),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = packageName,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppBadgesFlow(appInfo: AppInfo) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        appInfo.badgeInfo?.let { AppBadge(type = it) }
        if (appInfo.isSystemApp) SystemBadge()
        if (appInfo.isHidden) HiddenBadge()
        if (appInfo.isDisabled) DisabledBadge()
        if (appInfo.isSuspended) SuspendedBadge()
        if (appInfo.packageName == CANTA_PACKAGE_NAME) CantaBadge()
    }
}
