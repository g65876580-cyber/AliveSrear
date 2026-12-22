// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.data

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Parses AliveSmusic's local embedded-artwork URI, so the module can resolve it itself. */
object LocalAudioArtwork {
    const val SCHEME = "aura-art"
    const val HOST = "local"

    data class ParsedUri(
        val songUri: String,
        val albumArtUri: String,
        val version: Long,
    )

    fun parse(raw: String): ParsedUri? {
        if (!raw.startsWith("$SCHEME://", ignoreCase = true)) return null
        val query = raw.substringAfter('?', "")
        if (query.isEmpty()) return null
        var songUri = ""
        var albumArtUri = ""
        var version = 0L
        for (pair in query.split('&')) {
            if (pair.isEmpty()) continue
            val key = pair.substringBefore('=')
            val value = runCatching {
                URLDecoder.decode(pair.substringAfter('=', ""), StandardCharsets.UTF_8.name())
            }.getOrDefault(pair.substringAfter('=', ""))
            when (key) {
                "uri" -> songUri = value
                "albumArt" -> albumArtUri = value
                "v" -> version = value.toLongOrNull() ?: 0L
            }
        }
        if (songUri.isBlank() && albumArtUri.isBlank()) return null
        return ParsedUri(songUri = songUri, albumArtUri = albumArtUri, version = version)
    }

    fun uriFor(songUri: String, albumArtUri: String = "", version: Long = 0L): String {
        val encodedSong = URLEncoder.encode(songUri, StandardCharsets.UTF_8.name())
        val encodedAlbum = URLEncoder.encode(albumArtUri, StandardCharsets.UTF_8.name())
        return "$SCHEME://$HOST?uri=$encodedSong&albumArt=$encodedAlbum&v=$version"
    }
}
