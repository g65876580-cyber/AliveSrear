// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui.player

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.AudioManager
import android.view.RoundedCorner
import android.view.WindowInsets
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import btm.m.auraplayer.AuraApplication
import btm.m.auraplayer.AuraViewModel
import btm.m.auraplayer.rearui.R
import btm.m.auraplayer.lyrics.LyricLine
import btm.m.auraplayer.lyrics.PlayerLyricView
import btm.m.auraplayer.playback.PlayerTheme
import btm.m.auraplayer.rear.REAR_LYRIC_OFFSET_LIMIT_MS
import btm.m.auraplayer.rear.RearColorMode
import btm.m.auraplayer.rear.LocalRearSafeInsetsOverride
import btm.m.auraplayer.rear.REAR_UI_SCALE_MAX
import btm.m.auraplayer.rear.REAR_UI_SCALE_MIN
import btm.m.auraplayer.rear.RearCutoutRect
import btm.m.auraplayer.rear.RearSafeInsetsPx
import btm.m.auraplayer.rear.RearScreenDevice
import btm.m.auraplayer.rear.resolveAppearance
import btm.m.auraplayer.ui.AppUiStyle
import btm.m.auraplayer.ui.GlassToolbarIconButton
import btm.m.auraplayer.ui.LocalAdaptIrregularCovers
import btm.m.auraplayer.ui.LocalAppUiStyle
import btm.m.auraplayer.ui.LocalToolbarBackdrop
import btm.m.auraplayer.ui.fitCoverAspectRatio
import btm.m.auraplayer.ui.rememberCoverAspectRatio
import btm.m.auraplayer.rearui.LocalRearUiPreviewMode
import btm.m.auraplayer.rearui.RearUiPreviewMode
import btm.m.auraplayer.ui.tr
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import kotlin.math.roundToInt

private enum class RearDisplayMode {
    CONTROL,
    LYRICS,
    AOD,
}

