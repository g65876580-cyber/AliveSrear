// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.Process
import android.util.Log
import btm.m.auraplayer.rear.RearScreenCodec
import btm.m.auraplayer.rear.RearScreenSettings
import btm.m.auraplayer.rearui.RearHostStatusStore
import btm.m.auraplayer.rearui.RearLivePreviewStore
import btm.m.auraplayer.rearui.RearLyricSource
import btm.m.auraplayer.rearui.RearModuleConfigCodec
import btm.m.auraplayer.rearui.RearModuleSettings
import btm.m.auraplayer.rearui.RearSyncContract
import java.io.File

/**
 * Small helper provider living in the module's own app process. The back-screen-center
 * process lacks INTERNET and storage permissions, so it asks this provider for cover bytes
 * and lyric text; the module app process has INTERNET.
 */
class RearDataProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    private val lyricCache: RearLyricCache by lazy {
        RearLyricCache(requireNotNull(context).applicationContext)
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        if (!isTrustedCaller()) {
            Log.w(TAG, "rejected provider call from uid=${Binder.getCallingUid()} method=$method")
            return failure("unauthorized caller")
        }
        val context = context
        return runCatching {
            when (method) {
                "lyrics" -> lyrics(extras)
                "artwork" -> artwork(context, extras)
                "settings" -> settings(context)
                "hostLoaded" -> hostLoaded(context, extras)
                "lyricStatus" -> lyricStatus(context, extras)
                "livePreview" -> livePreview(context, extras)
                else -> failure("unknown method: $method")
            }
        }.getOrElse {
            Log.i(TAG, "provider $method failed: ${it.stackTraceToString()}")
            failure(it.message ?: it.javaClass.simpleName)
        }
    }

    private fun lyrics(extras: Bundle?): Bundle {
        val title = extras?.getString("title").orEmpty()
        val artist = extras?.getString("artist").orEmpty()
        val durationMs = extras?.getLong("durationMs", 0L) ?: 0L
        val preferredSource = extras?.getString("source")?.let { name ->
            RearLyricSource.entries.firstOrNull { it.name == name }
        } ?: RearLyricSource.AUTO
        val preferredFirst = extras?.getString("preferFirst")?.let { name ->
            RearLyricSource.entries.firstOrNull { it.name == name }
        }
        val bypassCache = extras?.getBoolean("bypassCache", false) == true
        val cached = if (!bypassCache) lyricCache.get(title, artist) else null
        val cacheMatchesPlayer = cached != null && (
            preferredSource != RearLyricSource.AUTO ||
                preferredFirst == null ||
                sourceMatchesPreference(cached.source, preferredFirst)
            )
        if (cached != null && cacheMatchesPlayer) {
            Log.i(TAG, "lyrics cache hit (${cached.source}) for $title")
            return lyricBundle(cached, cached = true)
        }
        val result = RearLyricSearch.search(
            title,
            artist,
            durationMs,
            preferredSource,
            preferredFirst,
        )
        if (result != null) {
            lyricCache.put(title, artist, result)
            Log.i(TAG, "lyrics found by ${result.source} for $title (${result.wordMarks} word marks)")
            return lyricBundle(result, cached = false)
        }
        if (cached != null) {
            Log.i(TAG, "lyrics network failed; cache fallback (${cached.source}) for $title")
            return lyricBundle(cached, cached = true)
        }
        return failure("no lyrics")
    }

    private fun sourceMatchesPreference(source: String, preference: RearLyricSource): Boolean =
        when (preference) {
            RearLyricSource.QQ -> source.startsWith("qq", ignoreCase = true)
            RearLyricSource.NETEASE -> source.contains("netease", ignoreCase = true)
            RearLyricSource.LRCLIB -> source.contains("lrclib", ignoreCase = true)
            RearLyricSource.AUTO -> true
        }

    private fun lyricBundle(result: RearLyricSearch.Result, cached: Boolean): Bundle =
        Bundle().apply {
            putString("lrc", result.lrc)
            putString("translation", result.translation)
            putString("roma", result.roma)
            putString("source", result.source)
            putBoolean("cached", cached)
        }

    private fun hostLoaded(context: android.content.Context?, extras: Bundle?): Bundle {
        val appContext = context?.applicationContext ?: return failure("no context")
        val versionName = runCatching {
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
        }.getOrNull().orEmpty()
        val store = RearHostStatusStore(appContext)
        store.markHostLoaded(versionName)
        store.markHostCapabilities(
            gestureHookInstalled = extras?.getBoolean("gestureHook", false) == true,
            homeOverlayHookInstalled = extras?.getBoolean("homeOverlayHook", false) == true,
            doubleTapSleepAvailable = extras?.getBoolean("doubleTapSleep", false) == true,
        )
        Log.i(TAG, "host loaded report: module $versionName")
        return Bundle().apply { putBoolean("ok", true) }
    }

    private fun lyricStatus(context: android.content.Context?, extras: Bundle?): Bundle {
        val appContext = context?.applicationContext ?: return failure("no context")
        val store = RearHostStatusStore(appContext)
        val title = extras?.getString("title").orEmpty()
        val artist = extras?.getString("artist").orEmpty()
        if (extras?.getBoolean("ok", false) == true) {
            store.markLyricResult(
                title = title,
                artist = artist,
                source = extras.getString("source").orEmpty(),
                wordLines = extras.getInt("wordLines", 0),
                lineCount = extras.getInt("lineCount", 0),
                fromCache = extras.getBoolean("cached", false),
            )
        } else {
            store.markLyricFailure(title, artist, extras?.getString("error").orEmpty().ifBlank { "未找到歌词" })
        }
        return Bundle().apply { putBoolean("ok", true) }
    }

    private fun artwork(context: android.content.Context?, extras: Bundle?): Bundle {
        val rawUri = extras?.getString("uri").orEmpty()
        if (rawUri.isBlank()) return failure("no uri")
        val bytes = RearArtworkSearch.fetch(context ?: return failure("no context"), rawUri)
            ?: return failure("artwork unavailable")
        return Bundle().apply { putByteArray("bytes", bytes) }
    }

    private fun livePreview(context: android.content.Context?, extras: Bundle?): Bundle {
        val appContext = context?.applicationContext ?: return failure("no context")
        val raw = extras?.getString("snapshot") ?: return failure("no snapshot")
        RearLivePreviewStore(appContext).publish(
            raw = raw,
            artworkBytes = extras.getByteArray("artwork"),
            artworkSource = extras.getString("artworkSource").orEmpty(),
        )
        return Bundle().apply { putBoolean("ok", true) }
    }

    private fun settings(context: android.content.Context?): Bundle {
        val appContext = context?.applicationContext ?: return failure("no context")
        val config = RearScreenSettings(appContext).current()
        val moduleConfig = RearModuleSettings(appContext).current()
        return Bundle().apply {
            putString("rearScreen", RearScreenCodec.encode(config))
            putString("moduleConfig", RearModuleConfigCodec.encode(moduleConfig))
        }
    }

    /**
     * The provider is exported for the system back-screen process and our own settings app.
     * Never let arbitrary apps read/write settings, fetch URLs, or read imported fonts.
     */
    private fun isTrustedCaller(): Boolean {
        val caller = Binder.getCallingUid()
        if (caller == Process.myUid()) return true
        val appContext = context?.applicationContext ?: return false
        val hostUid = runCatching {
            appContext.packageManager.getPackageUid(HOST_PACKAGE, PackageManager.MATCH_ALL)
        }.getOrNull()
        return hostUid != null && caller == hostUid
    }

    private fun failure(message: String): Bundle = Bundle().apply { putString("error", message) }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        if (!isTrustedCaller()) {
            Log.w(TAG, "rejected openFile from uid=${Binder.getCallingUid()}")
            return null
        }
        if (uri.lastPathSegment != LYRIC_FONT_SEGMENT) return super.openFile(uri, mode)
        val appContext = context?.applicationContext ?: return null
        val file = File(appContext.filesDir, LYRIC_FONT_FILE)
        if (!file.exists() || !file.isFile) return null
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    companion object {
        private const val TAG = "[AliveSmusicRear]"
        private const val HOST_PACKAGE = "com.xiaomi.subscreencenter"
        private const val LYRIC_FONT_SEGMENT = "lyricFont"
        private const val LYRIC_FONT_FILE = "lyrics_font"
        const val AUTHORITY = RearSyncContract.AUTHORITY
    }
}
