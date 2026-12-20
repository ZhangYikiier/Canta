package io.github.samolego.canta.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tab_installed
import io.github.samolego.canta.generated.resources.tab_restricted
import io.github.samolego.canta.generated.resources.tab_uninstalled
import org.jetbrains.compose.resources.StringResource

/** The three app tabs: installed apps, restricted (hidden/disabled/suspended) apps, and uninstalled apps. */
enum class AppsType(val icon: ImageVector, val label: StringResource) {
    INSTALLED(Icons.Default.AutoDelete, Res.string.tab_installed),
    RESTRICTED(Icons.Default.AcUnit, Res.string.tab_restricted),
    UNINSTALLED(Icons.Default.DeleteForever, Res.string.tab_uninstalled);

    fun matches(app: AppInfo): Boolean = when (this) {
        INSTALLED -> !app.isUninstalled && !app.isRestricted
        RESTRICTED -> !app.isUninstalled && app.isRestricted
        UNINSTALLED -> app.isUninstalled
    }
}
