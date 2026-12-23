package io.github.samolego.canta.data.preset

import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.PRIVILEGE_APP_PACKAGES
import io.github.samolego.canta.data.app.AppInfo

/** A single package whose current device control state differs from a preset's target action. */
data class PresetDiffItem(
    val packageName: String,
    val appName: String,
    val currentState: PresetAppAction?,
    val targetAction: PresetAppAction,
)

/** Result of comparing a saved [preset] against the device's live installed/restricted/uninstalled apps. */
data class PresetDiffReport(
    val preset: CantaPresetData,
    val diffs: List<PresetDiffItem>,
    val alreadyMatchedCount: Int,
    val missingOnDeviceCount: Int,
    val skippedProtectedCount: Int,
)

/**
 * Compares [preset] against [installedApps] to find every package whose live control state
 * differs from the preset's desired [PresetAppAction]. Protected self/privilege packages
 * are always skipped, and results are ordered strictly by cleanliness then app name.
 */
fun computePresetDiff(
    preset: CantaPresetData,
    installedApps: List<AppInfo>,
): PresetDiffReport {
    val byPackage = installedApps.associateBy { it.packageName }
    val diffs = mutableListOf<PresetDiffItem>()
    var matched = 0
    var missing = 0
    var skippedProtected = 0

    for (pkg in preset.apps) {
        if (pkg == CANTA_PACKAGE_NAME || pkg in PRIVILEGE_APP_PACKAGES) {
            skippedProtected += 1
            continue
        }
        val app = byPackage[pkg]
        if (app == null) {
            missing += 1
            continue
        }
        val target = preset.actionFor(pkg)
        val current = app.currentControlState
        if (current == target) {
            matched += 1
        } else {
            diffs += PresetDiffItem(
                packageName = pkg,
                appName = app.name,
                currentState = current,
                targetAction = target,
            )
        }
    }

    diffs.sortWith(compareBy({ it.targetAction.cleanlinessRank }, { it.appName.lowercase() }))

    return PresetDiffReport(
        preset = preset,
        diffs = diffs,
        alreadyMatchedCount = matched,
        missingOnDeviceCount = missing,
        skippedProtectedCount = skippedProtected,
    )
}
