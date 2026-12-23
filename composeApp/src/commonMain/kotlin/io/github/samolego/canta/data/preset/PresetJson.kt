package io.github.samolego.canta.data.preset

import io.github.samolego.canta.packages.isValidPackageName
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Instant

private val presetJson = Json { prettyPrint = true }

fun exportPresetToJson(preset: CantaPresetData): String {
    val sortedApps = preset.apps.sorted()
    val json =
        buildJsonObject {
            put("name", preset.name)
            put("description", preset.description)
            put("createdDate", preset.createdDate)
            put("version", "2.0")
            put(
                "apps",
                buildJsonArray {
                    sortedApps.forEach { add(JsonPrimitive(it)) }
                }
            )
            val nonDefaultActions = sortedApps
                .mapNotNull { pkg ->
                    val action = preset.actionFor(pkg)
                    if (action != PresetAppAction.UNINSTALL) pkg to action.key else null
                }
            if (nonDefaultActions.isNotEmpty()) {
                put(
                    "appActions",
                    buildJsonObject {
                        nonDefaultActions.forEach { (pkg, key) -> put(pkg, key) }
                    }
                )
            }
        }
    return presetJson.encodeToString(JsonObject.serializer(), json)
}

/**
 * Import a preset from a JSON string. Supports:
 *  - v2.0 format: `{ "apps": ["pkg1"], "appActions": { "pkg1": "hide" } }`
 *  - v1.0 format: `{ "apps": ["pkg1", "pkg2"] }` (defaults to [PresetAppAction.UNINSTALL])
 *  - Legacy object format: `{ "apps": [ { "packageName": "pkg1", "action": "disable" } ] }`
 * Package names that do not pass [packageExists] are dropped.
 */
suspend fun importPresetFromJson(
    jsonString: String,
    packageExists: suspend (String) -> Boolean = { true }
): CantaPresetData? {
    return try {
        val root = presetJson.parseToJsonElement(jsonString).jsonObject
        val apps = mutableSetOf<String>()
        val actions = mutableMapOf<String, PresetAppAction>()
        val appsElement = root["apps"] ?: return null
        val appsArray = appsElement.jsonArray
        val appActionsObj = (root["appActions"] as? JsonObject)

        for (element in appsArray) {
            var legacyActionKey: String? = null
            val packageName =
                try {
                    // Standard format: array of package-name strings
                    element.jsonPrimitive.content
                } catch (_: Exception) {
                    // Legacy format: array of { "packageName": "...", "action": "..." } objects
                    val obj = element.jsonObject
                    legacyActionKey = obj["action"]?.jsonPrimitive?.content
                    obj["packageName"]?.jsonPrimitive?.content
                }
            // Imported presets are untrusted: package names end up in shell commands.
            if (packageName == null || !isValidPackageName(packageName) || !packageExists(packageName)) continue
            apps.add(packageName)
            val actionKey = appActionsObj?.get(packageName)?.jsonPrimitive?.content ?: legacyActionKey
            if (actionKey != null) {
                val parsed = PresetAppAction.fromKey(actionKey)
                if (parsed != PresetAppAction.UNINSTALL) {
                    actions[packageName] = parsed
                }
            }
        }

        CantaPresetData(
            name = root["name"]?.jsonPrimitive?.content ?: return null,
            description = root["description"]?.jsonPrimitive?.content ?: "",
            createdDate = root["createdDate"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L,
            apps = apps,
            version = root["version"]?.jsonPrimitive?.content ?: "2.0",
            uuid = generateUuid(),
            appActions = actions.filterKeys { it in apps },
        )
    } catch (_: Exception) {
        null
    }
}

private val PRESET_DATE_FORMAT = LocalDateTime.Format {
    monthName(MonthNames.ENGLISH_ABBREVIATED); char(' '); day(); chars(", "); year()
    char(' '); hour(); char(':'); minute()
}

/**
 * Formats a preset's creation time in the device's time zone, e.g.
 * `Sep 29, 2026 13:07`. Month names are English: common code has no
 * locale-aware date formatter.
 */
fun formatPresetDate(timestamp: Long): String =
    PRESET_DATE_FORMAT.format(
        Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.currentSystemDefault())
    )
