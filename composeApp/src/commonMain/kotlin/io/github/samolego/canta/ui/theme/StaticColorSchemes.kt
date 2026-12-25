package io.github.samolego.canta.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Light palette
private val CantaRed40 = Color(0xFFC0161B)
private val CantaRedContainer90 = Color(0xFFFFDAD5)
private val CantaRedOnContainer10 = Color(0xFF410003)
private val CantaRose40 = Color(0xFF775652)
private val CantaRoseContainer90 = Color(0xFFF7DDDA)
private val CantaRoseOnContainer10 = Color(0xFF2C1512)
private val CantaGold40 = Color(0xFF705C0C)
private val CantaGoldContainer90 = Color(0xFFFBE087)
private val CantaGoldOnContainer10 = Color(0xFF231B00)
private val CantaLightSurface = Color(0xFFFFF8F7)
private val CantaLightOnSurface = Color(0xFF221918)

// Dark palette
private val CantaRed80 = Color(0xFFFFB3AC)
private val CantaOnRed20 = Color(0xFF68000A)
private val CantaRedContainer30 = Color(0xFF93000F)
private val CantaRose80 = Color(0xFFE7BDB8)
private val CantaOnRose20 = Color(0xFF442926)
private val CantaRoseContainer30 = Color(0xFF5D3F3C)
private val CantaGold80 = Color(0xFFDEC46E)
private val CantaOnGold20 = Color(0xFF3B2F00)
private val CantaGoldContainer30 = Color(0xFF554500)
private val CantaDarkSurface = Color(0xFF1A1110)
private val CantaDarkOnSurface = Color(0xFFF1DEDC)

internal val StaticDarkColorScheme = darkColorScheme(
    primary = CantaRed80,
    onPrimary = CantaOnRed20,
    primaryContainer = CantaRedContainer30,
    onPrimaryContainer = CantaRedContainer90,
    secondary = CantaRose80,
    onSecondary = CantaOnRose20,
    secondaryContainer = CantaRoseContainer30,
    onSecondaryContainer = CantaRoseContainer90,
    tertiary = CantaGold80,
    onTertiary = CantaOnGold20,
    tertiaryContainer = CantaGoldContainer30,
    onTertiaryContainer = CantaGoldContainer90,
    background = CantaDarkSurface,
    onBackground = CantaDarkOnSurface,
    surface = CantaDarkSurface,
    onSurface = CantaDarkOnSurface,
)

internal val StaticLightColorScheme = lightColorScheme(
    primary = CantaRed40,
    onPrimary = Color.White,
    primaryContainer = CantaRedContainer90,
    onPrimaryContainer = CantaRedOnContainer10,
    secondary = CantaRose40,
    onSecondary = Color.White,
    secondaryContainer = CantaRoseContainer90,
    onSecondaryContainer = CantaRoseOnContainer10,
    tertiary = CantaGold40,
    onTertiary = Color.White,
    tertiaryContainer = CantaGoldContainer90,
    onTertiaryContainer = CantaGoldOnContainer10,
    background = CantaLightSurface,
    onBackground = CantaLightOnSurface,
    surface = CantaLightSurface,
    onSurface = CantaLightOnSurface,
)

/** Pure achromatic iOS 26 / SaltUI Liquid Glass palette (zero Material You tinting). */
internal val LiquidGlassLightColorScheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF0062CC),
    secondary = Color(0xFF6C6C70),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E5EA),
    onSecondaryContainer = Color(0xFF1C1C1E),
    tertiary = Color(0xFF34C759),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE3F9E9),
    onTertiaryContainer = Color(0xFF157F35),
    error = Color(0xFFFF3B30),
    onError = Color.White,
    errorContainer = Color(0xFFFFE8E6),
    onErrorContainer = Color(0xFFC62828),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFF2F2F7),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF6C6C70),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F2F7),
    surfaceContainer = Color(0xFFEFEFF4),
    surfaceContainerHigh = Color(0xFFE5E5EA),
    surfaceContainerHighest = Color(0xFFD1D1D6),
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFD1D1D6),
)

internal val LiquidGlassDarkColorScheme = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF132F4C),
    onPrimaryContainer = Color(0xFF64B5FF),
    secondary = Color(0xFF98989F),
    onSecondary = Color(0xFF1C1C1E),
    secondaryContainer = Color(0xFF2C2C2E),
    onSecondaryContainer = Color(0xFFF2F2F7),
    tertiary = Color(0xFF30D158),
    onTertiary = Color(0xFF052914),
    tertiaryContainer = Color(0xFF12331D),
    onTertiaryContainer = Color(0xFF7CE899),
    error = Color(0xFFFF453A),
    onError = Color.White,
    errorContainer = Color(0xFF421817),
    onErrorContainer = Color(0xFFFF9B95),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989F),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF000000),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    surfaceContainerHighest = Color(0xFF3A3A3C),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF38383A),
)
