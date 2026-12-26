package io.github.samolego.canta.core

import androidx.compose.ui.graphics.ImageBitmap
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.packages.OperationResult
import io.github.samolego.canta.packages.PackageDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow

/** Immutable cached snapshot of Android privilege channels for flicker-free reactive UI. */
data class PrivilegeSnapshot(
    val shizukuStatus: PrivilegeStatus = PrivilegeStatus.NOT_AVAILABLE,
    val dhizukuStatus: PrivilegeStatus = PrivilegeStatus.NOT_AVAILABLE,
    val rootStatus: PrivilegeStatus = PrivilegeStatus.NOT_AVAILABLE,
    val isShizukuActive: Boolean = false,
    val isDhizukuActive: Boolean = false,
    val isRootActive: Boolean = false,
)

private val DEFAULT_PRIVILEGE_SNAPSHOT: StateFlow<PrivilegeSnapshot> =
    MutableStateFlow(PrivilegeSnapshot())

/**
 * Status of the privileged runtime (Shizuku / Sui on Android).
 */
enum class PrivilegeStatus {
    /** Privileged runtime is running and Canta is authorized. */
    ACTIVE,

    /** Runtime is running but hasn't authorized Canta yet. */
    NOT_AUTHORIZED,

    /** Runtime is installed but its service isn't running. */
    NOT_RUNNING,

    /** No privileged runtime is installed (always the case on desktop and web). */
    NOT_AVAILABLE
}

/**
 * OS-specific flavor of [DeviceConnectionFailure.AccessDenied], so the UI
 * can point at the real fix (udev rules on Linux, WinUSB driver on Windows)
 * instead of generic replug advice.
 */
enum class UsbAccessHint {
    Generic,
    LinuxUdev,
    WindowsDriver,
}

/**
 * Why connecting to a device failed. Carried from the handler to the UI so
 * failures can be explained instead of silently reloading the device list.
 */
sealed interface DeviceConnectionFailure {
    /** The OS/browser refused to open the device (e.g. WebUSB access denied). */
    data class AccessDenied(val hint: UsbAccessHint = UsbAccessHint.Generic) : DeviceConnectionFailure

    /** The device is already open, e.g. claimed by another tab or program. */
    data class DeviceBusy(val hint: UsbAccessHint = UsbAccessHint.Generic) : DeviceConnectionFailure

    /** The selected device disappeared from discovery. */
    data object DeviceUnavailable : DeviceConnectionFailure

    /** Canta's on-device helper couldn't be placed or verified on the device. */
    data object HelperUnavailable : DeviceConnectionFailure

    /** The device runs an Android version older than Canta supports. */
    data object UnsupportedAndroidVersion : DeviceConnectionFailure

    /** The platform cannot reach devices at all (e.g. no WebUSB support). */
    data object UnsupportedBrowser : DeviceConnectionFailure

    /** Anything else, with the technical detail for diagnosis. */
    data class Unknown(val detail: String) : DeviceConnectionFailure
}

/**
 * A physical device that Canta can manage over ADB (desktop) or WebUSB (web).
 *
 * @param id opaque identifier used to reconnect ([CantaHandler.selectDevice]).
 * @param displayName human-readable name (model, or serial when unknown).
 * @param detail secondary line (usually the serial), or null.
 */
data class CantaDevice(
    val id: String,
    val displayName: String,
    val detail: String? = null,
)

/**
 * An Android user or profile (e.g. a work profile) on the device, whose apps
 * Canta can manage.
 *
 * @param id the Android user id (0 is the main user).
 * @param name the user's display name; may be empty.
 */
data class DeviceUser(
    val id: Int,
    val name: String,
)

/** How the user picks the device Canta manages. */
enum class DeviceDiscovery {
    /** Always the local device (Android, through Shizuku). */
    None,

    /** Canta lists reachable devices itself (desktop, through ADB). */
    List,

    /** A system picker grants access to and selects a device (web, the WebUSB chooser). */
    SystemPicker,
}

/**
 * Abstract contract that takes care of the platform-specific, low-level
 * operations: loading installed/uninstalled apps and uninstalling/reinstalling.
 *
 * Each target provides its own implementation:
 *  - Android: powered by Shizuku + hidden API bypass.
 *  - Desktop: powered by ADB (dadb).
 *  - Web/WASM: powered by WebUSB (ya-webadb).
 *
 * Operations report their real outcome: they return once the device has
 * answered, not when the command was merely dispatched.
 */
