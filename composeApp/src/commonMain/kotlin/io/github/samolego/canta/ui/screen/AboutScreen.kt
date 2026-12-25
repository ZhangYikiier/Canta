package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.BuildInfo
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.about_disclaimer
import io.github.samolego.canta.generated.resources.about_disclaimer_desc
import io.github.samolego.canta.generated.resources.about_disclaimer_extra
import io.github.samolego.canta.generated.resources.about_disclaimer_footer
import io.github.samolego.canta.generated.resources.about_open_source
import io.github.samolego.canta.generated.resources.about_open_source_desc
import io.github.samolego.canta.generated.resources.about_project_url
import io.github.samolego.canta.generated.resources.about_sponsor
import io.github.samolego.canta.generated.resources.about_sponsor_desc
import io.github.samolego.canta.generated.resources.about_title
import io.github.samolego.canta.generated.resources.about_version_badge
import io.github.samolego.canta.generated.resources.app_icon
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.no_warranty_content
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGroupDivider
import io.github.samolego.canta.ui.component.SaltRoundedGroup
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.SettingRowPosition
import io.github.samolego.canta.ui.component.SettingsItem
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassCardContainerColor
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val CANTANEO_PROJECT_URL = "https://github.com/ZhangYikiier/CantaNeo"

@Composable
fun AboutScreen(
    platform: CantaPlatform,
    onNavigateBack: () -> Unit,
    onNavigateToLicenses: () -> Unit,
    onNavigateToSponsor: () -> Unit,
    onVersionTap: () -> Unit,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageBg = if (isExpressive) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val activeBackdrop = if (isExpressive) {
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
    val showTopBlur by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }
    var showDisclaimerDialog by rememberSaveable { mutableStateOf(false) }

    CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
        Box(modifier = Modifier.fillMaxSize().background(pageBg)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) {
                val isTwoColumn = maxWidth > maxHeight && maxWidth >= 640.dp
                val groupHPad = if (isTwoColumn) 0.dp else 16.dp
                val canScroll by remember(scrollState) { derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE } }

                val heroCard: @Composable (Modifier) -> Unit = { cardMod ->
                    val cardShape = RoundedCornerShape(if (isExpressive) 32.dp else 26.dp)
                    val cardColor = if (isExpressive) {
                        if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest
                    } else {
                        liquidGlassCardContainerColor()
                    }
                    val cardBorder = BorderStroke(
                        width = if (isExpressive) 0.5.dp else 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                            alpha = when {
                                isExpressive && isDark -> 0.16f
                                isExpressive -> 0.20f
                                isDark -> 0.30f
                                else -> 0.45f
                            },
                        ),
                    )
                    Surface(
                        modifier = cardMod
                            .fillMaxWidth()
                            .padding(horizontal = groupHPad),
                        shape = cardShape,
                        color = cardColor,
                        border = cardBorder,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isTwoColumn) Modifier.fillMaxHeight() else Modifier)
                                .padding(
                                    horizontal = 24.dp,
                                    vertical = if (isTwoColumn) 16.dp else 28.dp,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            val iconShape = RoundedCornerShape(if (isExpressive) 26.dp else 22.dp)
                            Image(
                                painter = painterResource(Res.drawable.app_icon),
                                contentDescription = APP_NAME,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(if (isTwoColumn) 72.dp else 84.dp)
                                    .clip(iconShape)
                                    .border(
                                        width = 0.75.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.32f else 0.45f),
                                        shape = iconShape,
                                    ),
                            )
                            Spacer(modifier = Modifier.height(if (isTwoColumn) 12.dp else 16.dp))
                            Text(
                                text = APP_NAME,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = if (isExpressive) FontWeight.ExtraBold else FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(if (isTwoColumn) 8.dp else 10.dp))
                            Surface(
                                shape = CAPSULE_SHAPE,
                                color = if (isExpressive) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    Color(0xFF787880).copy(alpha = if (isDark) 0.24f else 0.12f)
                                },
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onVersionTap,
                                ),
                            ) {
                                Text(
                                    text = stringResource(
                                        Res.string.about_version_badge,
                                        BuildInfo.VERSION_NAME,
                                        BuildInfo.VERSION_CODE,
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isExpressive) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                val menuGroup: @Composable () -> Unit = {
                    val chevron: @Composable () -> Unit = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    SaltRoundedGroup(horizontalPadding = groupHPad) {
                        SettingsItem(
                            title = stringResource(Res.string.about_project_url),
                            description = CANTANEO_PROJECT_URL,
                            icon = Icons.Default.Code,
                            iconTint = MaterialTheme.colorScheme.primary,
                            position = SettingRowPosition.TOP,
                            onClick = { platform.openUrl(CANTANEO_PROJECT_URL) },
                            trailing = chevron,
                        )
                        SaltGroupDivider()
                        SettingsItem(
                            title = stringResource(Res.string.about_disclaimer),
                            description = stringResource(Res.string.about_disclaimer_desc),
                            icon = Icons.Default.Warning,
                            iconTint = Color(0xFFF59E0B),
                            position = SettingRowPosition.MIDDLE,
                            onClick = { showDisclaimerDialog = true },
                            trailing = chevron,
                        )
                        SaltGroupDivider()
                        SettingsItem(
                            title = stringResource(Res.string.about_open_source),
                            description = stringResource(Res.string.about_open_source_desc),
                            icon = Icons.Default.Description,
                            iconTint = Color(0xFF0284C7),
                            position = SettingRowPosition.MIDDLE,
                            onClick = onNavigateToLicenses,
                            trailing = chevron,
                        )
                        SaltGroupDivider()
                        SettingsItem(
                            title = stringResource(Res.string.about_sponsor),
                            description = stringResource(Res.string.about_sponsor_desc),
                            icon = Icons.Default.Favorite,
                            iconTint = Color(0xFFF43F5E),
                            position = SettingRowPosition.BOTTOM,
                            onClick = onNavigateToSponsor,
                            trailing = chevron,
                        )
                    }
                }

                if (isTwoColumn) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState, enabled = canScroll)
                            .horizontalSafeDrawingPadding()
                            .padding(
                                top = statusBarTop + 56.dp,
                                bottom = navBottom + 16.dp,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 920.dp)
                                .padding(horizontal = 16.dp)
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(0.9f).fillMaxHeight()) {
                                heroCard(Modifier.fillMaxHeight())
                            }
                            Box(
                                modifier = Modifier.weight(1.1f).fillMaxHeight(),
                                contentAlignment = Alignment.Center,
                            ) {
                                menuGroup()
                            }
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
                                bottom = navBottom + 32.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            heroCard(Modifier)
                            menuGroup()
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
                        text = stringResource(Res.string.about_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                backdrop = activeBackdrop,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            if (showDisclaimerDialog) {
                CantaDialog(
                    onDismissRequest = { showDisclaimerDialog = false },
                    title = stringResource(Res.string.about_disclaimer),
                    scrollable = true,
                    progressiveEdgeBlur = true,
                    buttons = {
                        LiquidDialogButton(
                            text = stringResource(Res.string.close),
                            tone = LiquidButtonTone.Primary,
                            onClick = { showDisclaimerDialog = false },
                        )
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.no_warranty_content),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(Res.string.about_disclaimer_extra),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(Res.string.about_disclaimer_footer),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
