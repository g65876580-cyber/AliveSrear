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
import btm.m.auraplayer.rearui.RearLivePreviewCodec
import btm.m.auraplayer.rearui.RearLivePreviewSnapshot
import btm.m.auraplayer.rearui.RearLyricSource
import btm.m.auraplayer.rearui.RearModuleConfig
import de.robv.android.xposed.XposedBridge
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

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
    private val onPackageChanged: (String) -> Unit = {},
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionManager: MediaSessionManager? =
        context.getSystemService(MediaSessionManager::class.java)

    private var controller: MediaController? = null
    private var callback: MediaController.Callback? = null
    private var started = false
    private var hostActive = false
    private var tickerRunning = false
    private var lastPlaybackState: PlaybackState? = null
    private var currentSongKey: String? = null
    private var currentPackage: String = ""
    private var currentTitle: String = ""
    private var currentArtist: String = ""
    private var currentDuration: Long = 0L
    private var moduleConfig = RearModuleConfig()
    private var lastPreviewPublishAt = 0L
    private var previewPublishScheduled = false
    private val previewPublishRunnable = Runnable {
        previewPublishScheduled = false
        publishLivePreviewNow()
    }

    private val artworkFileCache = object : LinkedHashMap<String, String>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > ARTWORK_CACHE_MAX
    }
    private val artworkPending = HashSet<String>()
    private val artworkFailures = LinkedHashSet<String>()
    private val lyricsCache = object : LinkedHashMap<String, List<LyricLine>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<LyricLine>>?): Boolean =
            size > LYRICS_CACHE_MAX
    }
    private val rawLyricsCache = object : LinkedHashMap<String, RawLyrics>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, RawLyrics>?): Boolean =
            size > LYRICS_CACHE_MAX
    }
    private var currentRawLyrics: RawLyrics? = null
    private var lyricRequestGeneration = 0L
    private var lyricWaiting = false
    private var lyricRequestStartedAt = 0L
    private var lyricNextRetryAt = 0L
    private var lyricRetryAttempts = 0

    private data class RawLyrics(
        val lrc: String,
        val translation: String?,
        val roma: String?,
    )

    private val activeListener = MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
        select(sessions.orEmpty())
    }

    private val positionTicker = object : Runnable {
        override fun run() {
            if (!tickerRunning) return
            updatePosition()
            maybeRetryLyrics()
            val playing = model.playing || model.playbackRequested
            val retrying = lyricWaiting || lyricRetryAttempts > 0
            if (!playing && !retrying) {
                tickerRunning = false
                return
            }
            mainHandler.postDelayed(this, if (playing) 200L else 500L)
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
        pruneArtworkFiles()
        syncTicker()
    }

    private fun shouldTick(): Boolean = started && hostActive &&
        (model.playing || model.playbackRequested || lyricWaiting || lyricRetryAttempts > 0)

    private fun syncTicker() {
        if (shouldTick()) {
            if (!tickerRunning) {
                tickerRunning = true
                mainHandler.removeCallbacks(positionTicker)
                mainHandler.postDelayed(positionTicker, 200L)
            }
        } else {
            tickerRunning = false
            mainHandler.removeCallbacks(positionTicker)
        }
    }

    /**
     * Stop the media ticker while no rear UI host is mounted, and keep it idle while playback
     * is paused unless a lyric request/retry still needs to be watched. The host process is a
     * long-lived system process, so idle wakeups are a continuous cost.
     */
    fun setHostActive(active: Boolean) {
        hostActive = active
        syncTicker()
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
        val playable = sessions.filter { controller ->
            !controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
        }
        val playing = playable.filter { controller ->
            controller.playbackState?.state == PlaybackState.STATE_PLAYING
        }
        // If several players are active at once, a blacklisted player must not hide a
        // non-blacklisted player's card. Prefer a playing non-blacklisted session.
        val next = playing.firstOrNull { it.packageName !in moduleConfig.blacklistApps }
            ?: playing.firstOrNull()
            ?: playable.firstOrNull()
            ?: sessions.firstOrNull { it.metadata != null }
            ?: sessions.firstOrNull()

        if (next?.sessionToken == controller?.sessionToken && next != null) {
            setCurrentPackage(next.packageName)
            lastPlaybackState = next.playbackState
            updateMetadata(next.metadata)
            updatePlaybackState(next)
            syncTicker()
            return
        }

        callback?.let { old -> controller?.unregisterCallback(old) }
        callback = null
        controller = next
        setCurrentPackage(next?.packageName.orEmpty())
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
        syncTicker()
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
        val rawArtworkIsRemote = rawArtwork.startsWith("http://", ignoreCase = true) ||
            rawArtwork.startsWith("https://", ignoreCase = true)
        val sameSong = currentSongKey == songKey
        val previousArtwork = if (sameSong) model.current?.artwork.orEmpty() else ""
        val cachedArtwork = artworkFileCache[rawArtwork]
        val artworkNow = when {
            bitmap != null -> saveBitmap(songKey, bitmap)
            rawArtwork.isNotBlank() && !rawArtworkIsRemote -> cachedArtwork ?: rawArtwork
            rawArtwork.isNotBlank() -> cachedArtwork ?: previousArtwork
            else -> previousArtwork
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
            resetLyricRetryState()
            model.history = RearHistory(model.history.revision + 1)
            model.lyrics = emptyList()
            model.lyricsLoading = false
            currentRawLyrics = null
            requestAutoLyricsForCurrent()
        }

        if (bitmap == null && rawArtwork.isNotBlank() &&
            artworkFileCache[rawArtwork] == null &&
            !rawArtwork.startsWith("file:", ignoreCase = true)
        ) {
            requestArtwork(songKey, rawArtwork)
        }
        publishLivePreview(force = true)
        syncTicker()
    }

    private fun buildPlainLrc(lines: List<LyricLine>): String {
        if (lines.isEmpty()) return ""
        return lines.joinToString("\n") { line ->
            val total = (line.start.coerceAtLeast(0) / 1000L)
            val mm = total / 60L
            val ss = total % 60L
            String.format(java.util.Locale.ROOT, "[%02d:%02d.00]%s", mm, ss, line.text)
        }
    }

    /**
     * Mirrors the real player state into the settings-page preview. Periodic playback ticks are
     * coalesced to at most two updates per second; structural changes (song, lyrics, artwork,
     * config) publish immediately.
     */
    private fun publishLivePreview(force: Boolean = false) {
        if (!force) {
            val now = SystemClock.elapsedRealtime()
            val elapsed = now - lastPreviewPublishAt
            if (elapsed < PREVIEW_PUBLISH_INTERVAL_MS) {
                if (!previewPublishScheduled) {
                    previewPublishScheduled = true
                    mainHandler.postDelayed(
                        previewPublishRunnable,
                        (PREVIEW_PUBLISH_INTERVAL_MS - elapsed).coerceAtLeast(0L),
                    )
                }
                return
            }
        }
        mainHandler.removeCallbacks(previewPublishRunnable)
        previewPublishScheduled = false
        publishLivePreviewNow()
    }

    private fun publishLivePreviewNow() {
        val song = model.current
        val raw = currentRawLyrics
        val snapshot = RearLivePreviewSnapshot(
            title = song?.title.orEmpty(),
            artist = song?.artist.orEmpty(),
            durationMs = model.duration,
            positionMs = model.position,
            playing = model.playing,
            anchorElapsedMs = SystemClock.elapsedRealtime(),
            artworkKey = song?.artwork.orEmpty(),
            lyricsLrc = raw?.lrc.orEmpty().ifBlank { buildPlainLrc(model.lyrics) },
            lyricsTranslation = raw?.translation.orEmpty(),
            lyricsRoma = raw?.roma.orEmpty(),
            packageName = currentPackage,
            lyricsLoading = model.lyricsLoading,
        )
        RearDataClient.publishLivePreview(
            context = context,
            snapshotJson = RearLivePreviewCodec.encode(snapshot),
            artworkSourceUri = song?.artwork.orEmpty(),
        )
        lastPreviewPublishAt = SystemClock.elapsedRealtime()
    }

    private fun resetLyricRetryState() {
        lyricRequestGeneration++
        lyricWaiting = false
        lyricRequestStartedAt = 0L
        lyricNextRetryAt = 0L
        lyricRetryAttempts = 0
    }

    private fun lyricRetryDelayMs(attempt: Int): Long = when (attempt) {
        1 -> 2_000L
        2 -> 5_000L
        3 -> 15_000L
        else -> 30_000L
    }

    private fun scheduleLyricRetry(songKey: String) {
        if (currentSongKey != songKey) return
        lyricWaiting = false
        if (lyricRetryAttempts >= LYRIC_MAX_RETRIES) {
            lyricNextRetryAt = Long.MAX_VALUE
            log("lyrics retries exhausted for '$currentTitle'")
            syncTicker()
            return
        }
        lyricRetryAttempts++
        val delay = lyricRetryDelayMs(lyricRetryAttempts)
        lyricNextRetryAt = SystemClock.elapsedRealtime() + delay
        log("lyrics retry $lyricRetryAttempts/$LYRIC_MAX_RETRIES in ${delay}ms for '$currentTitle'")
        syncTicker()
    }

    /**
     * Runs from the 200ms media ticker. It detects a provider call that never came back (the
     * old single-thread executor could stay blocked forever behind such a call), invalidates
     * that generation, and re-requests the current song with short backoff.
     */
    private fun maybeRetryLyrics() {
        val songKey = currentSongKey ?: return
        if (currentTitle.isBlank()) return
        if (model.lyrics.isNotEmpty()) return
        if (moduleConfig.autoSearchOnlySelected &&
            !moduleConfig.autoSearchApps.contains(currentPackage)
        ) return
        val now = SystemClock.elapsedRealtime()
        if (lyricWaiting) {
            if (now - lyricRequestStartedAt < LYRIC_REQUEST_TIMEOUT_MS) return
            lyricWaiting = false
            lyricRequestGeneration++
            model.lyricsLoading = false
            log("lyrics request timed out for '$currentTitle'")
            scheduleLyricRetry(songKey)
            return
        }
        if (model.lyricsLoading) return
        if (now < lyricNextRetryAt || lyricRetryAttempts >= LYRIC_MAX_RETRIES) return
        model.lyricsLoading = true
        requestAutoLyricsForCurrent()
    }

    fun updateModuleConfig(config: RearModuleConfig) {
        val old = moduleConfig
        moduleConfig = config
        val filterChanged = old.autoSearchOnlySelected != config.autoSearchOnlySelected ||
            old.autoSearchApps != config.autoSearchApps
        val sourceChanged = old.lyricSource != config.lyricSource
        val retryRequested = old.lyricSearchRevision != config.lyricSearchRevision
        val blacklistChanged = old.blacklistApps != config.blacklistApps
        if (blacklistChanged) {
            refresh()
        }
        if (!filterChanged && !sourceChanged && !retryRequested) return
        resetLyricRetryState()
        if (sourceChanged || retryRequested) {
            lyricsCache.clear()
            rawLyricsCache.clear()
            currentRawLyrics = null
            model.lyrics = emptyList()
            model.lyricsLoading = false
            log(
                "lyric source/retry changed (${config.lyricSource}, " +
                    "rev=${config.lyricSearchRevision})",
            )
            requestAutoLyricsForCurrent(force = true)
            publishLivePreview(force = true)
            return
        }
        model.lyrics = emptyList()
        model.lyricsLoading = false
        currentRawLyrics = null
        log("auto search apps changed (${config.autoSearchApps.size} selected, only=${config.autoSearchOnlySelected})")
        requestAutoLyricsForCurrent()
        publishLivePreview(force = true)
    }

    private fun requestAutoLyricsForCurrent(force: Boolean = false) {
        val key = currentSongKey ?: return
        if (currentTitle.isBlank()) return
        if (moduleConfig.autoSearchOnlySelected && !moduleConfig.autoSearchApps.contains(currentPackage)) {
            model.lyrics = emptyList()
            model.lyricsLoading = false
            currentRawLyrics = null
            resetLyricRetryState()
            log("auto lyrics skipped for $currentPackage (not in selected apps)")
            publishLivePreview(force = true)
            return
        }
        if (!force) {
            val cached = lyricsCache[key]
            if (cached != null) {
                resetLyricRetryState()
                model.lyrics = cached
                model.lyricsLoading = false
                currentRawLyrics = rawLyricsCache[key]
                publishLivePreview(force = true)
                return
            }
        }
        model.lyricsLoading = true
        requestLyrics(key, currentTitle, currentArtist, currentDuration, force)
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

    /** Keep the cache directory bounded; the LRU map alone never removed old cover files. */
    private fun pruneArtworkFiles(keep: String? = null) {
        val dir = context.cacheDir
        val files = dir.listFiles { file -> file.isFile && file.name.startsWith("rear_art_") }
            ?: return
        if (files.size <= ARTWORK_FILE_MAX) return
        val keepUris = setOfNotNull(
            keep,
            model.current?.artwork,
        )
        val excess = files.size - ARTWORK_FILE_MAX
        files.sortedBy { it.lastModified() }
            .asSequence()
            .map { file -> file to Uri.fromFile(file).toString() }
            .filterNot { (_, uri) -> uri in keepUris }
            .take(excess)
            .forEach { (file, uri) ->
                runCatching { file.delete() }
                artworkFileCache.entries.removeAll { it.value == uri }
            }
    }

    private fun saveBitmap(songKey: String, bitmap: Bitmap): String {
        return runCatching {
            val bytes = ByteArrayOutputStream().use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)) return@runCatching ""
                out.toByteArray()
            }
            // QQ Music may publish a placeholder bitmap first and the real cover in a later
            // metadata update. A content-addressed filename changes the URI when the image
            // changes, so Coil does not keep serving the cached placeholder or half image.
            val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
                .take(8)
                .joinToString("") { "%02x".format(it) }
            val file = File(context.cacheDir, "rear_art_${songKey.hashCode()}_$hash.jpg")
            if (!file.exists() || file.length() != bytes.size.toLong()) {
                file.writeBytes(bytes)
            }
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
                if (artworkFailures.size >= ARTWORK_FAILURE_MAX) {
                    artworkFailures.remove(artworkFailures.first())
                }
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
        publishLivePreview(force = true)
    }

    private fun requestLyrics(
        songKey: String,
        title: String,
        artist: String,
        durationMs: Long,
        force: Boolean = false,
    ) {
        val generation = ++lyricRequestGeneration
        lyricWaiting = true
        lyricRequestStartedAt = SystemClock.elapsedRealtime()
        syncTicker()
        RearDataClient.fetchLyrics(
            context = context,
            title = title,
            artist = artist,
            durationMs = durationMs,
            source = moduleConfig.lyricSource.name,
            preferFirst = if (moduleConfig.lyricSource == RearLyricSource.AUTO) {
                preferredLyricSourceForPackage(currentPackage)?.name.orEmpty()
            } else {
                ""
            },
            bypassCache = force,
        ) { reply ->
            if (generation != lyricRequestGeneration) return@fetchLyrics
            lyricWaiting = false
            if (moduleConfig.autoSearchOnlySelected && !moduleConfig.autoSearchApps.contains(currentPackage)) {
                if (currentSongKey == songKey) model.lyricsLoading = false
                return@fetchLyrics
            }
            val lrc = reply.lrc
            if (lrc.isNullOrBlank()) {
                log("lyrics not found for '$title' / '$artist': ${reply.error}")
                if (currentSongKey == songKey) {
                    model.lyricsLoading = false
                    currentRawLyrics = null
                    RearDataClient.reportLyricStatus(
                        context, title, artist, null, 0, 0, false,
                        reply.error ?: "未找到歌词",
                    )
                    publishLivePreview(force = true)
                    scheduleLyricRetry(songKey)
                }
                return@fetchLyrics
            }
            val parsed = runCatching {
                LyricParse.parse(lrc, reply.translation, reply.roma)
            }.onFailure { log("lyrics parse failed: ${it.stackTraceToString()}") }.getOrNull().orEmpty()
            if (parsed.isNotEmpty()) {
                lyricsCache[songKey] = parsed
                rawLyricsCache[songKey] = RawLyrics(lrc, reply.translation, reply.roma)
                val wordLines = parsed.count { it.hasWordTiming() }
                log(
                    "lyrics loaded (${parsed.size} lines, $wordLines word-timed, " +
                        "${reply.source}${if (reply.cached) ", cached" else ""})",
                )
                if (currentSongKey == songKey) {
                    currentRawLyrics = rawLyricsCache[songKey]
                    RearDataClient.reportLyricStatus(
                        context, title, artist, reply.source, wordLines, parsed.size, reply.cached,
                    )
                }
            } else {
                log("lyrics parse returned no lines (${reply.source})")
                if (currentSongKey == songKey) {
                    currentRawLyrics = null
                    RearDataClient.reportLyricStatus(
                        context, title, artist, null, 0, 0, false, "歌词解析失败",
                    )
                    scheduleLyricRetry(songKey)
                }
            }
            if (currentSongKey == songKey) {
                model.lyrics = parsed
                model.lyricsLoading = false
                if (parsed.isNotEmpty()) {
                    lyricRetryAttempts = 0
                    lyricNextRetryAt = 0L
                }
                publishLivePreview(force = true)
                syncTicker()
            }
        }
    }

    private fun updatePlaybackState(controller: MediaController) {
        val state = controller.playbackState ?: return
        lastPlaybackState = state
        val wasPlaying = model.playing
        model.playing = state.state == PlaybackState.STATE_PLAYING
        model.playbackRequested = state.state == PlaybackState.STATE_PLAYING ||
            state.state == PlaybackState.STATE_BUFFERING ||
            state.state == PlaybackState.STATE_CONNECTING
        updatePosition()
        if (model.playing && !wasPlaying && currentSongKey != null && model.lyrics.isEmpty()) {
            // A transport pause/resume is a cheap, natural retry point for a previously failed
            // (or stalled) lyric lookup without hammering the providers while paused.
            lyricRetryAttempts = 0
            if (!lyricWaiting) lyricNextRetryAt = SystemClock.elapsedRealtime()
        }
        publishLivePreview()
        syncTicker()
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
        resetLyricRetryState()
        currentRawLyrics = null
        rawLyricsCache.clear()
        lastPlaybackState = null
        currentSongKey = null
        setCurrentPackage("")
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
        publishLivePreview(force = true)
        syncTicker()
    }

    private fun preferredLyricSourceForPackage(pkg: String): RearLyricSource? = when {
        pkg.contains("qqmusic", ignoreCase = true) -> RearLyricSource.QQ
        pkg.contains("cloudmusic", ignoreCase = true) ||
            pkg.contains("netease", ignoreCase = true) -> RearLyricSource.NETEASE
        else -> null
    }

    private fun setCurrentPackage(pkg: String) {
        if (currentPackage == pkg) return
        currentPackage = pkg
        onPackageChanged(pkg)
    }

    private fun log(message: String) {
        Log.i(TAG, message)
        XposedBridge.log("$TAG $message")
    }

    companion object {
        private const val TAG = "[AliveSmusicRear]"
        private const val LYRIC_REQUEST_TIMEOUT_MS = 45_000L
        private const val LYRIC_MAX_RETRIES = 5
        private const val PREVIEW_PUBLISH_INTERVAL_MS = 500L
        private const val ARTWORK_CACHE_MAX = 48
        private const val ARTWORK_FILE_MAX = 64
        private const val ARTWORK_FAILURE_MAX = 64
        private const val LYRICS_CACHE_MAX = 32
    }
}
