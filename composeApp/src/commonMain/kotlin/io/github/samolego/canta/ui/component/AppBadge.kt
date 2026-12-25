package io.github.samolego.canta.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DisabledByDefault
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.badge_disabled
import io.github.samolego.canta.generated.resources.badge_hidden
import io.github.samolego.canta.generated.resources.badge_suspended
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppBadge(type: AppBadgeInfo) {
    AppBadgeContent(
        label = type.displayLabel,
        icon = type.icon,
        color = type.badgeColor
    )
}

@Composable
fun SystemBadge() {
    AppBadge(type = AppBadgeInfo.SYSTEM)
}

@Composable
fun HiddenBadge() {
    AppBadgeContent(
        label = stringResource(Res.string.badge_hidden),
        icon = Icons.Default.VisibilityOff,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
fun DisabledBadge() {
    AppBadgeContent(
        label = stringResource(Res.string.badge_disabled),
        icon = Icons.Default.DisabledByDefault,
        color = MaterialTheme.colorScheme.tertiary,
    )
}

@Composable
fun SuspendedBadge() {
    AppBadgeContent(
        label = stringResource(Res.string.badge_suspended),
        icon = Icons.Default.PauseCircle,
        color = MaterialTheme.colorScheme.secondary,
    )
}

@Composable
fun CantaBadge() {
    AppBadgeContent(
        label = APP_NAME.uppercase(),
        icon = Icons.Default.RestoreFromTrash,
        color = Color(0xFFD32F2F),
    )
}

private val BADGE_SHAPE = RoundedCornerShape(10.dp)

@Composable
private fun AppBadgeContent(
    label: String,
    icon: ImageVector,
    color: Color,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (containerColor, contentColor) = remember(color, isDark) {
        val bg = color.copy(alpha = if (isDark) 0.22f else 0.12f)
        val fg = if (isDark) lerp(color, Color.White, 0.42f) else lerp(color, Color.Black, 0.20f)
        bg to fg
    }

    Row(
        modifier = Modifier
            .background(
                color = containerColor,
                shape = BADGE_SHAPE,
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            tint = contentColor,
            modifier = Modifier.size(13.dp),
            contentDescription = label,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
        )
    }
}
