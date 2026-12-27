// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import btm.m.auraplayer.AuraApplication
import btm.m.auraplayer.AuraViewModel
import btm.m.auraplayer.data.AppGlassMaterial
import btm.m.auraplayer.rear.RearColorMode
import btm.m.auraplayer.ui.AppUiStyle
import btm.m.auraplayer.ui.AuraColorStyle
import btm.m.auraplayer.ui.LocalAdvancedMaterialEnabled
import btm.m.auraplayer.ui.LocalAppGlassMaterial
import btm.m.auraplayer.ui.LocalAppUiStyle
import btm.m.auraplayer.ui.LocalAuraColorStyle
import btm.m.auraplayer.ui.LocalLiquidGlassVersion
import btm.m.auraplayer.ui.player.RearPlayerScreen
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/** Theme/provider wrapper around the rear-screen UI cloned from AliveSmusic. */
@Composable
fun RearUiContent(
    model: AuraViewModel,
    isAodMode: Boolean,
    isScreenOff: Boolean = isAodMode,
    onExit: () -> Unit = {},
    backgroundOnly: Boolean = false,
    onLyricsPageChanged: (Boolean) -> Unit = {},
    onAodDrag: ((RearAodComponent, Float, Float) -> Unit)? = null,
    onTutorialRegion: ((String, Rect) -> Unit)? = null,
) {
    val app = LocalContext.current.applicationContext as AuraApplication
    val settings = app.settings.value
    val rearConfig by app.rearScreen.state.collectAsState()
    val lyricFont by app.lyricFont.state.collectAsState()
    val baseDark = when (rearConfig.colorMode) {
        RearColorMode.DARK -> true
        RearColorMode.LIGHT -> false
        RearColorMode.SYSTEM -> isSystemInDarkTheme()
    }
    val dark = baseDark || rearConfig.amoledBlack
    val uiStyle = when (settings.uiStyle) {
        "material" -> AppUiStyle.MATERIAL
        "one" -> AppUiStyle.ONE
        else -> AppUiStyle.HYPER
    }
    MiuixTheme(colors = if (dark) darkColorScheme() else lightColorScheme()) {
        CompositionLocalProvider(
            LocalAppUiStyle provides uiStyle,
            LocalAdvancedMaterialEnabled provides (
                !settings.disableAdvancedMaterial &&
                    settings.appGlassMaterial != AppGlassMaterial.SOLID
                ),
            LocalAppGlassMaterial provides settings.appGlassMaterial,
            LocalLiquidGlassVersion provides settings.liquidGlassVersion,
            LocalAuraColorStyle provides AuraColorStyle(
                mode = settings.colorExtractionMode,
                palette = settings.palette,
            ),
        ) {
            val playerPackage by app.mediaPackage.state.collectAsState()
            RearPlayerScreen(
                model = model,
                isAodMode = isAodMode,
                isScreenOff = isScreenOff,
                lyricFont = lyricFont,
                onExit = onExit,
                backgroundOnly = backgroundOnly,
                onLyricsPageChanged = onLyricsPageChanged,
                onAodDrag = onAodDrag,
                playerPackage = playerPackage,
                onTutorialRegion = onTutorialRegion,
            )
        }
    }
}
