package io.github.samolego.canta.core.dhizuku

import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageInstaller
import android.os.IBinder
import android.os.Parcel
import com.rosan.dhizuku.api.Dhizuku
import com.rosan.dhizuku.api.DhizukuUserServiceArgs
import io.github.samolego.canta.packages.OperationResult
import io.github.samolego.canta.packages.OperationResult.Companion.STATUS_NO_RESULT
import io.github.samolego.canta.packages.allowHiddenApis
import io.github.samolego.canta.packages.getInfoForPackage
import io.github.samolego.canta.packages.isInstalledForUser
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.lang.reflect.Field
import java.lang.reflect.InvocationTargetException

/**
 * Executes DevicePolicyManager operations (`installExistingPackage`,
 * `setApplicationHidden`, `setPackagesSuspended`, and state queries).
 *
 * Prefers [CantaDhizukuService] running natively inside Dhizuku's own process,
 * falling back to wrapped-binder `DevicePolicyManager` if binding fails.
 */
internal object DhizukuDevicePolicy {

    private const val TAG = "DhizukuDevicePolicy"
    private const val BIND_TIMEOUT_MS = 10_000L

    private val dpmExempted: Boolean by lazy {
        runCatching {
            HiddenApiBypass.addHiddenApiExemptions("Landroid/app/admin/")
            true
        }.getOrDefault(false)
    }

    private val bindMutex = Mutex()

    @Volatile
    private var serviceBinder: IBinder? = null

