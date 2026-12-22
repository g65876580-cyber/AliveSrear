// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.audio

import btm.m.auraplayer.audio.usb.UsbExclusiveStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class RearEffectsState(val usbVolume: Float = 0.5f)

/** USB-exclusive control remains inert in the module's generic playback adapter. */
class RearEffectsStoreStub {
    val usbStatus: StateFlow<UsbExclusiveStatus> = MutableStateFlow(UsbExclusiveStatus.Disabled)
    val state: StateFlow<RearEffectsState> = MutableStateFlow(RearEffectsState())

    fun stepUsbVolume(increase: Boolean, showHud: Boolean = true): Float = 0.5f

    fun setUsbVolume(volume: Float, showHud: Boolean = false) = Unit
}