@Composable
fun RearPlayerScreen(
    model: AuraViewModel,
    isAodMode: Boolean,
    lyricFont: Typeface? = null,
    onExit: () -> Unit = {},
    backgroundOnly: Boolean = false,
) {
    val context = LocalContext.current
    val app = context.applicationContext as AuraApplication
    val mainConfig by app.nowPlaying.state.collectAsState()
    val rearConfig by app.rearScreen.state.collectAsState()
    val appSettings = app.settings.value

    val resolvedAppearance = remember(rearConfig, mainConfig) {
        rearConfig.resolveAppearance(mainConfig)
    }
    val renderConfig = remember(resolvedAppearance, mainConfig, rearConfig) {
        resolvedAppearance.toNowPlayingConfig(mainConfig, rearConfig)
    }

    val song = model.current
    val artwork = song?.artwork.orEmpty()
    val colorStyle = btm.m.auraplayer.ui.LocalAuraColorStyle.current
    val palette = rememberPlayerMonetPalette(artwork)
    val seed = rememberPlayerArtworkColorSeed(artwork, useOklab = colorStyle.isOklab)
    val amoledBlack = rearConfig.amoledBlack
    val baseDark = when (rearConfig.colorMode) {
        RearColorMode.DARK -> true
        RearColorMode.LIGHT -> false
        RearColorMode.SYSTEM -> isSystemInDarkTheme()
    }
    val effectiveDark = baseDark || amoledBlack
    val expressiveColors = if (resolvedAppearance.theme == PlayerTheme.MATERIAL) {
        rememberPlayerExpressiveColors(seed, effectiveDark, useOklab = colorStyle.isOklab, paletteIndex = colorStyle.palette)
    } else null
    val oneUiColors = if (resolvedAppearance.theme == PlayerTheme.ONE) {
        rememberPlayerOneUiColors(seed, effectiveDark, useOklab = colorStyle.isOklab, paletteIndex = colorStyle.palette)
    } else null
    val oklabAmbient = remember(colorStyle, seed, effectiveDark) {
        if (colorStyle.isOklab) btm.m.auraplayer.ui.OklabThemeEngine.generatePlayerAmbient(seed, effectiveDark, colorStyle.palette) else null
    }

    val isLightPalette = !amoledBlack && !effectiveDark

    val previewMode = LocalRearUiPreviewMode.current
    var rearLyricsMode by rememberSaveable { mutableStateOf(false) }
    val displayMode = when {
        previewMode == RearUiPreviewMode.AOD || isAodMode -> RearDisplayMode.AOD
        previewMode == RearUiPreviewMode.LYRICS || (previewMode == null && rearLyricsMode) ->
            RearDisplayMode.LYRICS
        else -> RearDisplayMode.CONTROL
    }

    val safeGeometry = rememberRearSafeGeometry()
    val safeInsets = safeGeometry.padding
    val transition = updateTransition(targetState = displayMode, label = "rearDisplayMode")
    val spatialSpec: androidx.compose.animation.core.Transition.Segment<RearDisplayMode>.() -> androidx.compose.animation.core.FiniteAnimationSpec<Dp> = {
        spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
    }
    val floatSpec: androidx.compose.animation.core.Transition.Segment<RearDisplayMode>.() -> androidx.compose.animation.core.FiniteAnimationSpec<Float> = {
        tween(340, easing = FastOutSlowInEasing)
    }
    val lyricsAlpha by transition.animateFloat(transitionSpec = { floatSpec() }, label = "lyricAlpha") { mode ->
        if (mode == RearDisplayMode.LYRICS) 1f else 0f
    }

    val lyricSpec = remember(resolvedAppearance.lyricTheme) { lyricThemeSpec(resolvedAppearance.lyricTheme) }
    val lyricInkBlend = if (!amoledBlack && !isAodMode && resolvedAppearance.lyricTheme != btm.m.auraplayer.playback.LyricTheme.BLUR) {
        lyricsAlpha.coerceIn(0f, 1f)
    } else {
        0f
    }
    val baseInk = when {
        isAodMode -> Color.White
        resolvedAppearance.theme == PlayerTheme.MATERIAL && expressiveColors != null -> expressiveColors.onSurface
        resolvedAppearance.theme == PlayerTheme.ONE && oneUiColors != null -> oneUiColors.text
        oklabAmbient != null -> oklabAmbient.activeInk
        isLightPalette -> Color(palette.neutral.tone(10))
        else -> Color.White
    }
    val baseSubInk = when {
        isAodMode -> Color.White.copy(alpha = 0.72f)
        resolvedAppearance.theme == PlayerTheme.MATERIAL && expressiveColors != null -> expressiveColors.onSurfaceVariant
        resolvedAppearance.theme == PlayerTheme.ONE && oneUiColors != null -> oneUiColors.subText
        oklabAmbient != null -> oklabAmbient.secondaryInk
        isLightPalette -> Color(palette.neutral.tone(32)).copy(alpha = 0.86f)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val ink = if (lyricInkBlend > 0.001f) lerp(baseInk, lyricSpec.inkColor, lyricInkBlend) else baseInk
    val subInk = if (lyricInkBlend > 0.001f) lerp(baseSubInk, lyricSpec.secondaryInkColor.copy(alpha = 0.78f), lyricInkBlend) else baseSubInk

    val bgAlpha by transition.animateFloat(
        transitionSpec = { floatSpec() },
        label = "rearBgAlpha",
    ) { mode -> if (mode == RearDisplayMode.AOD) 0f else 1f }

    val baseSurfaceColor = if (isLightPalette && !isAodMode) Color(0xFFF6F5FA) else Color.Black
    val rearBackdrop = rememberLayerBackdrop {
        drawRect(baseSurfaceColor)
        drawContent()
    }

    val rearGestureModifier = if (backgroundOnly) {
        Modifier
    } else {
        Modifier.playerTrackSwipe(
            enabled = !isAodMode && rearConfig.swipeTracks && song != null,
            next = model::next,
            previous = model::previous,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseSurfaceColor)
            .then(rearGestureModifier),
    ) {
        if (bgAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = bgAlpha }
                    .layerBackdrop(rearBackdrop),
            ) {
                if (!amoledBlack) {
                    PlayerThemeBackground(
                        artwork = artwork,
                        palette = palette,
                        config = renderConfig,
                        compactProgress = lyricsAlpha,
                        animate = true,
                        expressive = expressiveColors,
                        oneUi = oneUiColors,
                        isDark = effectiveDark,
                        useOklab = colorStyle.isOklab,
                        oklabPaletteIndex = colorStyle.palette,
                        seed = seed,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // The settings preview reuses this exact background layer to extend the theme colour
        // below the screen, where it is blurred and feathered into the surrounding card.
        if (backgroundOnly) return@Box

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
        ) {
            val layoutDirection = LocalLayoutDirection.current
            val safeStart = safeInsets.calculateStartPadding(layoutDirection)
            val safeEnd = safeInsets.calculateEndPadding(layoutDirection)
            val safeTop = safeInsets.calculateTopPadding()
            val safeBottom = safeInsets.calculateBottomPadding()
            val availableWidth = (maxWidth - safeStart - safeEnd).coerceAtLeast(0.dp)
            val availableHeight = (maxHeight - safeTop - safeBottom).coerceAtLeast(0.dp)
            // Resize the actual layout viewport. The content reflows inside these constraints;
            // it is never stretched with a scale transform. Offsets remain fractions of the
            // full panel so dragging still follows the finger. Cap the viewport to the panel
            // so the crop handles and the real UI can never leave the screen.
            val maxWidthScale = if (availableWidth.value > 0f) {
                (maxWidth.value / availableWidth.value).coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
            } else {
                REAR_UI_SCALE_MIN
            }
            val maxHeightScale = if (availableHeight.value > 0f) {
                (maxHeight.value / availableHeight.value).coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
            } else {
                REAR_UI_SCALE_MIN
            }
            val widthScale = rearConfig.uiWidthScale.coerceIn(REAR_UI_SCALE_MIN, maxWidthScale)
            val heightScale = rearConfig.uiHeightScale.coerceIn(REAR_UI_SCALE_MIN, maxHeightScale)
            val viewportWidth = availableWidth * widthScale
            val viewportHeight = availableHeight * heightScale
            val viewportX = (safeStart + (availableWidth - viewportWidth) / 2f +
                maxWidth * rearConfig.uiOffsetX.coerceIn(-0.75f, 0.75f))
                .coerceIn(0.dp, (maxWidth - viewportWidth).coerceAtLeast(0.dp))
            val viewportY = (safeTop + (availableHeight - viewportHeight) / 2f +
                maxHeight * rearConfig.uiOffsetY.coerceIn(-0.75f, 0.75f))
                .coerceIn(0.dp, (maxHeight - viewportHeight).coerceAtLeast(0.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .offset(x = viewportX, y = viewportY)
                    .size(width = viewportWidth, height = viewportHeight),
            ) {
            if (song == null) {
                RearEmptyState(ink = ink, subInk = subInk)
            } else {
            val contentWidth = maxWidth
            val compact = maxHeight < 210.dp || contentWidth < 290.dp
            val controlCoverSize = if (compact) 59.dp else 68.dp
            val lyricsCoverSize = 32.dp
            val aodCoverSize = (maxHeight * 0.44f).coerceIn(66.dp, 88.dp)

            val topVolumeRoom = contentWidth - controlCoverSize - 28.dp
            val showTopVolume = rearConfig.showVolume && topVolumeRoom >= 64.dp
            val showBottomVolume = rearConfig.showVolume && !showTopVolume
            val infoBlockHeight = if (compact) 29.dp else 31.dp
            val sliderHeight = if (compact) 14.dp else 17.dp
            val narrowControls = compact || contentWidth < 235.dp
            val touchSize = if (narrowControls) 30.dp else 36.dp
            val iconSize = if (narrowControls) 17.dp else 20.dp
            val extraVolumeHeight = if (showBottomVolume) 16.dp else 0.dp
            val gapCount = if (showBottomVolume) 5f else 4f
            val controlContentHeight =
                controlCoverSize + infoBlockHeight + sliderHeight + (touchSize + 2.dp) + extraVolumeHeight
            val bandGap = ((maxHeight - controlContentHeight) / gapCount).coerceIn(3.dp, 18.dp)

            val controlInfoY = controlCoverSize + bandGap
            // AOD shows only the cover and the song name, so the block is one line tall.
            val aodTotalHeight = aodCoverSize + 8.dp + 20.dp
            val aodCoverY = ((maxHeight - aodTotalHeight) / 2f).coerceAtLeast(0.dp)
            val aodInfoY = aodCoverY + aodCoverSize + 8.dp

            val coverSize by transition.animateDp(transitionSpec = { spatialSpec() }, label = "coverSize") { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> controlCoverSize
                    RearDisplayMode.LYRICS -> lyricsCoverSize
                    RearDisplayMode.AOD -> aodCoverSize
                }
            }
            val coverCorner by transition.animateDp(transitionSpec = { spatialSpec() }, label = "coverCorner") { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> 9.dp
                    RearDisplayMode.LYRICS -> 6.dp
                    RearDisplayMode.AOD -> 11.dp
                }
            }
            val coverY by transition.animateDp(transitionSpec = { spatialSpec() }, label = "coverY") { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> 0.dp
                    RearDisplayMode.LYRICS -> 0.dp
                    RearDisplayMode.AOD -> aodCoverY
                }
            }
            val infoX by transition.animateDp(transitionSpec = { spatialSpec() }, label = "infoX") { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> 0.dp
                    RearDisplayMode.LYRICS -> lyricsCoverSize + REAR_LYRIC_COVER_BASE_GAP_DP.dp
                    RearDisplayMode.AOD -> 0.dp
                }
            }
            val infoY by transition.animateDp(transitionSpec = { spatialSpec() }, label = "infoY") { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> controlInfoY
                    RearDisplayMode.LYRICS -> 3.dp
                    RearDisplayMode.AOD -> aodInfoY
                }
            }
            val infoTextScale by transition.animateFloat(transitionSpec = { floatSpec() }, label = "infoScale") { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> 1f
                    RearDisplayMode.LYRICS -> 0.86f
                    RearDisplayMode.AOD -> 1.16f
                }
            }

            val controlsAlpha by transition.animateFloat(transitionSpec = { floatSpec() }, label = "ctrlAlpha") { mode ->
                if (mode == RearDisplayMode.CONTROL) 1f else 0f
            }
            val controlsBlur by transition.animateDp(transitionSpec = { spatialSpec() }, label = "ctrlBlur") { mode ->
                if (mode == RearDisplayMode.CONTROL) 0.dp else 10.dp
            }
            val lyricsBlur by transition.animateDp(transitionSpec = { spatialSpec() }, label = "lyricBlur") { mode ->
                if (mode == RearDisplayMode.LYRICS) 0.dp else 10.dp
            }

            val infoTopPaddingInControl = controlInfoY + infoBlockHeight + bandGap
            val lyricsTopPadding = lyricsCoverSize + 4.dp

            // Controls layer: progress slider + [Prev, Play/Pause, Next] (+ inline volume)
            if (controlsAlpha > 0.01f) {
                val activePlaying = model.playing || model.playbackRequested
                var scrubbing by remember { mutableStateOf(false) }
                var scrubFraction by remember { mutableFloatStateOf(0f) }
                val safeDuration = model.duration.coerceAtLeast(1L)
                val progressFraction = if (scrubbing) {
                    scrubFraction
                } else {
                    (model.position.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = infoTopPaddingInControl)
                        .graphicsLayer { alpha = controlsAlpha }
                        .then(if (controlsBlur > 0.2.dp) Modifier.blur(controlsBlur) else Modifier),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(bandGap),
                ) {
                    when {
                        resolvedAppearance.theme == PlayerTheme.MATERIAL && expressiveColors != null -> {
                            MaterialWavyProgressSlider(
                                value = progressFraction,
                                playing = activePlaying,
                                label = tr("seek_position", "播放进度"),
                                activeColor = expressiveColors.primary,
                                trackColor = expressiveColors.surfaceContainerHighest.copy(alpha = if (expressiveColors.dark) 0.55f else 0.85f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(sliderHeight),
                                onChange = {
                                    scrubbing = true
                                    scrubFraction = it
                                },
                                onFinished = {
                                    model.seekTo((scrubFraction * safeDuration).toLong())
                                    scrubbing = false
                                },
                            )
                        }
                        resolvedAppearance.theme == PlayerTheme.ONE && oneUiColors != null -> {
                            OneUiPlayerProgressSlider(
                                value = progressFraction,
                                label = tr("seek_position", "播放进度"),
                                colors = oneUiColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(sliderHeight),
                                onChange = {
                                    scrubbing = true
                                    scrubFraction = it
                                },
                                onFinished = {
                                    model.seekTo((scrubFraction * safeDuration).toLong())
                                    scrubbing = false
                                },
                            )
                        }
                        else -> {
                            RearPillSlider(
                                value = progressFraction,
                                activeColor = ink,
                                trackColor = ink.copy(alpha = 0.26f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(sliderHeight),
                                onChange = {
                                    scrubbing = true
                                    scrubFraction = it
                                },
                                onFinished = {
                                    model.seekTo((scrubFraction * safeDuration).toLong())
                                    scrubbing = false
                                },
                            )
                        }
                    }

                    val inlineVolumeWidth = (contentWidth * 0.30f).coerceIn(72.dp, 120.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when {
                            resolvedAppearance.theme == PlayerTheme.MATERIAL && expressiveColors != null -> {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    MaterialExpressiveTransportButton(
                                        icon = R.drawable.ic_player_previous,
                                        label = tr("previous_track", "上一首"),
                                        containerColor = expressiveColors.surfaceContainerHigh,
                                        contentColor = expressiveColors.iconInk,
                                        width = touchSize,
                                        height = touchSize,
                                        iconSize = iconSize,
                                        onClick = model::previous,
                                    )
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    MaterialExpressivePlayPauseButton(
                                        playing = activePlaying,
                                        label = tr("play_pause", "播放/暂停"),
                                        colors = expressiveColors,
                                        touchHeight = touchSize + 2.dp,
                                        pausedWidth = touchSize + 10.dp,
                                        playingWidth = touchSize + 14.dp,
                                        iconSize = iconSize + 3.dp,
                                        onClick = model::togglePlayback,
                                    )
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    MaterialExpressiveTransportButton(
                                        icon = R.drawable.ic_player_next,
                                        label = tr("next_track", "下一首"),
                                        containerColor = expressiveColors.surfaceContainerHigh,
                                        contentColor = expressiveColors.iconInk,
                                        width = touchSize,
                                        height = touchSize,
                                        iconSize = iconSize,
                                        onClick = model::next,
                                    )
                                }
                            }
                            resolvedAppearance.theme == PlayerTheme.ONE && oneUiColors != null -> {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    OneUiPlayerTransportButton(
                                        icon = R.drawable.ic_player_previous,
                                        label = tr("previous_track", "上一首"),
                                        colors = oneUiColors,
                                        touchSize = touchSize,
                                        iconSize = iconSize,
                                        onClick = model::previous,
                                    )
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    OneUiPlayerPlayPauseButton(
                                        playing = activePlaying,
                                        label = tr("play_pause", "播放/暂停"),
                                        colors = oneUiColors,
                                        touchSize = touchSize + 2.dp,
                                        iconSize = iconSize + 3.dp,
                                        onClick = model::togglePlayback,
                                    )
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    OneUiPlayerTransportButton(
                                        icon = R.drawable.ic_player_next,
                                        label = tr("next_track", "下一首"),
                                        colors = oneUiColors,
                                        touchSize = touchSize,
                                        iconSize = iconSize,
                                        onClick = model::next,
                                    )
                                }
                            }
                            else -> {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    RearCircleIconButton(
                                        icon = R.drawable.ic_player_previous,
                                        label = tr("previous_track", "上一首"),
                                        tint = ink,
                                        containerColor = ink.copy(alpha = 0.12f),
                                        touchSize = touchSize,
                                        iconSize = iconSize,
                                        onClick = model::previous,
                                    )
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    RearCircleIconButton(
                                        icon = if (activePlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play,
                                        label = tr("play_pause", "播放/暂停"),
                                        tint = ink,
                                        containerColor = ink.copy(alpha = 0.22f),
                                        touchSize = touchSize + 4.dp,
                                        iconSize = iconSize + 3.dp,
                                        onClick = model::togglePlayback,
                                    )
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    RearCircleIconButton(
                                        icon = R.drawable.ic_player_next,
                                        label = tr("next_track", "下一首"),
                                        tint = ink,
                                        containerColor = ink.copy(alpha = 0.12f),
                                        touchSize = touchSize,
                                        iconSize = iconSize,
                                        onClick = model::next,
                                    )
                                }
                            }
                        }
                    }

                    if (showBottomVolume) {
                        RearVolumeBar(
                            ink = ink,
                            subInk = subInk,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp),
                        )
                    }

                }
            }

            if (controlsAlpha > 0.01f && showTopVolume) {
                val topVolWidth = topVolumeRoom.coerceIn(64.dp, 128.dp)
                val topVolX = (contentWidth - 16.dp - topVolWidth)
                    .coerceAtLeast(controlCoverSize + 12.dp)
                // Put the bar at the cover's lower edge so it clears the status/cutout area.
                val topVolY = (controlCoverSize - 20.dp).coerceAtLeast(0.dp)
                RearVolumeBar(
                    ink = ink,
                    subInk = subInk,
                    modifier = Modifier
                        .offset { IntOffset(topVolX.roundToPx(), topVolY.roundToPx()) }
                        .width(topVolWidth)
                        .height(20.dp)
                        .graphicsLayer { alpha = controlsAlpha }
                        .then(if (controlsBlur > 0.2.dp) Modifier.blur(controlsBlur) else Modifier),
                )
            }

            // Lyrics layer, flush left-aligned with info & blurred/faded on mode switch
            if (lyricsAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = lyricsTopPadding)
                        .graphicsLayer { alpha = lyricsAlpha }
                        .then(if (lyricsBlur > 0.2.dp) Modifier.blur(lyricsBlur) else Modifier),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (model.lyrics.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = if (model.lyricsLoading) tr("lyrics_loading", "正在加载歌词…") else tr("lyrics_empty", "暂无歌词"),
                                color = subInk,
                                fontSize = 13.sp,
                            )
                        }
                    } else {
                        RearEmbeddedLyricView(
                            lyrics = model.lyrics,
                            position = model.position,
                            playing = model.playing,
                            showTranslation = rearConfig.showTranslation,
                            showPronunciation = rearConfig.showPronunciation,
                            lyricScale = rearConfig.lyricSize.scale,
                            lineSpacingMultiplier = rearConfig.lyricSpacing.multiplier,
                            lyricOffsetMs = rearConfig.lyricOffsetMs,
                            allowParentHorizontalSwipe = rearConfig.swipeTracks,
                            customTypeface = lyricFont,
                            lyricsInteractive = displayMode == RearDisplayMode.LYRICS,
                            lyricTheme = resolvedAppearance.lyricTheme,
                            tokyoLandmark = resolvedAppearance.tokyoSceneLandmark,
                            lyricBlurEnabled = rearConfig.lyricBlurEnabled,
                            lyricBlurStrength = rearConfig.lyricBlurStrength,
                            ink = ink,
                            onSeek = model::seekTo,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            val coverShape = RoundedCornerShape(coverCorner)
            val adaptIrregular = LocalAdaptIrregularCovers.current && song.artwork.isNotBlank()
            val rearCoverRatio = rememberCoverAspectRatio(song.artwork, enabled = adaptIrregular)
            var measuredRearRatio by remember(song.artwork, adaptIrregular) { mutableStateOf<Float?>(null) }
            val effectiveRearRatio = measuredRearRatio ?: rearCoverRatio
            // Shared seamless Cover (adapts aspect ratio when irregular cover adaptation is enabled)
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, coverY.roundToPx()) }
                    .size(coverSize),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .then(if (adaptIrregular) Modifier.fitCoverAspectRatio(effectiveRearRatio) else Modifier.fillMaxSize())
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = displayMode != RearDisplayMode.AOD,
                            role = Role.Button,
                            onClick = { rearLyricsMode = !rearLyricsMode },
                        )
                        .semantics { contentDescription = tr("lyrics", "歌词") },
                ) {
                    AnimatedPlayerArtwork(
                        artwork = song.artwork,
                        transitionKey = song.id.toString(),
                        animation = resolvedAppearance.coverAnimation,
                        enabled = true,
                        shape = coverShape,
                        onAspectRatioResolved = if (adaptIrregular) ({ measuredRearRatio = it }) else null,
                    )
                }
            }

            // Shared seamless Title + Artist block (scales & translates between Control / Lyrics / AOD)
            val lyricsEndReserve by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "lyricsEndReserve",
            ) { mode ->
                // In lyrics mode the title shares the top row with the panel's clock at the
                // top right. Reserve enough of the right edge for the clock, plus 3dp of
                // breathing room so scrolling titles never end too close to the time.
                if (mode == RearDisplayMode.LYRICS) {
                    maxOf(
                        lyricsCoverSize + REAR_LYRIC_COVER_BASE_GAP_DP.dp,
                        maxWidth * LYRICS_TITLE_RIGHT_RESERVE_FRACTION,
                    ) + 3.dp
                } else {
                    0.dp
                }
            }
            // Lyrics mode gets a wider header that reaches left only as far as the cover's
            // right edge. The fixed feather and text starts are measured from that edge.
            val lyricsLeftBleed by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "lyricsLeftBleed",
            ) { mode ->
                if (mode == RearDisplayMode.LYRICS) REAR_LYRIC_COVER_BASE_GAP_DP.dp else 0.dp
            }
            val headerOffsetX = (infoX - lyricsLeftBleed).coerceAtLeast(0.dp)
            val headerWidth = (maxWidth - infoX - lyricsEndReserve + lyricsLeftBleed)
                .coerceAtLeast(60.dp)
            Column(
                modifier = Modifier
                    .offset { IntOffset(headerOffsetX.roundToPx(), infoY.roundToPx()) }
                    .width(headerWidth)
                    .then(
                        if (displayMode == RearDisplayMode.LYRICS) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { rearLyricsMode = false },
                            )
                        } else Modifier,
                    ),
                horizontalAlignment = Alignment.Start,
            ) {
                if (displayMode == RearDisplayMode.LYRICS) {
                    RearLyricHeaderMarquee(
                        title = song.title,
                        artist = song.artist,
                        titleSize = (13.5f * infoTextScale).sp,
                        titleLineHeight = (16f * infoTextScale).sp,
                        artistSize = (11f * infoTextScale).sp,
                        artistLineHeight = (13f * infoTextScale).sp,
                        titleColor = ink,
                        artistColor = subInk,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = song.title,
                        color = ink,
                        fontSize = (13.5f * infoTextScale).sp,
                        lineHeight = (16f * infoTextScale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(),
                    )
                    if (displayMode != RearDisplayMode.AOD) {
                        Text(
                            text = song.artist,
                            color = subInk,
                            fontSize = (11f * infoTextScale).sp,
                            lineHeight = (13f * infoTextScale).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            }

        }
        }
    }
}