interface CantaHandler {
    val isAuthorized: Boolean

    /** State of the privileged runtime; only meaningful on Android (Shizuku). */
    val privilegeStatus: PrivilegeStatus
        get() = if (isAuthorized) PrivilegeStatus.ACTIVE else PrivilegeStatus.NOT_AVAILABLE

    /** Reactive cached status of Root / Shizuku / Dhizuku so Settings & dialogs render without flicker. */
    val privilegeSnapshot: StateFlow<PrivilegeSnapshot>
        get() = DEFAULT_PRIVILEGE_SNAPSHOT

    /** Re-probes live privilege statuses off the main thread and updates [privilegeSnapshot]. */
    fun refreshPrivilegeSnapshot() {}

    /** Whether this platform supports the Shizuku privilege mode toggle. */
    val supportsShizuku: Boolean
        get() = false

    /** Whether Shizuku mode is currently enabled and authorized. */
    val isShizukuActive: Boolean
        get() = privilegeStatus == PrivilegeStatus.ACTIVE

    /** Synchronizes the persisted Shizuku mode toggle into the handler. */
    fun setShizukuModeEnabled(enabled: Boolean) {}

    /** Requests Shizuku authorization if needed, returning whether Shizuku is active. */
    suspend fun requestShizukuAuthorization(): Boolean {
        requestAuthorization()
        return isShizukuActive
    }

    /** Whether this platform supports Dhizuku (Device Owner) privilege boost. */
    val supportsDhizuku: Boolean
        get() = false

    /** Live status of the Dhizuku runtime; only meaningful when [supportsDhizuku] is true. */
    val dhizukuStatus: PrivilegeStatus
        get() = PrivilegeStatus.NOT_AVAILABLE

    /** Whether Dhizuku mode is currently enabled and authorized. */
    val isDhizukuActive: Boolean
        get() = dhizukuStatus == PrivilegeStatus.ACTIVE

    /** Synchronizes the persisted Dhizuku mode toggle into the handler. */
    fun setDhizukuModeEnabled(enabled: Boolean) {}

    /** Requests Dhizuku permission if available, returning whether authorization succeeded. */
    suspend fun requestDhizukuAuthorization(): Boolean = false

    /** Whether this platform supports Root (`su`) mode. */
    val supportsRoot: Boolean
        get() = false

    /** Live status of Root mode; only meaningful when [supportsRoot] is true. */
    val rootStatus: PrivilegeStatus
        get() = PrivilegeStatus.NOT_AVAILABLE

    /** Whether Root mode is currently enabled and authorized. */
    val isRootActive: Boolean
        get() = rootStatus == PrivilegeStatus.ACTIVE

    /** Requests Root (`su`) authorization, returning whether access was granted. */
    suspend fun requestRootAuthorization(): Boolean = false

    /** Synchronizes the persisted Root mode toggle into the handler. */
    fun setRootModeEnabled(enabled: Boolean) {}

    /** Whether this platform supports non-root hide/disable/suspend/freeze modes. */
    val supportsAppControlModes: Boolean
        get() = false

    /** Hides or unhides [packageNames] via Device Owner (Dhizuku). */
    fun hideApps(packageNames: List<String>, hidden: Boolean): Flow<OperationResult> =
        packageNames.map { OperationResult(it, success = false, status = OperationResult.STATUS_NO_RESULT, message = "Unsupported") }.asFlow()

    /** Disables or re-enables [packageNames] via Shizuku. */
    fun disableApps(packageNames: List<String>, disabled: Boolean): Flow<OperationResult> =
        packageNames.map { OperationResult(it, success = false, status = OperationResult.STATUS_NO_RESULT, message = "Unsupported") }.asFlow()

    /** Suspends or unsuspends [packageNames] via Dhizuku (preferred) or Shizuku. */
    fun suspendApps(packageNames: List<String>, suspended: Boolean): Flow<OperationResult> =
        packageNames.map { OperationResult(it, success = false, status = OperationResult.STATUS_NO_RESULT, message = "Unsupported") }.asFlow()

    /** Smart-freezes [packageNames] in cleanliness order: hide -> disable -> suspend. */
    fun freezeApps(packageNames: List<String>): Flow<OperationResult> =
        packageNames.map { OperationResult(it, success = false, status = OperationResult.STATUS_NO_RESULT, message = "Unsupported") }.asFlow()

