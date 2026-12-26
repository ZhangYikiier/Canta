package io.github.samolego.canta

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import io.github.samolego.canta.core.AndroidCantaHandler
import io.github.samolego.canta.core.AndroidCantaPlatform
import io.github.samolego.canta.core.CantaAppDependencies

class CantaApplication : Application(), ViewModelStoreOwner {

    override val viewModelStore: ViewModelStore = ViewModelStore()

    val platform: AndroidCantaPlatform by lazy { AndroidCantaPlatform(this) }

    val dependencies: CantaAppDependencies by lazy { provideAndroidDependencies(this, platform) }

    override fun onCreate() {
        super.onCreate()
        // Force-initialize dependencies (settings/presets load) eagerly.
        dependencies.handler
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            platform.notifyMemoryTrim()
            (dependencies.handler as? AndroidCantaHandler)?.onBackgroundTrim()
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            dependencies.bloatRepository.clearMemoryCache()
        }
    }
}
