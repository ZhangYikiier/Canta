package io.github.samolego.canta.ui.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.app.Filter
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.only_system
import io.github.samolego.canta.ui.component.ExpandIcon
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.LocalLiquidGlassEnabled
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import org.jetbrains.compose.resources.stringResource

/**
 * In-window Liquid Glass filter popover anchored below the top-right action pill.
 */
@Composable
fun FiltersMenu(
    showMenu: Boolean,
    onDismiss: () -> Unit,
    appListViewModel: AppListViewModel,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    liquidGlassEnabled: Boolean = LocalLiquidGlassEnabled.current,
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 64.dp, end = 24.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        AnimatedVisibility(
            visible = showMenu,
            enter = scaleIn(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                initialScale = 0.76f,
                transformOrigin = TransformOrigin(0.82f, 0f),
            ) + fadeIn(tween(170)),
            exit = scaleOut(
                animationSpec = tween(140),
                targetScale = 0.84f,
                transformOrigin = TransformOrigin(0.82f, 0f),
            ) + fadeOut(tween(120)),
        ) {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val glassTint = if (isDark) {
                Color(0xFF181818).copy(alpha = 0.58f)
            } else {
                Color(0xFFFCFCFC).copy(alpha = 0.54f)
            }
            val shape = RoundedCornerShape(22.dp)

            Column(
                modifier = Modifier
                    .width(216.dp)
                    .graphicsLayer {
                        val s = 1f - 0.12f * backProgress
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.45f * backProgress
                        transformOrigin = TransformOrigin(0.82f, 0f)
                    }
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        enabled = liquidGlassEnabled,
                        shape = shape,
                        blurRadius = 4.dp,
                        refractionHeight = 8.dp,
                        refractionAmount = 12.dp,
                        tint = glassTint,
                        chromaticAberration = false,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val toggleSystem = { enabled: Boolean ->
                    appListViewModel.onlySystem = enabled
                    if (enabled && appListViewModel.selectedFilter == Filter.user) {
                        appListViewModel.selectedFilter = Filter.any
                    }
                }
                GlassFilterChip(
                    text = stringResource(Res.string.only_system),
                    isSelected = appListViewModel.onlySystem,
                    onClick = { toggleSystem(!appListViewModel.onlySystem) },
                    trailingContent = {
                        Checkbox(
                            checked = appListViewModel.onlySystem,
                            onCheckedChange = toggleSystem,
                        )
                    },
                )

                GlassFilterChip(
                    text = appListViewModel.selectedFilter.name,
                    isSelected = filtersExpanded,
                    onClick = { filtersExpanded = !filtersExpanded },
                    trailingContent = { ExpandIcon(filtersExpanded) },
                )

                AnimatedVisibility(
                    visible = filtersExpanded,
                    enter = expandVertically(
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                    ) + fadeIn(),
                    exit = shrinkVertically(
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
                    ) + fadeOut(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Filter.availableFilters.forEach { filter ->
                            GlassFilterChip(
                                text = filter.name,
                                isSelected = appListViewModel.selectedFilter == filter,
                                onClick = {
                                    appListViewModel.selectedFilter = filter
                                    if (filter == Filter.user && appListViewModel.onlySystem) {
                                        appListViewModel.onlySystem = false
                                    }
                                    filtersExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassFilterChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val chipColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.14f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.06f else 0.04f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(chipColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        trailingContent?.invoke()
    }
}