private data class RearSafeGeometry(
    val padding: PaddingValues,
    val topDp: Dp,
    val rightDp: Dp,
    val topRightCornerRadiusDp: Dp,
)

@Composable
private fun rememberRearSafeGeometry(): RearSafeGeometry {
    val override = LocalRearSafeInsetsOverride.current
    if (override != null) return RearSafeGeometry(override, 0.dp, 0.dp, 0.dp)
    val view = LocalView.current
    val density = LocalDensity.current
    var insetsPx by remember { mutableStateOf(RearSafeInsetsPx(0, 0, 0, 0)) }
    var topRightCornerPx by remember { mutableStateOf(0) }

    DisposableEffect(view) {
        fun updateFromWindowInsets(windowInsets: WindowInsets?) {
            val cutout = windowInsets?.displayCutout
            val width = view.width.coerceAtLeast(1)
            val height = view.height.coerceAtLeast(1)
            val extra = with(density) { 10.dp.roundToPx() }
            topRightCornerPx = windowInsets
                ?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)
                ?.radius
                ?.coerceAtLeast(0)
                ?: 0
            insetsPx = if (cutout != null) {
                RearScreenDevice.computeSafeInsetsPx(
                    screenWidthPx = width,
                    screenHeightPx = height,
                    safeLeft = cutout.safeInsetLeft,
                    safeTop = cutout.safeInsetTop,
                    safeRight = cutout.safeInsetRight,
                    safeBottom = cutout.safeInsetBottom,
                    boundingRects = cutout.boundingRects.map {
                        RearCutoutRect(it.left, it.top, it.right, it.bottom)
                    },
                    extraMarginPx = extra,
                )
            } else {
                RearSafeInsetsPx(extra, extra, extra, extra)
            }
        }

        updateFromWindowInsets(view.rootWindowInsets)
        val listener = androidx.core.view.OnApplyWindowInsetsListener { _, compatInsets ->
            updateFromWindowInsets(compatInsets.toWindowInsets())
            compatInsets
        }
        ViewCompat.setOnApplyWindowInsetsListener(view, listener)
        val layoutListener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateFromWindowInsets(view.rootWindowInsets)
        }
        view.addOnLayoutChangeListener(layoutListener)
        onDispose {
            ViewCompat.setOnApplyWindowInsetsListener(view, null)
            view.removeOnLayoutChangeListener(layoutListener)
        }
    }

    return with(density) {
        RearSafeGeometry(
            padding = PaddingValues(
                start = insetsPx.left.toDp(),
                top = insetsPx.top.toDp(),
                end = insetsPx.right.toDp(),
                bottom = insetsPx.bottom.toDp(),
            ),
            topDp = insetsPx.top.toDp(),
            rightDp = insetsPx.right.toDp(),
            topRightCornerRadiusDp = topRightCornerPx.toDp(),
        )
    }
}

