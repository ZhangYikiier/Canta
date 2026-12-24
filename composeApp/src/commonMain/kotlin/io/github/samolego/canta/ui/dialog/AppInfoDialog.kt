package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.app_icon
import io.github.samolego.canta.generated.resources.app_settings
import io.github.samolego.canta.generated.resources.app_size
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.copy_package_name_to_clipboard
import io.github.samolego.canta.generated.resources.no_description_available
import io.github.samolego.canta.generated.resources.package_name_copied
import io.github.samolego.canta.ui.component.AppIconImage
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import io.github.samolego.canta.ui.component.text.UrlText
import io.github.samolego.canta.util.formatFileSize
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppInfoDialog(
    appInfo: AppInfo,
    platform: CantaPlatform,
    handler: CantaHandler,
    onDismiss: () -> Unit,
    icon: ImageBitmap? = appInfo.icon,
) {
    val scope = rememberCoroutineScope()
    val packageNameCopiedText = stringResource(Res.string.package_name_copied)
    CantaDialog(
        onDismissRequest = onDismiss,
        widthFraction = WIDE_DIALOG_WIDTH,
        buttons = {
            if (appInfo.isUninstalled) {
                LiquidDialogButton(
                    text = stringResource(Res.string.close),
                    icon = Icons.Default.Close,
                    tone = LiquidButtonTone.Neutral,
                    onClick = onDismiss,
                )
            } else {
                LiquidDialogButton(
                    text = stringResource(Res.string.app_settings),
                    icon = Icons.Default.Settings,
                    tone = LiquidButtonTone.Primary,
                    onClick = { scope.launch { handler.openAppDetails(appInfo.packageName) } },
                )
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row {
                AppIconImage(
                    appIconImage = icon,
                    contentDescription = stringResource(Res.string.app_icon, appInfo.name),
                )
                Spacer(modifier = Modifier.size(10.dp))
                Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                    Text(
                        text = appInfo.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = appInfo.versionName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    appInfo.apkSize?.let { size ->
                        Text(
                            text = stringResource(Res.string.app_size, formatFileSize(size)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.size(10.dp))
            Row(
                modifier = Modifier
                    .clip(CAPSULE_SHAPE)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable {
                        platform.copyToClipboard(appInfo.packageName)
                        platform.showMessage(packageNameCopiedText)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.ContentCopy,
                    modifier = Modifier.size(13.dp),
                    contentDescription = stringResource(Res.string.copy_package_name_to_clipboard),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = appInfo.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.size(16.dp))
        SelectionContainer {
            UrlText(
                text = appInfo.description ?: stringResource(Res.string.no_description_available),
            )
        }
    }
}
