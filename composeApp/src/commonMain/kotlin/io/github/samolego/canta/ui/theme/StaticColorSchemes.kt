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

/** Refined cool-porcelain & obsidian Liquid Glass palette (independent of Material You wallpaper tinting). */
internal val LiquidGlassLightColorScheme = lightColorScheme(
    primary = Color(0xFF0A74E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE1F0FF),
    onPrimaryContainer = Color(0xFF004494),
    secondary = Color(0xFF4D627A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6EEF6),
    onSecondaryContainer = Color(0xFF1F3347),
    tertiary = Color(0xFF1FA855),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDEF7E8),
    onTertiaryContainer = Color(0xFF0B5D2B),
    error = Color(0xFFE53935),
    onError = Color.White,
    errorContainer = Color(0xFFFEEAEA),
    onErrorContainer = Color(0xFFA31B1B),
    background = Color(0xFFF2F4F8),
    onBackground = Color(0xFF14181F),
    surface = Color(0xFFF2F4F8),
    onSurface = Color(0xFF14181F),
    surfaceVariant = Color(0xFFE2E7F0),
    onSurfaceVariant = Color(0xFF646D7A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F4F8),
    surfaceContainer = Color(0xFFEAEEF4),
    surfaceContainerHigh = Color(0xFFE2E7F0),
    surfaceContainerHighest = Color(0xFFD8DFEB),
    outline = Color(0xFFB8C2D1),
    outlineVariant = Color(0xFFD5DCE6),
)

internal val LiquidGlassDarkColorScheme = darkColorScheme(
    primary = Color(0xFF3A9BFF),
    onPrimary = Color(0xFF031933),
    primaryContainer = Color(0xFF12345A),
    onPrimaryContainer = Color(0xFFC7E4FF),
    secondary = Color(0xFF8EA3BD),
    onSecondary = Color(0xFF101A26),
    secondaryContainer = Color(0xFF222B38),
    onSecondaryContainer = Color(0xFFD6E3F3),
    tertiary = Color(0xFF34D374),
    onTertiary = Color(0xFF052914),
    tertiaryContainer = Color(0xFF123B24),
    onTertiaryContainer = Color(0xFFC2F7D6),
    error = Color(0xFFFF5C58),
    onError = Color(0xFF3A0707),
    errorContainer = Color(0xFF4B191C),
    onErrorContainer = Color(0xFFFFD0CE),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFEFF3F8),
    surface = Color(0xFF0B0D12),
    onSurface = Color(0xFFEFF3F8),
    surfaceVariant = Color(0xFF1F2430),
    onSurfaceVariant = Color(0xFF95A0B2),
    surfaceContainerLowest = Color(0xFF0B0D12),
    surfaceContainerLow = Color(0xFF0B0D12),
    surfaceContainer = Color(0xFF151922),
    surfaceContainerHigh = Color(0xFF1F2430),
    surfaceContainerHighest = Color(0xFF293040),
    outline = Color(0xFF424B5E),
    outlineVariant = Color(0xFF2E3545),
)
