// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.util.Log
import btm.m.auraplayer.rear.RearScreenCodec
import btm.m.auraplayer.rear.RearScreenSettings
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

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val context = context
        return runCatching {
            when (method) {
                "lyrics" -> lyrics(extras)
                "artwork" -> artwork(context, extras)
                "settings" -> settings(context)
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
        val result = RearLyricSearch.search(title, artist, durationMs)
            ?: return failure("no lyrics")
        Log.i(TAG, "lyrics found by ${result.source} for $title (${result.wordMarks} word marks)")
        return Bundle().apply {
            putString("lrc", result.lrc)
            putString("translation", result.translation)
            putString("roma", result.roma)
            putString("source", result.source)
        }
    }

    private fun artwork(context: android.content.Context?, extras: Bundle?): Bundle {
        val rawUri = extras?.getString("uri").orEmpty()
        if (rawUri.isBlank()) return failure("no uri")
        val bytes = RearArtworkSearch.fetch(context ?: return failure("no context"), rawUri)
            ?: return failure("artwork unavailable")
        return Bundle().apply { putByteArray("bytes", bytes) }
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

    private fun failure(message: String): Bundle = Bundle().apply { putString("error", message) }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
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
        private const val LYRIC_FONT_SEGMENT = "lyricFont"
        private const val LYRIC_FONT_FILE = "lyrics_font"
        const val AUTHORITY = RearSyncContract.AUTHORITY
    }
}
