package io.github.samolego.canta.data.app

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import io.github.samolego.canta.data.bloat.BloatData
import io.github.samolego.canta.data.preset.PresetAppAction
import io.github.samolego.canta.packages.PackageDetails
import io.github.samolego.canta.packages.displayName
import io.github.samolego.canta.util.AppSortKey
import io.github.samolego.canta.util.buildPinyinSortKey

/**
 * An app as shown in Canta: what the device reports about the package
 * ([details], identical on every platform) plus what Canta adds on top.
 */
@Immutable
data class AppInfo(
    val details: PackageDetails,
    val bloatData: BloatData? = null,
    val icon: ImageBitmap? = null,
) {

    val packageName: String
        get() = details.packageName

    /** Shared with the helper's icon order, so icons arrive top-down. */
    val name: String
        get() = details.displayName

    /** Precomputed lowercase label for zero-allocation sorting and search. */
    val nameLower: String by lazy(LazyThreadSafetyMode.NONE) { name.lowercase() }

    /** Precomputed Pinyin + English alphabetical sort key and index section. */
    val sortKey: AppSortKey by lazy(LazyThreadSafetyMode.NONE) { buildPinyinSortKey(name) }

    /** Precomputed lowercase package name for zero-allocation search. */
    val packageNameLower: String by lazy(LazyThreadSafetyMode.NONE) { packageName.lowercase() }

    val versionName: String
        get() = details.versionName.ifEmpty { "未知" }

    val versionCode: Long
        get() = details.versionCode

    val isSystemApp: Boolean
        get() = details.isSystem

    /** Hidden apps stay restricted even if an OEM clears FLAG_INSTALLED for them. */
    val isUninstalled: Boolean
        get() = !details.installed && !details.hidden

    val isDisabled: Boolean
        get() = details.disabled

    val isHidden: Boolean
        get() = details.hidden

    val isSuspended: Boolean
        get() = details.suspended

    /** True when the app is under any non-uninstall control mode (hidden, disabled, or suspended). */
    val isRestricted: Boolean
        get() = isHidden || isDisabled || isSuspended

    /**
     * Current device control state mapped to [PresetAppAction], or null if the app
     * is installed and unrestricted (normal).
     */
    val currentControlState: PresetAppAction?
        get() = when {
            isUninstalled -> PresetAppAction.UNINSTALL
            isHidden -> PresetAppAction.HIDE
            isDisabled -> PresetAppAction.DISABLE
            isSuspended -> PresetAppAction.SUSPEND
            else -> null
        }

    /**
     * Cleanliness/thoroughness sort rank for restricted apps (lowest = cleanest/strongest):
     * hidden (0) -> disabled (1) -> suspended (2) -> normal (3).
     */
    val restrictionRank: Int
        get() = when {
            isHidden -> 0
            isDisabled -> 1
            isSuspended -> 2
            else -> 3
        }

    /** Size of the base and split APKs in bytes, or null when unknown. */
    val apkSize: Long?
        get() = details.apkSize.takeIf { it > 0 }

    val badgeInfo: AppBadgeInfo?
        get() = bloatData?.badgeInfo

    val description: String?
        get() = bloatData?.description

    fun withIcon(newIcon: ImageBitmap?): AppInfo = copy(icon = newIcon)

    fun withUninstalled(uninstalled: Boolean): AppInfo =
        copy(
            details = details.copy(
                installed = !uninstalled,
                hidden = if (uninstalled) false else details.hidden,
                suspended = if (uninstalled) false else details.suspended,
            )
        )

    fun withDisabled(disabled: Boolean): AppInfo =
        copy(details = details.copy(disabled = disabled))

    fun withHidden(hidden: Boolean): AppInfo =
        copy(details = details.copy(hidden = hidden))

    fun withSuspended(suspended: Boolean): AppInfo =
        copy(details = details.copy(suspended = suspended))

    fun withUnfrozen(): AppInfo =
        copy(
            details = details.copy(
                installed = true,
                disabled = false,
                hidden = false,
                suspended = false,
            )
        )

    fun withDetails(newDetails: PackageDetails): AppInfo = copy(details = newDetails)
}
