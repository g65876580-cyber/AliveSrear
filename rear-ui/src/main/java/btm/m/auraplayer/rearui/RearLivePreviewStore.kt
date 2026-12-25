// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import org.json.JSONObject
import java.io.File

/** One snapshot of what the injected rear screen is actually showing right now. */
data class RearLivePreviewSnapshot(
    val title: String = "",
    val artist: String = "",
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val playing: Boolean = false,
    val anchorElapsedMs: Long = 0L,
    val artworkKey: String = "",
    val artworkUri: String = "",
    val lyricsLrc: String = "",
    val lyricsTranslation: String = "",
    val lyricsRoma: String = "",
    val packageName: String = "",
    val lyricsLoading: Boolean = false,
) {
    val isLive: Boolean get() = title.isNotBlank()
}

object RearLivePreviewCodec {
    fun encode(snapshot: RearLivePreviewSnapshot): String = JSONObject()
        .put("title", snapshot.title)
        .put("artist", snapshot.artist)
        .put("durationMs", snapshot.durationMs)
        .put("positionMs", snapshot.positionMs)
        .put("playing", snapshot.playing)
        .put("anchorElapsedMs", snapshot.anchorElapsedMs)
        .put("artworkKey", snapshot.artworkKey)
        .put("lyricsLrc", snapshot.lyricsLrc)
        .put("lyricsTranslation", snapshot.lyricsTranslation)
        .put("lyricsRoma", snapshot.lyricsRoma)
        .put("packageName", snapshot.packageName)
        .put("lyricsLoading", snapshot.lyricsLoading)
        .toString()

    fun decode(raw: String?): RearLivePreviewSnapshot? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val json = JSONObject(raw)
            RearLivePreviewSnapshot(
                title = json.optString("title"),
                artist = json.optString("artist"),
                durationMs = json.optLong("durationMs", 0L),
                positionMs = json.optLong("positionMs", 0L),
                playing = json.optBoolean("playing", false),
                anchorElapsedMs = json.optLong("anchorElapsedMs", 0L),
                artworkKey = json.optString("artworkKey"),
                artworkUri = json.optString("artworkUri"),
                lyricsLrc = json.optString("lyricsLrc"),
                lyricsTranslation = json.optString("lyricsTranslation"),
                lyricsRoma = json.optString("lyricsRoma"),
                packageName = json.optString("packageName"),
                lyricsLoading = json.optBoolean("lyricsLoading", false),
            )
        }.getOrNull()
    }
}

/**
 * Cross-process bridge for the settings-page preview. The injected host publishes its current
 * song/artwork/lyrics snapshot through RearDataProvider; this store writes it into the module
 * app's private preferences and artwork file, which the settings Activity can read directly.
 */
class RearLivePreviewStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val artworkFile = File(appContext.filesDir, ARTWORK_FILE)

    fun current(): RearLivePreviewSnapshot? {
        val snapshot = RearLivePreviewCodec.decode(prefs.getString(KEY_SNAPSHOT, null))
        return snapshot?.takeIf { it.isLive }
    }

    fun currentRaw(): String? = prefs.getString(KEY_SNAPSHOT, null)

    /**
     * Called by RearDataProvider inside the module process. The host never writes files across
     * app sandboxes: artwork bytes are relayed through the provider call as well.
     */
    fun publish(raw: String, artworkBytes: ByteArray?, artworkSource: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        if (json.optString("title").isBlank()) {
            clear()
            return
        }
        val previousSource = prefs.getString(KEY_ARTWORK_SOURCE, "").orEmpty()
        val previousUri = prefs.getString(KEY_ARTWORK_URI, "").orEmpty()
        val artworkUri = when {
            artworkBytes != null && artworkBytes.isNotEmpty() -> saveArtwork(artworkBytes)
            artworkSource.isNotBlank() && artworkSource == previousSource &&
                previousUri.isNotBlank() && artworkFile.isFile -> previousUri
            else -> {
                artworkFile.delete()
                ""
            }
        }
        if (artworkUri.isNotBlank()) json.put("artworkUri", artworkUri) else json.remove("artworkUri")
        prefs.edit()
            .putString(KEY_SNAPSHOT, json.toString())
            .putString(KEY_ARTWORK_SOURCE, if (artworkUri.isNotBlank()) artworkSource else "")
            .putString(KEY_ARTWORK_URI, artworkUri)
            .apply()
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_SNAPSHOT)
            .remove(KEY_ARTWORK_SOURCE)
            .remove(KEY_ARTWORK_URI)
            .apply()
        artworkFile.delete()
    }

    fun observe(listener: () -> Unit): () -> Unit {
        val prefListener = object : SharedPreferences.OnSharedPreferenceChangeListener {
            override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
                if (key == KEY_SNAPSHOT || key == KEY_ARTWORK_URI) listener()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(prefListener) }
    }

    private fun saveArtwork(bytes: ByteArray): String = runCatching {
        val temp = File(artworkFile.parentFile, "$ARTWORK_FILE.tmp")
        temp.writeBytes(bytes)
        if (!temp.renameTo(artworkFile)) {
            artworkFile.writeBytes(bytes)
            temp.delete()
        }
        Uri.fromFile(artworkFile).toString()
    }.getOrDefault("")

    private companion object {
        const val PREFS_NAME = "rear_live_preview"
        const val KEY_SNAPSHOT = "snapshot"
        const val KEY_ARTWORK_SOURCE = "artwork_source"
        const val KEY_ARTWORK_URI = "artwork_uri"
        const val ARTWORK_FILE = "live_preview_art.img"
    }
}
