package io.github.samolego.canta.core

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.samolego.canta.core.dhizuku.DhizukuDevicePolicy
import io.github.samolego.canta.core.dhizuku.DhizukuPermission
import io.github.samolego.canta.core.dhizuku.DhizukuServices
import io.github.samolego.canta.core.root.RootShell
import io.github.samolego.canta.core.shizuku.ShizukuPermission
import io.github.samolego.canta.core.shizuku.ShizukuServices
import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.telemetry.TelemetryCatalog
import io.github.samolego.canta.packages.OperationResult
import io.github.samolego.canta.packages.PackageDetails
import io.github.samolego.canta.packages.PackageOperations
import io.github.samolego.canta.packages.canResetToFactory
import io.github.samolego.canta.packages.getAllPackages
import io.github.samolego.canta.packages.getInfoForPackage
import io.github.samolego.canta.packages.inDisplayOrder
import io.github.samolego.canta.packages.loadIconBitmap
import io.github.samolego.canta.packages.readSafely
import io.github.samolego.canta.packages.toPackageDetails
import io.github.samolego.canta.ui.component.APP_ICON_SIZE
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Android [CantaHandler]: reads packages in-process and changes them through
 * Root (`su`), Shizuku, or Dhizuku, with the same [PackageOperations] the ADB helper uses.
 */
