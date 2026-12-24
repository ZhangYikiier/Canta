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
import io.github.samolego.canta.core.shizuku.ShizukuPermission
import io.github.samolego.canta.core.shizuku.ShizukuServices
import io.github.samolego.canta.data.app.AppInfo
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Android [CantaHandler]: reads packages in-process and changes them through
 * Shizuku, with the same [PackageOperations] the ADB helper uses.
 */
class AndroidCantaHandler(
    private val context: Context,
) : CantaHandler {

    private companion object {
        const val TAG = "AndroidCantaHandler"
    }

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
        get() = (APP_ICON_SIZE.value * context.resources.displayMetrics.density).roundToInt()

    /** The packages from the last [loadApps], whose icons [loadIcons] renders. */
    @Volatile
    private var packages: List<Pair<PackageDetails, ApplicationInfo?>> = emptyList()

    override val isAuthorized: Boolean
        get() = ShizukuPermission.isCantaAuthorized() || DhizukuPermission.isAuthorized()

    override val privilegeStatus: PrivilegeStatus
        get() = ShizukuPermission.privilegeStatus(packageManager)

    override val supportsDhizuku: Boolean
        get() = true

    override val supportsAppControlModes: Boolean
        get() = true

    override val dhizukuStatus: PrivilegeStatus
        get() = DhizukuPermission.privilegeStatus(packageManager)

    override suspend fun requestDhizukuAuthorization(): Boolean =
        DhizukuPermission.requestPermission()

    override suspend fun loadApps(): List<AppInfo> = withContext(packageDispatcher) {
        // Reading labels loads each app's resources, which is slow on a cold
        // start; read packages in parallel, like the ADB helper does.
        val raw = packageManager.getAllPackages()
            .map { info -> async { readSafely(info) { info.toPackageDetails(packageManager) to info.applicationInfo } } }
            .awaitAll()
            .filterNotNull()
        val (dpmHidden, dpmSuspended) = runCatching {
            DhizukuDevicePolicy.queryRestrictedStates(context, raw.map { it.first.packageName })
        }.onFailure {
            LogUtils.w(TAG, "查询 Dhizuku 受控状态失败：$it")
        }.getOrDefault(emptySet<String>() to emptySet<String>())

        packages = raw.map { (details, appInfo) ->
            val pkg = details.packageName
            val enriched = details.copy(
                hidden = pkg in dpmHidden,
                suspended = details.suspended || pkg in dpmSuspended,
            )
            enriched to appInfo
        }
        packages.map { (details, _) -> AppInfo(details) }
    }

    /**
     * Renders icons in parallel but emits them in display order, so the list
     * fills in top-down while the rest are still rendering.
     */
    override fun loadIcons(): Flow<Pair<String, ImageBitmap>> = loadIcons(emptySet())

    override fun loadIcons(skipPackages: Set<String>): Flow<Pair<String, ImageBitmap>> = flow {
        val appInfos = packages.associate { (details, appInfo) -> details.packageName to appInfo }
        val sizePx = iconSizePx
        coroutineScope {
            val icons = packages.map { it.first }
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
                emit(
                    DualChannelPrivilege.executeWithFallback(
                        packageName = packageName,
                        isShizukuAuthorized = { ShizukuPermission.isCantaAuthorized() },
                        isDhizukuAuthorized = { DhizukuPermission.isAuthorized() },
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
                emit(
                    DualChannelPrivilege.executeWithFallback(
                        packageName = packageName,
                        isShizukuAuthorized = { ShizukuPermission.isCantaAuthorized() },
                        isDhizukuAuthorized = { DhizukuPermission.isAuthorized() },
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
                emit(DhizukuDevicePolicy.setHidden(context, packageName, hidden))
            }
        }.flowOn(Dispatchers.IO)

    override fun disableApps(packageNames: List<String>, disabled: Boolean): Flow<OperationResult> =
        flow {
            packageNames.forEach { packageName ->
                if (!ShizukuPermission.isCantaAuthorized()) {
                    emit(
                        OperationResult(
                            packageName = packageName,
                            success = false,
                            status = OperationResult.STATUS_NO_RESULT,
                            message = "停用或启用应用需要 Shizuku 权限",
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
                emit(
                    DualChannelPrivilege.executeSuspend(
                        packageName = packageName,
                        isShizukuAuthorized = { ShizukuPermission.isCantaAuthorized() },
                        isDhizukuAuthorized = { DhizukuPermission.isAuthorized() },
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
                emit(
                    DualChannelPrivilege.executeFreeze(
                        packageName = packageName,
                        isShizukuAuthorized = { ShizukuPermission.isCantaAuthorized() },
                        isDhizukuAuthorized = { DhizukuPermission.isAuthorized() },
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
        val dhizukuReady = DhizukuPermission.isAuthorized()
        val shizukuReady = ShizukuPermission.isCantaAuthorized()
        val (dpmHidden, dpmSuspended) = if (dhizukuReady) {
            DhizukuDevicePolicy.queryRestrictedStates(context, listOf(packageName))
        } else {
            emptySet<String>() to emptySet<String>()
        }
        val isHidden = packageName in dpmHidden
        val isDisabled = details?.disabled == true
        val isSuspended = (details?.suspended == true) || (packageName in dpmSuspended)

        if (!isHidden && !isDisabled && !isSuspended) {
            return if (!dhizukuReady && !shizukuReady) {
                OperationResult(packageName, success = false, status = OperationResult.STATUS_NO_RESULT, message = DualChannelPrivilege.UNAUTHORIZED_MESSAGE)
            } else {
                OperationResult(packageName, success = true, status = 0)
            }
        }

        val failures = mutableListOf<String>()
        if (isHidden) {
            val res = DhizukuDevicePolicy.setHidden(context, packageName, hidden = false)
            if (!res.success) failures += "取消隐藏失败：${res.message}"
        }
        if (isDisabled) {
            if (!shizukuReady) {
                failures += "启用失败：未授权 Shizuku"
            } else {
                val res = shizukuOperations.setDisabled(packageName, disabled = false)
                if (!res.success) failures += "启用失败：${res.message}"
            }
        }
        if (isSuspended) {
            val res = DualChannelPrivilege.executeSuspend(
                packageName = packageName,
                isShizukuAuthorized = { shizukuReady },
                isDhizukuAuthorized = { dhizukuReady },
                runDhizuku = { DhizukuDevicePolicy.setSuspended(context, packageName, suspended = false) },
                runShizuku = { shizukuOperations.setSuspendedViaShell(packageName, suspended = false) },
            )
            if (!res.success) failures += "取消暂停失败：${res.message}"
        }

        return if (failures.isEmpty()) {
            OperationResult(packageName, success = true, status = 0)
        } else {
            OperationResult(packageName, success = false, status = OperationResult.STATUS_NO_RESULT, message = failures.joinToString(" | "))
        }
    }

    override suspend fun readPackageDetails(packageName: String): PackageDetails? = withContext(Dispatchers.IO) {
        val base = packageManager.getInfoForPackage(packageName)?.toPackageDetails(packageManager) ?: return@withContext null
        val (dpmHidden, dpmSuspended) = runCatching {
            DhizukuDevicePolicy.queryRestrictedStates(context, listOf(packageName))
        }.getOrDefault(emptySet<String>() to emptySet<String>())
        base.copy(
            hidden = packageName in dpmHidden,
            suspended = base.suspended || packageName in dpmSuspended,
        )
    }

    override suspend fun requestAuthorization() {
        val deferred = CompletableDeferred<Boolean>()
        withContext(Dispatchers.Main) {
            ShizukuPermission.requestShizukuPermission { result ->
                deferred.complete(result == PackageManager.PERMISSION_GRANTED)
            }
        }
        deferred.await()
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
