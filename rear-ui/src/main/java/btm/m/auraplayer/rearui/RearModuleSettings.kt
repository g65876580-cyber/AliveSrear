// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class RearLyricSource {
    AUTO,
    QQ,
    NETEASE,
    LRCLIB,
}

data class RearModuleConfig(
    /** Master switch; when off the host restores the system music page in real time. */
    val moduleEnabled: Boolean = true,
    /** Players in this set fall back to the system music page in real time. */
    val blacklistApps: Set<String> = emptySet(),
    val autoSearchOnlySelected: Boolean = false,
    val autoSearchApps: Set<String> = emptySet(),
    /** AUTO keeps the built-in word-timing-first order; the others restrict the search to one source. */
    val lyricSource: RearLyricSource = RearLyricSource.AUTO,
    /** Bumped by the settings UI to ask the host to search the current song again. */
    val lyricSearchRevision: Long = 0L,
    /** Whether the settings preview shows the crop frame and consumes drags for moving/resizing. */
    val previewEditBoundary: Boolean = true,
)

object RearModuleConfigCodec {
    private const val SCHEMA_VERSION = 2

    fun encode(config: RearModuleConfig): String = JSONObject()
        .put("schemaVersion", SCHEMA_VERSION)
        .put("moduleEnabled", config.moduleEnabled)
        .put("blacklistApps", JSONArray(config.blacklistApps.sorted()))
        .put("autoSearchOnlySelected", config.autoSearchOnlySelected)
        .put("autoSearchApps", JSONArray(config.autoSearchApps.sorted()))
        .put("lyricSource", config.lyricSource.name)
        .put("lyricSearchRevision", config.lyricSearchRevision)
        .put("previewEditBoundary", config.previewEditBoundary)
        .toString()

    fun decode(raw: String?): RearModuleConfig {
        if (raw.isNullOrBlank()) return RearModuleConfig()
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return RearModuleConfig()
        val defaults = RearModuleConfig()
        val apps = LinkedHashSet<String>()
        json.optJSONArray("autoSearchApps")?.let { array ->
            for (i in 0 until array.length()) {
                array.optString(i).takeIf { it.isNotBlank() }?.let(apps::add)
            }
        }
        val blacklist = LinkedHashSet<String>()
        json.optJSONArray("blacklistApps")?.let { array ->
            for (i in 0 until array.length()) {
                array.optString(i).takeIf { it.isNotBlank() }?.let(blacklist::add)
            }
        }
        return RearModuleConfig(
            moduleEnabled = json.optBoolean("moduleEnabled", defaults.moduleEnabled),
            blacklistApps = blacklist,
            autoSearchOnlySelected = json.optBoolean("autoSearchOnlySelected", defaults.autoSearchOnlySelected),
            autoSearchApps = apps,
            lyricSource = json.optString("lyricSource").let { name ->
                RearLyricSource.entries.firstOrNull { it.name == name } ?: defaults.lyricSource
            },
            lyricSearchRevision = json.optLong("lyricSearchRevision", defaults.lyricSearchRevision),
            previewEditBoundary = json.optBoolean("previewEditBoundary", defaults.previewEditBoundary),
        )
    }
}

class RearModuleSettings(context: Context) {
    private val prefs = context.getSharedPreferences("rear_module", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(
        RearModuleConfigCodec.decode(prefs.getString("config", null)),
    )
    val state: StateFlow<RearModuleConfig> = mutable.asStateFlow()

    fun current(): RearModuleConfig = mutable.value

    fun update(transform: (RearModuleConfig) -> RearModuleConfig) {
        val next = transform(mutable.value)
        mutable.value = next
        prefs.edit().putString("config", RearModuleConfigCodec.encode(next)).apply()
    }
}
