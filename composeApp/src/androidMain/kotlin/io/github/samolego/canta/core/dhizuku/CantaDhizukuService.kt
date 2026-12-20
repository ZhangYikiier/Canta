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
        if (packageName.isEmpty()) return@runCatching false to "Empty package name"
        val manager = manager() ?: return@runCatching false to "DevicePolicyManager unavailable"
        val admin = ownerAdmin(manager) ?: return@runCatching false to "Owner admin unavailable"
        val applied = manager.setApplicationHidden(admin, packageName, hidden)
        val actual = runCatching { manager.isApplicationHidden(admin, packageName) }.getOrNull()
        val ok = applied || actual == hidden
        ok to if (ok) "" else "DevicePolicyManager.setApplicationHidden($hidden) refused (actual=$actual)"
    }.getOrElse { error ->
        false to (error.message ?: error.javaClass.simpleName)
    }

    private fun setSuspended(packageName: String, suspended: Boolean): Pair<Boolean, String> = runCatching {
        if (packageName.isEmpty()) return@runCatching false to "Empty package name"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return@runCatching false to "Requires Android 7+"
        val manager = manager() ?: return@runCatching false to "DevicePolicyManager unavailable"
        val admin = ownerAdmin(manager) ?: return@runCatching false to "Owner admin unavailable"
        val refused = manager.setPackagesSuspended(admin, arrayOf(packageName), suspended)
        val actual = runCatching { manager.isPackageSuspended(admin, packageName) }.getOrNull()
        val ok = (refused == null || packageName !in refused) || actual == suspended
        ok to if (ok) "" else "DevicePolicyManager.setPackagesSuspended($suspended) refused (actual=$actual)"
    }.getOrElse { error ->
        false to (error.message ?: error.javaClass.simpleName)
    }

    private fun installExisting(packageName: String): Pair<Boolean, String> = runCatching {
        if (packageName.isEmpty()) return@runCatching false to "Empty package name"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return@runCatching false to "Requires Android 9+"
        val manager = manager() ?: return@runCatching false to "DevicePolicyManager unavailable"
        val admin = ownerAdmin(manager) ?: return@runCatching false to "Owner admin unavailable"
        val applied = manager.installExistingPackage(admin, packageName)
        applied to if (applied) "" else "DevicePolicyManager.installExistingPackage returned false"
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
