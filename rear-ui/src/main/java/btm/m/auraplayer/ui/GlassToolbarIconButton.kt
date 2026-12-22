// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Lightweight replacement for AliveSmusic's glass toolbar button. */
@Composable
internal fun GlassToolbarIconButton(
    icon: ImageVector,
    description: String,
    backdrop: Backdrop? = LocalToolbarBackdrop.current,
    collapsedFraction: Float = 1f,
    containerPadding: PaddingValues = PaddingValues(0.dp),
    iconTranslationX: Dp = 0.dp,
    surfaceAlpha: Float = 0.5f,
    buttonSize: Dp = 46.dp,
    iconSize: Dp = 22.dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .padding(containerPadding)
            .size(buttonSize)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.surface.copy(alpha = surfaceAlpha.coerceIn(0f, 1f)))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer { translationX = iconTranslationX.toPx() },
            colorFilter = ColorFilter.tint(MiuixTheme.colorScheme.onSurface),
        )
    }
}