class AndroidCantaHandler(
    private val context: Context,
    settings: CantaSettings? = null,
) : CantaHandler {

    private companion object {
        const val TAG = "AndroidCantaHandler"
        const val MAX_ICON_SIZE_PX = 128
    }

    private val handlerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var rootModeEnabled: Boolean = false

    @Volatile
    private var shizukuModeEnabled: Boolean = true

    @Volatile
    private var dhizukuModeEnabled: Boolean = true

    private val _privilegeSnapshot = MutableStateFlow(PrivilegeSnapshot())
    override val privilegeSnapshot: StateFlow<PrivilegeSnapshot> = _privilegeSnapshot.asStateFlow()

    private val refreshSignals = MutableSharedFlow<Unit>(
        replay = 1,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    init {
        handlerScope.launch {
            refreshSignals.collect {
                _privilegeSnapshot.value = computePrivilegeSnapshot()
            }
        }
        handlerScope.launch {
            ShizukuPermission.stateEvents.collect {
                refreshPrivilegeSnapshot()
            }
        }
        if (settings != null) {
            handlerScope.launch {
                settings.rootModeEnabledFlow.collect { enabled ->
                    rootModeEnabled = enabled
                    if (enabled) {
                        RootShell.probeIfEnabled(true)
                    }
                    refreshPrivilegeSnapshot()
                }
            }
            handlerScope.launch {
                settings.shizukuModeEnabledFlow.collect { enabled ->
                    shizukuModeEnabled = enabled
                    refreshPrivilegeSnapshot()
                }
            }
            handlerScope.launch {
                settings.dhizukuModeEnabledFlow.collect { enabled ->
                    dhizukuModeEnabled = enabled
                    refreshPrivilegeSnapshot()
                }
            }
        }
        refreshPrivilegeSnapshot()
    }

    private fun computePrivilegeSnapshot(): PrivilegeSnapshot {
        val shizuku = ShizukuPermission.privilegeStatus(packageManager)
        val dhizuku = DhizukuPermission.privilegeStatus(packageManager)
        val root = RootShell.status(rootModeEnabled)
        return PrivilegeSnapshot(
            shizukuStatus = shizuku,
            dhizukuStatus = dhizuku,
            rootStatus = root,
            isShizukuActive = shizukuModeEnabled && shizuku == PrivilegeStatus.ACTIVE,
            isDhizukuActive = dhizukuModeEnabled && dhizuku == PrivilegeStatus.ACTIVE,
            isRootActive = rootModeEnabled && root == PrivilegeStatus.ACTIVE,
        )
    }

    override fun refreshPrivilegeSnapshot() {
        refreshSignals.tryEmit(Unit)
    }

    private fun isShizukuUsable(): Boolean = shizukuModeEnabled && ShizukuPermission.isCantaAuthorized()

    private fun isDhizukuUsable(): Boolean = dhizukuModeEnabled && DhizukuPermission.isAuthorized()

    private val packageManager: PackageManager get() = context.packageManager

    private val shizukuOperations by lazy { PackageOperations(ShizukuServices, context) }

    @Volatile
    private var cachedDhizukuOperations: Pair<String, PackageOperations>? = null

    private fun dhizukuOperations(): PackageOperations? {
        val owner = DhizukuPermission.ownerPackageName() ?: return null
        val cached = cachedDhizukuOperations
        if (cached != null && cached.first == owner) return cached.second
        return PackageOperations(DhizukuServices, context, installerPackage = owner).also {
            cachedDhizukuOperations = owner to it
        }
    }

    /**
     * Runs the hundreds of package reads and icon renders. Not
     * [Dispatchers.Default]: Compose resources load there while the main
     * thread waits for them (`runBlocking` in `stringResource`), so a queue of
     * our work on it would freeze the UI until the queue drains.
     */
    private val packageDispatcher = Dispatchers.IO.limitedParallelism(Runtime.getRuntime().availableProcessors())

    private val iconSizePx: Int
        get() = (APP_ICON_SIZE.value * context.resources.displayMetrics.density).roundToInt().coerceIn(64, MAX_ICON_SIZE_PX)

    override val supportsOnDemandIcons: Boolean = true

    override val isAuthorized: Boolean
        get() = isRootActive || isShizukuUsable() || isDhizukuUsable()

    override val privilegeStatus: PrivilegeStatus
        get() = ShizukuPermission.privilegeStatus(packageManager)

    override val supportsShizuku: Boolean
        get() = true

    override val isShizukuActive: Boolean
        get() = isShizukuUsable()

    override fun setShizukuModeEnabled(enabled: Boolean) {
        shizukuModeEnabled = enabled
        refreshPrivilegeSnapshot()
    }

    override val supportsDhizuku: Boolean
        get() = true

    override val supportsRoot: Boolean
        get() = true

    override val rootStatus: PrivilegeStatus
        get() = RootShell.status(rootModeEnabled)

    override val isRootActive: Boolean
        get() = rootModeEnabled && RootShell.cachedAuthorized

    override suspend fun requestRootAuthorization(): Boolean = withContext(Dispatchers.IO) {
        val granted = RootShell.requestAuthorization()
        if (granted) {
            rootModeEnabled = true
        }
        _privilegeSnapshot.value = computePrivilegeSnapshot()
        granted
    }

    override fun setRootModeEnabled(enabled: Boolean) {
        rootModeEnabled = enabled
        refreshPrivilegeSnapshot()
    }

    override val supportsAppControlModes: Boolean
        get() = true

    override val dhizukuStatus: PrivilegeStatus
        get() = DhizukuPermission.privilegeStatus(packageManager)

    override val isDhizukuActive: Boolean
        get() = isDhizukuUsable()

    override fun setDhizukuModeEnabled(enabled: Boolean) {
        dhizukuModeEnabled = enabled
        refreshPrivilegeSnapshot()
    }

    override suspend fun requestDhizukuAuthorization(): Boolean {
        val granted = DhizukuPermission.requestPermission()
        if (granted) {
            dhizukuModeEnabled = true
        }
        withContext(Dispatchers.IO) {
            _privilegeSnapshot.value = computePrivilegeSnapshot()
        }
        return granted
    }

    override suspend fun loadApps(): List<AppInfo> = withContext(packageDispatcher) {
        // Reading labels loads each app's resources, which is slow on a cold
        // start; read packages in parallel, like the ADB helper does.
        val raw = packageManager.getAllPackages()
            .map { info -> async { readSafely(info) { info.toPackageDetails(packageManager) to info.applicationInfo } } }
            .awaitAll()
            .filterNotNull()
        val (dpmHidden, dpmSuspended) = if (isDhizukuUsable()) {
            runCatching {
                DhizukuDevicePolicy.queryRestrictedStates(context, raw.map { it.first.packageName })
            }.onFailure {
                LogUtils.w(TAG, "查询 Dhizuku 受控状态失败：$it")
            }.getOrDefault(emptySet<String>() to emptySet<String>())
        } else {
            emptySet<String>() to emptySet()
        }
        val foundPackages = raw.mapTo(HashSet(raw.size)) { it.first.packageName }
        val rootScan = if (isRootActive) {
            runCatching { RootShell.queryAllStatesAndExtraRecords(foundPackages) }
                .onFailure { LogUtils.w(TAG, "查询 Root 受控状态与隐藏包失败：$it") }
                .getOrNull()
        } else {
            null
        }
        val rootHidden = rootScan?.hiddenPackages.orEmpty()
        val rootSuspended = rootScan?.suspendedPackages.orEmpty()

        val baseList = raw.map { (details, _) ->
            val pkg = details.packageName
            val enriched = details.copy(
                hidden = pkg in dpmHidden || pkg in rootHidden,
                suspended = details.suspended || pkg in dpmSuspended || pkg in rootSuspended,
            )
            AppInfo(enriched)
        }

        // Discover ALL OEM-cloaked packages missing from regular getInstalledPackages(),
        // reusing the single Root `dumpsys package p` pass when Root is active.
        val cloakedRecords: Map<String, PackageDetails> = when {
            rootScan != null -> buildMap {
                rootScan.extraRecords.forEach { (pkg, record) ->
                    put(pkg, dumpsysRecordToPackageDetails(pkg, record))
                }
                for (pkg in TelemetryCatalog.packageNames - foundPackages - keys) {
                    packageManager.getInfoForPackage(pkg)?.toPackageDetails(packageManager)?.let { put(pkg, it) }
                }
            }
            isShizukuUsable() -> buildMap {
                val extra = shizukuOperations.streamPackagesDump { lines ->
                    RootDumpsysParser.parsePackageRecords(
                        lines = lines,
                        userId = ShizukuServices.userId,
                        excludePackages = foundPackages,
                    )
                }.orEmpty()
                extra.forEach { (pkg, record) ->
                    put(pkg, dumpsysRecordToPackageDetails(pkg, record))
                }
                for (pkg in TelemetryCatalog.packageNames - foundPackages - keys) {
                    packageManager.getInfoForPackage(pkg)?.toPackageDetails(packageManager)?.let { put(pkg, it) }
                }
            }
            else -> buildMap {
                for (pkg in TelemetryCatalog.packageNames - foundPackages) {
                    packageManager.getInfoForPackage(pkg)?.toPackageDetails(packageManager)?.let { put(pkg, it) }
                }
            }
        }

        if (cloakedRecords.isEmpty()) {
            baseList
        } else {
            baseList + cloakedRecords.values.map { details ->
                val pkg = details.packageName
                AppInfo(
                    details.copy(
                        hidden = details.hidden || pkg in dpmHidden || pkg in rootHidden,
                        suspended = details.suspended || pkg in dpmSuspended || pkg in rootSuspended,
                    ),
                )
            }
        }
    }

    private fun dumpsysRecordToPackageDetails(
        packageName: String,
        record: RootDumpsysParser.DumpsysPackageRecord,
    ): PackageDetails {
        val telemetryLabel = TelemetryCatalog.all.firstOrNull { it.packageName == packageName }?.displayName
        val label = telemetryLabel
            ?: runCatching {
                packageManager.getInfoForPackage(packageName)?.applicationInfo?.loadLabel(packageManager)?.toString()
            }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: packageName
        val apkSize = if (record.codePath.isNotBlank()) {
            runCatching {
                val path = File(record.codePath)
                if (path.isFile) path.length()
                else path.listFiles()?.filter { it.extension == "apk" }?.sumOf { it.length() } ?: 0L
            }.getOrDefault(0L)
        } else {
            0L
        }
        return PackageDetails(
            packageName = packageName,
            label = label,
            versionName = record.versionName,
            versionCode = record.versionCode,
            disabled = record.disabled,
            apkSize = apkSize,
            isSystem = record.isSystem,
            installed = record.installed,
            hidden = record.hidden,
            suspended = record.suspended,
        )
    }

    /**
     * Probes OEM-cloaked packages (e.g. ColorOS hiding `com.coloros.regservice` from
     * `getInstalledPackages` / `pm list packages`) using a single `dumpsys package p` stream.
     */
    private fun probeCloakedPackages(targetPackages: Set<String>): Map<String, PackageDetails> {
        val found = mutableMapOf<String, PackageDetails>()
        val stillMissing = mutableSetOf<String>()
        for (pkg in targetPackages) {
            val direct = packageManager.getInfoForPackage(pkg)?.toPackageDetails(packageManager)
            if (direct != null) {
                found[pkg] = direct
            } else {
                stillMissing += pkg
            }
        }
        if (stillMissing.isEmpty()) return found
        val records = when {
            isRootActive -> RootShell.queryPackageRecords(stillMissing)
            isShizukuUsable() -> shizukuOperations.streamPackagesDump { lines ->
                RootDumpsysParser.parsePackageRecords(lines, ShizukuServices.userId, filterPackages = stillMissing)
            }.orEmpty()
            else -> emptyMap()
        }
        records.forEach { (pkg, record) ->
            found[pkg] = dumpsysRecordToPackageDetails(pkg, record)
        }
        return found
    }

    override suspend fun loadIcon(packageName: String): ImageBitmap? = withContext(packageDispatcher) {
        packageManager.getInfoForPackage(packageName)
            ?.applicationInfo
            ?.let { packageManager.loadIconBitmap(it, iconSizePx)?.asImageBitmap() }
    }

    /**
     * Renders icons in parallel but emits them in display order, so the list
     * fills in top-down while the rest are still rendering.
     */
    override fun loadIcons(): Flow<Pair<String, ImageBitmap>> = loadIcons(emptySet())

    override fun loadIcons(skipPackages: Set<String>): Flow<Pair<String, ImageBitmap>> = flow {
        val sizePx = iconSizePx
        val allPackages = withContext(packageDispatcher) {
            packageManager.getAllPackages()
                .mapNotNull { info ->
                    val appInfo = info.applicationInfo ?: return@mapNotNull null
                    readSafely(info) { info.toPackageDetails(packageManager) to appInfo }
                }
        }
        val appInfos = allPackages.associate { (details, appInfo) -> details.packageName to appInfo }
        coroutineScope {
            val icons = allPackages.map { it.first }
                .inDisplayOrder()
                .filter { it.packageName !in skipPackages }
                .map { details ->
                    async(packageDispatcher) {
                        appInfos[details.packageName]
                            ?.let { packageManager.loadIconBitmap(it, sizePx) }
                            ?.let { details.packageName to it.asImageBitmap() }
                    }
                }
            icons.forEach { icon -> icon.await()?.let { emit(it) } }
        }
    }

    override suspend fun canResetToFactory(packageName: String): Boolean = withContext(Dispatchers.IO) {
        packageManager.getInfoForPackage(packageName)?.applicationInfo?.canResetToFactory == true
    }

    override fun uninstallApps(packageNames: List<String>, resetToFactory: Boolean): Flow<OperationResult> =
        flow {
            packageNames.forEach { packageName ->
                if (isRootActive) {
                    val rootRes = RootShell.uninstall(packageManager, packageName, resetToFactory)
                    if (rootRes.success || (!isShizukuUsable() && !isDhizukuUsable())) {
                        emit(rootRes)
                        return@forEach
                    }
                    LogUtils.i(TAG, "Root 卸载「$packageName」失败（${rootRes.message}），正在回退至 Shizuku / Dhizuku")
                }
                emit(
                    DualChannelPrivilege.executeWithFallback(
                        packageName = packageName,
                        isShizukuAuthorized = { isShizukuUsable() },
                        isDhizukuAuthorized = { isDhizukuUsable() },
                        runShizuku = { shizukuOperations.uninstall(packageName, resetToFactory) },
                        runDhizuku = {
                            dhizukuOperations()?.uninstall(packageName, resetToFactory)
                                ?: OperationResult(
                                    packageName = packageName,
                                    success = false,
                                    status = OperationResult.STATUS_NO_RESULT,
                                    message = "无法获取 Dhizuku 设备所有者包名",
                                )
                        },
                        onFallback = { failure ->
                            LogUtils.i(TAG, "Shizuku 卸载「$packageName」失败（${failure.message}），正在通过 Dhizuku 重试")
                        },
                    )
                )
            }
        }.flowOn(Dispatchers.IO)

    override fun reinstallApps(packageNames: List<String>): Flow<OperationResult> =
        flow {
            packageNames.forEach { packageName ->
                if (isRootActive) {
                    val rootRes = RootShell.reinstall(packageManager, packageName)
                    if (rootRes.success || (!isShizukuUsable() && !isDhizukuUsable())) {
                        emit(rootRes)
                        return@forEach
                    }
                    LogUtils.i(TAG, "Root 重装「$packageName」失败（${rootRes.message}），正在回退至 Shizuku / Dhizuku")
                }
                emit(
                    DualChannelPrivilege.executeWithFallback(
                        packageName = packageName,
                        isShizukuAuthorized = { isShizukuUsable() },
                        isDhizukuAuthorized = { isDhizukuUsable() },
                        runShizuku = { shizukuOperations.reinstall(packageName) },
                        runDhizuku = { DhizukuDevicePolicy.reinstall(context, packageName) },
                        onFallback = { failure ->
                            LogUtils.i(TAG, "Shizuku 重装「$packageName」失败（${failure.message}），正在通过 Dhizuku 重试")
                        },
                    )
                )
            }
        }.flowOn(Dispatchers.IO)

    override fun hideApps(packageNames: List<String>, hidden: Boolean): Flow<OperationResult> =
        flow {
            packageNames.forEach { packageName ->
                if (isRootActive) {
                    val rootRes = RootShell.setHidden(packageManager, packageName, hidden)
                    if (rootRes.success || !isDhizukuUsable()) {
                        emit(rootRes)
                        return@forEach
                    }
                    LogUtils.i(TAG, "Root 隐藏=$hidden「$packageName」失败（${rootRes.message}），正在回退至 Dhizuku")
                }
                if (!isDhizukuUsable()) {
                    emit(
                        OperationResult(
                            packageName = packageName,
                            success = false,
                            status = OperationResult.STATUS_NO_RESULT,
                            message = "隐藏或取消隐藏应用需要 Dhizuku 或 Root 权限",
                        )
                    )
                } else {
                    emit(DhizukuDevicePolicy.setHidden(context, packageName, hidden))
                }
            }
        }.flowOn(Dispatchers.IO)

    override fun disableApps(packageNames: List<String>, disabled: Boolean): Flow<OperationResult> =
        flow {
            packageNames.forEach { packageName ->
                if (isRootActive) {
                    val rootRes = RootShell.setDisabled(packageManager, packageName, disabled)
                    if (rootRes.success || !isShizukuUsable()) {
                        emit(rootRes)
                        return@forEach
                    }
                    LogUtils.i(TAG, "Root 停用=$disabled「$packageName」失败（${rootRes.message}），正在回退至 Shizuku")
                }
                if (!isShizukuUsable()) {
                    emit(
                        OperationResult(
                            packageName = packageName,
                            success = false,
                            status = OperationResult.STATUS_NO_RESULT,
                            message = "停用或启用应用需要 Shizuku 或 Root 权限",
                        )
                    )
                } else {
                    emit(shizukuOperations.setDisabled(packageName, disabled))
                }
            }
        }.flowOn(Dispatchers.IO)

    override fun suspendApps(packageNames: List<String>, suspended: Boolean): Flow<OperationResult> =
        flow {
            packageNames.forEach { packageName ->
                if (isRootActive) {
                    val rootRes = RootShell.setSuspended(packageManager, packageName, suspended)
                    if (rootRes.success || (!isShizukuUsable() && !isDhizukuUsable())) {
                        emit(rootRes)
                        return@forEach
                    }
                    LogUtils.i(TAG, "Root 暂停=$suspended「$packageName」失败（${rootRes.message}），正在回退至 Dhizuku / Shizuku")
                }
                emit(
                    DualChannelPrivilege.executeSuspend(
                        packageName = packageName,
                        isShizukuAuthorized = { isShizukuUsable() },
                        isDhizukuAuthorized = { isDhizukuUsable() },
                        runDhizuku = { DhizukuDevicePolicy.setSuspended(context, packageName, suspended) },
                        runShizuku = { shizukuOperations.setSuspendedViaShell(packageName, suspended) },
                        onFallback = { failure ->
                            LogUtils.i(TAG, "Dhizuku 暂停=$suspended「$packageName」失败（${failure.message}），正在通过 Shizuku 重试")
                        },
                    )
                )
            }
        }.flowOn(Dispatchers.IO)

    override fun freezeApps(packageNames: List<String>): Flow<OperationResult> =
        flow {
            packageNames.forEach { packageName ->
                if (isRootActive) {
                    val hideRes = RootShell.setHidden(packageManager, packageName, hidden = true)
                    if (hideRes.success) {
                        emit(hideRes)
                        return@forEach
                    }
                    val disableRes = RootShell.setDisabled(packageManager, packageName, disabled = true)
                    if (disableRes.success) {
                        emit(disableRes)
                        return@forEach
                    }
                    val suspendRes = RootShell.setSuspended(packageManager, packageName, suspended = true)
                    if (suspendRes.success || (!isShizukuUsable() && !isDhizukuUsable())) {
                        emit(suspendRes)
                        return@forEach
                    }
                    LogUtils.i(TAG, "Root 智能冻结「$packageName」未成功，正在回退至 Shizuku / Dhizuku")
                }
                emit(
                    DualChannelPrivilege.executeFreeze(
                        packageName = packageName,
                        isShizukuAuthorized = { isShizukuUsable() },
                        isDhizukuAuthorized = { isDhizukuUsable() },
                        runHide = { DhizukuDevicePolicy.setHidden(context, packageName, hidden = true) },
                        runDisable = { shizukuOperations.setDisabled(packageName, disabled = true) },
                        runSuspendDhizuku = { DhizukuDevicePolicy.setSuspended(context, packageName, suspended = true) },
                        runSuspendShizuku = { shizukuOperations.setSuspendedViaShell(packageName, suspended = true) },
                        onStepFailed = { step, failure ->
                            LogUtils.i(TAG, "智能冻结步骤「$step」对「$packageName」失败：${failure.message}")
                        },
                    )
                )
            }
        }.flowOn(Dispatchers.IO)

    override fun unfreezeApps(packageNames: List<String>): Flow<OperationResult> =
        flow {
            packageNames.forEach { packageName ->
                emit(unfreezeSingle(packageName))
            }
        }.flowOn(Dispatchers.IO)

    private fun unfreezeSingle(packageName: String): OperationResult {
        val details = packageManager.getInfoForPackage(packageName)?.toPackageDetails(packageManager)
        val rootReady = isRootActive
        val dhizukuReady = isDhizukuUsable()
        val shizukuReady = isShizukuUsable()
        val (dpmHidden, dpmSuspended) = if (dhizukuReady) {
            DhizukuDevicePolicy.queryRestrictedStates(context, listOf(packageName))
        } else {
            emptySet<String>() to emptySet<String>()
        }
        val (rootHidden, rootSuspended) = if (rootReady) {
            RootShell.queryPackageRestrictedStates(packageName)
        } else {
            false to false
        }
        val isHidden = (packageName in dpmHidden) || rootHidden
        val isDisabled = details?.disabled == true
        val isSuspended = (details?.suspended == true) || (packageName in dpmSuspended) || rootSuspended

        if (!isHidden && !isDisabled && !isSuspended) {
            return if (!rootReady && !dhizukuReady && !shizukuReady) {
                OperationResult(packageName, success = false, status = OperationResult.STATUS_NO_RESULT, message = DualChannelPrivilege.UNAUTHORIZED_MESSAGE)
            } else {
                OperationResult(packageName, success = true, status = 0)
            }
        }

        val failures = mutableListOf<String>()
        if (isHidden) {
            val res = if (rootReady) {
                val r = RootShell.setHidden(packageManager, packageName, hidden = false)
                if (!r.success && dhizukuReady) DhizukuDevicePolicy.setHidden(context, packageName, hidden = false) else r
            } else if (dhizukuReady) {
                DhizukuDevicePolicy.setHidden(context, packageName, hidden = false)
            } else {
                OperationResult(packageName, success = false, status = OperationResult.STATUS_NO_RESULT, message = "取消隐藏失败：未授权 Dhizuku 或 Root")
            }
            if (!res.success) failures += "取消隐藏失败：${res.message}"
        }
        if (isDisabled) {
            val res = if (rootReady) {
                val r = RootShell.setDisabled(packageManager, packageName, disabled = false)
                if (!r.success && shizukuReady) shizukuOperations.setDisabled(packageName, disabled = false) else r
            } else if (shizukuReady) {
                shizukuOperations.setDisabled(packageName, disabled = false)
            } else {
                OperationResult(packageName, success = false, status = OperationResult.STATUS_NO_RESULT, message = "启用失败：未授权 Shizuku 或 Root")
            }
            if (!res.success) failures += "启用失败：${res.message}"
        }
        if (isSuspended) {
            val res = if (rootReady) {
                val r = RootShell.setSuspended(packageManager, packageName, suspended = false)
                if (!r.success && (dhizukuReady || shizukuReady)) {
                    DualChannelPrivilege.executeSuspend(
                        packageName = packageName,
                        isShizukuAuthorized = { shizukuReady },
                        isDhizukuAuthorized = { dhizukuReady },
                        runDhizuku = { DhizukuDevicePolicy.setSuspended(context, packageName, suspended = false) },
                        runShizuku = { shizukuOperations.setSuspendedViaShell(packageName, suspended = false) },
                    )
                } else r
            } else {
                DualChannelPrivilege.executeSuspend(
                    packageName = packageName,
                    isShizukuAuthorized = { shizukuReady },
                    isDhizukuAuthorized = { dhizukuReady },
                    runDhizuku = { DhizukuDevicePolicy.setSuspended(context, packageName, suspended = false) },
                    runShizuku = { shizukuOperations.setSuspendedViaShell(packageName, suspended = false) },
                )
            }
            if (!res.success) failures += "取消暂停失败：${res.message}"
        }

        return if (failures.isEmpty()) {
            OperationResult(packageName, success = true, status = 0)
        } else {
            OperationResult(packageName, success = false, status = OperationResult.STATUS_NO_RESULT, message = failures.joinToString(" | "))
        }
    }

    override suspend fun readPackageDetails(packageName: String): PackageDetails? = withContext(Dispatchers.IO) {
        val base = packageManager.getInfoForPackage(packageName)?.toPackageDetails(packageManager)
            ?: probeCloakedPackages(setOf(packageName))[packageName]
            ?: return@withContext null
        val (dpmHidden, dpmSuspended) = if (isDhizukuUsable()) {
            runCatching {
                DhizukuDevicePolicy.queryRestrictedStates(context, listOf(packageName))
            }.getOrDefault(emptySet<String>() to emptySet<String>())
        } else {
            emptySet<String>() to emptySet()
        }
        val (rootHidden, rootSuspended) = if (isRootActive) {
            runCatching { RootShell.queryPackageRestrictedStates(packageName) }.getOrDefault(false to false)
        } else {
            false to false
        }
        base.copy(
            hidden = (packageName in dpmHidden) || rootHidden,
            suspended = base.suspended || (packageName in dpmSuspended) || rootSuspended,
        )
    }

    override suspend fun requestShizukuAuthorization(): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        withContext(Dispatchers.Main) {
            ShizukuPermission.requestShizukuPermission { result ->
                deferred.complete(result == PackageManager.PERMISSION_GRANTED)
            }
        }
        val granted = deferred.await()
        if (granted) {
            shizukuModeEnabled = true
        }
        withContext(Dispatchers.IO) {
            _privilegeSnapshot.value = computePrivilegeSnapshot()
        }
        return granted
    }

    override suspend fun requestAuthorization() {
        requestShizukuAuthorization()
    }

    override suspend fun packageExists(packageName: String): Boolean = withContext(Dispatchers.IO) {
        packageManager.getInfoForPackage(packageName) != null
    }

    override suspend fun openAppDetails(packageName: String) {
        try {
            val uri = android.net.Uri.fromParts("package", packageName, null)
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            LogUtils.e(TAG, "打开应用信息页失败：「$packageName」", e)
        }
    }
}
