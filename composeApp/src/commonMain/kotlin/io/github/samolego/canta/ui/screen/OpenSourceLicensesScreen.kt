package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.open_source_project_license_body
import io.github.samolego.canta.generated.resources.open_source_project_license_title
import io.github.samolego.canta.generated.resources.open_source_third_party_section
import io.github.samolego.canta.generated.resources.open_source_title
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGroupDivider
import io.github.samolego.canta.ui.component.SaltRoundedGroup
import io.github.samolego.canta.ui.component.SaltSectionTitle
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.SettingRowPosition
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassCardContainerColor
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import org.jetbrains.compose.resources.stringResource

private data class OpenSourceLibrary(
    val name: String,
    val author: String,
    val license: String,
    val url: String,
)

private val OPEN_SOURCE_LIBRARIES = listOf(
    OpenSourceLibrary(
        name = "Canta (Upstream)",
        author = "samolego",
        license = "LGPL-3.0",
        url = "https://github.com/samolego/Canta",
    ),
    OpenSourceLibrary(
        name = "Universal Android Debloater NG",
        author = "Universal-Debloater-Alliance",
        license = "GPL-3.0",
        url = "https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation",
    ),
    OpenSourceLibrary(
        name = "Shizuku & Shizuku API",
        author = "RikkaApps",
        license = "Apache-2.0",
        url = "https://github.com/RikkaApps/Shizuku",
    ),
    OpenSourceLibrary(
        name = "Dhizuku & Dhizuku API",
        author = "iamr0s",
        license = "Apache-2.0",
        url = "https://github.com/iamr0s/Dhizuku",
    ),
    OpenSourceLibrary(
        name = "TelemetryCleaner",
        author = "Eynnzerr",
        license = "MIT",
        url = "https://github.com/Eynnzerr/TelemetryCleaner",
    ),
    OpenSourceLibrary(
        name = "AndroidLiquidGlass",
        author = "Kyant0",
        license = "Apache-2.0",
        url = "https://github.com/Kyant0/AndroidLiquidGlass",
    ),
    OpenSourceLibrary(
        name = "SaltUI",
        author = "Moriafly",
        license = "Apache-2.0",
        url = "https://github.com/Moriafly/SaltUI",
    ),
    OpenSourceLibrary(
        name = "coui17",
        author = "Costben",
        license = "Apache-2.0",
        url = "https://github.com/Costben/coui17",
    ),
    OpenSourceLibrary(
        name = "AndroidHiddenApiBypass",
        author = "LSPosed",
        license = "Apache-2.0",
        url = "https://github.com/LSPosed/AndroidHiddenApiBypass",
    ),
    OpenSourceLibrary(
        name = "Compose Multiplatform & Jetpack Compose",
        author = "JetBrains / Google",
        license = "Apache-2.0",
        url = "https://github.com/JetBrains/compose-multiplatform",
    ),
    OpenSourceLibrary(
        name = "Kotlinx Libraries",
        author = "JetBrains",
        license = "Apache-2.0",
        url = "https://github.com/Kotlin/kotlinx.coroutines",
    ),
    OpenSourceLibrary(
        name = "Ktor Client",
        author = "JetBrains",
        license = "Apache-2.0",
        url = "https://github.com/ktorio/ktor",
    ),
    OpenSourceLibrary(
        name = "dadb",
        author = "mobile-dev-inc",
        license = "Apache-2.0",
        url = "https://github.com/mobile-dev-inc/dadb",
    ),
)

