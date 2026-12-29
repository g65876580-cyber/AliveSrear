// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui.player

import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sign

/** Drag state for the playback-control title row's swipe-to-switch gesture. */
@Stable
internal class TrackSwipeState(
    val thresholdPx: Float,
    val maxOffsetPx: Float,
    val verticalThresholdPx: Float,
    val verticalMaxOffsetPx: Float,
) {
    var offsetX by mutableFloatStateOf(0f)
        internal set

    var offsetY by mutableFloatStateOf(0f)
        internal set

    /** Unresisted vertical finger distance, used for the critical-point haptic/commit. */
    var rawOffsetY by mutableFloatStateOf(0f)
        internal set

    var dragging by mutableStateOf(false)
        internal set

    /** A vertical drag has claimed this gesture; hide the horizontal hint and skip track switching. */
    var verticalLocked by mutableStateOf(false)
        internal set

    /** True when the gesture actually committed a track switch; controls hint exit direction. */
    var hintExitForward by mutableStateOf(false)
        internal set

    /** Release velocity of the horizontal drag in px/s, used for spring handoff. */
    var releaseVelocityX by mutableFloatStateOf(0f)
        internal set

    /** Hide the horizontal hint (animated) as soon as a vertical gesture begins. */
    var hintSuppressed by mutableStateOf(false)
        internal set

    /** Any vertical movement in this gesture (used to disable horizontal-only blur). */
    var verticalActive by mutableStateOf(false)
        internal set

    internal var releaseTick by mutableIntStateOf(0)

    val progress: Float
        get() = (abs(offsetX) / thresholdPx).coerceIn(0f, 1f)

    /** Upward drag progress: 1 means the title has been dragged past the lyrics threshold. */
    val verticalProgress: Float
        get() = (-offsetY / verticalThresholdPx).coerceIn(0f, 1f)

    /** Downward drag progress on the lyrics page: 1 means past the return-to-control threshold. */
    val verticalDownProgress: Float
        get() = (offsetY / verticalThresholdPx).coerceIn(0f, 1f)

    /** 1 = dragging left (next track), -1 = dragging right (previous track), 0 = neutral. */
    val direction: Int
        get() = when {
            offsetX < -thresholdPx * 0.12f -> 1
            offsetX > thresholdPx * 0.12f -> -1
            else -> 0
        }

    val pastThreshold: Boolean
        get() = abs(offsetX) >= thresholdPx

    val pastVerticalThreshold: Boolean
        get() = rawOffsetY <= -verticalThresholdPx

    val pastVerticalDownThreshold: Boolean
        get() = rawOffsetY >= verticalThresholdPx

    internal fun resisted(rawDelta: Float): Float {
        val magnitude = abs(rawDelta)
        val resisted = if (magnitude <= thresholdPx) {
            magnitude
        } else {
            thresholdPx + (magnitude - thresholdPx) * 0.35f
        }
        return resisted.coerceAtMost(maxOffsetPx) * sign(rawDelta)
    }

    internal fun resistedVertical(rawDelta: Float): Float {
        // No pre-limit damping: the title follows 1:1 until the target. Overscroll beyond the
        // target is damped separately in RearPlayerScreen.
        return rawDelta
    }
}

@Composable
internal fun rememberTrackSwipeState(): TrackSwipeState {
    val density = LocalDensity.current
    return remember(density) {
        TrackSwipeState(
            thresholdPx = with(density) { 36.dp.toPx() },
            maxOffsetPx = with(density) { 96.dp.toPx() },
            verticalThresholdPx = with(density) { 44.dp.toPx() },
            verticalMaxOffsetPx = with(density) { 128.dp.toPx() },
        )
    }
}

