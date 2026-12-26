package io.github.samolego.canta.ui.screen

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateSet
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.copy_logs
import io.github.samolego.canta.generated.resources.log_copied
import io.github.samolego.canta.generated.resources.logs
import io.github.samolego.canta.generated.resources.no_logs
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.ExpressiveMotion
import io.github.samolego.canta.ui.component.LiquidGlassFab
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassCardContainerColor
import io.github.samolego.canta.ui.theme.GreenOk
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.util.LogUtils
import org.jetbrains.compose.resources.stringResource

@Composable
fun LogsScreen(
    platform: CantaPlatform,
    onNavigateBack: () -> Unit,
) {
    val logSnapshot by LogUtils.snapshotFlow.collectAsStateWithLifecycle()
    val logs = logSnapshot.entries
    val expandedLogIds = rememberSaveable(
        saver = listSaver<SnapshotStateSet<Long>, Long>(
            save = { it.toList() },
            restore = { mutableStateSetOf<Long>().apply { addAll(it) } },
        ),
    ) { mutableStateSetOf() }
    LaunchedEffect(logs.isEmpty()) {
        if (logs.isEmpty() && expandedLogIds.isNotEmpty()) {
            expandedLogIds.clear()
        }
    }
    val logsCopiedText = stringResource(Res.string.log_copied)
    val listState = rememberLazyGridState()
    val layoutDirection = LocalLayoutDirection.current
    val safeHorizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val safeStart = safeHorizontal.calculateStartPadding(layoutDirection)
    val safeEnd = safeHorizontal.calculateEndPadding(layoutDirection)
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val showTopBlur by remember(listState) { derivedStateOf { listState.canScrollBackward } }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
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

    CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
        Box(modifier = Modifier.fillMaxSize().background(pageBg)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) {
                if (logs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalSafeDrawingPadding(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(Res.string.no_logs),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        state = listState,
                        columns = GridCells.Adaptive(minSize = 340.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp + safeStart,
                            end = 12.dp + safeEnd,
                            top = statusBarTop + 72.dp,
                            bottom = navBottom + 88.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(logs, key = { it.id }) { logEntry ->
                            val isExpanded = logEntry.id in expandedLogIds
                            LogEntryChip(
                                logEntry = logEntry,
                                platform = platform,
                                isDark = isDark,
                                expanded = isExpanded,
                                onToggleExpand = {
                                    if (isExpanded) expandedLogIds.remove(logEntry.id)
                                    else expandedLogIds.add(logEntry.id)
                                },
                            )
                        }
                    }
                }
            }

            ProgressiveEdgeBlur(
                backdrop = activeBackdrop,
                isTop = true,
                tintColor = pageBg,
                visible = logs.isNotEmpty() && showTopBlur,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop + 76.dp),
            )
            ScreenTopBar(
                onNavigateBack = onNavigateBack,
                title = { Text(stringResource(Res.string.logs)) },
                backdrop = activeBackdrop,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            if (logs.isNotEmpty()) {
                LiquidGlassFab(
                    icon = CantaIcons.ContentCopy,
                    contentDescription = stringResource(Res.string.copy_logs),
                    backdrop = activeBackdrop,
                    onClick = {
                        platform.copyToClipboard(logs.joinToString("\n") { it.format() })
                        platform.showMessage(logsCopiedText)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .horizontalSafeDrawingPadding()
                        .padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LogEntryChip(
    logEntry: LogUtils.LogEntry,
    platform: CantaPlatform,
    isDark: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    val logCopiedText = stringResource(Res.string.log_copied)
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val toneColor = when (logEntry.level) {
        LogUtils.LogLevel.INFO -> GreenOk
        LogUtils.LogLevel.WARNING -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        LogUtils.LogLevel.ERROR -> MaterialTheme.colorScheme.error
    }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) (if (isExpressive) 0.968f else 0.985f) else 1f,
        animationSpec = if (isExpressive) ExpressiveMotion.SpatialSpring else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "logCardPressScale",
    )
    val scaleModifier = if (pressScale != 1f) {
        Modifier.graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
    } else {
        Modifier
    }

    if (isExpressive) {
        val corner by animateDpAsState(
            targetValue = when {
                pressed -> 14.dp
                expanded -> 18.dp
                else -> 26.dp
            },
            animationSpec = ExpressiveMotion.SpatialDpSpring,
            label = "logCardExpressiveCorner",
        )
        val containerColor by animateColorAsState(
            targetValue = if (expanded) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.52f else 0.55f)
            } else if (isDark) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
            animationSpec = tween(durationMillis = 180),
            label = "logCardExpressiveColor",
        )
        val solidBadgeBg = when (logEntry.level) {
            LogUtils.LogLevel.INFO -> GreenOk
            LogUtils.LogLevel.WARNING -> Color(0xFFD97706)
            LogUtils.LogLevel.ERROR -> MaterialTheme.colorScheme.error
        }
        val levelIcon = when (logEntry.level) {
            LogUtils.LogLevel.INFO -> CantaIcons.Notes
            LogUtils.LogLevel.WARNING -> CantaIcons.PriorityHigh
            LogUtils.LogLevel.ERROR -> CantaIcons.Error
        }
        val cardShape = RoundedCornerShape(corner)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(scaleModifier)
                .animateContentSize(
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                ),
            color = containerColor,
            border = BorderStroke(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.16f else 0.22f),
            ),
            shape = cardShape,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onToggleExpand,
                        onLongClick = {
                            platform.copyToClipboard(logEntry.format())
                            platform.showMessage(logCopiedText)
                        },
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CAPSULE_SHAPE,
                        color = solidBadgeBg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = levelIcon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = logEntry.level.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = logEntry.tag,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = CAPSULE_SHAPE,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = logEntry.getFormattedTime(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                AnimatedVisibility(visible = expanded) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) {
                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    ) {
                        Text(
                            text = logEntry.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
        return
    }

    val cardShape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(scaleModifier)
            .animateContentSize(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
            ),
        color = liquidGlassCardContainerColor(),
        border = BorderStroke(
            width = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f),
        ),
        shape = cardShape,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onToggleExpand,
                    onLongClick = {
                        platform.copyToClipboard(logEntry.format())
                        platform.showMessage(logCopiedText)
                    },
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CAPSULE_SHAPE,
                    color = toneColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                ) {
                    Text(
                        text = logEntry.level.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = toneColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = logEntry.tag,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = logEntry.getFormattedTime(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
                    )
                    Text(
                        text = logEntry.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}
