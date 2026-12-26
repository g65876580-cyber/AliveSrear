// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.graphics.RectF
import android.util.Log
import android.view.MotionEvent
import java.util.concurrent.ConcurrentHashMap

/**
 * Lets the back-screen host view claim touches for our own gestures before the system
 * card-switch/camera gesture manager sees them.
 *
 * Lyrics mode claims only the central lyric text area (excluding screen edges and the bottom
 * system gesture area). Control mode claims only registered horizontal controls (title swipe,
 * progress and volume sliders), so vertical swipes elsewhere still switch system cards.
 */
object RearGestureGate {
    @Volatile
    private var lyricsRegion: RectF? = null

    @Volatile
    private var hostVisible: Boolean = true

    @Volatile
    private var lyricsModeActive: Boolean = false

    @Volatile
    private var controlModeActive: Boolean = false

    @Volatile
    private var doubleTapSleepGeneration: Long = 0L

    private val horizontalRegions = ConcurrentHashMap<Any, RectF>()
    private var claimed = false

    @Synchronized
    fun isLyricsPageActiveForSystemOverlay(): Boolean = hostVisible && lyricsModeActive

    @Synchronized
    fun setHostVisible(visible: Boolean) {
        hostVisible = visible
        if (!visible) claimed = false
    }

    @Synchronized
    fun setPageFlags(lyricsActive: Boolean, controlActive: Boolean) {
        if (lyricsModeActive != lyricsActive || controlModeActive != controlActive) {
            Log.i("[AliveSmusicRear]", "gesturePage lyrics=$lyricsActive control=$controlActive")
        }
        lyricsModeActive = lyricsActive
        controlModeActive = controlActive
    }

    @Synchronized
    fun setLyricsRegion(rect: RectF?) {
        lyricsRegion = rect?.takeIf { it.right > it.left && it.bottom > it.top }
        if (lyricsRegion == null) claimed = false
    }

    @Synchronized
    fun clearLyricsRegion() {
        lyricsRegion = null
        claimed = false
    }

    fun setHorizontalRegion(key: Any, rect: RectF?) {
        if (rect != null && rect.right > rect.left && rect.bottom > rect.top) {
            val previous = horizontalRegions.put(key, rect)
            if (previous == null) {
                Log.i("[AliveSmusicRear]", "horizontalRegion registered $rect")
            }
        } else {
            horizontalRegions.remove(key)
        }
    }

    fun clearHorizontalRegion(key: Any) {
        horizontalRegions.remove(key)
    }

    /** Called by the host when a rear-screen double-tap-to-sleep is recognized. */
    @Synchronized
    fun notifyDoubleTapSleep() {
        doubleTapSleepGeneration++
    }

    fun currentDoubleTapSleepGeneration(): Long = doubleTapSleepGeneration

    @Synchronized
    fun reset() {
        lyricsModeActive = false
        controlModeActive = false
        lyricsRegion = null
        horizontalRegions.clear()
        claimed = false
    }

    @Synchronized
    fun shouldSuppressSystemGesture(event: MotionEvent): Boolean {
        if (!hostVisible || (!lyricsModeActive && !controlModeActive)) {
            claimed = false
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val x = event.rawX
                val y = event.rawY
                claimed = when {
                    lyricsModeActive ->
                        lyricsRegion?.contains(x, y) == true ||
                            horizontalRegions.values.any { it.contains(x, y) }
                    controlModeActive ->
                        horizontalRegions.values.any { it.contains(x, y) }
                    else -> false
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val result = claimed
                claimed = false
                return result
            }
            MotionEvent.ACTION_MOVE -> {
                if (!claimed) return false
            }
        }
        return claimed
    }
}
