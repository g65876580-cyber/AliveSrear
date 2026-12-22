// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import btm.m.auraplayer.data.Song
import btm.m.auraplayer.lyrics.LyricLine

internal const val HEARTBEAT_PLAYBACK_MODE = 3
internal const val ROAMING_PLAYBACK_MODE = 4

data class RearHistory(val revision: Int = 0)

/**
 * The single state object the cloned rear-screen UI reads.
 *
 * In the module this object is filled from the active MediaSession; the class name and members
 * mirror the subset of AliveSmusic's AuraViewModel used by RearPlayerScreen.
 */
class AuraViewModel {
    var current by mutableStateOf<Song?>(null)
    var duration by mutableLongStateOf(0L)
    var position by mutableLongStateOf(0L)
    var playing by mutableStateOf(false)
    var playbackRequested by mutableStateOf(false)
    var lyrics by mutableStateOf<List<LyricLine>>(emptyList())
    var lyricsLoading by mutableStateOf(false)
    var playbackMode by mutableIntStateOf(0)
    var history by mutableStateOf(RearHistory())

    var onPlayPause: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onSeek: ((Long) -> Unit)? = null
    var onCyclePlaybackMode: (() -> Unit)? = null

    fun isFavorite(song: Song): Boolean = false

    fun toggleFavorite(song: Song) = Unit

    fun seekTo(value: Long) {
        position = value
        onSeek?.invoke(value)
    }

    fun next() {
        onNext?.invoke()
    }

    fun previous() {
        onPrevious?.invoke()
    }

    fun togglePlayback() {
        onPlayPause?.invoke()
    }

    fun cyclePlaybackMode() {
        onCyclePlaybackMode?.invoke()
    }
}
