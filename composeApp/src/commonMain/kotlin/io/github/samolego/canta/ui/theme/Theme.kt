package io.github.samolego.canta.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.AppUiStyle

/** Exposes the active interface style (`Liquid Glass` or `Material 3 Expressive`). */
val LocalAppUiStyle = staticCompositionLocalOf { AppUiStyle.LIQUID_GLASS }

/** True when real-time blur/refraction should be downgraded (e.g. system Battery Saver). */
val LocalReducedBlur = staticCompositionLocalOf { false }

/** True when interactive predictive-back animations should be used across pages, menus and dialogs. */
val LocalPredictiveBackEnabled = staticCompositionLocalOf { true }

/** Expressive shape scale with generous organic radii used in Material 3 Expressive mode. */
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun CantaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    uiStyle: AppUiStyle = AppUiStyle.LIQUID_GLASS,
    reducedBlur: Boolean = false,
    predictiveBackEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val isExpressive = uiStyle == AppUiStyle.MATERIAL_EXPRESSIVE
    val colorScheme = if (isExpressive) {
        // Material You colors where the platform has them (Android 12+).
        dynamicColorScheme(darkTheme = darkTheme)
    } else {
        // Pure iOS / SaltUI neutral palette for Liquid Glass mode.
        if (darkTheme) LiquidGlassDarkColorScheme else LiquidGlassLightColorScheme
    }
    CompositionLocalProvider(
        LocalAppUiStyle provides uiStyle,
        LocalReducedBlur provides reducedBlur,
        LocalPredictiveBackEnabled provides predictiveBackEnabled,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = if (isExpressive) ExpressiveTypography else Typography,
            shapes = if (isExpressive) ExpressiveShapes else MaterialTheme.shapes,
            content = content,
        )
    }
}
