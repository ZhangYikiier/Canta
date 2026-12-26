package io.github.samolego.canta.ui.component

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.ui.theme.LocalAppUiStyle

private val APP_TILE_SHAPE = RoundedCornerShape(18.dp)
private val EXPRESSIVE_TILE_SHAPE_REST = RoundedCornerShape(24.dp)
private val APP_ICON_SHAPE = RoundedCornerShape(12.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppTile(
    modifier: Modifier = Modifier,
    appInfo: AppInfo,
    isSelected: Boolean,
    enabled: Boolean = true,
    onCheckChanged: (Boolean) -> Unit,
    onShowDialog: () -> Unit,
    showBorder: Boolean = isSelected,
    isInspected: Boolean = false,
    checkedColor: Color = MaterialTheme.colorScheme.primary,
    checkedBackgroundColor: Color = Color.Unspecified,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    iconProvider: () -> ImageBitmap? = { appInfo.icon },
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val resolvedCheckedBg = if (checkedBackgroundColor.isSpecified) {
        checkedBackgroundColor
    } else if (isExpressive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.08f)
    }
    val baseColor = when {
        isExpressive && isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
        isDark -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val expressiveSelectedColor = MaterialTheme.colorScheme.secondaryContainer
    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected && isExpressive -> expressiveSelectedColor
            isSelected -> resolvedCheckedBg
            isInspected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.24f else 0.28f)
            else -> baseColor
        },
        animationSpec = tween(durationMillis = 180),
        label = "appTileContainerColor",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            showBorder -> checkedColor
            isInspected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
            isExpressive -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.14f else 0.20f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.34f else 0.52f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "appTileBorderColor",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) (if (isExpressive) 0.972f else 0.985f) else 1f,
        animationSpec = if (isExpressive) ExpressiveMotion.SpatialSpring else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "appTilePressScale",
    )
    val tileShape = if (isExpressive) {
        val cardCorner by animateDpAsState(
            targetValue = when {
                pressed -> 19.dp
                isSelected || isInspected -> 16.dp
                else -> 24.dp
            },
            animationSpec = ExpressiveMotion.SpatialDpSpring,
            label = "appTileCorner",
        )
        if (cardCorner == 24.dp) EXPRESSIVE_TILE_SHAPE_REST else RoundedCornerShape(cardCorner)
    } else {
        APP_TILE_SHAPE
    }

    val borderWidth = when {
        showBorder -> if (isExpressive) 1.75.dp else 1.25.dp
        isInspected -> 1.25.dp
        isExpressive -> 0.5.dp
        else -> 0.75.dp
    }
    val borderStroke = remember(borderWidth, borderColor) {
        BorderStroke(borderWidth, borderColor)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f)
            .then(
                if (scale != 1f) {
                    Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    Modifier
                },
            ),
        shape = tileShape,
        color = containerColor,
        border = borderStroke,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onShowDialog,
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconImage(
                iconProvider = iconProvider,
                contentDescription = appInfo.name,
            )
            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appInfo.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = appInfo.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val hasBadges = appInfo.badgeInfo != null ||
                    appInfo.isSystemApp ||
                    appInfo.isHidden ||
                    appInfo.isDisabled ||
                    appInfo.isSuspended ||
                    appInfo.packageName == CANTA_PACKAGE_NAME
                if (hasBadges) {
                    Spacer(modifier = Modifier.height(6.dp))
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
            }

            Checkbox(
                checked = isSelected,
                onCheckedChange = onCheckChanged,
                enabled = enabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = checkedColor,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                ),
            )
        }
    }
}

@Composable
fun SelectedAppTile(
    modifier: Modifier = Modifier,
    appInfo: AppInfo,
    onCheckChanged: (Boolean) -> Unit,
    onShowDialog: () -> Unit,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    iconProvider: () -> ImageBitmap? = { appInfo.icon },
) {
    AppTile(
        modifier = modifier,
        appInfo = appInfo,
        isSelected = true,
        showBorder = false,
        onCheckChanged = onCheckChanged,
        onShowDialog = onShowDialog,
        checkedColor = MaterialTheme.colorScheme.error,
        checkedBackgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.36f),
        isDark = isDark,
        iconProvider = iconProvider,
    )
}

/** Size app icons are shown at; Android renders them at exactly this size. */
val APP_ICON_SIZE = 46.dp

@Composable
fun AppIconImage(
    appInfo: AppInfo,
) {
    AppIconImage(
        appIconImage = appInfo.icon,
        contentDescription = appInfo.name,
    )
}

/** Reads [iconProvider] inside this leaf composable so streamed icons only recompose the icon itself. */
@Composable
fun AppIconImage(
    iconProvider: () -> ImageBitmap?,
    contentDescription: String,
) {
    AppIconImage(
        appIconImage = iconProvider(),
        contentDescription = contentDescription,
    )
}

@Composable
fun AppIconImage(
    appIconImage: ImageBitmap?,
    contentDescription: String,
) {
    if (appIconImage != null) {
        Image(
            bitmap = appIconImage,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(APP_ICON_SIZE)
                .clip(APP_ICON_SHAPE),
        )
    } else {
        Icon(
            imageVector = CantaIcons.Android,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(APP_ICON_SIZE),
        )
    }
}
