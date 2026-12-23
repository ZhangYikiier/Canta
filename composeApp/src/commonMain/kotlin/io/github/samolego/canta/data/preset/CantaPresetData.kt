package io.github.samolego.canta.data.preset

/**
 * Target control mode for an app inside a preset, ordered strictly by cleanliness:
 * [UNINSTALL] -> [HIDE] -> [DISABLE] -> [SUSPEND].
 */
enum class PresetAppAction(val key: String, val cleanlinessRank: Int) {
    UNINSTALL("uninstall", 0),
    HIDE("hide", 1),
    DISABLE("disable", 2),
    SUSPEND("suspend", 3);

    fun next(): PresetAppAction = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromKey(key: String?): PresetAppAction =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: UNINSTALL
    }
}

data class CantaPresetData(
    val name: String,
    val description: String,
    val createdDate: Long,
    val apps: Set<String>,
    val version: String = "2.0",
    val uuid: String = "",
    val appActions: Map<String, PresetAppAction> = emptyMap(),
) {
    /** Returns the configured action for [packageName], defaulting to [PresetAppAction.UNINSTALL]. */
    fun actionFor(packageName: String): PresetAppAction =
        appActions[packageName] ?: PresetAppAction.UNINSTALL

    /** Returns every package in [apps] mapped to its resolved target action. */
    fun resolvedActions(): Map<String, PresetAppAction> =
        apps.associateWith { actionFor(it) }
}
