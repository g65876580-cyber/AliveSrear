// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rear

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Lets the settings-page preview reuse the real rear-screen layout without reading the
 * main display's insets. The injected back-screen page always uses its own window cutout.
 */
val LocalRearSafeInsetsOverride = staticCompositionLocalOf<PaddingValues?> { null }