@Composable
private fun RearEmptyState(ink: Color, subInk: Color) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "♫",
            fontSize = 22.sp,
            color = ink,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr("rear_screen_no_song", "当前暂无正在播放的歌曲"),
            color = ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tr("rear_screen_no_song_hint", "请在主屏幕选择歌曲开始播放"),
            color = subInk,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val REAR_LYRIC_MARQUEE_SPEED_DP_PER_SEC = 28f
private const val REAR_LYRIC_MARQUEE_FEATHER_DP = 16f
/** Base gap between the small lyrics-mode cover and the title column anchor (infoX). */
private const val REAR_LYRIC_COVER_BASE_GAP_DP = 8f
// Final tuned geometry, measured from the small cover's right edge.
private const val REAR_LYRIC_TITLE_START_DP = 8f
private const val REAR_LYRIC_ARTIST_START_DP = 8f
private const val REAR_LYRIC_LEFT_FEATHER_DP = 16f
private const val REAR_LYRIC_MARQUEE_START_PAUSE_MS = 550L
private const val REAR_LYRIC_MARQUEE_END_PAUSE_MS = 700L
private const val REAR_LYRIC_MARQUEE_RETURN_MS = 360
private const val REAR_LYRIC_MARQUEE_CYCLE_PAUSE_MS = 850L

