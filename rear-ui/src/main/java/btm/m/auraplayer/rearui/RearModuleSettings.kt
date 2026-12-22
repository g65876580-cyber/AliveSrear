// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class RearModuleConfig(
    val autoSearchOnlySelected: Boolean = false,
    val autoSearchApps: Set<String> = emptySet(),
)

object RearModuleConfigCodec {
    fun encode(config: RearModuleConfig): String = JSONObject()
        .put("autoSearchOnlySelected", config.autoSearchOnlySelected)
        .put("autoSearchApps", JSONArray(config.autoSearchApps.sorted()))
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
        return RearModuleConfig(
            autoSearchOnlySelected = json.optBoolean("autoSearchOnlySelected", defaults.autoSearchOnlySelected),
            autoSearchApps = apps,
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
