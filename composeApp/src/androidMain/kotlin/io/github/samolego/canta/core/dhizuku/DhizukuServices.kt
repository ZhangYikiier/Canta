package io.github.samolego.canta.core.dhizuku

import android.os.IBinder
import android.os.Process
import com.rosan.dhizuku.api.Dhizuku
import io.github.samolego.canta.packages.SystemServices
import rikka.shizuku.SystemServiceHelper

/**
 * [SystemServices] routed through Dhizuku so transactions execute under the
 * Device Owner's UID, enabling silent `DELETE_SYSTEM_APP` uninstalls when
 * shell-UID (2000) calls are blocked by OEM package manager restrictions.
 */
object DhizukuServices : SystemServices {

    override fun service(name: String): IBinder = wrap(SystemServiceHelper.getSystemService(name))

    override fun wrap(binder: IBinder): IBinder = Dhizuku.binderWrapper(binder)

    override val userId: Int
        get() = Process.myUserHandle().hashCode()
}
