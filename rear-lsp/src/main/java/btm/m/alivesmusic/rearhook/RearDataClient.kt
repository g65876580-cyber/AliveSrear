// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.Executors

/** Calls the module's helper ContentProvider without blocking the back-screen main thread. */
internal object RearDataClient {
    private const val TAG = "[AliveSmusicRear]"
    private const val PROVIDER_URI = "content://${RearDataProvider.AUTHORITY}"
    private val lyricExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "AliveSmusicRear-lyrics").apply { isDaemon = true }
    }
    private val artworkExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "AliveSmusicRear-artwork").apply { isDaemon = true }
    }
    private val main = Handler(Looper.getMainLooper())

    data class LyricsReply(
        val lrc: String?,
        val translation: String?,
        val roma: String?,
        val source: String?,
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
        onResult: (LyricsReply) -> Unit,
    ) {
        val appContext = context.applicationContext
        lyricExecutor.execute {
            val reply = runCatching {
                val extras = Bundle().apply {
                    putString("title", title)
                    putString("artist", artist)
                    putLong("durationMs", durationMs)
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
                    error = result?.getString("error"),
                )
            }.getOrElse {
                Log.i(TAG, "lyrics provider call failed: ${it.stackTraceToString()}")
                LyricsReply(null, null, null, null, it.message ?: it.javaClass.simpleName)
            }
            main.post { onResult(reply) }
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
}
