package io.github.samolego.canta.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle

private val DROPDOWN_SHAPE = RoundedCornerShape(18.dp)
private val EXPRESSIVE_DROPDOWN_SHAPE = RoundedCornerShape(24.dp)

/** A modern rounded card with a [title]/[subtitle] header that expands smoothly to show [content]. */
@Composable
fun Dropdown(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Unspecified,
    content: @Composable () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val resolvedBgColor = if (backgroundColor != Color.Unspecified) {
        backgroundColor
    } else if (isExpressive) {
        if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        liquidGlassCardContainerColor()
    }
    val shape = if (isExpressive) EXPRESSIVE_DROPDOWN_SHAPE else DROPDOWN_SHAPE
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = when {
            isExpressive && isDark -> 0.16f
            isExpressive -> 0.22f
            isDark -> 0.28f
            else -> 0.42f
        },
    )
    val border = remember(isExpressive, borderColor) {
        BorderStroke(if (isExpressive) 0.5.dp else 0.75.dp, borderColor)
    }

    Column(modifier = modifier) {
        if (isExpressive) {
            SettingsItem(
                title = title,
                description = subtitle,
                position = SettingRowPosition.SINGLE,
                onClick = { expanded = !expanded },
                trailing = { ExpandIcon(expanded) },
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = resolvedBgColor,
                border = border,
            ) {
                SettingsItem(
                    title = title,
                    description = subtitle,
                    onClick = { expanded = !expanded },
                    trailing = { ExpandIcon(expanded) },
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
            ) + fadeIn(),
            exit = shrinkVertically(
                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
            ) + fadeOut(),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = shape,
                color = resolvedBgColor,
                border = border,
            ) {
                Column { content() }
            }
        }
    }
}
