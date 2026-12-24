// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui.player

import android.media.AudioManager
import android.graphics.RectF
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.disabled
import btm.m.auraplayer.rearui.RearGestureGate

/** Simplified version of AliveSmusic's scrub gesture for the module's generic media sessions. */
internal fun Modifier.playerScrubGesture(
    enabled: Boolean,
    displayedValue: Float,
    currentValue: () -> Float,
    label: String,
    onDragStateChange: (Boolean) -> Unit,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit,
): Modifier = semantics {
    contentDescription = label
    progressBarRangeInfo = ProgressBarRangeInfo(displayedValue.coerceIn(0f, 1f), 0f..1f)
    if (enabled) {
        setProgress { target ->
            val clamped = target.coerceIn(0f, 1f)
            onChange(clamped)
            onFinished()
            true
        }
    } else {
        disabled()
    }
}.pointerInput(enabled) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        val startValue = currentValue().coerceIn(0f, 1f)
        onDragStateChange(true)
        var pressed = true
        while (pressed) {
            val event = awaitPointerEvent()
            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
            pointer.consume()
            val delta = (pointer.position.x - down.position.x) / size.width.coerceAtLeast(1)
            onChange((startValue + delta).coerceIn(0f, 1f))
            pressed = pointer.pressed
        }
        onDragStateChange(false)
        onFinished()
    }
}

@Composable
internal fun HyperGlowDragOverlay(
    fraction: Float,
    active: Boolean,
    accentColor: Color,
    isLightSurface: Boolean,
    modifier: Modifier = Modifier,
) {
    // The one-UI/material volume sliders do not need the HYPER glow in the module.
    val glow by animateFloatAsState(if (active) 1f else 0f, tween(150), label = "glow")
    if (glow > 0.02f) {
        Canvas(modifier.fillMaxSize()) {
            val y = size.height / 2f
            drawRoundRect(
                color = accentColor.copy(alpha = 0.25f * glow),
                topLeft = androidx.compose.ui.geometry.Offset(0f, y - 2f),
                size = androidx.compose.ui.geometry.Size(size.width * fraction, 4f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
            )
        }
    }
}

/** Ten +/- taps cover the full media volume range; dragging remains continuous. */
internal const val VOLUME_CLICK_STEP = 0.1f

/** Claims system gestures that start inside one of our horizontal controls. */
@Composable
internal fun Modifier.claimHorizontalSystemGesture(key: Any): Modifier {
    DisposableEffect(key) {
        onDispose { RearGestureGate.clearHorizontalRegion(key) }
    }
    return onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow()
        RearGestureGate.setHorizontalRegion(
            key,
            RectF(bounds.left, bounds.top, bounds.right, bounds.bottom),
        )
    }
}

internal fun stepMediaVolume(manager: AudioManager, max: Int, increase: Boolean): Float {
    val safeMax = max.coerceAtLeast(1)
    val current = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
    if (!manager.isVolumeFixed) {
        val next = (current + if (increase) 1 else -1).coerceIn(0, safeMax)
        manager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
        return manager.getStreamVolume(AudioManager.STREAM_MUSIC) / safeMax.toFloat()
    }
    return current / safeMax.toFloat()
}
