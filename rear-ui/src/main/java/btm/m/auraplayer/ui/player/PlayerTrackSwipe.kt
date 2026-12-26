// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui.player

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

    var dragging by mutableStateOf(false)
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
        get() = offsetY <= -verticalThresholdPx

    val pastVerticalDownThreshold: Boolean
        get() = offsetY >= verticalThresholdPx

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
        val magnitude = abs(rawDelta)
        val resisted = if (magnitude <= verticalThresholdPx) {
            magnitude
        } else {
            verticalThresholdPx + (magnitude - verticalThresholdPx) * 0.35f
        }
        return resisted.coerceAtMost(verticalMaxOffsetPx) * sign(rawDelta)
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
    return claimModifier.pointerInput(enabled, state) {
        if (!enabled) return@pointerInput
        var rawX = 0f
        var rawY = 0f
        var verticalDragStarted = false
        var verticalUp = false
        detectDragGestures(
            onDragStart = {
                rawX = state.offsetX
                rawY = state.offsetY
                verticalDragStarted = false
                verticalUp = false
                state.dragging = true
                Log.i("[AliveSmusicRear]", "trackSwipe start offsetX=${state.offsetX} offsetY=${state.offsetY}")
            },
            onDragCancel = {
                if (verticalDragStarted) {
                    onVerticalEnd(verticalUp, false)
                    verticalDragStarted = false
                }
                state.dragging = false
                state.releaseTick++
            },
            onDragEnd = {
                val finalX = state.offsetX
                val finalY = state.offsetY
                Log.i("[AliveSmusicRear]", "trackSwipe end x=$finalX y=$finalY")
                state.dragging = false
                state.releaseTick++
                var verticalCommitted = false
                if (verticalDragStarted) {
                    val commit = if (verticalUp) {
                        finalY <= -state.verticalThresholdPx
                    } else {
                        finalY >= state.verticalThresholdPx
                    }
                    if (commit) {
                        onVerticalEnd(verticalUp, true)
                        verticalCommitted = true
                    } else {
                        onVerticalEnd(verticalUp, false)
                    }
                    verticalDragStarted = false
                }
                if (!verticalCommitted) {
                    if (finalX <= -state.thresholdPx) {
                        onNext()
                    } else if (finalX >= state.thresholdPx) {
                        onPrevious()
                    }
                }
            },
        ) { change, amount ->
            change.consume()
            rawX += amount.x
            rawY += amount.y
            // Both axes follow the finger at the same time, with rubber-band resistance.
            state.offsetX = state.resisted(rawX)
            // Only the direction that has a meaning on the current page is allowed:
            // up on control enters lyrics; down on lyrics returns to control.
            val verticalAllowed = if (lyricsMode) rawY > 0f else rawY < 0f
            if (verticalAllowed) {
                state.offsetY = state.resistedVertical(rawY)
                if (!verticalDragStarted) {
                    verticalDragStarted = true
                    verticalUp = rawY < 0f
                    onVerticalStart(verticalUp)
                }
                onVerticalProgress(
                    verticalUp,
                    if (verticalUp) state.verticalProgress else state.verticalDownProgress,
                )
            } else {
                // Swiping the wrong vertical direction on this page is ignored so the
                // lyrics transition cannot be triggered twice in a row.
                state.offsetY = 0f
            }
        }
    }
}
