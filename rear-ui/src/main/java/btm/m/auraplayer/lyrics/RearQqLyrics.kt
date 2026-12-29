// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.lyrics

import android.util.Base64
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.regex.Pattern

/**
 * Word-timed QQ Music lyrics for the rear-screen module.
 *
 * NetEase's public lyric API only has a sentence-timed LRC for many tracks. QQ Music
 * returns QRC, where every word carries its own millisecond start and duration. We
 * search its lightweight catalogue by title and artist, fetch the encrypted lyric,
 * then hand the rest of this app the same YRC format NetEase uses for its word-timed
 * lyrics. If QQ only has a plain LRC, it is passed on unchanged and the renderer
 * treats it as sentence-timed instead of inventing per-character progress.
 */
object RearQqLyrics {
    data class Found(
        val body: String,
        val translation: String?,
        val roma: String?,
        val lineCount: Int,
        val wordMarks: Int,
    )

    private const val TAG = "[AliveSmusicRear]"
    private const val SEARCH_URL =
        "https://c.y.qq.com/splcloud/fcgi-bin/smartbox_new.fcg" +
            "?format=json&inCharset=utf8&outCharset=utf-8&key="
    private const val LYRIC_URL = "https://u.y.qq.com/cgi-bin/musicu.fcg"
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 17) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

    private data class Candidate(
        val id: Long,
        val title: String,
        val artist: String,
    )

    /** Blocking network lookup. Returns null when nothing matched or the response was unusable. */
    fun search(title: String, artist: String, durationMs: Long): Found? {
        val wantedTitle = title.trim()
        if (wantedTitle.isEmpty()) return null
        val wantedArtist = artist.trim()
        val headers = mapOf(
            "User-Agent" to USER_AGENT,
            "Referer" to "https://y.qq.com/",
        )
        val primaryTitle = primaryName(wantedTitle)
        val primaryArtist = primaryName(wantedArtist)
        // Query with metadata like "千鳥 (plover) ヨルシカ (yorushika)" returns no results
        // on QQ; clean parenthetical aliases first, then try title+artist and title-only.
        val queries = buildList {
            if (primaryArtist.isNotBlank()) add("$primaryTitle $primaryArtist")
            add(primaryTitle)
        }.distinct()
        for (query in queries) {
            val key = URLEncoder.encode(query, "UTF-8")
            val searchText = httpGet(SEARCH_URL + key, headers) ?: continue
            val data = JSONObject(searchText).optJSONObject("data") ?: continue
            val songs = data.optJSONObject("song")?.optJSONArray("itemlist") ?: continue
            val candidates = ArrayList<Candidate>(songs.length())
            for (i in 0 until songs.length()) {
                val song = songs.optJSONObject(i) ?: continue
                val id = song.optLong("id").takeIf { it > 0L } ?: continue
                val name = song.optString("name").takeIf { it.isNotBlank() } ?: continue
                candidates += Candidate(id, name, song.optString("singer"))
            }
            val best = pick(candidates, wantedTitle, wantedArtist) ?: continue
            val found = lyrics(best, durationMs) ?: continue
            Log.i(TAG, "qq ${best.id} '${best.title}' / '${best.artist}': " +
                "${found.lineCount} lines, ${found.wordMarks} word marks")
            return found
        }
        return null
    }

    private fun lyrics(candidate: Candidate, durationMs: Long): Found? {
        val param = JSONObject()
            .put("songID", candidate.id)
            .put("songName", b64(candidate.title))
            .put("albumName", b64(""))
            .put("singerName", b64(candidate.artist))
            .put("crypt", 1)
            .put("qrc", 1)
            .put("trans", 1)
            .put("roma", 1)
            .put("cv", 2111)
            .put("ct", 19)
            .put("lrc_t", 0)
            .put("qrc_t", 0)
            .put("roma_t", 0)
            .put("trans_t", 0)
            .put("type", 0)
            .put("interval", (durationMs / 1000L).coerceAtLeast(0L))
        val request = JSONObject()
            .put("method", "GetPlayLyricInfo")
            .put("module", "music.musichallSong.PlayLyricInfo")
            .put("param", param)
        val comm = JSONObject()
            .put("ct", "11")
            .put("cv", "1003006")
            .put("v", "1003006")
            .put("os_ver", "15")
            .put("phonetype", "24122RKC7C")
            .put("tmeAppID", "qqmusiclight")
            .put("nettype", "NETWORK_WIFI")
        val payload = JSONObject().put("comm", comm).put("req_0", request).toString()
        val json = httpPostJson(LYRIC_URL, payload) ?: return null
        val root = JSONObject(json)
        if (root.optInt("code", -1) != 0) {
            Log.i(TAG, "qq lyric refused code=${root.optInt("code", -1)}")
            return null
        }
        val reply = root.optJSONObject("req_0") ?: return null
        if (reply.optInt("code", -1) != 0) {
            Log.i(TAG, "qq lyric refused req code=${reply.optInt("code", -1)}")
            return null
        }
        val data = reply.optJSONObject("data") ?: return null
        val encrypted = optText(data, "lyric") ?: return null
        val plain = QrcCrypt.decrypt(encrypted)
        if (plain.isEmpty()) return null
        val lines = qrc(plain)
        val body = if (lines.isEmpty()) plain else TimedText.yrc(lines)
        val wordMarks = lines.sumOf { it.words.size }
        if (wordMarks == 0) {
            Log.i(TAG, "qq ${candidate.id} returned sentence-timed lyrics only")
        }
        return Found(
            body = body,
            translation = auxiliary(optText(data, "trans")),
            roma = auxiliary(optText(data, "roma")),
            lineCount = lines.size,
            wordMarks = wordMarks,
        )
    }

    private fun optText(obj: JSONObject, name: String): String? =
        if (!obj.has(name) || obj.isNull(name)) null
        else obj.optString(name).takeIf { it.isNotBlank() }

    private fun b64(value: String): String =
        Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    /** A translation or romanisation field: QRC or LRC once decrypted, handed on as LRC. */
    private fun auxiliary(encrypted: String?): String? {
        if (encrypted.isNullOrBlank()) return null
        val text = QrcCrypt.decrypt(encrypted)
        if (text.isEmpty()) return null
        val lines = qrc(text)
        if (lines.isNotEmpty()) return TimedText.lrcOf(lines)
        // QQ writes "//" for a line it has no translation for (credits, instrumental gaps).
        val clean = PLACEHOLDER.matcher(text).replaceAll("")
        return clean.trim().takeIf { it.isNotEmpty() }
    }

    private val PLACEHOLDER = Pattern.compile("(?m)^\\[[^\\]]*]\\s*//\\s*$")
    private val XML = Pattern.compile("LyricContent=\"(.*?)\"\\s*/>", Pattern.DOTALL)
    private val LINE = Pattern.compile("^\\[(\\d+),(\\d+)](.*)$")
    private val WORD = Pattern.compile("(.*?)\\((\\d+),(\\d+)\\)")

    /** Parse QQ's QRC: [lineStart,lineDuration] then word(startMs,durationMs) pairs. */
    private fun qrc(document: String): List<TimedText.Line> {
        val x = XML.matcher(document)
        val content = if (x.find()) unescape(x.group(1).orEmpty()) else document
        val out = ArrayList<TimedText.Line>()
        for (raw in content.split("\n")) {
            val m = LINE.matcher(raw.trim())
            if (!m.matches()) continue
            val start = m.group(1)?.toLongOrNull() ?: continue
            val duration = m.group(2)?.toLongOrNull() ?: continue
            val words = ArrayList<TimedText.Word>()
            val wm = WORD.matcher(m.group(3).orEmpty())
            while (wm.find()) {
                val text = wm.group(1).orEmpty()
                if (text.isEmpty()) continue
                val ws = wm.group(2)?.toLongOrNull() ?: continue
                val wd = wm.group(3)?.toLongOrNull() ?: continue
                words.add(TimedText.Word(ws, ws + wd, text))
            }
            if (words.isNotEmpty()) out.add(TimedText.Line(start, start + duration, words))
        }
        return out
    }

    private fun unescape(value: String): String =
        value.replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")

    private fun pick(candidates: List<Candidate>, title: String, artist: String): Candidate? {
        if (candidates.isEmpty()) return null
        val titleNames = names(title)
        val artistNames = names(artist)
        var best: Candidate? = null
        var bestScore = Int.MIN_VALUE
        for (candidate in candidates) {
            val candidateTitles = names(candidate.title)
            val candidateArtists = names(candidate.artist)
            val titleScore = maxOf(
                titleNames.maxOfOrNull { nt -> candidateTitles.maxOfOrNull { ct -> titleMatchScore(nt, ct) } ?: 0 } ?: 0,
                0,
            )
            // A title-only result must never win when the artist is clearly another singer.
            val artistMatched = artistNames.isEmpty() ||
                artistNames.any { na -> candidateArtists.any { ca -> artistMatch(na, ca) } }
            if (!artistMatched) continue
            var score = titleScore
            if (artistNames.isNotEmpty()) {
                score += if (artistNames.any { it in candidateArtists }) 30
                else if (artistNames.any { na -> candidateArtists.any { ca -> na.contains(ca) || ca.contains(na) } }) 18
                else 10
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

    private fun httpGet(url: String, headers: Map<String, String>): String? {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 3_500
            connection.readTimeout = 6_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept-Encoding", "identity")
            for ((key, value) in headers) connection.setRequestProperty(key, value)
            if (connection.responseCode !in 200..299) null
            else connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun httpPostJson(url: String, body: String): String? {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 3_500
            connection.readTimeout = 7_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "okhttp/3.14.9")
            connection.setRequestProperty("Referer", "https://y.qq.com/")
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept-Encoding", "identity")
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body) }
            if (connection.responseCode !in 200..299) null
            else connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