/**
 * Lyrics-mode header: the title takes one full scroll pass, then the artist takes its pass,
 * before the cycle repeats. Only one line has a non-zero offset at a time and both offsets
 * are explicitly zero in every resting phase. The text is drawn from the same measured layout
 * that calculates the scroll target, so very long artist strings are fully traversed.
 */
@Composable
private fun RearLyricHeaderMarquee(
    title: String,
    artist: String,
    titleSize: TextUnit,
    titleLineHeight: TextUnit,
    artistSize: TextUnit,
    artistLineHeight: TextUnit,
    titleColor: Color,
    artistColor: Color,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val titleStyle = remember(titleSize, titleLineHeight) {
        TextStyle(fontSize = titleSize, lineHeight = titleLineHeight, fontWeight = FontWeight.Bold)
    }
    val artistStyle = remember(artistSize, artistLineHeight) {
        TextStyle(fontSize = artistSize, lineHeight = artistLineHeight)
    }
    val titleLayout = remember(title, titleStyle, density) {
        measurer.measure(
            text = AnnotatedString(title),
            style = titleStyle,
            maxLines = 1,
            softWrap = false,
        )
    }
    val artistLayout = remember(artist, artistStyle, density) {
        measurer.measure(
            text = AnnotatedString(artist),
            style = artistStyle,
            maxLines = 1,
            softWrap = false,
        )
    }
    BoxWithConstraints(modifier = modifier) {
        val viewportPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val titleWidthPx = titleLayout.size.width.toFloat()
        val artistWidthPx = artistLayout.size.width.toFloat()
        // The header's left edge is the small cover's right edge; all three final values are
        // measured from there.
        val leftFadePx = with(density) { REAR_LYRIC_LEFT_FEATHER_DP.dp.toPx() }
            .coerceIn(0f, viewportPx * 0.35f)
        val rightFadePx = with(density) { REAR_LYRIC_MARQUEE_FEATHER_DP.dp.toPx() }
            .coerceAtMost(viewportPx * 0.25f)
        val maxStartPx = (viewportPx - rightFadePx - 1f).coerceAtLeast(0f)
        val titleStartPx = with(density) { REAR_LYRIC_TITLE_START_DP.dp.toPx() }
            .coerceIn(0f, maxStartPx)
        val artistStartPx = with(density) { REAR_LYRIC_ARTIST_START_DP.dp.toPx() }
            .coerceIn(0f, maxStartPx)
        val titleContentWidthPx = (viewportPx - titleStartPx - rightFadePx).coerceAtLeast(1f)
        val artistContentWidthPx = (viewportPx - artistStartPx - rightFadePx).coerceAtLeast(1f)
        val titleOverflow = titleWidthPx > titleContentWidthPx + 0.5f
        val artistOverflow = artistWidthPx > artistContentWidthPx + 0.5f
        val titleScrollPx = (titleWidthPx - titleContentWidthPx).coerceAtLeast(0f)
        val artistScrollPx = (artistWidthPx - artistContentWidthPx).coerceAtLeast(0f)
        // One shared animatable and one active-line id. In every resting state both lines are
        // explicitly at offset 0; it is impossible for a finished pass to leave a stale offset
        // on either line (or for both lines to be shifted at the same time).
        val marqueeOffset = remember { Animatable(0f) }
        var activeLine by remember { mutableStateOf(0) } // 0 = rest, 1 = title, 2 = artist
        val speedPxPerSec = with(density) { REAR_LYRIC_MARQUEE_SPEED_DP_PER_SEC.dp.toPx() }

        fun passDuration(distancePx: Float): Int =
            ((distancePx / speedPxPerSec) * 1000f).roundToInt().coerceAtLeast(250)

        LaunchedEffect(
            title,
            artist,
            viewportPx,
            titleOverflow,
            artistOverflow,
            titleScrollPx,
            artistScrollPx,
            titleStartPx,
            artistStartPx,
        ) {
            activeLine = 0
            marqueeOffset.snapTo(0f)
            if (!titleOverflow && !artistOverflow) return@LaunchedEffect
            while (true) {
                if (titleOverflow) {
                    activeLine = 1
                    marqueeOffset.snapTo(0f)
                    delay(REAR_LYRIC_MARQUEE_START_PAUSE_MS)
                    marqueeOffset.animateTo(
                        targetValue = titleScrollPx,
                        animationSpec = tween(
                            durationMillis = passDuration(titleScrollPx),
                            easing = LinearEasing,
                        ),
                    )
                    delay(REAR_LYRIC_MARQUEE_END_PAUSE_MS)
                    marqueeOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = REAR_LYRIC_MARQUEE_RETURN_MS,
                            easing = FastOutSlowInEasing,
                        ),
                    )
                    marqueeOffset.snapTo(0f)
                    activeLine = 0
                }
                if (artistOverflow) {
                    activeLine = 2
                    marqueeOffset.snapTo(0f)
                    delay(REAR_LYRIC_MARQUEE_START_PAUSE_MS)
                    marqueeOffset.animateTo(
                        targetValue = artistScrollPx,
                        animationSpec = tween(
                            durationMillis = passDuration(artistScrollPx),
                            easing = LinearEasing,
                        ),
                    )
                    delay(REAR_LYRIC_MARQUEE_END_PAUSE_MS)
                    marqueeOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = REAR_LYRIC_MARQUEE_RETURN_MS,
                            easing = FastOutSlowInEasing,
                        ),
                    )
                    marqueeOffset.snapTo(0f)
                    activeLine = 0
                }
                delay(REAR_LYRIC_MARQUEE_CYCLE_PAUSE_MS)
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            RearMarqueeLine(
                textLayout = titleLayout,
                color = titleColor,
                offsetPx = { if (activeLine == 1) marqueeOffset.value else 0f },
                startPx = titleStartPx,
                leftFadePx = leftFadePx,
                rightFadePx = rightFadePx,
                modifier = Modifier.fillMaxWidth(),
            )
            if (artist.isNotBlank()) {
                RearMarqueeLine(
                    textLayout = artistLayout,
                    color = artistColor,
                    offsetPx = { if (activeLine == 2) marqueeOffset.value else 0f },
                    startPx = artistStartPx,
                    leftFadePx = leftFadePx,
                    rightFadePx = rightFadePx,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun RearMarqueeLine(
    textLayout: TextLayoutResult,
    color: Color,
    offsetPx: () -> Float,
    startPx: Float,
    leftFadePx: Float,
    rightFadePx: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val lineHeight = with(density) { textLayout.size.height.toDp() }
    Box(
        modifier = modifier
            .height(lineHeight)
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                // Draw the exact layout that was measured, instead of re-laying out the text
                // through a wrapper Text. This guarantees the scroll target really reaches the
                // end of very long artist strings and never silently rearranges glyphs.
                drawText(
                    textLayoutResult = textLayout,
                    color = color,
                    topLeft = Offset(startPx - offsetPx(), 0f),
                )
                val width = size.width.coerceAtLeast(1f)
                val leftFade = leftFadePx.coerceIn(0f, width * 0.25f)
                val rightFade = rightFadePx.coerceIn(0f, width * 0.25f)
                if (leftFade > 0f || rightFade > 0f) {
                    val stops = ArrayList<Pair<Float, Color>>(4)
                    if (leftFade > 0f) {
                        stops.add(0f to Color.Transparent)
                        stops.add(leftFade / width to Color.Black)
                    } else {
                        stops.add(0f to Color.Black)
                    }
                    if (rightFade > 0f) {
                        stops.add((1f - rightFade / width) to Color.Black)
                        stops.add(1f to Color.Transparent)
                    } else {
                        stops.add(1f to Color.Black)
                    }
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = stops.toTypedArray(),
                            startX = 0f,
                            endX = width,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
            },
    )
}

private const val REAR_LYRIC_TAP_SEEK_DELAY_MS = 600L
private const val LYRICS_TITLE_RIGHT_RESERVE_FRACTION = 0.28f

@Composable
private fun RearEmbeddedLyricView(
    lyrics: List<LyricLine>,
    position: Long,
    playing: Boolean,
    showTranslation: Boolean,
    showPronunciation: Boolean,
    lyricScale: Float,
    lineSpacingMultiplier: Float,
    lyricOffsetMs: Int,
    allowParentHorizontalSwipe: Boolean,
    customTypeface: Typeface?,
    lyricsInteractive: Boolean,
    lyricTheme: btm.m.auraplayer.playback.LyricTheme,
    tokyoLandmark: btm.m.auraplayer.playback.TokyoSceneLandmark,
    lyricBlurEnabled: Boolean,
    lyricBlurStrength: Float,
    ink: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestOnSeek by rememberUpdatedState(onSeek)
    val offsetMs = lyricOffsetMs
        .coerceIn(-REAR_LYRIC_OFFSET_LIMIT_MS, REAR_LYRIC_OFFSET_LIMIT_MS)
        .toLong()
    AndroidView(
        modifier = modifier,
        factory = { context ->
            PlayerLyricView(context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(AndroidColor.TRANSPARENT)
                this.tapSeekDelayMs = REAR_LYRIC_TAP_SEEK_DELAY_MS
                // The view's timeline is the lyric clock (track time + offset). Convert a tap on
                // a lyric back to an actual track position before asking the player to seek.
                this.onSeek = { lyricMs -> latestOnSeek((lyricMs - offsetMs).coerceAtLeast(0L)) }
                this.onLongPress = {}
            }
        },
        update = { view ->
            view.allowParentHorizontalSwipe = allowParentHorizontalSwipe
            view.lyricTypeface(customTypeface)
            view.tapSeekDelayMs = REAR_LYRIC_TAP_SEEK_DELAY_MS
            if (!lyricsInteractive) {
                view.cancelPendingSeek()
            }
            view.onSeek = { lyricMs -> latestOnSeek((lyricMs - offsetMs).coerceAtLeast(0L)) }
            view.lyricTheme(lyricTheme)
            view.tokyoLandmark(tokyoLandmark)
            view.lyricBlurScale(if (lyricBlurEnabled) lyricBlurStrength else 0f)
            view.inkColor(ink.toArgb())
            view.submit(
                lines = lyrics,
                translation = showTranslation,
                pronunciation = showPronunciation,
                textScale = lyricScale,
                lineSpacingMultiplier = lineSpacingMultiplier,
                horizontalPaddingDp = 0f,
            )
            // Shift only the lyric clock. The progress bar and every other player surface keep
            // showing the real track position; a positive offset highlights lyrics later.
            view.position((position + offsetMs).coerceAtLeast(0L), playing)
        },
    )
}

@Composable
private fun RearCircleIconButton(
    icon: Int,
    label: String,
    tint: Color,
    containerColor: Color,
    touchSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(touchSize)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}

@Composable
private fun RearPillSlider(
    value: Float,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit,
) {
    val onChangeState by rememberUpdatedState(onChange)
    val onFinishedState by rememberUpdatedState(onFinished)
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onChangeState(fraction)
                    onFinishedState()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val fraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onChangeState(fraction)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onChangeState(fraction)
                    },
                    onDragEnd = { onFinishedState() },
                    onDragCancel = { onFinishedState() },
                )
            },
    ) {
        val trackHeight = 6.dp.toPx().coerceAtMost(size.height * 0.55f)
        val cy = size.height / 2f
        val radius = trackHeight / 2f
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, cy - radius),
            size = Size(size.width, trackHeight),
            cornerRadius = CornerRadius(radius, radius),
        )
        val fillWidth = (size.width * clamped).coerceAtLeast(if (clamped > 0f) trackHeight else 0f)
        if (fillWidth > 0f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, cy - radius),
                size = Size(fillWidth, trackHeight),
                cornerRadius = CornerRadius(radius, radius),
            )
        }
    }
}

@Composable
private fun RearVolumeBar(
    ink: Color,
    subInk: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AudioManager::class.java) }
    val max = remember(manager) { manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var value by remember {
        mutableFloatStateOf(manager.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat())
    }
    var dragging by remember { mutableStateOf(false) }

    LaunchedEffect(manager) {
        while (true) {
            if (!dragging) value = manager.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
            delay(300)
        }
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.ic_player_volume_muted),
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            colorFilter = ColorFilter.tint(subInk),
        )
        Spacer(Modifier.width(4.dp))
        RearPillSlider(
            value = value,
            activeColor = ink.copy(alpha = 0.85f),
            trackColor = ink.copy(alpha = 0.22f),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onChange = { next ->
                dragging = true
                value = next
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, (next * max).roundToInt(), 0)
            },
            onFinished = { dragging = false },
        )
        Spacer(Modifier.width(4.dp))
        Image(
            painter = painterResource(R.drawable.ic_player_volume_full),
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            colorFilter = ColorFilter.tint(ink),
        )
    }
}
