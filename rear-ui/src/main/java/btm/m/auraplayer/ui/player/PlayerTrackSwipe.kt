// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui.player

import android.util.Log
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
) {
    var offsetX by mutableFloatStateOf(0f)
        internal set

    var dragging by mutableStateOf(false)
        internal set

    internal var releaseTick by mutableIntStateOf(0)

    val progress: Float
        get() = (abs(offsetX) / thresholdPx).coerceIn(0f, 1f)

    /** 1 = dragging left (next track), -1 = dragging right (previous track), 0 = neutral. */
    val direction: Int
        get() = when {
            offsetX < -thresholdPx * 0.12f -> 1
            offsetX > thresholdPx * 0.12f -> -1
            else -> 0
        }

    val pastThreshold: Boolean
        get() = abs(offsetX) >= thresholdPx

    internal fun resisted(rawDelta: Float): Float {
        val magnitude = abs(rawDelta)
        val resisted = if (magnitude <= thresholdPx) {
            magnitude
        } else {
            thresholdPx + (magnitude - thresholdPx) * 0.35f
        }
        return resisted.coerceAtMost(maxOffsetPx) * sign(rawDelta)
    }
}

@Composable
internal fun rememberTrackSwipeState(): TrackSwipeState {
    val density = LocalDensity.current
    return remember(density) {
        TrackSwipeState(
            thresholdPx = with(density) { 36.dp.toPx() },
            maxOffsetPx = with(density) { 96.dp.toPx() },
        )
    }
}

@Composable
internal fun Modifier.playerTrackSwipe(
    enabled: Boolean,
    state: TrackSwipeState,
    next: () -> Unit,
    previous: () -> Unit,
): Modifier {
    val onNext by rememberUpdatedState(next)
    val onPrevious by rememberUpdatedState(previous)
    val claimModifier = if (enabled) {
        Modifier.claimHorizontalSystemGesture(state)
    } else {
        Modifier
    }
    return claimModifier.pointerInput(enabled, state) {
        if (!enabled) return@pointerInput
        var rawDelta = 0f
        detectHorizontalDragGestures(
            onDragStart = {
                rawDelta = state.offsetX
                state.dragging = true
                Log.i("[AliveSmusicRear]", "trackSwipe start offset=${state.offsetX}")
            },
            onDragCancel = {
                state.dragging = false
                state.releaseTick++
            },
            onDragEnd = {
                val finalOffset = state.offsetX
                Log.i("[AliveSmusicRear]", "trackSwipe end offset=$finalOffset")
                state.dragging = false
                state.releaseTick++
                if (finalOffset <= -state.thresholdPx) {
                    onNext()
                } else if (finalOffset >= state.thresholdPx) {
                    onPrevious()
                }
            },
        ) { change, amount ->
            change.consume()
            rawDelta += amount
            state.offsetX = state.resisted(rawDelta)
        }
    }
}