    @Volatile
    private var pendingBind: CompletableDeferred<IBinder?>? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            serviceBinder = binder
            pendingBind?.complete(binder)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            serviceBinder = null
        }
    }

    private fun getOrBindService(context: Context): IBinder? {
        serviceBinder?.let { existing ->
            if (existing.isBinderAlive) return existing
            serviceBinder = null
        }
        if (!DhizukuPermission.isAuthorized()) return null
        return runBlocking {
            bindMutex.withLock {
                serviceBinder?.let { existing ->
                    if (existing.isBinderAlive) return@withLock existing
                    serviceBinder = null
                }
                val args = DhizukuUserServiceArgs(
                    ComponentName(context.applicationContext.packageName, CantaDhizukuService::class.java.name)
                )
                val deferred = CompletableDeferred<IBinder?>()
                pendingBind = deferred
                try {
                    val started = runCatching { Dhizuku.bindUserService(args, serviceConnection) }
                        .onFailure { LogUtils.w(TAG, "绑定 CantaDhizukuService 失败：$it") }
                        .getOrDefault(false)
                    if (!started) return@withLock null
                    withTimeoutOrNull(BIND_TIMEOUT_MS) { deferred.await() }?.also {
                        serviceBinder = it
                        LogUtils.i(TAG, "已绑定 CantaDhizukuService")
                    }
                } finally {
                    pendingBind = null
                }
            }
        }
    }

    /** Unbinds the remote Dhizuku UserService when backgrounded so Dhizuku isn't kept awake unnecessarily. */
    suspend fun unbindIfBound() {
        bindMutex.withLock {
            if (serviceBinder != null) {
                serviceBinder = null
                runCatching { Dhizuku.unbindUserService(serviceConnection) }
                    .onSuccess { LogUtils.i(TAG, "后台已解绑 CantaDhizukuService") }
                    .onFailure { LogUtils.w(TAG, "解绑 CantaDhizukuService 失败：$it") }
            }
        }
    }

    private fun transactBooleanResult(
        context: Context,
        code: Int,
        writeArgs: Parcel.() -> Unit,
    ): Pair<Boolean, String>? {
        val binder = getOrBindService(context) ?: return null
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(CantaDhizukuService.DESCRIPTOR)
            data.writeArgs()
            if (!binder.transact(code, data, reply, 0)) {
                null
            } else {
                reply.readException()
                val ok = reply.readInt() == 1
                val detail = reply.readString().orEmpty()
                ok to detail
            }
        } catch (_: Exception) {
            if (!binder.isBinderAlive) serviceBinder = null
            null
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    fun reinstall(context: Context, packageName: String): OperationResult {
        if (!DhizukuPermission.isAuthorized()) {
            return unauthorizedResult(packageName)
        }
        val viaService = transactBooleanResult(context, CantaDhizukuService.TRANSACTION_INSTALL_EXISTING) {
            writeString(packageName)
        }
        if (viaService != null) {
            val (ok, detail) = viaService
            val installed = ok || context.packageManager.getInfoForPackage(packageName)?.applicationInfo?.isInstalledForUser == true
            return if (installed) {
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(packageName, success = false, status = PackageInstaller.STATUS_FAILURE, message = detail)
            }
        }
        return runWrappedDpm(context, packageName) { dpm, admin ->
            val applied = dpm.installExistingPackage(admin, packageName)
            val installed = applied || context.packageManager.getInfoForPackage(packageName)?.applicationInfo?.isInstalledForUser == true
            if (installed) {
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(
                    packageName,
                    success = false,
                    status = PackageInstaller.STATUS_FAILURE,
                    message = "系统拒绝通过 Dhizuku 恢复安装",
                )
            }
        }
    }

    fun setHidden(context: Context, packageName: String, hidden: Boolean): OperationResult {
        if (!DhizukuPermission.isAuthorized()) {
            return unauthorizedResult(packageName)
        }
        val viaService = transactBooleanResult(context, CantaDhizukuService.TRANSACTION_SET_HIDDEN) {
            writeString(packageName)
            writeInt(if (hidden) 1 else 0)
        }
        if (viaService != null) {
            val (ok, detail) = viaService
            LogUtils.i(TAG, "通过 Dhizuku 服务设置隐藏($hidden)「$packageName」：成功=$ok $detail")
            return if (ok) {
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(packageName, success = false, status = PackageInstaller.STATUS_FAILURE, message = detail)
            }
        }
        return runWrappedDpm(context, packageName) { dpm, admin ->
            val applied = dpm.setApplicationHidden(admin, packageName, hidden)
            val actualHidden = runCatching { dpm.isApplicationHidden(admin, packageName) }.getOrNull()
            if (applied || actualHidden == hidden) {
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(
                    packageName,
                    success = false,
                    status = PackageInstaller.STATUS_FAILURE,
                    message = if (hidden) "系统策略拒绝隐藏（可能是受保护的系统应用，建议改用“暂停”）" else "系统策略拒绝取消隐藏",
                )
            }
        }
    }

    fun setSuspended(context: Context, packageName: String, suspended: Boolean): OperationResult {
        if (!DhizukuPermission.isAuthorized()) {
            return unauthorizedResult(packageName)
        }
        val viaService = transactBooleanResult(context, CantaDhizukuService.TRANSACTION_SET_SUSPENDED) {
            writeString(packageName)
            writeInt(if (suspended) 1 else 0)
        }
        if (viaService != null) {
            val (ok, detail) = viaService
            LogUtils.i(TAG, "通过 Dhizuku 服务设置暂停($suspended)「$packageName」：成功=$ok $detail")
            return if (ok) {
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(packageName, success = false, status = PackageInstaller.STATUS_FAILURE, message = detail)
            }
        }
        return runWrappedDpm(context, packageName) { dpm, admin ->
            val refused = dpm.setPackagesSuspended(admin, arrayOf(packageName), suspended)
            val actualSuspended = runCatching { dpm.isPackageSuspended(admin, packageName) }.getOrNull()
            val notRefused = packageName !in refused
            if (notRefused || actualSuspended == suspended) {
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(
                    packageName,
                    success = false,
                    status = PackageInstaller.STATUS_FAILURE,
                    message = if (suspended) "系统策略拒绝暂停该应用" else "系统策略拒绝取消暂停",
                )
            }
        }
    }

    fun queryRestrictedStates(context: Context, packageNames: List<String>): Pair<Set<String>, Set<String>> {
        if (packageNames.isEmpty() || !DhizukuPermission.isAuthorized()) {
            return emptySet<String>() to emptySet<String>()
        }
        val viaService = getOrBindService(context)?.let { binder ->
            val data = Parcel.obtain()
            val reply = Parcel.obtain()
            try {
                data.writeInterfaceToken(CantaDhizukuService.DESCRIPTOR)
                data.writeStringArray(packageNames.toTypedArray())
                if (!binder.transact(CantaDhizukuService.TRANSACTION_QUERY_RESTRICTED, data, reply, 0)) {
                    null
                } else {
                    reply.readException()
                    val hidden = reply.createStringArray()?.toSet().orEmpty()
                    val suspended = reply.createStringArray()?.toSet().orEmpty()
                    hidden to suspended
                }
            } catch (_: Exception) {
                if (!binder.isBinderAlive) serviceBinder = null
                null
            } finally {
                reply.recycle()
                data.recycle()
            }
        }
        if (viaService != null) return viaService

        val admin = DhizukuPermission.ownerComponent() ?: return emptySet<String>() to emptySet<String>()
        return runCatching {
            allowHiddenApis()
            dpmExempted
            withWrappedDevicePolicyManager(context.applicationContext, admin) { dpm, component ->
                val hidden = mutableSetOf<String>()
                val suspended = mutableSetOf<String>()
                for (packageName in packageNames) {
                    if (runCatching { dpm.isApplicationHidden(component, packageName) }.getOrDefault(false)) {
                        hidden += packageName
                    }
                    if (runCatching { dpm.isPackageSuspended(component, packageName) }.getOrDefault(false)) {
                        suspended += packageName
                    }
                }
                hidden.toSet() to suspended.toSet()
            }
        }.getOrDefault(emptySet<String>() to emptySet<String>())
    }

    private fun unauthorizedResult(packageName: String): OperationResult = OperationResult(
        packageName = packageName,
        success = false,
        status = STATUS_NO_RESULT,
        message = "Dhizuku 尚未授权",
    )

    private fun runWrappedDpm(
        context: Context,
        packageName: String,
        block: (DevicePolicyManager, ComponentName) -> OperationResult,
    ): OperationResult {
        val admin = DhizukuPermission.ownerComponent()
            ?: return OperationResult(
                packageName = packageName,
                success = false,
                status = STATUS_NO_RESULT,
                message = "无法获取 Dhizuku 设备所有者组件",
            )
        return try {
            allowHiddenApis()
            dpmExempted
            withWrappedDevicePolicyManager(context.applicationContext, admin, block)
        } catch (e: Exception) {
            val cause = (e as? InvocationTargetException)?.targetException ?: e
            OperationResult(
                packageName = packageName,
                success = false,
                status = STATUS_NO_RESULT,
                message = cause.toString(),
            )
        }
    }

    private fun findMServiceField(targetClass: Class<*>): Field {
        var current: Class<*>? = targetClass
        while (current != null) {
            try {
                return current.getDeclaredField("mService").apply { isAccessible = true }
            } catch (_: NoSuchFieldException) {
                current = current.superclass
            }
        }
        throw NoSuchFieldException("mService not found in hierarchy of ${targetClass.name}")
    }

    @SuppressLint("PrivateApi", "SoonBlockedPrivateApi", "DiscouragedPrivateApi")
    private fun <T> withWrappedDevicePolicyManager(
        appContext: Context,
        admin: ComponentName,
        block: (DevicePolicyManager, ComponentName) -> T,
    ): T {
        val ownerContext = appContext.createPackageContext(admin.packageName, Context.CONTEXT_IGNORE_SECURITY)
        val dpm = checkNotNull(ownerContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager) {
            "DevicePolicyManager unavailable"
        }
        val field = findMServiceField(dpm.javaClass)
        val oldService = checkNotNull(field.get(dpm)) { "DevicePolicyManager.mService is null" }
        val oldBinder = oldService.javaClass.getMethod("asBinder").invoke(oldService) as IBinder
        val wrappedBinder = Dhizuku.binderWrapper(oldBinder)
        val stubClass = Class.forName("android.app.admin.IDevicePolicyManager\$Stub")
        val wrappedService = checkNotNull(
            stubClass.getMethod("asInterface", IBinder::class.java).invoke(null, wrappedBinder),
        ) { "IDevicePolicyManager.Stub.asInterface returned null" }
        field.set(dpm, wrappedService)
        return try {
            block(dpm, admin)
        } finally {
            runCatching { field.set(dpm, oldService) }
        }
    }
}
