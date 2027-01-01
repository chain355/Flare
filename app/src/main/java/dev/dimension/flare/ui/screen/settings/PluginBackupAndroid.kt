package dev.dimension.flare.ui.screen.settings

import android.util.Base64
import dev.dimension.flare.feature.plugin.PluginSubsystemV1
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal suspend fun exportPluginBackup(subsystem: PluginSubsystemV1): JsonElement =
    buildJsonObject {
        put(
            "plugins",
            buildJsonArray {
                subsystem.installedPluginIds().forEach { pluginId ->
                    val bytes = subsystem.installedPackageBytes(pluginId) ?: return@forEach
                    add(
                        buildJsonObject {
                            put("id", JsonPrimitive(pluginId))
                            put("package", JsonPrimitive(Base64.encodeToString(bytes, Base64.NO_WRAP)))
                        },
                    )
                }
            },
        )
        put(
            "pluginStorage",
            buildJsonObject {
                subsystem.exportPluginStorage().forEach { (pluginId, raw) ->
                    put(pluginId, JsonPrimitive(raw))
                }
            },
        )
    }

internal suspend fun importPluginBackup(subsystem: PluginSubsystemV1, extras: JsonElement?) {
    val root = extras as? JsonObject ?: return
    val plugins = root["plugins"]?.let { runCatching { it as kotlinx.serialization.json.JsonArray }.getOrNull() }
    plugins?.forEach { element ->
        val obj = runCatching { element.jsonObject }.getOrNull() ?: return@forEach
        val packageData = runCatching { obj["package"]?.jsonPrimitive?.content }.getOrNull() ?: return@forEach
        val bytes = runCatching { Base64.decode(packageData, Base64.NO_WRAP) }.getOrNull() ?: return@forEach
        runCatching { subsystem.restoreInstalledPlugin(bytes) }
    }
    val storage = root["pluginStorage"] as? JsonObject
    if (storage != null) {
        val files = storage.mapValues { (_, value) -> value.jsonPrimitive.content }
        subsystem.restorePluginStorage(files)
    }
}
