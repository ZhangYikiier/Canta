package io.github.samolego.canta.ui.menu

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.app.Filter
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.only_system
import io.github.samolego.canta.ui.component.ExpandIcon
import io.github.samolego.canta.ui.component.LiquidInteractiveHighlight
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * In-window Liquid Glass filter popover anchored below the top-right action pill.
 */
@Composable
fun FiltersMenu(
    showMenu: Boolean,
    onDismiss: () -> Unit,
    appListViewModel: AppListViewModel,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
) {
    var filtersExpanded by remember { mutableStateOf(false) }
    var backProgress by remember { mutableFloatStateOf(0f) }

    PlatformPredictiveBackHandler(
        enabled = showMenu,
        onProgress = { progress, _ -> backProgress = progress },
        onCancel = { backProgress = 0f },
        onBack = {
            backProgress = 0f
            onDismiss()
        },
    )

    val menuProgress by animateFloatAsState(
        targetValue = if (showMenu) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium),
        label = "filtersMenuProgress",
    )
    if (!showMenu && menuProgress <= 0.005f) return

    val effectiveAlpha = (menuProgress * (1f - 0.45f * backProgress)).fastCoerceIn(0f, 1f)
    val appearScale = lerp(0.82f, 1f, menuProgress)

    if (showMenu) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val isLandscape = maxWidth > maxHeight
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val maxMenuHeight = (maxHeight - statusBarTop - navBottom - 80.dp).coerceAtLeast(140.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 64.dp, end = 24.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
        run {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val glassTint = if (isDark) {
                Color(0xFF181818).copy(alpha = 0.48f)
            } else {
                Color(0xFFFCFCFC).copy(alpha = 0.42f)
            }
            val shape = RoundedCornerShape(22.dp)

            val onlySystemLabel = stringResource(Res.string.only_system)
            val toggleSystem = { enabled: Boolean ->
                appListViewModel.onlySystem = enabled
                if (enabled && appListViewModel.selectedFilter == Filter.user) {
                    appListViewModel.selectedFilter = Filter.any
                }
            }

            val entries = buildList {
                add(
                    GlassSlidingMenuEntry(
                        key = "only_system",
                        showDividerBelow = false,
                        onActivate = { toggleSystem(!appListViewModel.onlySystem) },
                    ) { isHovered ->
                        GlassFilterChipContent(
                            text = onlySystemLabel,
                            isSelected = appListViewModel.onlySystem,
                            isHovered = isHovered,
                            trailingContent = {
                                Checkbox(
                                    checked = appListViewModel.onlySystem,
                                    onCheckedChange = null,
                                )
                            },
                        )
                    },
                )
                add(
                    GlassSlidingMenuEntry(
                        key = "filter_header",
                        showDividerBelow = filtersExpanded,
                        onActivate = { filtersExpanded = !filtersExpanded },
                    ) { isHovered ->
                        GlassFilterChipContent(
                            text = appListViewModel.selectedFilter.name,
                            isSelected = filtersExpanded,
                            isHovered = isHovered,
                            trailingContent = { ExpandIcon(filtersExpanded) },
                        )
                    },
                )
                if (filtersExpanded) {
                    Filter.availableFilters.forEach { filter ->
                        val isSelected = appListViewModel.selectedFilter == filter
                        add(
                            GlassSlidingMenuEntry(
                                key = "filter_${filter.name}",
                                showDividerBelow = false,
                                onActivate = {
                                    appListViewModel.selectedFilter = filter
                                    if (filter == Filter.user && appListViewModel.onlySystem) {
                                        appListViewModel.onlySystem = false
                                    }
                                    filtersExpanded = false
                                },
                            ) { isHovered ->
                                GlassFilterChipContent(
                                    text = filter.name,
                                    isSelected = isSelected,
                                    isHovered = isHovered,
                                    trailingContent = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                )
                            },
                        )
                    }
                }
            }

            val animationScope = rememberCoroutineScope()
            val menuHighlight = remember(animationScope, isDark) {
                LiquidInteractiveHighlight(
                    animationScope = animationScope,
                    ambientAlpha = 0f,
                    maxHighlightAlpha = if (isDark) 0.10f else 0.04f,
                )
            }

            Box(
                modifier = Modifier
                    .width(216.dp)
                    .then(if (isLandscape) Modifier.heightIn(max = maxMenuHeight) else Modifier)
                    .graphicsLayer {
                        val offset = menuHighlight.offset
                        val p = menuHighlight.pressProgress
                        val maxOffset = 72.dp.toPx().coerceAtLeast(1f)
                        val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                        val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                        val maxDragScale = 4.dp.toPx() / size.minDimension.coerceAtLeast(1f)
                        val angle = atan2(offset.y, offset.x)

                        val backScale = (1f - 0.12f * backProgress) * appearScale
                        translationX = dragX
                        translationY = dragY
                        scaleX = backScale * (1f + 0.02f * p + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (size.width / size.height.coerceAtLeast(1f)).fastCoerceAtMost(1f))
                        scaleY = backScale * (1f + 0.02f * p + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (size.height / size.width.coerceAtLeast(1f)).fastCoerceAtMost(1f))
                        transformOrigin = TransformOrigin(0.82f, 0f)
                    }
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        shape = shape,
                        blurRadius = 4.dp,
                        refractionHeight = 8.dp,
                        refractionAmount = 12.dp,
                        tint = glassTint,
                        chromaticAberration = false,
                        surfaceAlpha = effectiveAlpha,
                    )
                    .clip(shape)
                    .then(menuHighlight.modifier)
                    .then(if (!isLandscape) menuHighlight.gestureModifier else Modifier)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.84f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                    .then(if (!isLandscape) Modifier.padding(8.dp) else Modifier),
            ) {
                Box(modifier = Modifier.alpha(effectiveAlpha)) {
                    if (isLandscape) {
                        GlassScrollableMenuList(
                            entries = entries,
                            verticalSpacing = 3.dp,
                            contentPadding = PaddingValues(8.dp),
                        )
                    } else {
                        GlassSlidingMenuList(
                            entries = entries,
                            verticalSpacing = 3.dp,
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun GlassFilterChipContent(
    text: String,
    isSelected: Boolean,
    isHovered: Boolean,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val chipColor = when {
        isHovered -> Color.Transparent
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.05f else 0.03f)
    }
    val itemScale by animateFloatAsState(
        targetValue = if (isHovered) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "filterItemHoverScale",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = itemScale
                scaleY = itemScale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(chipColor)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected || isHovered) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected || isHovered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        trailingContent?.invoke()
    }
}
