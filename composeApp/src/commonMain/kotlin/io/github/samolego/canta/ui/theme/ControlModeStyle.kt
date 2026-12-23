package io.github.samolego.canta.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.samolego.canta.data.preset.PresetAppAction
import io.github.samolego.canta.ui.AppAction

/** Semantic background/foreground pair shared by control mode badges and action pickers. */
data class ControlModeStyle(val bg: Color, val fg: Color)

@Composable
fun PresetAppAction.modeStyle(isDark: Boolean): ControlModeStyle = when (this) {
    PresetAppAction.UNINSTALL -> ControlModeStyle(
        bg = if (isDark) Color(0xFF5C1922).copy(alpha = 0.72f) else Color(0xFFFFE4E6),
        fg = if (isDark) Color(0xFFFFB4AB) else Color(0xFFB91C1C),
    )
    PresetAppAction.HIDE -> ControlModeStyle(
        bg = if (isDark) Color(0xFF421C5C).copy(alpha = 0.72f) else Color(0xFFF3E8FF),
        fg = if (isDark) Color(0xFFE0B6FF) else Color(0xFF7E22CE),
    )
    PresetAppAction.DISABLE -> ControlModeStyle(
        bg = if (isDark) Color(0xFF54360E).copy(alpha = 0.72f) else Color(0xFFFEF3C7),
        fg = if (isDark) Color(0xFFFFD180) else Color(0xFFB45309),
    )
    PresetAppAction.SUSPEND -> ControlModeStyle(
        bg = if (isDark) Color(0xFF143C59).copy(alpha = 0.72f) else Color(0xFFE0F2FE),
        fg = if (isDark) Color(0xFF93D5FF) else Color(0xFF0369A1),
    )
}

@Composable
fun AppAction.modeStyle(isDark: Boolean): ControlModeStyle = when (this) {
    AppAction.UNINSTALL -> PresetAppAction.UNINSTALL.modeStyle(isDark)
    AppAction.HIDE -> PresetAppAction.HIDE.modeStyle(isDark)
    AppAction.DISABLE -> PresetAppAction.DISABLE.modeStyle(isDark)
    AppAction.SUSPEND -> PresetAppAction.SUSPEND.modeStyle(isDark)
    AppAction.FREEZE, AppAction.UNFREEZE, AppAction.REINSTALL -> ControlModeStyle(
        bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.78f),
        fg = MaterialTheme.colorScheme.onPrimaryContainer,
    )
}
