package io.github.samolego.canta.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

private val DEFAULT_POWER_SAVE_MODE: StateFlow<Boolean> = MutableStateFlow(false)

/**
 * Abstraction over small, UI-facing platform capabilities so the shared UI
 * can remain target-agnostic. Each platform provides its own implementation.
 */
interface CantaPlatform {
    /**
     * Show a transient short message. Android shows a Toast; platforms without
     * one emit it on [messages] instead, which the app shows as a snackbar.
     */
    fun showMessage(message: String)

    /** Messages to show as snackbars; empty where [showMessage] shows them itself. */
    val messages: Flow<String>
        get() = emptyFlow()

    /** Signals emitted when the host OS requests trimming in-memory caches. */
    val memoryTrimEvents: Flow<Unit>
        get() = emptyFlow()

    /** Signals emitted when the host OS grants app-enumeration access and the list should reload. */
    val appListRefreshEvents: Flow<Unit>
        get() = emptyFlow()

    /** True when the host OS is currently in Power Save / Battery Saver mode. */
    val isPowerSaveMode: StateFlow<Boolean>
        get() = DEFAULT_POWER_SAVE_MODE

    /** Device brand reported by the host OS (e.g. `OnePlus`, `Xiaomi`), or empty if unavailable. */
    val deviceBrand: String
        get() = ""

    /** Device manufacturer reported by the host OS (e.g. `OPLUS`, `HUAWEI`), or empty if unavailable. */
    val deviceManufacturer: String
        get() = ""

    /** Open a URL in the platform's default browser. */
    fun openUrl(url: String)

    /** Opens the installed Shizuku app if present, returning false when unavailable. */
    fun openShizukuApp(): Boolean = false

    /** Opens the installed Dhizuku app if present, returning false when unavailable. */
    fun openDhizukuApp(): Boolean = false

    /**
     * Request biometric/device-credential authentication before an action.
     * [title] and [subtitle] are shown by the system prompt; platforms
     * without biometrics should invoke [onSuccess] immediately.
     */
    fun requireBiometric(title: String, subtitle: String, onSuccess: () -> Unit)

    fun copyToClipboard(text: String)
    fun readClipboard(): String?

    /** Saves an image (JPEG/PNG bytes) to the device gallery / pictures folder. */
    suspend fun saveImageToGallery(
        fileName: String,
        mimeType: String = "image/jpeg",
        bytes: ByteArray,
    ): Boolean = false
}
