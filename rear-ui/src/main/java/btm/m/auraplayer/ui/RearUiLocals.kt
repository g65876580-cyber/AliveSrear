// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui

import androidx.compose.runtime.staticCompositionLocalOf
import btm.m.auraplayer.data.AppGlassMaterial
import btm.m.auraplayer.data.LiquidGlassVersion
import com.kyant.backdrop.Backdrop

enum class AppUiStyle { HYPER, MATERIAL, ONE }

val LocalAppUiStyle = staticCompositionLocalOf { AppUiStyle.HYPER }
val LocalAdvancedMaterialEnabled = staticCompositionLocalOf { true }
val LocalAdaptIrregularCovers = staticCompositionLocalOf { false }
val LocalAppGlassMaterial = staticCompositionLocalOf { AppGlassMaterial.GLASS }
val LocalLiquidGlassVersion = staticCompositionLocalOf { LiquidGlassVersion.V26 }
val LocalToolbarBackdrop = staticCompositionLocalOf<Backdrop?> { null }
