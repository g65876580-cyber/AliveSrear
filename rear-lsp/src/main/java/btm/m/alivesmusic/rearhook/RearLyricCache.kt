// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Small persistent LRU of successful lyric lookups. It lives in the module process so the host
 * can keep showing the last known lyrics after a restart or when every online source fails.
 */
internal class RearLyricCache(context: Context) {
    private data class Entry(val result: RearLyricSearch.Result)

    private val file = File(context.applicationContext.filesDir, CACHE_FILE)
    private val entries = LinkedHashMap<String, Entry>()
    private var loaded = false

    @Synchronized
    fun get(title: String, artist: String): RearLyricSearch.Result? {
        ensureLoaded()
        val key = key(title, artist)
        val hit = entries.remove(key) ?: return null
        entries[key] = hit // most recently used goes to the end
        return hit.result
    }

    @Synchronized
    fun put(title: String, artist: String, result: RearLyricSearch.Result) {
        if (result.lrc.isBlank()) return
        ensureLoaded()
        val key = key(title, artist)
        entries.remove(key)
        entries[key] = Entry(result)
        while (entries.size > MAX_ENTRIES) {
            val oldest = entries.keys.firstOrNull() ?: break
            entries.remove(oldest)
        }
        save()
    }

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        runCatching {
            if (!file.isFile) return
            val root = JSONObject(file.readText(Charsets.UTF_8))
            if (root.optInt("version", 0) != CACHE_VERSION) return
            val array = root.optJSONArray("entries") ?: return
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val k = obj.optString("key")
                val lrc = obj.optString("lrc")
                if (k.isBlank() || lrc.isBlank()) continue
                val result = RearLyricSearch.Result(
                    lrc = lrc,
                    translation = text(obj, "translation"),
                    roma = text(obj, "roma"),
                    source = obj.optString("source").ifBlank { "cache" },
                    wordMarks = obj.optInt("wordMarks", 0),
                )
                entries[k] = Entry(result)
            }
        }.onFailure { Log.i(TAG, "lyric cache load failed: ${it.message}") }
    }

    private fun save() {
        runCatching {
            val array = JSONArray()
            for ((k, entry) in entries) {
                val result = entry.result
                array.put(
                    JSONObject()
                        .put("key", k)
                        .put("lrc", result.lrc)
                        .put("translation", result.translation ?: JSONObject.NULL)
                        .put("roma", result.roma ?: JSONObject.NULL)
                        .put("source", result.source)
                        .put("wordMarks", result.wordMarks),
                )
            }
            val temp = File(file.parentFile, "$CACHE_FILE.tmp")
            temp.writeText(JSONObject().put("version", CACHE_VERSION).put("entries", array).toString(), Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                file.writeText(temp.readText(Charsets.UTF_8), Charsets.UTF_8)
                temp.delete()
            }
        }.onFailure { Log.i(TAG, "lyric cache save failed: ${it.message}") }
    }

    private fun key(title: String, artist: String): String =
        normalize(title) + "\u0001" + normalize(artist)

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    private fun text(obj: JSONObject, name: String): String? =
        if (!obj.has(name) || obj.isNull(name)) null
        else obj.optString(name).takeIf { it.isNotBlank() }

    companion object {
        private const val TAG = "[AliveSmusicRear]"
        private const val CACHE_FILE = "lyrics_cache.json"
        // Bump when search matching changes; old cache entries may contain the wrong song.
        private const val CACHE_VERSION = 2
        private const val MAX_ENTRIES = 100
    }
}
