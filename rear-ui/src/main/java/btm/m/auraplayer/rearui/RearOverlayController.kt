// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

/**
 * Bridges the injected host's live overlay state to the system music page hook.
 * When the master switch is off or the current player is blacklisted, the host asks the
 * hook to restore the original MAML children without restarting the back-screen service.
 */
object RearOverlayController {
    @Volatile
    var listener: ((Boolean) -> Unit)? = null

    fun setActive(active: Boolean) {
        listener?.invoke(active)
    }
}
