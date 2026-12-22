// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

/**
 * Target for the host-process software frame limiter. The LSPosed hook applies this
 * to the host main-thread Choreographer; the UI only publishes the value.
 */
object AppFrameRateCap {
    @Volatile
    var targetFps: Int = 0
        private set

    fun set(targetFps: Int) {
        this.targetFps = targetFps.coerceAtLeast(0)
    }
}
