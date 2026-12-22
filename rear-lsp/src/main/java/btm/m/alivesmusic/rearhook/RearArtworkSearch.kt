// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import btm.m.auraplayer.data.LocalAudioArtwork
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/** Fetches and shrinks cover art in the module process (which has the INTERNET permission). */
internal object RearArtworkSearch {
    private const val TAG = "[AliveSmusicRear]"
    private const val MAX_INPUT_BYTES = 12 * 1024 * 1024
    private const val MAX_DIMENSION = 768

    fun fetch(context: Context, rawUri: String): ByteArray? {
        if (rawUri.isBlank()) return null
        val uri = Uri.parse(rawUri)
        val bytes = when (uri.scheme?.lowercase()) {
            "http", "https" -> fetchHttp(rawUri)
            LocalAudioArtwork.SCHEME -> fetchAuraArt(context, rawUri)
            "content", "file", "android.resource" -> fetchContent(context, uri)
            else -> null
        }
        return bytes?.let(::shrink)
    }

    private fun fetchHttp(rawUri: String): ByteArray? {
        val connection = URL(rawUri).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 4_000
            connection.readTimeout = 8_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 17) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36",
            )
            connection.setRequestProperty("Accept-Encoding", "identity")
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.use { readLimited(it) }
        } finally {
            connection.disconnect()
        }
    }

    private fun fetchContent(context: Context, uri: Uri): ByteArray? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { readLimited(it) }
    }.onFailure { Log.i(TAG, "content artwork failed: ${it.message}") }.getOrNull()

    private fun fetchAuraArt(context: Context, rawUri: String): ByteArray? {
        val parsed = LocalAudioArtwork.parse(rawUri) ?: return null
        if (parsed.songUri.isNotBlank()) {
            val embedded = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    val songUri = Uri.parse(parsed.songUri)
                    if (songUri.scheme == "file" && !songUri.path.isNullOrBlank()) {
                        retriever.setDataSource(songUri.path)
                    } else {
                        retriever.setDataSource(context, songUri)
                    }
                    retriever.embeddedPicture
                } finally {
                    runCatching { retriever.release() }
                }
            }.onFailure { Log.i(TAG, "embedded artwork failed: ${it.message}") }.getOrNull()
            if (embedded != null && embedded.isNotEmpty()) return embedded
        }
        if (parsed.albumArtUri.isNotBlank()) {
            return runCatching {
                context.contentResolver.openInputStream(Uri.parse(parsed.albumArtUri))
                    ?.use { readLimited(it) }
            }.onFailure { Log.i(TAG, "album cover URI failed: ${it.message}") }.getOrNull()
        }
        return null
    }

    private fun readLimited(input: InputStream): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_INPUT_BYTES) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    /** Keeps Binder replies comfortably below the transaction limit and saves host memory. */
    private fun shrink(bytes: ByteArray): ByteArray {
        if (bytes.isEmpty()) return bytes
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return bytes
        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > MAX_DIMENSION) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return bytes
        val scale = MAX_DIMENSION.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
        if (scaled !== bitmap) scaled.recycle()
        if (bitmap !== scaled) bitmap.recycle()
        val compressed = out.toByteArray()
        return if (compressed.isNotEmpty()) compressed else bytes
    }
}
