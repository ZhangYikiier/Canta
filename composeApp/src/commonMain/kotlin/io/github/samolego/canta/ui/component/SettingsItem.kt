package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.collapse
import io.github.samolego.canta.generated.resources.expand
import io.github.samolego.canta.ui.theme.GreenOk
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import org.jetbrains.compose.resources.stringResource

/**
 * Dual-style icon badge:
 * - **Material 3 Expressive**: `40.dp` soft circular tonal container with accent icon.
 * - **Liquid Glass**: `32.dp` iOS-style glossy rounded square with subtle vertical sheen.
 */
@Composable
private fun SettingIconBadge(
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE

    if (isExpressive) {
        Box(
            modifier = modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = if (isDark) 0.24f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(21.dp),
            )
        }
    } else {
        val tileShape = RoundedCornerShape(9.dp)
        val sheen = remember(accentColor) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.26f),
                    Color.Transparent,
                ),
            )
        }
        Box(
            modifier = modifier
                .size(32.dp)
                .clip(tileShape)
                .background(accentColor)
                .background(sheen)
                .border(0.5.dp, Color.White.copy(alpha = 0.30f), tileShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Individual Material 3 Expressive segmented setting card whose inner shared corners
 * morph smoothly from `4.dp` to `14.dp` on press.
 */
@Composable
private fun ExpressiveSettingCard(
    position: SettingRowPosition,
    pressed: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val topCorner by animateDpAsState(
        targetValue = when {
            position == SettingRowPosition.SINGLE || position == SettingRowPosition.TOP -> 24.dp
            pressed -> 14.dp
            else -> 4.dp
        },
        animationSpec = ExpressiveMotion.SpatialDpSpring,
        label = "expressiveRowTopCorner",
    )
    val bottomCorner by animateDpAsState(
        targetValue = when {
            position == SettingRowPosition.SINGLE || position == SettingRowPosition.BOTTOM -> 24.dp
            pressed -> 14.dp
            else -> 4.dp
        },
        animationSpec = ExpressiveMotion.SpatialDpSpring,
        label = "expressiveRowBottomCorner",
    )
    val shape = RoundedCornerShape(
        topStart = topCorner,
        topEnd = topCorner,
        bottomStart = bottomCorner,
        bottomEnd = bottomCorner,
    )
    Surface(
        modifier = modifier.fillMaxWidth().clip(shape),
        shape = shape,
        color = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            0.5.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.14f else 0.18f),
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        content()
    }
}

/** Sleek iOS 26–style Liquid Glass pill toggle switch. */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            GreenOk
        } else if (isDark) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color.Black.copy(alpha = 0.10f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "glassSwitchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 500f),
        label = "glassSwitchThumb",
    )
    val borderBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f)),
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.08f)),
        )
    }

    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .clip(CAPSULE_SHAPE)
            .background(trackColor)
            .border(0.75.dp, borderBrush, CAPSULE_SHAPE)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .shadow(elevation = 3.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/**
 * A settings-style row supporting both **Liquid Glass** and **Material 3 Expressive**
 * visual identities, with optional leading icon badge, [title], [description], and [trailing].
 */
@Composable
fun SettingsItem(
    title: String,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    position: SettingRowPosition = SettingRowPosition.SINGLE,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = if (isExpressive) null else androidx.compose.foundation.LocalIndication.current,
                            enabled = enabled,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = if (isExpressive) 14.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                SettingIconBadge(
                    icon = icon,
                    accentColor = iconTint,
                    modifier = Modifier.padding(end = if (isExpressive) 14.dp else 12.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            if (trailing != null) {
                Box(modifier = Modifier.padding(start = 10.dp)) { trailing() }
            }
        }
    }

    if (isExpressive) {
        ExpressiveSettingCard(
            position = position,
            pressed = pressed,
            modifier = modifier,
            content = rowContent,
        )
    } else {
        Box(modifier = modifier) {
            rowContent()
        }
    }
}

/** A [SettingsItem] with a style-matched switch; the whole row is one accessible toggle. */
@Composable
fun SwitchSettingsItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    position: SettingRowPosition = SettingRowPosition.SINGLE,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    SettingsItem(
        title = title,
        description = description,
        icon = icon,
        iconTint = iconTint,
        position = position,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        trailing = {
            if (isExpressive) {
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    thumbContent = {
                        Icon(
                            imageVector = if (checked) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(if (checked) 14.dp else 12.dp),
                        )
                    },
                )
            } else {
                LiquidGlassSwitch(checked = checked)
            }
        },
    )
}

/** Smoothly rotating expand/collapse chevron for expandable rows. */
@Composable
fun ExpandIcon(expanded: Boolean) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "expandIconRotation",
    )
    Icon(
        imageVector = Icons.Default.ExpandMore,
        contentDescription = stringResource(if (expanded) Res.string.collapse else Res.string.expand),
        modifier = Modifier.graphicsLayer { rotationZ = rotation },
    )
}

/** Opacity of disabled rows. */
private const val DISABLED_ALPHA = 0.4f

/**
 * A settings row with a text field. The field is seeded from [storedValue]
 * (and re-seeded when it changes), and edits are only saved through
 * [onCommit] on the keyboard's Done action or when the field loses focus.
 */
@Composable
fun SettingsTextItem(
    title: String,
    storedValue: String,
    onCommit: (String) -> Unit,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    position: SettingRowPosition = SettingRowPosition.SINGLE,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    var value by remember(storedValue) { mutableStateOf(storedValue) }
    val commit = { if (value != storedValue) onCommit(value.trim()) }
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (icon != null) {
                SettingIconBadge(
                    icon = icon,
                    accentColor = iconTint,
                    modifier = Modifier.padding(end = if (isExpressive) 14.dp else 12.dp, top = 2.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) commit() },
                    shape = RoundedCornerShape(if (isExpressive) 16.dp else 12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commit() }),
                    singleLine = true,
                )
            }
        }
    }

    if (isExpressive) {
        ExpressiveSettingCard(
            position = position,
            pressed = false,
            content = rowContent,
        )
    } else {
        rowContent()
    }
}
