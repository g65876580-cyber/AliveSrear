// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.content.Context
import android.content.SharedPreferences

data class RearLyricStatus(
    val title: String = "",
    val artist: String = "",
    val source: String = "",
    val wordLines: Int = 0,
    val lineCount: Int = 0,
    val fromCache: Boolean = false,
    val at: Long = 0L,
    val error: String? = null,
)

data class RearHostStatus(
    val loadedAt: Long = 0L,
    val hostVersion: String = "",
    val gestureHookInstalled: Boolean = false,
    val homeOverlayHookInstalled: Boolean = false,
    val doubleTapSleepAvailable: Boolean = false,
    val lastLyric: RearLyricStatus = RearLyricStatus(),
) {
    val loaded: Boolean get() = loadedAt > 0L
}

/**
 * Small cross-process status board: the injected host reports through RearDataProvider, which
 * stores these values in the module's own preferences. The settings Activity reads the same file.
 */
class RearHostStatusStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun snapshot(): RearHostStatus {
        val error = prefs.getString(KEY_LYRIC_ERROR, null)?.takeIf { it.isNotBlank() }
        return RearHostStatus(
            loadedAt = prefs.getLong(KEY_LOADED_AT, 0L),
            hostVersion = prefs.getString(KEY_HOST_VERSION, "").orEmpty(),
            gestureHookInstalled = prefs.getBoolean(KEY_GESTURE_HOOK, false),
            homeOverlayHookInstalled = prefs.getBoolean(KEY_HOME_OVERLAY_HOOK, false),
            doubleTapSleepAvailable = prefs.getBoolean(KEY_DOUBLE_TAP_SLEEP, false),
            lastLyric = RearLyricStatus(
                title = prefs.getString(KEY_LYRIC_TITLE, "").orEmpty(),
                artist = prefs.getString(KEY_LYRIC_ARTIST, "").orEmpty(),
                source = prefs.getString(KEY_LYRIC_SOURCE, "").orEmpty(),
                wordLines = prefs.getInt(KEY_LYRIC_WORD_LINES, 0),
                lineCount = prefs.getInt(KEY_LYRIC_LINE_COUNT, 0),
                fromCache = prefs.getBoolean(KEY_LYRIC_FROM_CACHE, false),
                at = prefs.getLong(KEY_LYRIC_AT, 0L),
                error = error,
            ),
        )
    }

    fun markHostLoaded(versionName: String) {
        prefs.edit()
            .putLong(KEY_LOADED_AT, System.currentTimeMillis())
            .putString(KEY_HOST_VERSION, versionName)
            .apply()
    }

    fun markHostCapabilities(
        gestureHookInstalled: Boolean,
        homeOverlayHookInstalled: Boolean,
        doubleTapSleepAvailable: Boolean,
    ) {
        prefs.edit()
            .putBoolean(KEY_GESTURE_HOOK, gestureHookInstalled)
            .putBoolean(KEY_HOME_OVERLAY_HOOK, homeOverlayHookInstalled)
            .putBoolean(KEY_DOUBLE_TAP_SLEEP, doubleTapSleepAvailable)
            .apply()
    }

    fun markLyricResult(
        title: String,
        artist: String,
        source: String,
        wordLines: Int,
        lineCount: Int,
        fromCache: Boolean,
    ) {
        prefs.edit()
            .putString(KEY_LYRIC_TITLE, title)
            .putString(KEY_LYRIC_ARTIST, artist)
            .putString(KEY_LYRIC_SOURCE, source)
            .putInt(KEY_LYRIC_WORD_LINES, wordLines)
            .putInt(KEY_LYRIC_LINE_COUNT, lineCount)
            .putBoolean(KEY_LYRIC_FROM_CACHE, fromCache)
            .putLong(KEY_LYRIC_AT, System.currentTimeMillis())
            .remove(KEY_LYRIC_ERROR)
            .apply()
    }

    fun markLyricFailure(title: String, artist: String, error: String) {
        prefs.edit()
            .putString(KEY_LYRIC_TITLE, title)
            .putString(KEY_LYRIC_ARTIST, artist)
            .putString(KEY_LYRIC_SOURCE, "")
            .putInt(KEY_LYRIC_WORD_LINES, 0)
            .putInt(KEY_LYRIC_LINE_COUNT, 0)
            .putBoolean(KEY_LYRIC_FROM_CACHE, false)
            .putLong(KEY_LYRIC_AT, System.currentTimeMillis())
            .putString(KEY_LYRIC_ERROR, error.take(180))
            .apply()
    }

    /** Returns an unsubscribe action; keep it alive with DisposableEffect while observing. */
    fun observe(listener: () -> Unit): () -> Unit {
        val prefListener = object : SharedPreferences.OnSharedPreferenceChangeListener {
            override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
                listener()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(prefListener) }
    }

    private companion object {
        const val PREFS_NAME = "rear_host_status"
        const val KEY_LOADED_AT = "host_loaded_at"
        const val KEY_HOST_VERSION = "host_version"
        const val KEY_GESTURE_HOOK = "gesture_hook_installed"
        const val KEY_HOME_OVERLAY_HOOK = "home_overlay_hook_installed"
        const val KEY_DOUBLE_TAP_SLEEP = "double_tap_sleep_available"
        const val KEY_LYRIC_TITLE = "lyric_title"
        const val KEY_LYRIC_ARTIST = "lyric_artist"
        const val KEY_LYRIC_SOURCE = "lyric_source"
        const val KEY_LYRIC_WORD_LINES = "lyric_word_lines"
        const val KEY_LYRIC_LINE_COUNT = "lyric_line_count"
        const val KEY_LYRIC_FROM_CACHE = "lyric_from_cache"
        const val KEY_LYRIC_AT = "lyric_at"
        const val KEY_LYRIC_ERROR = "lyric_error"
    }
}
