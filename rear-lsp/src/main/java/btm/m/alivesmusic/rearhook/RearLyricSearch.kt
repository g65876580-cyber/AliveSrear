// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.util.Log
import btm.m.auraplayer.lyrics.RearQqLyrics
import btm.m.auraplayer.rearui.RearLyricSource
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

/**
 * Self-contained online lyric search. It runs inside the module's own process because the
 * back-screen-center process cannot be relied on to have the INTERNET permission.
 *
 * QQ Music is tried first because its QRC carries a millisecond start and duration for every
 * word; NetEase's public endpoint often only has sentence-level LRC. NetEase and LRCLIB remain
 * the fallbacks for songs the QQ catalogue does not answer for.
 */
internal object RearLyricSearch {
    data class Result(
        val lrc: String,
        val translation: String?,
        val roma: String?,
        val source: String,
        /** Number of timed word marks in the source (0 for a sentence-timed LRC). */
        val wordMarks: Int = 0,
    )

    private const val TAG = "[AliveSmusicRear]"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 17) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

    fun search(
        title: String,
        artist: String,
        durationMs: Long,
        preferredSource: RearLyricSource = RearLyricSource.AUTO,
        preferredFirst: RearLyricSource? = null,
    ): Result? {
        val t = title.trim()
        val a = artist.trim()
        if (t.isEmpty()) return null
        val order = when (preferredSource) {
            RearLyricSource.AUTO -> {
                val base = listOf(
                    RearLyricSource.QQ,
                    RearLyricSource.NETEASE,
                    RearLyricSource.LRCLIB,
                )
                if (preferredFirst != null && preferredFirst != RearLyricSource.AUTO) {
                    listOf(preferredFirst) + base.filter { it != preferredFirst }
                } else {
                    base
                }
            }
            else -> listOf(preferredSource)
        }
        for (source in order) {
            when (source) {
                RearLyricSource.QQ -> {
                    val qq = runCatching { qq(t, a, durationMs) }
                        .onFailure { Log.i(TAG, "qq lyric failed: ${it.message}") }
                        .getOrNull()
                    if (qq != null) return qq
                    // QQ's own search already tries cleaned title-only queries while still
                    // requiring the artist to match; do not bypass that here with an unqualified
                    // title-only lookup (a same-name song by another singer would win).
                }
                RearLyricSource.NETEASE -> {
                    val netease = runCatching { netease(t, a, durationMs) }
                        .onFailure { Log.i(TAG, "netease lyric failed: ${it.message}") }
                        .getOrNull()
                    if (netease != null) return netease
                }
                RearLyricSource.LRCLIB -> {
                    val lrclib = runCatching { lrclib(t, a, durationMs) }
                        .onFailure { Log.i(TAG, "lrclib lyric failed: ${it.message}") }
                        .getOrNull()
                    if (lrclib != null) return lrclib
                }
                RearLyricSource.AUTO -> Unit
            }
        }
        return null
    }

    private fun qq(title: String, artist: String, durationMs: Long): Result? {
        val found = RearQqLyrics.search(title, artist, durationMs) ?: return null
        return Result(
            lrc = found.body,
            translation = found.translation,
            roma = found.roma,
            source = if (found.wordMarks > 0) "qq-qrc" else "qq-lrc",
            wordMarks = found.wordMarks,
        )
    }

    private data class Candidate(
        val id: String,
        val title: String,
        val artist: String,
        val durationMs: Long,
    )

    private fun netease(title: String, artist: String, durationMs: Long): Result? {
        val query = URLEncoder.encode("${primaryName(title)} ${primaryName(artist)}".trim(), "UTF-8")
        val search = httpGet(
            "https://music.163.com/api/search/get?s=$query&type=1&limit=10",
            mapOf("Referer" to "https://music.163.com/"),
        ) ?: return null
        val songs = JSONObject(search).optJSONObject("result")?.optJSONArray("songs") ?: return null
        val candidates = ArrayList<Candidate>()
        for (i in 0 until songs.length()) {
            val song = songs.optJSONObject(i) ?: continue
            val id = song.optLong("id").takeIf { it > 0 }?.toString() ?: continue
            val name = song.optString("name").takeIf { it.isNotBlank() } ?: continue
            val artists = buildString {
                val array = song.optJSONArray("artists") ?: song.optJSONArray("ar")
                if (array != null) {
                    for (j in 0 until array.length()) {
                        array.optJSONObject(j)?.optString("name")?.takeIf { it.isNotBlank() }?.let {
                            if (isNotEmpty()) append(" / ")
                            append(it)
                        }
                    }
                }
            }
            candidates += Candidate(
                id = id,
                title = name,
                artist = artists,
                durationMs = song.optLong("duration"),
            )
        }
        val best = pick(candidates, title, artist, durationMs) ?: return null
        val lyricJson = httpGet(
            "https://music.163.com/api/song/lyric/v1?id=${best.id}" +
                "&cp=false&lv=0&kv=0&tv=0&rv=0&yv=0&ytv=0&yrv=0",
            mapOf("Referer" to "https://music.163.com/"),
        ) ?: return null
        val obj = JSONObject(lyricJson)
        val yrc = slot(obj, "yrc")
        val lrc = slot(obj, "lrc")
        val body = yrc?.takeIf { it.isNotBlank() } ?: lrc?.takeIf { it.isNotBlank() } ?: return null
        if (body.contains("暂无歌词")) return null
        return Result(
            lrc = body,
            translation = slot(obj, "tlyric")?.takeIf { it.isNotBlank() },
            roma = slot(obj, "romalrc")?.takeIf { it.isNotBlank() },
            source = "netease",
        )
    }

    private fun lrclib(title: String, artist: String, durationMs: Long): Result? {
        val track = URLEncoder.encode(title, "UTF-8")
        val headers = mapOf("User-Agent" to "AliveSrear/${BuildConfig.VERSION_NAME} (Android)")
        val artistParam = if (artist.isNotBlank()) {
            "&artist_name=" + URLEncoder.encode(artist, "UTF-8")
        } else {
            ""
        }
        var json = httpGet(
            "https://lrclib.net/api/search?track_name=$track$artistParam",
            headers,
        )
        var array = json?.let { JSONArray(it) } ?: return null
        if (array.length() == 0 && artist.isNotBlank()) {
            // Some players put "A / B" in ARTIST; LRCLIB often indexes only one of them.
            val firstArtist = artist.split('/', ',', '&', ';').firstOrNull()?.trim().orEmpty()
            if (firstArtist.isNotBlank() && firstArtist != artist) {
                json = httpGet(
                    "https://lrclib.net/api/search?track_name=$track&artist_name=" +
                        URLEncoder.encode(firstArtist, "UTF-8"),
                    headers,
                )
                json?.let { array = JSONArray(it) }
            }
        }
        val candidates = ArrayList<Candidate>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val name = item.optString("trackName").takeIf { it.isNotBlank() } ?: continue
            val artistNameText = item.optString("artistName")
            val id = item.optLong("id").takeIf { it > 0 }?.toString()
                ?: "${item.optString("trackName")}|${item.optString("artistName")}"
            candidates += Candidate(
                id = id,
                title = name,
                artist = artistNameText,
                durationMs = (item.optDouble("duration", 0.0) * 1000.0).toLong(),
            )
        }
        val best = pick(candidates, title, artist, durationMs) ?: return null
        val item = array.optJSONObject(candidates.indexOf(best)) ?: return null
        val body = item.optString("syncedLyrics").takeIf { it.isNotBlank() } ?: return null
        return Result(
            lrc = body,
            translation = null,
            roma = null,
            source = "lrclib",
        )
    }

    /** Pick the candidate whose title/artist/duration best matches the playing track. */
    private fun pick(
        candidates: List<Candidate>,
        title: String,
        artist: String,
        durationMs: Long,
    ): Candidate? {
        if (candidates.isEmpty()) return null
        val titleNames = names(title)
        val artistNames = names(artist)
        var best: Candidate? = null
        var bestScore = Int.MIN_VALUE
        for (candidate in candidates) {
            val candidateTitles = names(candidate.title)
            val candidateArtists = names(candidate.artist)
            val titleScore = titleNames.maxOfOrNull { nt ->
                candidateTitles.maxOfOrNull { ct -> titleMatchScore(nt, ct) } ?: 0
            } ?: 0
            // Reject a song whose artist clearly belongs to a different singer. Without this,
            // a title-only QQ/NetEase result such as "太阳 - 邱振哲" wins over "太陽 - ヨルシカ".
            val artistMatched = artistNames.isEmpty() ||
                artistNames.any { na -> candidateArtists.any { ca -> artistMatch(na, ca) } }
            if (!artistMatched) continue
            var score = titleScore
            if (artistNames.isNotEmpty()) {
                score += if (artistNames.any { it in candidateArtists }) 30
                else if (artistNames.any { na -> candidateArtists.any { ca -> na.contains(ca) || ca.contains(na) } }) 18
                else 10
            }
            if (durationMs > 0 && candidate.durationMs > 0) {
                val diff = abs(candidate.durationMs - durationMs)
                score += when {
                    diff <= 2_000 -> 20
                    diff <= 5_000 -> 10
                    else -> 0
                }
            }
            if (score > bestScore) {
                bestScore = score
                best = candidate
            }
        }
        return if (bestScore >= 20 || candidates.size == 1) best else null
    }

    private fun titleMatchScore(nt: String, ct: String): Int = when {
        nt.isNotEmpty() && ct == nt -> 100
        nt.isNotEmpty() && ct.isNotEmpty() && (ct.contains(nt) || nt.contains(ct)) -> 55
        tokenOverlap(nt, ct) >= 0.5f -> 25
        else -> 0
    }

    private fun artistMatch(na: String, ca: String): Boolean =
        na.isNotEmpty() && ca.isNotEmpty() && (
            ca == na || ca.contains(na) || na.contains(ca) || tokenOverlap(na, ca) >= 0.5f
            )

    private fun primaryName(value: String): String =
        value.replace(Regex("[（(\\[].*?[）)\\]]"), " ").replace(Regex("\\s+"), " ").trim()

    private fun names(value: String): List<String> {
        val base = value.trim()
        if (base.isEmpty()) return emptyList()
        val primary = primaryName(base)
        val aliases = Regex("[（(\\[]([^）)\\]]+)[）)\\]]").findAll(base)
            .map { it.groupValues[1] }
            .toList()
        return (listOf(primary) + aliases).map(::normalize).filter { it.isNotEmpty() }.distinct()
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace(Regex("[（(\\[].*?[）)\\]]"), " ")
            .replace(Regex("[^\\p{L}\\p{N}]+"), "")

    private fun tokenOverlap(a: String, b: String): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val setA = a.toSet()
        val setB = b.toSet()
        val common = setA.count { it in setB }
        return common.toFloat() / maxOf(setA.size, setB.size).coerceAtLeast(1)
    }

    private fun slot(obj: JSONObject, name: String): String? {
        val slot = obj.optJSONObject(name) ?: return null
        if (slot.isNull("lyric")) return null
        return slot.optString("lyric").takeIf { it.isNotBlank() }
    }

    private fun httpGet(url: String, headers: Map<String, String> = emptyMap()): String? {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 3_500
            connection.readTimeout = 6_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept-Encoding", "identity")
            for ((key, value) in headers) connection.setRequestProperty(key, value)
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
