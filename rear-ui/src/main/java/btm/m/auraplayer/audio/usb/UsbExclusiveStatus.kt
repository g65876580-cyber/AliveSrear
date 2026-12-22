// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.audio.usb

/** Minimal status shape used by the cloned player UI for its USB volume display. */
sealed class UsbExclusiveStatus {
    object Disabled : UsbExclusiveStatus()
    object NoDevice : UsbExclusiveStatus()
    data class NeedsPermission(val name: String) : UsbExclusiveStatus()
    data class Ready(val name: String) : UsbExclusiveStatus()
    data class Active(
        val name: String,
        val sampleRate: Int = 0,
        val bits: Int = 0,
        val hardwareVolume: Boolean = false,
    ) : UsbExclusiveStatus()
    data class Fallback(val name: String, val reason: String) : UsbExclusiveStatus()
}
