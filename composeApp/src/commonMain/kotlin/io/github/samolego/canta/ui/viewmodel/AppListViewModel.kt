package io.github.samolego.canta.ui.viewmodel

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.app.Filter
import io.github.samolego.canta.data.bloat.BloatData
import io.github.samolego.canta.data.bloat.BloatRepository
import io.github.samolego.canta.data.preset.PresetAppAction
import io.github.samolego.canta.data.preset.PresetDiffItem
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.canta_description
import io.github.samolego.canta.ui.AppAction
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.util.LogUtils
import io.github.samolego.canta.util.currentTimeMillis
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class AppOperationSummary(
    val succeeded: Int,
    val unconfirmedPackages: List<String>,
    val failureReasons: Map<String, String> = emptyMap(),
)

/** The app list: loading apps and their bloat info, filtering, selection and (un)installing. */
class AppListViewModel(
    private val cantaHandler: CantaHandler,
    private val bloatRepository: BloatRepository,
) : ViewModel() {

    companion object {
        private const val TAG = "AppListViewModel"
        /** Apply streamed icons after this many arrive... */
        private const val ICON_APPLY_BATCH = 20
        /** ...or after this long, whichever comes first. */
        private const val ICON_APPLY_INTERVAL_MS = 100L
        private const val UAD_CREDIT =
            "Universal Debloater Alliance (https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation)"
    }

    private val _apps = mutableStateListOf<AppInfo>()

    /** All apps, regardless of search and filters. */
    val apps: List<AppInfo> get() = _apps

    val selectedApps = mutableStateSetOf<String>()

    var searchQuery by mutableStateOf("")
    var onlySystem by mutableStateOf(true)
    var isLoading by mutableStateOf(false)
        private set
    var isLoadingBadges by mutableStateOf(false)
        private set
    var isOperating by mutableStateOf(false)
        private set

    var selectedFilter by mutableStateOf(Filter.any)

    val selectedAppsSorted by derivedStateOf {
        sortedList.filter { it.packageName in selectedApps }
    }

    private val sortedList by derivedStateOf {
        _apps.filter { selectedFilter.shouldShow(it) }
            .sortedWith(compareBy { it.name.lowercase() })
    }

    /** The apps matching the search query and filters. */
    val appList by derivedStateOf {
        sortedList
            .filter {
                it.name.contains(searchQuery, true) ||
                    it.packageName.contains(searchQuery, true)
            }
            .filter { it.isSystemApp || !onlySystem }
    }

    private var loadJob: Job? = null

    /** Icons received so far; kept across reloads, since icons rarely change. */
    private val iconCache = mutableMapOf<String, ImageBitmap>()

    /**
     * (Re)loads all apps, cancelling a load that is still running. The
     * returned job completes once apps, badges and streamed icons are loaded.
     */
    fun loadApps(): Job {
        loadJob?.cancel()
        return viewModelScope.launch { load() }.also { loadJob = it }
    }

    private suspend fun load() = coroutineScope {
        isLoading = true
        isLoadingBadges = true
        try {
            val start = currentTimeMillis()
            val all = cantaHandler.loadApps().distinctBy { it.packageName }
            LogUtils.i(TAG, "已加载 ${all.size} 个应用（已卸载 ${all.count { it.isUninstalled }} 个），耗时 ${currentTimeMillis() - start}ms")

            // Show the list right away; a reload keeps the previous badges until the new ones arrive.
            val previous = _apps.associateBy { it.packageName }
            _apps.clear()
            _apps.addAll(
                all.map { app ->
                    app.copy(
                        bloatData = app.bloatData ?: previous[app.packageName]?.bloatData,
                        icon = app.icon ?: iconCache[app.packageName],
                    )
                }
            )
            isLoading = false

            // Icons and badges load in parallel.
            if (all.any { it.icon == null && it.packageName !in iconCache }) launch { streamIcons() }
            val badgesStart = currentTimeMillis()
            applyBloatData(bloatRepository.load())
            LogUtils.i(TAG, "已加载特殊标志，耗时 ${currentTimeMillis() - badgesStart}ms")
        } finally {
            isLoading = false
            isLoadingBadges = false
        }
    }

    private suspend fun applyBloatData(bloat: Map<String, BloatData>) {
        val cantaBloat = BloatData(description = getString(Res.string.canta_description, UAD_CREDIT), badgeInfo = null)
        for (index in _apps.indices) {
            val app = _apps[index]
            val bloatData = if (app.packageName == CANTA_PACKAGE_NAME) cantaBloat else bloat[app.packageName]
            if (bloatData != null && bloatData != app.bloatData) _apps[index] = app.copy(bloatData = bloatData)
        }
    }

    /**
     * Applies icons the handler streams (ADB targets load them lazily through
     * the on-device helper) in small chunks, so the list fills in top-down
     * without recomposing for every single icon.
     */
    private suspend fun streamIcons() {
        val start = currentTimeMillis()
        val chunk = mutableMapOf<String, ImageBitmap>()
        var lastApplied = start
        cantaHandler.loadIcons().collect { (packageName, icon) ->
            iconCache[packageName] = icon
            chunk[packageName] = icon
            if (chunk.size >= ICON_APPLY_BATCH || currentTimeMillis() - lastApplied >= ICON_APPLY_INTERVAL_MS) {
                applyIcons(chunk)
                chunk.clear()
                lastApplied = currentTimeMillis()
            }
        }
        applyIcons(chunk)
        LogUtils.i(TAG, "已加载 ${iconCache.size} 个图标，耗时 ${currentTimeMillis() - start}ms")
    }

    private fun applyIcons(icons: Map<String, ImageBitmap>) {
        if (icons.isEmpty()) return
        for (index in _apps.indices) {
            val app = _apps[index]
            if (app.icon == null) icons[app.packageName]?.let { _apps[index] = app.withIcon(it) }
        }
    }

    /**
     * Applies [action] to every selected app, refreshing each succeeded app's
     * details (with optimistic fallback when live reads are unavailable).
     */
    suspend fun applyAction(action: AppAction, resetToFactory: Boolean = false): AppOperationSummary {
        if (isOperating) return AppOperationSummary(0, emptyList())
        val packageNames = selectedApps.toList()
        val unconfirmedPackages = packageNames.toMutableSet()
        val failureReasons = mutableMapOf<String, String>()
        isOperating = true
        try {
            val results = when (action) {
                AppAction.UNINSTALL -> cantaHandler.uninstallApps(packageNames, resetToFactory)
                AppAction.HIDE -> cantaHandler.hideApps(packageNames, hidden = true)
                AppAction.DISABLE -> cantaHandler.disableApps(packageNames, disabled = true)
                AppAction.SUSPEND -> cantaHandler.suspendApps(packageNames, suspended = true)
                AppAction.FREEZE -> cantaHandler.freezeApps(packageNames)
                AppAction.UNFREEZE -> cantaHandler.unfreezeApps(packageNames)
                AppAction.REINSTALL -> cantaHandler.reinstallApps(packageNames)
            }
            results.collect { result ->
                if (!result.success) {
                    LogUtils.w(TAG, "操作 ${action.name.lowercase()}「${result.packageName}」失败：${result.message}（状态码 ${result.status}）")
                    if (result.message.isNotBlank()) {
                        failureReasons[result.packageName] = result.message
                    }
                } else if (unconfirmedPackages.remove(result.packageName)) {
                    updateAppAfterAction(result.packageName, action)
                    selectedApps.remove(result.packageName)
                }
            }
        } finally {
            isOperating = false
        }
        return AppOperationSummary(
            succeeded = packageNames.size - unconfirmedPackages.size,
            unconfirmedPackages = unconfirmedPackages.toList(),
            failureReasons = failureReasons,
        )
    }

    /**
     * Applies multi-mode [diffs] to bring the device in sync with a preset:
     * 1a. Reinstall apps that are currently uninstalled when target != UNINSTALL.
     * 1b. Unfreeze apps that are currently in a different restricted mode when target != UNINSTALL.
     * 2.  Execute target actions strictly ordered by cleanliness: UNINSTALL -> HIDE -> DISABLE -> SUSPEND.
     */
    suspend fun applyPresetDiffs(diffs: List<PresetDiffItem>): AppOperationSummary {
        if (isOperating || diffs.isEmpty()) return AppOperationSummary(0, emptyList())
        val remaining = diffs.associateBy { it.packageName }.toMutableMap()
        val failedPackages = mutableSetOf<String>()
        val failureReasons = mutableMapOf<String, String>()
        isOperating = true
        try {
            // Phase 1a: Reinstall apps currently uninstalled whose target mode is non-uninstall.
            val toReinstall = remaining.values
                .filter { it.targetAction != PresetAppAction.UNINSTALL && it.currentState == PresetAppAction.UNINSTALL }
                .map { it.packageName }
            if (toReinstall.isNotEmpty()) {
                val reinstallFailed = toReinstall.toMutableSet()
                cantaHandler.reinstallApps(toReinstall).collect { result ->
                    if (result.success) {
                        reinstallFailed.remove(result.packageName)
                        updateAppAfterAction(result.packageName, AppAction.REINSTALL)
                    } else {
                        LogUtils.w(TAG, "预设恢复安装「${result.packageName}」失败：${result.message}（状态码 ${result.status}）")
                        if (result.message.isNotBlank()) failureReasons[result.packageName] = result.message
                    }
                }
                for (pkg in reinstallFailed) {
                    failedPackages.add(pkg)
                    remaining.remove(pkg)
                }
            }

            // Phase 1b: Unfreeze apps currently in a different restricted mode before applying target mode.
            val toUnfreeze = remaining.values
                .filter {
                    it.targetAction != PresetAppAction.UNINSTALL &&
                        it.currentState != null &&
                        it.currentState != PresetAppAction.UNINSTALL &&
                        it.currentState != it.targetAction
                }
                .map { it.packageName }
            if (toUnfreeze.isNotEmpty()) {
                val unfreezeFailed = toUnfreeze.toMutableSet()
                cantaHandler.unfreezeApps(toUnfreeze).collect { result ->
                    if (result.success) {
                        unfreezeFailed.remove(result.packageName)
                        updateAppAfterAction(result.packageName, AppAction.UNFREEZE)
                    } else {
                        LogUtils.w(TAG, "预设解冻切换「${result.packageName}」失败：${result.message}（状态码 ${result.status}）")
                        if (result.message.isNotBlank()) failureReasons[result.packageName] = result.message
                    }
                }
                for (pkg in unfreezeFailed) {
                    failedPackages.add(pkg)
                    remaining.remove(pkg)
                }
            }

            // Phase 2: Execute each target control mode strictly ordered by cleanliness.
            for (target in PresetAppAction.entries.sortedBy { it.cleanlinessRank }) {
                val group = remaining.values.filter { it.targetAction == target }.map { it.packageName }
                if (group.isEmpty()) continue
                val mappedAction = when (target) {
                    PresetAppAction.UNINSTALL -> AppAction.UNINSTALL
                    PresetAppAction.HIDE -> AppAction.HIDE
                    PresetAppAction.DISABLE -> AppAction.DISABLE
                    PresetAppAction.SUSPEND -> AppAction.SUSPEND
                }
                val groupFailed = group.toMutableSet()
                val results = when (target) {
                    PresetAppAction.UNINSTALL -> cantaHandler.uninstallApps(group, resetToFactory = false)
                    PresetAppAction.HIDE -> cantaHandler.hideApps(group, hidden = true)
                    PresetAppAction.DISABLE -> cantaHandler.disableApps(group, disabled = true)
                    PresetAppAction.SUSPEND -> cantaHandler.suspendApps(group, suspended = true)
                }
                results.collect { result ->
                    if (result.success) {
                        if (groupFailed.remove(result.packageName)) {
                            updateAppAfterAction(result.packageName, mappedAction)
                            selectedApps.remove(result.packageName)
                        }
                    } else {
                        LogUtils.w(TAG, "预设应用 ${target.key}「${result.packageName}」失败：${result.message}（状态码 ${result.status}）")
                        if (result.message.isNotBlank()) failureReasons[result.packageName] = result.message
                    }
                }
                failedPackages.addAll(groupFailed)
            }
        } finally {
            isOperating = false
        }
        return AppOperationSummary(
            succeeded = diffs.size - failedPackages.size,
            unconfirmedPackages = failedPackages.toList(),
            failureReasons = failureReasons,
        )
    }

    /** Convenience wrapper for tab-default actions. */
    suspend fun applyToSelected(type: AppsType, resetToFactory: Boolean = false): AppOperationSummary =
        applyAction(
            action = when (type) {
                AppsType.INSTALLED -> AppAction.UNINSTALL
                AppsType.RESTRICTED -> AppAction.UNFREEZE
                AppsType.UNINSTALLED -> AppAction.REINSTALL
            },
            resetToFactory = resetToFactory,
        )

    private suspend fun updateAppAfterAction(packageName: String, action: AppAction) {
        val index = _apps.indexOfFirst { it.packageName == packageName }
        if (index < 0) return
        val refreshed = cantaHandler.readPackageDetails(packageName)
        _apps[index] = if (refreshed != null) {
            _apps[index].withDetails(refreshed)
        } else {
            val current = _apps[index]
            when (action) {
                AppAction.UNINSTALL -> current.withUninstalled(true)
                AppAction.REINSTALL -> current.withUninstalled(false)
                AppAction.HIDE -> current.withHidden(true)
                AppAction.DISABLE -> current.withDisabled(true)
                AppAction.SUSPEND -> current.withSuspended(true)
                AppAction.FREEZE -> current.withDisabled(true)
                AppAction.UNFREEZE -> current.withUnfrozen()
            }
        }
    }
}