@Composable
internal fun Modifier.playerTrackSwipe(
    enabled: Boolean,
    state: TrackSwipeState,
    lyricsMode: Boolean,
    next: () -> Unit,
    previous: () -> Unit,
    onVerticalDragStart: (up: Boolean) -> Unit,
    onVerticalDragProgress: (up: Boolean, progress: Float) -> Unit,
    onVerticalDragEnd: (up: Boolean, commit: Boolean) -> Unit,
): Modifier {
    val onNext by rememberUpdatedState(next)
    val onPrevious by rememberUpdatedState(previous)
    val onVerticalStart by rememberUpdatedState(onVerticalDragStart)
    val onVerticalProgress by rememberUpdatedState(onVerticalDragProgress)
    val onVerticalEnd by rememberUpdatedState(onVerticalDragEnd)
    val claimModifier = if (enabled) {
        Modifier.claimHorizontalSystemGesture(state)
    } else {
        Modifier
    }
    return claimModifier.pointerInput(enabled, state, lyricsMode) {
        if (!enabled) return@pointerInput
        var rawX = 0f
        var rawY = 0f
        var verticalDragStarted = false
        var verticalUp = false
        var dragStartMs = 0L
        var lastDragMs = 0L
        var lastPointerX = 0f
        var lastPointerTimeMs = 0L
        var lastVelocityX = 0f
        detectDragGestures(
            onDragStart = { start ->
                rawX = state.offsetX
                rawY = state.offsetY
                state.rawOffsetY = 0f
                verticalDragStarted = false
                state.verticalLocked = false
                state.hintExitForward = false
                state.hintSuppressed = false
                state.verticalActive = false
                verticalUp = false
                state.offsetY = 0f
                state.releaseVelocityX = 0f
                dragStartMs = SystemClock.uptimeMillis()
                lastDragMs = dragStartMs
                lastPointerX = start.x
                lastPointerTimeMs = dragStartMs
                lastVelocityX = 0f
                state.dragging = true
                Log.i("[AliveSmusicRear]", "trackSwipe start offsetX=${state.offsetX} offsetY=${state.offsetY}")
            },
            onDragCancel = {
                if (verticalDragStarted) {
                    onVerticalEnd(verticalUp, false)
                    verticalDragStarted = false
                }
                state.verticalLocked = false
                state.rawOffsetY = 0f
                state.offsetY = 0f
                state.releaseVelocityX = 0f
                state.dragging = false
                state.releaseTick++
            },
            onDragEnd = {
                val finalX = state.offsetX
                val finalY = state.offsetY
                val elapsed = (lastDragMs - dragStartMs).coerceAtLeast(1L)
                val fastVerticalFlick = verticalDragStarted &&
                    ((verticalUp && state.rawOffsetY < 0f) || (!verticalUp && state.rawOffsetY > 0f)) &&
                    abs(state.rawOffsetY) >= state.verticalThresholdPx * 0.25f &&
                    abs(state.rawOffsetY) > abs(rawX) * 0.5f &&
                    elapsed <= 260L &&
                    abs(state.rawOffsetY) / elapsed >= state.verticalThresholdPx / 450f
                Log.i("[AliveSmusicRear]", "trackSwipe end x=$finalX y=$finalY")
                state.releaseVelocityX = lastVelocityX
                state.offsetY = 0f
                state.dragging = false
                state.releaseTick++
                if (verticalDragStarted) {
                    val commit = if (verticalUp) {
                        state.rawOffsetY <= -state.verticalThresholdPx || fastVerticalFlick
                    } else {
                        state.rawOffsetY >= state.verticalThresholdPx || fastVerticalFlick
                    }
                    if (commit) {
                        // A fast flick commits even below the normal threshold, and must also
                        // suppress the horizontal switch/hint for this gesture.
                        state.verticalLocked = true
                        state.hintSuppressed = true
                    }
                    onVerticalEnd(verticalUp, commit)
                    verticalDragStarted = false
                }
                // Horizontal switching is only suppressed after the vertical gesture has
                // actually claimed the drag. A tiny vertical wobble during a horizontal swipe
                // still allows the track switch.
                if (!state.verticalLocked) {
                    // Left swipe goes to the next track; right swipe goes to the previous.
                    // Only a release past the track-switch threshold continues the hint
                    // across the title; a cancelled drag returns it to its origin side.
                    if (finalX <= -state.thresholdPx) {
                        state.hintExitForward = true
                        onNext()
                    } else if (finalX >= state.thresholdPx) {
                        state.hintExitForward = true
                        onPrevious()
                    }
                }
                state.verticalLocked = false
                state.rawOffsetY = 0f
            },
        ) { change, amount ->
            change.consume()
            rawX += amount.x
            rawY += amount.y
            val pointerTimeMs = change.uptimeMillis
            val pointerDt = (pointerTimeMs - lastPointerTimeMs).coerceAtLeast(1L)
            val pointerDx = change.position.x - lastPointerX
            lastVelocityX = pointerDx / pointerDt * 1000f
            lastPointerX = change.position.x
            lastPointerTimeMs = pointerTimeMs
            lastDragMs = pointerTimeMs
            state.rawOffsetY = rawY
            // Only the direction that has a meaning on the current page is allowed:
            // up on control enters lyrics; down on lyrics returns to control.
            val verticalAllowed = if (lyricsMode) rawY > 0f else rawY < 0f
            // Follow the finger vertically from the very first movement, with the droplet-like
            // resistance curve. Claiming the gesture (locking out horizontal switching) happens
            // later; the title must not sit still until the claim threshold and then jump.
            val verticalActive = verticalAllowed && abs(rawY) > 0f
            if (verticalActive) {
                if (!verticalDragStarted) {
                    verticalDragStarted = true
                    state.verticalActive = true
                    verticalUp = rawY < 0f
                    onVerticalStart(verticalUp)
                }
                state.offsetY = state.resistedVertical(rawY)
                onVerticalProgress(
                    verticalUp,
                    if (verticalUp) state.verticalProgress else state.verticalDownProgress,
                )
                // Claim only at the haptic threshold. Before that, a release can still switch
                // tracks; the hint stays visible (but anchored) until this point.
                if (!state.verticalLocked && abs(rawY) >= state.verticalThresholdPx) {
                    state.verticalLocked = true
                    state.hintSuppressed = true
                }
            } else {
                // Swiping the wrong vertical direction on this page is ignored so the
                // lyrics transition cannot be triggered twice in a row.
                state.offsetY = 0f
            }
            // Keep the title following the finger horizontally even after a vertical drag has
            // claimed the gesture. Only the horizontal *switch* is suppressed, not the visual.
            state.offsetX = state.resisted(rawX)
        }
    }
}