@Composable
fun OpenSourceLicensesScreen(
    platform: CantaPlatform,
    onNavigateBack: () -> Unit,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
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
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()
    val leftScrollState = rememberScrollState()
    val showTopBlur by remember(scrollState, leftScrollState) {
        derivedStateOf { scrollState.canScrollBackward || leftScrollState.canScrollBackward }
    }

    CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
        Box(modifier = Modifier.fillMaxSize().background(pageBg)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) {
                val isTwoColumn = maxWidth > maxHeight && maxWidth >= 640.dp

                val projectLicenseCard: @Composable (Dp) -> Unit = { horizontalPadding ->
                    val projectCardShape = RoundedCornerShape(if (isExpressive) 28.dp else 24.dp)
                    val projectCardColor = if (isExpressive) {
                        if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest
                    } else {
                        liquidGlassCardContainerColor()
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding),
                        shape = projectCardShape,
                        color = projectCardColor,
                        border = BorderStroke(
                            width = if (isExpressive) 0.5.dp else 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(
                                alpha = if (isExpressive) 0.18f else if (isDark) 0.30f else 0.45f,
                            ),
                        ),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(Res.string.open_source_project_license_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isExpressive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                )
                                LicenseBadge(license = "LGPL-3.0")
                            }
                            Text(
                                text = stringResource(Res.string.open_source_project_license_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                val thirdPartyList: @Composable (Dp, Dp) -> Unit = { groupHorizontalPadding, titleHorizontalPadding ->
                    SaltSectionTitle(
                        text = stringResource(Res.string.open_source_third_party_section),
                        horizontalPadding = titleHorizontalPadding,
                    )
                    SaltRoundedGroup(horizontalPadding = groupHorizontalPadding) {
                        OPEN_SOURCE_LIBRARIES.forEachIndexed { index, lib ->
                            val position = when {
                                OPEN_SOURCE_LIBRARIES.size == 1 -> SettingRowPosition.SINGLE
                                index == 0 -> SettingRowPosition.TOP
                                index == OPEN_SOURCE_LIBRARIES.lastIndex -> SettingRowPosition.BOTTOM
                                else -> SettingRowPosition.MIDDLE
                            }
                            LicenseRow(
                                library = lib,
                                position = position,
                                isExpressive = isExpressive,
                                isDark = isDark,
                                onClick = { platform.openUrl(lib.url) },
                            )
                            if (index < OPEN_SOURCE_LIBRARIES.lastIndex) {
                                SaltGroupDivider()
                            }
                        }
                    }
                }

                if (isTwoColumn) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .horizontalSafeDrawingPadding()
                            .widthIn(max = 960.dp)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.82f)
                                .fillMaxHeight()
                                .verticalScroll(leftScrollState)
                                .padding(
                                    top = statusBarTop + 60.dp,
                                    bottom = navBottom + 24.dp,
                                ),
                        ) {
                            SaltSectionTitle(
                                text = " ",
                                horizontalPadding = 8.dp,
                                modifier = Modifier.alpha(0f).clearAndSetSemantics { },
                            )
                            projectLicenseCard(0.dp)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1.18f)
                                .fillMaxHeight()
                                .verticalScroll(scrollState)
                                .padding(
                                    top = statusBarTop + 60.dp,
                                    bottom = navBottom + 24.dp,
                                ),
                        ) {
                            thirdPartyList(0.dp, 8.dp)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .horizontalSafeDrawingPadding()
                            .padding(
                                top = statusBarTop + 72.dp,
                                bottom = navBottom + 36.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp),
                        ) {
                            projectLicenseCard(16.dp)
                            thirdPartyList(16.dp, 24.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            ProgressiveEdgeBlur(
                backdrop = activeBackdrop,
                isTop = true,
                tintColor = pageBg,
                visible = showTopBlur,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop + 76.dp),
            )
            ScreenTopBar(
                onNavigateBack = onNavigateBack,
                title = {
                    Text(
                        text = stringResource(Res.string.open_source_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                backdrop = activeBackdrop,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun LicenseRow(
    library: OpenSourceLibrary,
    position: SettingRowPosition,
    isExpressive: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = library.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = library.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            LicenseBadge(license = library.license)
        }
    }

    if (isExpressive) {
        val shape = RoundedCornerShape(
            topStart = if (position == SettingRowPosition.SINGLE || position == SettingRowPosition.TOP) 24.dp else 4.dp,
            topEnd = if (position == SettingRowPosition.SINGLE || position == SettingRowPosition.TOP) 24.dp else 4.dp,
            bottomStart = if (position == SettingRowPosition.SINGLE || position == SettingRowPosition.BOTTOM) 24.dp else 4.dp,
            bottomEnd = if (position == SettingRowPosition.SINGLE || position == SettingRowPosition.BOTTOM) 24.dp else 4.dp,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                0.5.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.14f else 0.18f),
            ),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            content()
        }
    } else {
        content()
    }
}

@Composable
private fun LicenseBadge(license: String) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        shape = CAPSULE_SHAPE,
        color = if (isExpressive) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color(0xFF787880).copy(alpha = if (isDark) 0.24f else 0.12f)
        },
    ) {
        Text(
            text = license,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isExpressive) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
