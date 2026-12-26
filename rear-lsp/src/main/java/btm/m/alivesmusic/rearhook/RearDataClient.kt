// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.max

/** Calls the module's helper ContentProvider without blocking the back-screen main thread. */
internal object RearDataClient {
    private const val TAG = "[AliveSmusicRear]"
    private const val PROVIDER_URI = "content://${RearDataProvider.AUTHORITY}"
    // A stuck ContentResolver/provider call used to block every later lyric request behind it
    // on one thread, which looked like the lyric service had died. A cached pool lets a fresh
    // request proceed even if an older one is still hanging; RearMediaHub discards stale replies
    // by generation. Status reports stay on their own ordered thread.
    private val lyricExecutor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "AliveSmusicRear-lyrics").apply { isDaemon = true }
    }
    private val statusExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "AliveSmusicRear-status").apply { isDaemon = true }
    }
    private val artworkExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "AliveSmusicRear-artwork").apply { isDaemon = true }
    }
    private val previewExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "AliveSmusicRear-preview").apply { isDaemon = true }
    }
    @Volatile
    private var lastPreviewArtworkSource: String = ""
    private val main = Handler(Looper.getMainLooper())

    data class LyricsReply(
        val lrc: String?,
        val translation: String?,
        val roma: String?,
        val source: String?,
        val cached: Boolean = false,
        val error: String?,
    )

    data class ArtworkReply(
        val bytes: ByteArray?,
        val error: String?,
    )

    fun fetchLyrics(
        context: Context,
        title: String,
        artist: String,
        durationMs: Long,
        source: String = "AUTO",
        preferFirst: String = "",
        bypassCache: Boolean = false,
        onResult: (LyricsReply) -> Unit,
    ) {
        val appContext = context.applicationContext
        lyricExecutor.execute {
            val reply = runCatching {
                val extras = Bundle().apply {
                    putString("title", title)
                    putString("artist", artist)
                    putLong("durationMs", durationMs)
                    putString("source", source)
                    if (preferFirst.isNotBlank()) putString("preferFirst", preferFirst)
                    putBoolean("bypassCache", bypassCache)
                }
                val result = appContext.contentResolver.call(
                    Uri.parse(PROVIDER_URI),
                    "lyrics",
                    null,
                    extras,
                )
                LyricsReply(
                    lrc = result?.getString("lrc"),
                    translation = result?.getString("translation"),
                    roma = result?.getString("roma"),
                    source = result?.getString("source"),
                    cached = result?.getBoolean("cached", false) == true,
                    error = result?.getString("error"),
                )
            }.getOrElse {
                Log.i(TAG, "lyrics provider call failed: ${it.stackTraceToString()}")
                LyricsReply(null, null, null, null, error = it.message ?: it.javaClass.simpleName)
            }
            main.post { onResult(reply) }
        }
    }

    /** Tells the module app that the module code is loaded in the back-screen host process. */
    fun reportHostLoaded(
        context: Context,
        gestureHookInstalled: Boolean = false,
        homeOverlayHookInstalled: Boolean = false,
        doubleTapSleepAvailable: Boolean = false,
    ) {
        // Application.attach is earlier than Application.onCreate, so applicationContext can
        // still be null there. Use the freshly attached Application's own resolver instead.
        val resolver = context.contentResolver
        statusExecutor.execute {
            runCatching {
                val extras = Bundle().apply {
                    putBoolean("gestureHook", gestureHookInstalled)
                    putBoolean("homeOverlayHook", homeOverlayHookInstalled)
                    putBoolean("doubleTapSleep", doubleTapSleepAvailable)
                }
                resolver.call(
                    Uri.parse(PROVIDER_URI),
                    "hostLoaded",
                    null,
                    extras,
                )
            }.onFailure { Log.i(TAG, "host loaded report failed: ${it.message}") }
        }
    }

    fun reportLyricStatus(
        context: Context,
        title: String,
        artist: String,
        source: String?,
        wordLines: Int,
        lineCount: Int,
        cached: Boolean,
        error: String? = null,
    ) {
        val appContext = context.applicationContext
        statusExecutor.execute {
            runCatching {
                val ok = error == null && !source.isNullOrBlank()
                val extras = Bundle().apply {
                    putString("title", title)
                    putString("artist", artist)
                    putBoolean("ok", ok)
                    putString("source", source.orEmpty())
                    putInt("wordLines", wordLines)
                    putInt("lineCount", lineCount)
                    putBoolean("cached", cached)
                    putString("error", error.orEmpty())
                }
                appContext.contentResolver.call(
                    Uri.parse(PROVIDER_URI),
                    "lyricStatus",
                    null,
                    extras,
                )
            }.onFailure { Log.i(TAG, "lyric status report failed: ${it.message}") }
        }
    }

    fun fetchArtwork(context: Context, rawUri: String, onResult: (ArtworkReply) -> Unit) {
        val appContext = context.applicationContext
        artworkExecutor.execute {
            val reply = runCatching {
                val extras = Bundle().apply { putString("uri", rawUri) }
                val result = appContext.contentResolver.call(
                    Uri.parse(PROVIDER_URI),
                    "artwork",
                    null,
                    extras,
                )
                ArtworkReply(
                    bytes = result?.getByteArray("bytes"),
                    error = result?.getString("error"),
                )
            }.getOrElse {
                Log.i(TAG, "artwork provider call failed: ${it.stackTraceToString()}")
                ArtworkReply(null, it.message ?: it.javaClass.simpleName)
            }
            main.post { onResult(reply) }
        }
    }

    /**
     * Sends a snapshot of the real rear-screen state to the settings preview. Artwork bytes
     * travel through the provider instead of a cross-app file URI because the host's cache
     * files are not readable from the module app's sandbox.
     */
    fun publishLivePreview(context: Context, snapshotJson: String, artworkSourceUri: String) {
        val resolver = context.contentResolver
        previewExecutor.execute {
            // Artwork is large and does not change while a song keeps playing. Sending it on
            // every 200ms tick can backlog the single preview thread and delay lyric updates.
            val sameArtwork = artworkSourceUri == lastPreviewArtworkSource
            val artworkBytes = if (sameArtwork) null else previewArtworkBytes(artworkSourceUri)
            runCatching {
                val extras = Bundle().apply {
                    putString("snapshot", snapshotJson)
                    putString("artworkSource", artworkSourceUri)
                    if (artworkBytes != null) putByteArray("artwork", artworkBytes)
                }
                resolver.call(Uri.parse(PROVIDER_URI), "livePreview", null, extras)
                if (artworkSourceUri != lastPreviewArtworkSource) {
                    lastPreviewArtworkSource = artworkSourceUri
                }
            }.onFailure { Log.i(TAG, "live preview publish failed: ${it.message}") }
        }
    }

    /** Keeps the preview bundle safely below the binder transaction limit. */
    private fun previewArtworkBytes(artworkSourceUri: String): ByteArray? = runCatching {
        if (!artworkSourceUri.startsWith("file:", ignoreCase = true)) return@runCatching null
        val path = Uri.parse(artworkSourceUri).path ?: return@runCatching null
        val file = File(path)
        if (!file.isFile) return@runCatching null
        if (file.length() in 1..PREVIEW_ARTWORK_LIMIT.toLong()) return@runCatching file.readBytes()
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
        val maxDimension = max(bitmap.width, bitmap.height).coerceAtLeast(1)
        val scaled = if (maxDimension > PREVIEW_ARTWORK_MAX_DIMENSION) {
            val scale = PREVIEW_ARTWORK_MAX_DIMENSION.toFloat() / maxDimension
            Bitmap.createScaledBitmap(
                bitmap,
                max(1, (bitmap.width * scale).toInt()),
                max(1, (bitmap.height * scale).toInt()),
                true,
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        val compressed = scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
        if (compressed && out.size() <= PREVIEW_ARTWORK_LIMIT) out.toByteArray() else null
    }.getOrNull()

    private const val PREVIEW_ARTWORK_LIMIT = 300 * 1024
    private const val PREVIEW_ARTWORK_MAX_DIMENSION = 512
}
