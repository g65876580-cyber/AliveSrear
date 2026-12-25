// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer

import android.app.Application
import android.content.Context
import android.graphics.Typeface
import btm.m.auraplayer.audio.RearEffectsStoreStub
import btm.m.auraplayer.data.AppGlassMaterial
import btm.m.auraplayer.data.ColorExtractionMode
import btm.m.auraplayer.data.LiquidGlassVersion
import btm.m.auraplayer.playback.NowPlayingConfig
import btm.m.auraplayer.rear.RearScreenConfig
import btm.m.auraplayer.rearui.RearModuleConfig
import kotlinx.coroutines.flow.MutableStateFlow

data class RearUiSettings(
    val uiStyle: String = "hyper",
    val disableAdvancedMaterial: Boolean = false,
    val appGlassMaterial: AppGlassMaterial = AppGlassMaterial.GLASS,
    val liquidGlassVersion: LiquidGlassVersion = LiquidGlassVersion.V26,
    val colorExtractionMode: ColorExtractionMode = ColorExtractionMode.OFF,
    val palette: Int = 0,
)

/**
 * Stand-in for AliveSmusic's application object in the host process.
 *
 * The cloned UI casts `context.applicationContext` to this type and reads the same handful of
 * settings/state streams that AliveSmusic's rear screen used. It is deliberately not an
 * android.app.Application: it only has to satisfy the type and carry the module-owned state.
 */
class AuraApplication : Application() {
    /** A real Application base is needed because the cloned UI casts applicationContext to this type. */
    fun attachHost(base: Context) {
        attachBaseContext(base)
    }

    val settings = MutableStateFlow(RearUiSettings())
    val nowPlaying = StateHolder(MutableStateFlow(NowPlayingConfig()))
    val rearScreen = StateHolder(MutableStateFlow(RearScreenConfig()))
    val moduleConfig = StateHolder(MutableStateFlow(RearModuleConfig()))
    val mediaPackage = StateHolder(MutableStateFlow(""))
    val lyricFont = StateHolder(MutableStateFlow<Typeface?>(null))
    val effects = RearEffectsStoreStub()

    /** Entry point used by the module's settings bridge. */
    fun applyRearScreenConfig(config: RearScreenConfig) {
        rearScreen.state.value = config
    }

    fun applyModuleConfig(config: RearModuleConfig) {
        moduleConfig.state.value = config
    }

    fun applyMediaPackage(packageName: String) {
        mediaPackage.state.value = packageName
    }

    fun applyLyricFont(typeface: Typeface?) {
        lyricFont.state.value = typeface
    }

    class StateHolder<T>(val state: MutableStateFlow<T>)
}
