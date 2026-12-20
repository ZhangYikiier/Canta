package io.github.samolego.canta.core.dhizuku

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.Parcel

/**
 * Executed inside Dhizuku's own process (`com.rosan.dhizuku`): Dhizuku loads
 * this class from our APK so every `DevicePolicyManager` call runs natively
 * under the real Device/Profile Owner identity without hidden-API reflection.
 *
 * Strictly uses Android framework types only — must not reference Canta classes.
 * Lifecycle transactions (+1/+2) are reserved by Dhizuku; custom codes start at +10.
 */
class CantaDhizukuService(private val context: Context) : Binder() {

    companion object {
        const val DESCRIPTOR = "io.github.samolego.canta.core.dhizuku.CANTA_DPM"

        const val TRANSACTION_SET_HIDDEN = IBinder.FIRST_CALL_TRANSACTION + 10
        const val TRANSACTION_SET_SUSPENDED = IBinder.FIRST_CALL_TRANSACTION + 11
        const val TRANSACTION_INSTALL_EXISTING = IBinder.FIRST_CALL_TRANSACTION + 12
        const val TRANSACTION_QUERY_RESTRICTED = IBinder.FIRST_CALL_TRANSACTION + 13
    }

    override fun getInterfaceDescriptor(): String = DESCRIPTOR

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        when (code) {
            TRANSACTION_SET_HIDDEN -> {
                data.enforceInterface(DESCRIPTOR)
                val packageName = data.readString().orEmpty()
                val hidden = data.readInt() != 0
                val (ok, detail) = setHidden(packageName, hidden)
                reply?.writeNoException()
                reply?.writeInt(if (ok) 1 else 0)
                reply?.writeString(detail)
                return true
            }

            TRANSACTION_SET_SUSPENDED -> {
                data.enforceInterface(DESCRIPTOR)
                val packageName = data.readString().orEmpty()
                val suspended = data.readInt() != 0
                val (ok, detail) = setSuspended(packageName, suspended)
                reply?.writeNoException()
                reply?.writeInt(if (ok) 1 else 0)
                reply?.writeString(detail)
                return true
            }

            TRANSACTION_INSTALL_EXISTING -> {
                data.enforceInterface(DESCRIPTOR)
                val packageName = data.readString().orEmpty()
                val (ok, detail) = installExisting(packageName)
                reply?.writeNoException()
                reply?.writeInt(if (ok) 1 else 0)
                reply?.writeString(detail)
                return true
            }

            TRANSACTION_QUERY_RESTRICTED -> {
                data.enforceInterface(DESCRIPTOR)
                val packages = data.createStringArray()?.toList().orEmpty()
                val (hidden, suspended) = queryRestricted(packages)
                reply?.writeNoException()
                reply?.writeStringArray(hidden.toTypedArray())
                reply?.writeStringArray(suspended.toTypedArray())
                return true
            }
        }
        return super.onTransact(code, data, reply, flags)
    }

    private fun setHidden(packageName: String, hidden: Boolean): Pair<Boolean, String> = runCatching {
        if (packageName.isEmpty()) return@runCatching false to "包名为空"
        val manager = manager() ?: return@runCatching false to "无法获取设备策略服务"
        val admin = ownerAdmin(manager) ?: return@runCatching false to "未找到已激活的设备所有者组件"
        val applied = manager.setApplicationHidden(admin, packageName, hidden)
        val actual = runCatching { manager.isApplicationHidden(admin, packageName) }.getOrNull()
        val ok = applied || actual == hidden
        ok to if (ok) "" else if (hidden) "系统策略拒绝隐藏（可能是受保护的系统应用，建议改用“暂停”）" else "系统策略拒绝取消隐藏"
    }.getOrElse { error ->
        false to (error.message ?: error.javaClass.simpleName)
    }

    private fun setSuspended(packageName: String, suspended: Boolean): Pair<Boolean, String> = runCatching {
        if (packageName.isEmpty()) return@runCatching false to "包名为空"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return@runCatching false to "该操作需要 Android 7.0 及以上系统"
        val manager = manager() ?: return@runCatching false to "无法获取设备策略服务"
        val admin = ownerAdmin(manager) ?: return@runCatching false to "未找到已激活的设备所有者组件"
        val refused = manager.setPackagesSuspended(admin, arrayOf(packageName), suspended)
        val actual = runCatching { manager.isPackageSuspended(admin, packageName) }.getOrNull()
        val ok = (refused == null || packageName !in refused) || actual == suspended
        ok to if (ok) "" else if (suspended) "系统策略拒绝暂停该应用" else "系统策略拒绝取消暂停"
    }.getOrElse { error ->
        false to (error.message ?: error.javaClass.simpleName)
    }

    private fun installExisting(packageName: String): Pair<Boolean, String> = runCatching {
        if (packageName.isEmpty()) return@runCatching false to "包名为空"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return@runCatching false to "该操作需要 Android 9.0 及以上系统"
        val manager = manager() ?: return@runCatching false to "无法获取设备策略服务"
        val admin = ownerAdmin(manager) ?: return@runCatching false to "未找到已激活的设备所有者组件"
        val applied = manager.installExistingPackage(admin, packageName)
        applied to if (applied) "" else "系统拒绝通过 Dhizuku 恢复安装"
    }.getOrElse { error ->
        false to (error.message ?: error.javaClass.simpleName)
    }

    private fun queryRestricted(packages: List<String>): Pair<List<String>, List<String>> = runCatching {
        if (packages.isEmpty()) return@runCatching emptyList<String>() to emptyList<String>()
        val manager = manager() ?: return@runCatching emptyList<String>() to emptyList<String>()
        val admin = ownerAdmin(manager) ?: return@runCatching emptyList<String>() to emptyList<String>()
        val hidden = mutableListOf<String>()
        val suspended = mutableListOf<String>()
        for (pkg in packages) {
            if (runCatching { manager.isApplicationHidden(admin, pkg) }.getOrDefault(false)) {
                hidden += pkg
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                runCatching { manager.isPackageSuspended(admin, pkg) }.getOrDefault(false)
            ) {
                suspended += pkg
            }
        }
        hidden to suspended
    }.getOrDefault(emptyList<String>() to emptyList())

    private fun manager(): DevicePolicyManager? =
        runCatching { context.getSystemService(DevicePolicyManager::class.java) }.getOrNull()

    private fun ownerAdmin(manager: DevicePolicyManager): ComponentName? =
        runCatching {
            manager.activeAdmins?.firstOrNull { admin ->
                manager.isDeviceOwnerApp(admin.packageName) || manager.isProfileOwnerApp(admin.packageName)
            }
        }.getOrNull()
}