    /** Reverses all active control restrictions (hidden, disabled, suspended) on [packageNames]. */
    fun unfreezeApps(packageNames: List<String>): Flow<OperationResult> =
        packageNames.map { OperationResult(it, success = false, status = OperationResult.STATUS_NO_RESULT, message = "Unsupported") }.asFlow()

    /** Re-reads live [PackageDetails] for a single package (including hidden/suspended state), or null if unavailable. */
    suspend fun readPackageDetails(packageName: String): PackageDetails? = null

    /** Installed apps and apps uninstalled for the user (still on the device). */
    suspend fun loadApps(): List<AppInfo>

    /**
     * Icons for the apps from the last [loadApps], as (package name, icon)
     * pairs streamed in display order, so the list can show before they are
     * all rendered: in-process on Android, by the on-device helper over ADB.
     */
    fun loadIcons(): Flow<Pair<String, ImageBitmap>>

    /**
     * True when the handler supports cheap single-package icon loading on demand
     * (in-process Android PackageManager), letting the UI avoid pre-decoding all
     * app icons at startup and keep only a bounded LRU cache in memory.
     */
    val supportsOnDemandIcons: Boolean get() = false

    /** Loads a single app icon on demand, or null when unavailable. */
    suspend fun loadIcon(packageName: String): ImageBitmap? = null

    /**
     * Variant of [loadIcons] that skips packages in [skipPackages] so
     * incremental reloads avoid re-decoding already cached icons.
     */
    fun loadIcons(skipPackages: Set<String>): Flow<Pair<String, ImageBitmap>> = loadIcons()

    /** Whether [packageName] is an updated system app that can be reset to its factory version. */
    suspend fun canResetToFactory(packageName: String): Boolean

    /**
     * Uninstalls [packageNames] for the user, optionally resetting updated
     * system apps to their factory version first. Emits one result per
     * package as each one completes.
     */
    fun uninstallApps(packageNames: List<String>, resetToFactory: Boolean = false): Flow<OperationResult>

    /** Reinstalls apps previously uninstalled for the user; one result per package. */
    fun reinstallApps(packageNames: List<String>): Flow<OperationResult>

    /** Whether the given package is on the device (installed or uninstalled for the user). */
    suspend fun packageExists(packageName: String): Boolean

    /** Returns the subset of [packageNames] present on the device (including cloaked system packages). */
    suspend fun filterExistingPackages(packageNames: Set<String>): Set<String> =
        packageNames.filterTo(linkedSetOf()) { packageExists(it) }

    /**
     * Opens the system's app details (App info) page for [packageName]:
     * the Settings screen on Android itself, the on-device Settings screen
     * over ADB elsewhere. Only called for installed apps.
     */
    suspend fun openAppDetails(packageName: String) {}

    /**
     * Requests authorization from the privileged runtime (Android: the
     * Shizuku permission prompt). Only used where [deviceDiscovery] is
     * [DeviceDiscovery.None].
     */
    suspend fun requestAuthorization() {}

    /** How the device is chosen; see [DeviceDiscovery]. */
    val deviceDiscovery: DeviceDiscovery
        get() = DeviceDiscovery.None

    /** Whether the user must pick a device before apps can load. */
    val requiresDeviceSelection: Boolean
        get() = deviceDiscovery != DeviceDiscovery.None

    /** Devices available for selection ([DeviceDiscovery.List] only). */
    suspend fun availableDevices(): List<CantaDevice> = emptyList()

    /** Connects to a device previously returned by [availableDevices]. */
    suspend fun selectDevice(device: CantaDevice) {}

    /**
     * Opens the system device picker and connects to the chosen device
     * ([DeviceDiscovery.SystemPicker] only). Returns null when cancelled/failed.
     */
    suspend fun pickSystemDevice(): CantaDevice? = null

    /** Users and profiles on the device whose apps can be managed; empty when the choice doesn't exist (Android). */
    suspend fun availableUsers(): List<DeviceUser> = emptyList()

    /** The id of the user whose apps are managed, or null when there is no choice. Not persisted. */
    val selectedUserId: Int?
        get() = null

    /** Switches to the user [id] from [availableUsers]; apps must then be reloaded. */
    suspend fun selectUser(id: Int) {}

    /**
     * Whether the platform can reach devices at all. Web returns false when
     * the browser has no WebUSB support; everything else defaults to true.
     */
    val connectionSupported: Boolean
        get() = true

    /** Why the last connection attempt failed, if any, so the UI can explain it. */
    val lastConnectionFailure: DeviceConnectionFailure?
        get() = null
}
