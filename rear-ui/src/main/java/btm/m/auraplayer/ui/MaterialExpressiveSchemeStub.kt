// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import btm.m.auraplayer.ui.player.PlayerExpressiveColors

/** The projection of AliveSmusic's Material scheme into the player colour set. */
@Immutable
internal data class AuraExpressiveScheme(
    val dark: Boolean,
    val surface: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val outline: Color,
    val outlineVariant: Color,
) {
    fun toPlayerExpressiveColors(): PlayerExpressiveColors = PlayerExpressiveColors(
        dark = dark,
        surface = surface,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        outlineVariant = outlineVariant,
        activeInk = onSurface,
        secondaryInk = lerp(onSurfaceVariant, primary, if (dark) .40f else .32f),
        timeInk = lerp(onSurfaceVariant, primary, .24f),
        iconInk = lerp(onSurfaceVariant, secondary, .28f),
        dragHandleColor = lerp(onSurfaceVariant, primary, .35f).copy(alpha = if (dark) .70f else .56f),
    )
}
