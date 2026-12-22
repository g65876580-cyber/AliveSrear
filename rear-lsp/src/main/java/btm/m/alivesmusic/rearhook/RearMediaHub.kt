// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import btm.m.auraplayer.AuraViewModel
import btm.m.auraplayer.RearHistory
import btm.m.auraplayer.data.Song
import btm.m.auraplayer.lyrics.LyricLine
import btm.m.auraplayer.lyrics.LyricParse
import btm.m.auraplayer.rearui.RearModuleConfig
import de.robv.android.xposed.XposedBridge
import java.io.File
import java.io.FileOutputStream

/**
 * Feeds the cloned rear UI from whatever media session is currently active.
 *
 * The back-screen-center process already holds MEDIA_CONTENT_CONTROL, so a null notification
 * listener component is enough to observe every player, not just AliveSmusic. Cover bytes and
 * lyrics come from the module process through RearDataClient because the host process has no
 * INTERNET permission.
 */
internal class RearMediaHub(
    private val context: Context,
    private val model: AuraViewModel,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionManager: MediaSessionManager? =
        context.getSystemService(MediaSessionManager::class.java)

    private var controller: MediaController? = null
    private var callback: MediaController.Callback? = null
    private var started = false
    private var lastPlaybackState: PlaybackState? = null
    private var currentSongKey: String? = null
    private var currentPackage: String = ""
    private var currentTitle: String = ""
    private var currentArtist: String = ""
    private var currentDuration: Long = 0L
    private var moduleConfig = RearModuleConfig()

    private val artworkFileCache = HashMap<String, String>()
    private val artworkPending = HashSet<String>()
    private val artworkFailures = HashSet<String>()
    private val lyricsCache = HashMap<String, List<LyricLine>>()
    private val lyricsPending = HashSet<String>()

    private val activeListener = MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
        select(sessions.orEmpty())
    }

    private val positionTicker = object : Runnable {
        override fun run() {
            updatePosition()
            mainHandler.postDelayed(this, 200L)
        }
    }

    fun start() {
        if (started) return
        started = true
        model.onPlayPause = { togglePlayback() }
        model.onNext = { controller?.transportControls?.skipToNext() }
        model.onPrevious = { controller?.transportControls?.skipToPrevious() }
        model.onSeek = { ms -> controller?.transportControls?.seekTo(ms) }
        model.onCyclePlaybackMode = { log("cyclePlaybackMode is not wired to the framework MediaController") }

        val manager = sessionManager
        if (manager == null) {
            log("MediaSessionManager unavailable")
        } else {
            runCatching {
                manager.addOnActiveSessionsChangedListener(activeListener, null)
            }.onFailure {
                log("addOnActiveSessionsChangedListener failed: ${it.message}")
            }
        }
        refresh()
        mainHandler.postDelayed(positionTicker, 200L)
    }

    private fun refresh() {
        val manager = sessionManager ?: return
        val sessions = runCatching { manager.getActiveSessions(null) }.getOrElse {
            log("getActiveSessions failed: ${it.stackTraceToString()}")
            emptyList()
        }
        select(sessions)
    }

    private fun select(sessions: List<MediaController>) {
        val playing = sessions.firstOrNull { controller ->
            controller.playbackState?.state == PlaybackState.STATE_PLAYING &&
                !controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
        }
        val next = playing ?: sessions.firstOrNull { controller ->
            val title = controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            !title.isNullOrBlank()
        } ?: sessions.firstOrNull { it.metadata != null } ?: sessions.firstOrNull()

        if (next?.sessionToken == controller?.sessionToken && next != null) {
            currentPackage = next.packageName
            lastPlaybackState = next.playbackState
            updateMetadata(next.metadata)
            updatePlaybackState(next)
            return
        }

        callback?.let { old -> controller?.unregisterCallback(old) }
        callback = null
        controller = next
        currentPackage = next?.packageName.orEmpty()
        if (next == null) {
            clear()
            return
        }

        val newCallback = object : MediaController.Callback() {
            override fun onMetadataChanged(metadata: MediaMetadata?) {
                if (controller?.sessionToken == next.sessionToken) updateMetadata(metadata)
            }

            override fun onPlaybackStateChanged(state: PlaybackState?) {
                if (controller?.sessionToken == next.sessionToken) {
                    lastPlaybackState = state
                    updatePlaybackState(next)
                }
            }

            override fun onSessionDestroyed() {
                if (controller?.sessionToken == next.sessionToken) {
                    controller?.unregisterCallback(this)
                    controller = null
                    callback = null
                    clear()
                    refresh()
                }
            }
        }
        callback = newCallback
        next.registerCallback(newCallback, mainHandler)
        lastPlaybackState = next.playbackState
        updateMetadata(next.metadata)
        updatePlaybackState(next)
        log("selected session ${next.packageName}")
    }

    private fun updateMetadata(metadata: MediaMetadata?) {
        if (metadata == null) return
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        if (title.isBlank()) return
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val mediaId = metadata.getString(MediaMetadata.METADATA_KEY_MEDIA_ID) ?: ""
        val songKey = "$mediaId|$title|$artist|$album"
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        currentTitle = title
        currentArtist = artist
        currentDuration = duration
        val bitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: metadata.description?.iconBitmap
        val rawArtwork = extractArtworkUri(metadata)
        val artworkNow = when {
            bitmap != null -> saveBitmap(songKey, bitmap)
            rawArtwork.isNotBlank() -> artworkFileCache[rawArtwork] ?: rawArtwork
            else -> ""
        }
        val song = Song(
            id = songKey.hashCode().toLong(),
            title = title,
            artist = artist,
            artwork = artworkNow,
        )
        val songChanged = currentSongKey != songKey
        currentSongKey = songKey
        model.current = song
        if (duration > 0L) model.duration = duration

        if (songChanged) {
            log("track '$title' / '$artist' keys=${metadata.keySet()}")
            model.history = RearHistory(model.history.revision + 1)
            model.lyrics = emptyList()
            model.lyricsLoading = false
            requestAutoLyricsForCurrent()
        }

        if (bitmap == null && rawArtwork.isNotBlank() &&
            artworkFileCache[rawArtwork] == null &&
            !rawArtwork.startsWith("file:", ignoreCase = true)
        ) {
            requestArtwork(songKey, rawArtwork)
        }
    }

    fun updateModuleConfig(config: RearModuleConfig) {
        val old = moduleConfig
        moduleConfig = config
        val filterChanged = old.autoSearchOnlySelected != config.autoSearchOnlySelected ||
            old.autoSearchApps != config.autoSearchApps
        if (!filterChanged) return
        model.lyrics = emptyList()
        model.lyricsLoading = false
        log("auto search apps changed (${config.autoSearchApps.size} selected, only=${config.autoSearchOnlySelected})")
        requestAutoLyricsForCurrent()
    }

    private fun requestAutoLyricsForCurrent() {
        val key = currentSongKey ?: return
        if (currentTitle.isBlank()) return
        if (moduleConfig.autoSearchOnlySelected && !moduleConfig.autoSearchApps.contains(currentPackage)) {
            model.lyrics = emptyList()
            model.lyricsLoading = false
            log("auto lyrics skipped for $currentPackage (not in selected apps)")
            return
        }
        val cached = lyricsCache[key]
        if (cached != null) {
            model.lyrics = cached
            model.lyricsLoading = false
            return
        }
        model.lyricsLoading = true
        requestLyrics(key, currentTitle, currentArtist, currentDuration)
    }

    private fun extractArtworkUri(metadata: MediaMetadata): String {
        val standard = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
        val custom = metadata.getString("artwork")
        val description = metadata.description
        val fromDescription = description?.iconUri?.toString()
            ?: description?.extras?.getString("artwork")
        return listOf(standard, custom, fromDescription)
            .firstOrNull { !it.isNullOrBlank() }
            ?: ""
    }

    private fun saveBitmap(songKey: String, bitmap: Bitmap): String {
        val file = File(context.cacheDir, "rear_art_${songKey.hashCode()}.jpg")
        return runCatching {
            FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
            Uri.fromFile(file).toString()
        }.onFailure { log("save artwork failed: ${it.stackTraceToString()}") }.getOrDefault("")
    }

    private fun requestArtwork(songKey: String, rawUri: String) {
        if (artworkPending.contains(rawUri) || artworkFailures.contains(rawUri)) return
        artworkFileCache[rawUri]?.let { cached ->
            applyArtwork(songKey, cached)
            return
        }
        artworkPending.add(rawUri)
        RearDataClient.fetchArtwork(context, rawUri) { reply ->
            artworkPending.remove(rawUri)
            val bytes = reply.bytes
            if (bytes == null || bytes.isEmpty()) {
                artworkFailures.add(rawUri)
                log("artwork provider failed for ${rawUri.take(100)}: ${reply.error}")
                return@fetchArtwork
            }
            val file = File(context.cacheDir, "rear_art_${rawUri.hashCode()}.img")
            val saved = runCatching {
                FileOutputStream(file).use { it.write(bytes) }
                Uri.fromFile(file).toString()
            }.onFailure { log("write artwork failed: ${it.stackTraceToString()}") }.getOrDefault("")
            if (saved.isNotBlank()) {
                artworkFileCache[rawUri] = saved
                applyArtwork(songKey, saved)
                log("artwork resolved (${bytes.size} bytes)")
            }
        }
    }

    private fun applyArtwork(songKey: String, artwork: String) {
        if (currentSongKey != songKey) return
        val song = model.current ?: return
        model.current = song.copy(artwork = artwork)
    }

    private fun requestLyrics(songKey: String, title: String, artist: String, durationMs: Long) {
        if (lyricsPending.contains(songKey)) return
        lyricsPending.add(songKey)
        RearDataClient.fetchLyrics(context, title, artist, durationMs) { reply ->
            lyricsPending.remove(songKey)
            if (moduleConfig.autoSearchOnlySelected && !moduleConfig.autoSearchApps.contains(currentPackage)) {
                if (currentSongKey == songKey) model.lyricsLoading = false
                return@fetchLyrics
            }
            val lrc = reply.lrc
            if (lrc.isNullOrBlank()) {
                log("lyrics not found for '$title' / '$artist': ${reply.error}")
                if (currentSongKey == songKey) model.lyricsLoading = false
                return@fetchLyrics
            }
            val parsed = runCatching {
                LyricParse.parse(lrc, reply.translation, reply.roma)
            }.onFailure { log("lyrics parse failed: ${it.stackTraceToString()}") }.getOrNull().orEmpty()
            if (parsed.isNotEmpty()) {
                lyricsCache[songKey] = parsed
                val wordLines = parsed.count { it.hasWordTiming() }
                log("lyrics loaded (${parsed.size} lines, $wordLines word-timed, ${reply.source})")
            } else {
                log("lyrics parse returned no lines (${reply.source})")
            }
            if (currentSongKey == songKey) {
                model.lyrics = parsed
                model.lyricsLoading = false
            }
        }
    }

    private fun updatePlaybackState(controller: MediaController) {
        val state = controller.playbackState ?: return
        lastPlaybackState = state
        model.playing = state.state == PlaybackState.STATE_PLAYING
        model.playbackRequested = state.state == PlaybackState.STATE_PLAYING ||
            state.state == PlaybackState.STATE_BUFFERING ||
            state.state == PlaybackState.STATE_CONNECTING
        updatePosition()
    }

    private fun updatePosition() {
        val state = lastPlaybackState ?: controller?.playbackState ?: return
        var position = state.position
        if (state.state == PlaybackState.STATE_PLAYING) {
            position += (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
        }
        if (position < 0) position = 0
        model.position = position
    }

    private fun togglePlayback() {
        val current = controller ?: return
        val state = current.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) {
            current.transportControls.pause()
        } else {
            current.transportControls.play()
        }
    }

    private fun clear() {
        lastPlaybackState = null
        currentSongKey = null
        currentPackage = ""
        currentTitle = ""
        currentArtist = ""
        currentDuration = 0L
        model.current = null
        model.playing = false
        model.playbackRequested = false
        model.position = 0L
        model.duration = 0L
        model.lyrics = emptyList()
        model.lyricsLoading = false
    }

    private fun log(message: String) {
        Log.i(TAG, message)
        XposedBridge.log("$TAG $message")
    }

    companion object {
        private const val TAG = "[AliveSmusicRear]"
    }
}
