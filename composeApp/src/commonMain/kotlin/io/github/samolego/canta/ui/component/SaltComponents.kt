package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle

/** Position of a setting row within a group (used by Material 3 Expressive segmented cards). */
enum class SettingRowPosition {
    SINGLE,
    TOP,
    MIDDLE,
    BOTTOM,
}

/** Dual-style grouped section heading (bold primary in M3 Expressive, muted iOS-style in Liquid Glass). */
@Composable
fun SaltSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 24.dp,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    Text(
        text = text,
        style = if (isExpressive) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
        fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.SemiBold,
        color = if (isExpressive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = horizontalPadding, end = horizontalPadding, top = 18.dp, bottom = 8.dp),
    )
}

/**
 * Solid container color shared by Liquid Glass settings cards and card-embedded
 * optical controls (such as `LiquidGlassSwitch`), avoiding shadow bleed-through
 * on translucent surfaces.
 */
@Composable
internal fun liquidGlassCardContainerColor(): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
}

/**
 * Dual-style settings group container:
 * - **Material 3 Expressive**: transparent spaced column (`2.dp` gap) holding individual
 *   morphing segmented cards rendered by each `SettingsItem`.
 * - **Liquid Glass**: unified crisp opaque rounded card with a subtle hairline border.
 */
@Composable
fun SaltRoundedGroup(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE

    if (isExpressive) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
        return
    }

    val shape = RoundedCornerShape(24.dp)
    val containerColor = liquidGlassCardContainerColor()
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.40f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        shape = shape,
        color = containerColor,
        border = BorderStroke(0.75.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
            content = content,
        )
    }
}

/**
 * Divider between settings rows: omitted in Material 3 Expressive (where the `2.dp`
 * gap separates cards) and rendered as an iOS-style inset hairline in Liquid Glass.
 */
@Composable
fun SaltGroupDivider() {
    if (LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE) return
    HorizontalDivider(
        modifier = Modifier.padding(start = 60.dp, end = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
    )
}
