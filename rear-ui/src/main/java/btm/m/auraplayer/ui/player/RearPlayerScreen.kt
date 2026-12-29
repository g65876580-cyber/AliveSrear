// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui.player

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.RectF
import android.graphics.Typeface
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.view.RoundedCorner
import android.view.WindowInsets
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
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
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import btm.m.auraplayer.AuraApplication
import btm.m.auraplayer.AuraViewModel
import btm.m.auraplayer.rearui.R
import btm.m.auraplayer.lyrics.LyricLine
import btm.m.auraplayer.lyrics.PlayerLyricView
import btm.m.auraplayer.playback.PlayerTheme
import btm.m.auraplayer.rear.REAR_LYRIC_OFFSET_LIMIT_MS
import btm.m.auraplayer.rear.REAR_AOD_OFFSET_LIMIT
import btm.m.auraplayer.rear.REAR_AOD_SCALE_MAX
import btm.m.auraplayer.rear.REAR_AOD_SCALE_MIN
import btm.m.auraplayer.rear.REAR_BATTERY_OFFSET_LIMIT
import btm.m.auraplayer.rear.RearColorMode
import btm.m.auraplayer.playback.TokyoSceneLandmark
import btm.m.auraplayer.playback.LyricTheme
import btm.m.auraplayer.rear.RearScreenConfig
import btm.m.auraplayer.rear.RearScreenOffPage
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
import btm.m.auraplayer.rearui.LocalRearUiPreviewModeChange
import btm.m.auraplayer.rearui.RearAodComponent
import btm.m.auraplayer.rearui.RearGestureGate
import btm.m.auraplayer.rearui.RearUiPreviewMode
import btm.m.auraplayer.ui.tr
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import kotlin.math.pow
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
    isScreenOff: Boolean = isAodMode,
    lyricFont: Typeface? = null,
    onExit: () -> Unit = {},
    backgroundOnly: Boolean = false,
    onLyricsPageChanged: (Boolean) -> Unit = {},
    onAodDrag: ((RearAodComponent, Float, Float) -> Unit)? = null,
    playerPackage: String = "",
    onTutorialRegion: ((String, Rect) -> Unit)? = null,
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
    val playerLogo = remember(playerPackage) {
        if (playerPackage.isBlank()) {
            null
        } else {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(playerPackage)
                val width = drawable.intrinsicWidth.coerceIn(1, 192)
                val height = drawable.intrinsicHeight.coerceIn(1, 192)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, width, height)
                drawable.draw(canvas)
                bitmap.asImageBitmap()
            }.getOrNull()
        }
    }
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
    val previewModeChange = LocalRearUiPreviewModeChange.current
    var rearLyricsMode by rememberSaveable { mutableStateOf(false) }
    val coverTapScope = rememberCoroutineScope()
    var coverTapGeneration by remember { mutableIntStateOf(0) }
    fun setRearLyricsMode(enabled: Boolean) {
        rearLyricsMode = enabled
        if (previewMode != null) {
            previewModeChange?.invoke(
                if (enabled) RearUiPreviewMode.LYRICS else RearUiPreviewMode.CONTROL,
            )
        }
    }
    LaunchedEffect(previewMode) {
        if (previewMode != null) {
            rearLyricsMode = previewMode == RearUiPreviewMode.LYRICS
        }
    }
    val screenOffPage = rearConfig.screenOffPage
    val forcedScreenOffPage = if (
        isScreenOff && (screenOffPage == RearScreenOffPage.CONTROL || screenOffPage == RearScreenOffPage.LYRICS)
    ) {
        screenOffPage
    } else {
        null
    }
    val showSimplifiedAod = isAodMode && forcedScreenOffPage == null
    var previousScreenOff by remember { mutableStateOf(isScreenOff) }
    var pageBeforeScreenOff by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isScreenOff, screenOffPage, rearConfig.restorePageOnWake) {
        if (previewMode == null) {
            val screenOffChanged = isScreenOff != previousScreenOff
            val pageOverride =
                screenOffPage == RearScreenOffPage.CONTROL || screenOffPage == RearScreenOffPage.LYRICS
            if (isScreenOff) {
                if (screenOffChanged) {
                    pageBeforeScreenOff = rearLyricsMode
                }
                if (pageOverride) {
                    setRearLyricsMode(screenOffPage == RearScreenOffPage.LYRICS)
                }
            } else if (screenOffChanged) {
                if (rearConfig.restorePageOnWake) {
                    pageBeforeScreenOff?.let { setRearLyricsMode(it) }
                } else if (pageOverride) {
                    setRearLyricsMode(screenOffPage == RearScreenOffPage.LYRICS)
                }
                pageBeforeScreenOff = null
            }
        }
        previousScreenOff = isScreenOff
    }
    val displayMode = when {
        forcedScreenOffPage == RearScreenOffPage.LYRICS -> RearDisplayMode.LYRICS
        forcedScreenOffPage == RearScreenOffPage.CONTROL -> RearDisplayMode.CONTROL
        showSimplifiedAod -> RearDisplayMode.AOD
        previewMode == RearUiPreviewMode.LYRICS -> RearDisplayMode.LYRICS
        rearLyricsMode -> RearDisplayMode.LYRICS
        else -> RearDisplayMode.CONTROL
    }
    val lyricsPageActive = displayMode == RearDisplayMode.LYRICS
    LaunchedEffect(lyricsPageActive) {
        onLyricsPageChanged(lyricsPageActive)
    }
    LaunchedEffect(displayMode) {
        val isLyrics = displayMode == RearDisplayMode.LYRICS
        RearGestureGate.setPageFlags(
            lyricsActive = isLyrics,
            controlActive = displayMode == RearDisplayMode.CONTROL,
        )
        if (!isLyrics) {
            RearGestureGate.clearLyricsRegion()
        }
    }
    var lyricsDragActive by remember { mutableStateOf(false) }
    var hintAnchorY by remember { mutableStateOf<Dp?>(null) }
    var lyricsProgress by remember {
        mutableFloatStateOf(if (displayMode == RearDisplayMode.LYRICS) 1f else 0f)
    }
    LaunchedEffect(displayMode, lyricsDragActive) {
        if (!lyricsDragActive) {
            val target = if (displayMode == RearDisplayMode.LYRICS) 1f else 0f
            animate(
                initialValue = lyricsProgress,
                targetValue = target,
                animationSpec = tween(340, easing = LinearOutSlowInEasing),
            ) { value, _ ->
                lyricsProgress = value
            }
            lyricsProgress = target
        }
    }
    val batteryProgress = when {
        !rearConfig.showBattery -> 0f
        displayMode == RearDisplayMode.AOD -> 1f
        else -> 1f - lyricsProgress.coerceIn(0f, 1f)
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
    // Control <-> Lyrics uses an interactive progress so the title drag can scrub the
    // transition frame by frame. AOD transitions still use the automatic Transition values.
    val useAutoTransition = transition.currentState == RearDisplayMode.AOD ||
        transition.targetState == RearDisplayMode.AOD
    val autoLyricsAlpha by transition.animateFloat(
        transitionSpec = { floatSpec() },
        label = "lyricAlpha",
    ) { mode ->
        if (mode == RearDisplayMode.LYRICS) 1f else 0f
    }
    val lyricsAlpha = if (useAutoTransition) autoLyricsAlpha else lyricsProgress.coerceIn(0f, 1f)

    val lyricSpec = remember(resolvedAppearance.lyricTheme) { lyricThemeSpec(resolvedAppearance.lyricTheme) }
    val lyricInkBlend = if (!amoledBlack && !showSimplifiedAod && resolvedAppearance.lyricTheme != btm.m.auraplayer.playback.LyricTheme.BLUR) {
        lyricsAlpha.coerceIn(0f, 1f)
    } else {
        0f
    }
    val baseInk = when {
        showSimplifiedAod -> Color.White
        resolvedAppearance.theme == PlayerTheme.MATERIAL && expressiveColors != null -> expressiveColors.onSurface
        resolvedAppearance.theme == PlayerTheme.ONE && oneUiColors != null -> oneUiColors.text
        oklabAmbient != null -> oklabAmbient.activeInk
        isLightPalette -> Color(palette.neutral.tone(10))
        else -> Color.White
    }
    val baseSubInk = when {
        showSimplifiedAod -> Color.White.copy(alpha = 0.72f)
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

    val baseSurfaceColor = if (isLightPalette && !showSimplifiedAod) Color(0xFFF6F5FA) else Color.Black
    val rearBackdrop = rememberLayerBackdrop {
        drawRect(baseSurfaceColor)
        drawContent()
    }

    val trackSwipeState = rememberTrackSwipeState()
    var titleSwitchDirection by remember { mutableIntStateOf(1) }
    val switchNext: () -> Unit = {
        // next: old title exits left, new title enters from the right
        titleSwitchDirection = -1
        model.next()
    }
    val switchPrevious: () -> Unit = {
        // previous: old title exits right, new title enters from the left
        titleSwitchDirection = 1
        model.previous()
    }
    LaunchedEffect(trackSwipeState.dragging) {
        if (!trackSwipeState.dragging) hintAnchorY = null
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseSurfaceColor),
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
            val aodDensity = LocalDensity.current
            val aodWidthPx = with(aodDensity) { maxWidth.toPx() }.coerceAtLeast(1f)
            val aodHeightPx = with(aodDensity) { maxHeight.toPx() }.coerceAtLeast(1f)
            val aodCoverScale = rearConfig.aodCoverScale.coerceIn(REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX)
            val aodInfoScale = rearConfig.aodInfoScale.coerceIn(REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX)
            val aodBatteryScale = rearConfig.aodBatteryScale.coerceIn(REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX)
            val aodCoverSizeBase = (maxHeight * 0.44f).coerceIn(66.dp, 88.dp)
            val aodCoverSize = (aodCoverSizeBase * aodCoverScale).coerceAtMost(maxHeight.coerceAtLeast(1.dp))
            val aodTextHeight = 20.dp * aodInfoScale
            val aodTotalHeight = aodCoverSize + 8.dp + aodTextHeight
            val aodCoverX = (maxWidth * rearConfig.aodCoverOffsetX.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT))
                .coerceIn(0.dp, (maxWidth - aodCoverSize).coerceAtLeast(0.dp))
            val aodCoverY = (((maxHeight - aodTotalHeight) / 2f).coerceAtLeast(0.dp) +
                maxHeight * rearConfig.aodCoverOffsetY.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT))
                .coerceIn(0.dp, (maxHeight - aodCoverSize).coerceAtLeast(0.dp))
            val aodInfoShift = maxWidth * rearConfig.aodInfoOffsetX.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT)
            val aodInfoY = ((aodCoverY + aodCoverSize + 8.dp) +
                maxHeight * rearConfig.aodInfoOffsetY.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT))
                .coerceIn(0.dp, (maxHeight - aodTextHeight).coerceAtLeast(0.dp))
            val aodDragEnabled = previewMode == RearUiPreviewMode.AOD && onAodDrag != null
            val latestAodDrag = rememberUpdatedState(onAodDrag)

            val topVolumeRoom = contentWidth - controlCoverSize - 28.dp
            val showTopVolume = rearConfig.showVolume && topVolumeRoom >= 64.dp
            val showBottomVolume = rearConfig.showVolume && !showTopVolume
            val infoBlockHeight = if (compact) 29.dp else 31.dp
            val sliderHeight = if (compact) 14.dp else 17.dp
            val narrowControls = compact || contentWidth < 235.dp
            val touchSize = if (narrowControls) 30.dp else 36.dp
            val iconSize = if (narrowControls) 17.dp else 20.dp
            val extraVolumeHeight = if (showBottomVolume) 20.dp else 0.dp
            val gapCount = if (showBottomVolume) 5f else 4f
            val timeLabelHeight = if (compact) 11.dp else 13.dp
            val controlContentHeight =
                controlCoverSize + infoBlockHeight + sliderHeight + timeLabelHeight + 2.dp +
                    (touchSize + 2.dp) + extraVolumeHeight
            val bandGap = ((maxHeight - controlContentHeight) / gapCount).coerceIn(3.dp, 18.dp)

            val controlInfoY = controlCoverSize + bandGap

            val autoCoverSize by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "coverSize",
            ) { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> controlCoverSize
                    RearDisplayMode.LYRICS -> lyricsCoverSize
                    RearDisplayMode.AOD -> aodCoverSize
                }
            }
            val autoCoverCorner by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "coverCorner",
            ) { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> 9.dp
                    RearDisplayMode.LYRICS -> 6.dp
                    RearDisplayMode.AOD -> 11.dp
                }
            }
            val autoCoverY by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "coverY",
            ) { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> 0.dp
                    RearDisplayMode.LYRICS -> 0.dp
                    RearDisplayMode.AOD -> aodCoverY
                }
            }
            val autoCoverX by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "coverX",
            ) { mode ->
                if (mode == RearDisplayMode.AOD) aodCoverX else 0.dp
            }
            val autoInfoX by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "infoX",
            ) { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> 0.dp
                    RearDisplayMode.LYRICS -> lyricsCoverSize + REAR_LYRIC_COVER_BASE_GAP_DP.dp
                    RearDisplayMode.AOD -> 0.dp
                }
            }
            val autoInfoY by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "infoY",
            ) { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> controlInfoY
                    RearDisplayMode.LYRICS -> 3.dp
                    RearDisplayMode.AOD -> aodInfoY
                }
            }
            val autoInfoTextScale by transition.animateFloat(
                transitionSpec = { floatSpec() },
                label = "infoScale",
            ) { mode ->
                when (mode) {
                    RearDisplayMode.CONTROL -> 1f
                    RearDisplayMode.LYRICS -> 0.86f
                    RearDisplayMode.AOD -> 1.16f * aodInfoScale
                }
            }
            val aodInfoShiftX by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "aodInfoShiftX",
            ) { mode -> if (mode == RearDisplayMode.AOD) aodInfoShift else 0.dp }
            val autoControlsAlpha by transition.animateFloat(
                transitionSpec = { floatSpec() },
                label = "ctrlAlpha",
            ) { mode -> if (mode == RearDisplayMode.CONTROL) 1f else 0f }
            val autoControlsBlur by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "ctrlBlur",
            ) { mode -> if (mode == RearDisplayMode.CONTROL) 0.dp else 10.dp }
            val autoLyricsBlur by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "lyricBlur",
            ) { mode -> if (mode == RearDisplayMode.LYRICS) 0.dp else 10.dp }

            val p = lyricsProgress.coerceIn(0f, 1f)
            val coverSize = if (useAutoTransition) autoCoverSize else lerpDp(controlCoverSize, lyricsCoverSize, p)
            val coverCorner = if (useAutoTransition) autoCoverCorner else lerpDp(9.dp, 6.dp, p)
            val coverY = if (useAutoTransition) autoCoverY else 0.dp
            val coverX = if (useAutoTransition) autoCoverX else 0.dp
            val infoX = if (useAutoTransition) {
                autoInfoX
            } else {
                lerpDp(0.dp, lyricsCoverSize + REAR_LYRIC_COVER_BASE_GAP_DP.dp, p)
            }
            val infoY = if (useAutoTransition) autoInfoY else lerpDp(controlInfoY, 3.dp, p)
            // The title is positioned by the same transition progress as the rest of the page.
            // During a vertical drag the progress is derived from the title's dragged position
            // (see onVerticalDragProgress), so the title under the finger is exactly the title
            // that remains after release — no final jump.
            val titleSpan = (controlInfoY - 3.dp).value
            val titlePosition = if (titleSpan > 0f) {
                ((infoY.value - 3f) / titleSpan).coerceIn(0f, 1f)
            } else {
                0f
            }
            val transitionBlurFactor = if (useAutoTransition) {
                0f
            } else {
                1f - kotlin.math.abs(2f * titlePosition - 1f)
            }
            // Allow the title to keep moving a little past the page target, with very strong
            // resistance, instead of hitting a hard stop at the target position.
            val titleTravelDp = (controlInfoY - 3.dp).value.coerceAtLeast(1f)
            val titleDragOffsetDp = with(LocalDensity.current) {
                trackSwipeState.offsetY.toDp()
            }.value
            val overscrollTarget = if (lyricsDragActive) {
                if (displayMode == RearDisplayMode.LYRICS) {
                    (titleDragOffsetDp - titleTravelDp).coerceAtLeast(0f) * 0.2f
                } else {
                    -((-titleDragOffsetDp - titleTravelDp).coerceAtLeast(0f) * 0.2f)
                }
            } else {
                0f
            }
            val titleOverscrollY by animateDpAsState(
                targetValue = overscrollTarget.dp,
                animationSpec = if (lyricsDragActive) {
                    snap()
                } else {
                    tween(180, easing = LinearOutSlowInEasing)
                },
                label = "titleOverscrollY",
            )
            val infoTextScale = if (useAutoTransition) {
                autoInfoTextScale
            } else {
                1f + (0.86f - 1f) * p
            }
            val controlsAlpha = if (useAutoTransition) autoControlsAlpha else 1f - p
            val controlsBlur = if (useAutoTransition) autoControlsBlur else (12f * transitionBlurFactor).dp
            val lyricsBlur = if (useAutoTransition) autoLyricsBlur else (12f * transitionBlurFactor).dp

            val infoTopPaddingInControl = controlInfoY + infoBlockHeight + bandGap
            val lyricsTopPadding = lyricsCoverSize + 4.dp

            // Controls layer: progress slider + [Prev, Play/Pause, Next] (+ inline volume)
            if (controlsAlpha > 0.01f) {
                RearControlsLayer(
                    model = model,
                    theme = resolvedAppearance.theme,
                    expressiveColors = expressiveColors,
                    oneUiColors = oneUiColors,
                    controlsAlpha = controlsAlpha,
                    controlsBlur = controlsBlur,
                    infoTopPaddingInControl = infoTopPaddingInControl,
                    bandGap = bandGap,
                    ink = ink,
                    subInk = subInk,
                    sliderHeight = sliderHeight,
                    timeLabelHeight = timeLabelHeight,
                    compact = compact,
                    contentWidth = contentWidth,
                    touchSize = touchSize,
                    iconSize = iconSize,
                    showBottomVolume = showBottomVolume,
                    hapticEnabled = rearConfig.hapticFeedbackEnabled,
                    switchNext = switchNext,
                    switchPrevious = switchPrevious,
                    onTutorialRegion = onTutorialRegion,
                )
            }

            if (controlsAlpha > 0.01f && showTopVolume) {
                val topVolWidth = topVolumeRoom.coerceIn(72.dp, 160.dp)
                val topVolX = (contentWidth - 16.dp - topVolWidth)
                    .coerceAtLeast(controlCoverSize + 12.dp)
                // Put the bar at the cover's lower edge so it clears the status/cutout area.
                val topVolY = (controlCoverSize - 20.dp).coerceAtLeast(0.dp)
                RearVolumeBar(
                    ink = ink,
                    subInk = subInk,
                    hapticEnabled = rearConfig.hapticFeedbackEnabled,
                    modifier = Modifier
                        .offset { IntOffset(topVolX.roundToPx(), topVolY.roundToPx()) }
                        .width(topVolWidth)
                        .height(20.dp)
                        .graphicsLayer { alpha = controlsAlpha }
                        .then(
                            if (controlsBlur > 0.2.dp) {
                                Modifier.blur(controlsBlur, BlurredEdgeTreatment.Unbounded)
                            } else {
                                Modifier
                            },
                        ),
                )
            }
            // Lyrics layer, flush left-aligned with info & blurred/faded on mode switch
            RearLyricsLayer(
                model = model,
                lyricsAlpha = lyricsAlpha,
                lyricsProgress = lyricsProgress,
                lyricsBlur = lyricsBlur,
                lyricsTopPadding = lyricsTopPadding,
                ink = ink,
                subInk = subInk,
                rearConfig = rearConfig,
                lyricFont = lyricFont,
                displayMode = displayMode,
                lyricTheme = resolvedAppearance.lyricTheme,
                tokyoLandmark = resolvedAppearance.tokyoSceneLandmark,
                allowParentHorizontalSwipe = rearConfig.swipeTracks,
            )

            val coverShape = RoundedCornerShape(coverCorner)
            val adaptIrregular = LocalAdaptIrregularCovers.current && song.artwork.isNotBlank()
            val rearCoverRatio = rememberCoverAspectRatio(song.artwork, enabled = adaptIrregular)
            var measuredRearRatio by remember(song.artwork, adaptIrregular) { mutableStateOf<Float?>(null) }
            val effectiveRearRatio = measuredRearRatio ?: rearCoverRatio
            // Shared seamless Cover (adapts aspect ratio when irregular cover adaptation is enabled)
            Box(
                modifier = Modifier
                    .zIndex(1f)
                    .offset { IntOffset(coverX.roundToPx(), coverY.roundToPx()) }
                    .size(coverSize)
                    .onGloballyPositioned { onTutorialRegion?.invoke("cover", it.boundsInWindow()) }
                    .aodPreviewDrag(aodDragEnabled, aodWidthPx, aodHeightPx) { dx, dy ->
                        latestAodDrag.value?.invoke(RearAodComponent.COVER, dx, dy)
                    },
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
                            onClick = {
                                val generation = ++coverTapGeneration
                                val sleepGeneration =
                                    RearGestureGate.currentDoubleTapSleepGeneration()
                                coverTapScope.launch {
                                    // Delay the page switch so a double-tap-to-sleep does not
                                    // also toggle control/lyrics on its first tap.
                                    delay(COVER_TAP_SWITCH_DELAY_MS)
                                    if (generation == coverTapGeneration &&
                                        RearGestureGate.currentDoubleTapSleepGeneration() == sleepGeneration
                                    ) {
                                        setRearLyricsMode(!rearLyricsMode)
                                    }
                                }
                            },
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
                if (rearConfig.showPlayerLogo && playerLogo != null) {
                    val logoSize = (coverSize * 0.28f).coerceIn(9.dp, 22.dp)
                    val logoPad = (coverSize * 0.045f).coerceIn(1.dp, 5.dp)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(logoPad)
                            .size(logoSize)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = playerLogo,
                            contentDescription = "播放器",
                            modifier = Modifier
                                .size((logoSize - 2.dp).coerceAtLeast(1.dp))
                                .clip(RoundedCornerShape(50)),
                        )
                    }
                }
            }

            // Shared seamless Title + Artist block (scales & translates between Control / Lyrics / AOD)
            val autoLyricsEndReserve by transition.animateDp(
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
            val autoLyricsLeftBleed by transition.animateDp(
                transitionSpec = { spatialSpec() },
                label = "lyricsLeftBleed",
            ) { mode ->
                if (mode == RearDisplayMode.LYRICS) REAR_LYRIC_COVER_BASE_GAP_DP.dp else 0.dp
            }
            val lyricsEndReserve = if (useAutoTransition) {
                autoLyricsEndReserve
            } else {
                lerpDp(
                    0.dp,
                    maxOf(
                        lyricsCoverSize + REAR_LYRIC_COVER_BASE_GAP_DP.dp,
                        maxWidth * LYRICS_TITLE_RIGHT_RESERVE_FRACTION,
                    ) + 3.dp,
                    p,
                )
            }
            val lyricsLeftBleed = if (useAutoTransition) {
                autoLyricsLeftBleed
            } else {
                lerpDp(0.dp, REAR_LYRIC_COVER_BASE_GAP_DP.dp, p)
            }
            val headerOffsetX = (infoX - lyricsLeftBleed + aodInfoShiftX)
                .coerceIn(0.dp, (maxWidth - 60.dp).coerceAtLeast(0.dp))
            val headerWidth = (maxWidth - infoX - lyricsEndReserve + lyricsLeftBleed - aodInfoShiftX)
                .coerceAtLeast(60.dp)
            // Title blur uses the straight-line distance from the title's actual position to the
            // two target points (control title position and lyrics title position), not separate
            // horizontal/vertical components. It is sharp at either target and strongest halfway
            // between them, with no discontinuity at the midpoint.
            val titleCurrentX = headerOffsetX + with(LocalDensity.current) {
                trackSwipeState.offsetX.toDp()
            }
            val titleCurrentY = infoY + titleOverscrollY
            val titleTargetControlX = 0.dp
            val titleTargetControlY = controlInfoY
            val titleTargetLyricsX = lyricsCoverSize
            val titleTargetLyricsY = 3.dp
            val dxControl = (titleCurrentX - titleTargetControlX).value
            val dyControl = (titleCurrentY - titleTargetControlY).value
            val dxLyrics = (titleCurrentX - titleTargetLyricsX).value
            val dyLyrics = (titleCurrentY - titleTargetLyricsY).value
            val distanceControl = kotlin.math.sqrt(dxControl * dxControl + dyControl * dyControl)
            val distanceLyrics = kotlin.math.sqrt(dxLyrics * dxLyrics + dyLyrics * dyLyrics)
            val targetHalfDistance = kotlin.math.sqrt(
                (titleTargetLyricsX - titleTargetControlX).value.let { it * it } +
                    (titleTargetLyricsY - titleTargetControlY).value.let { it * it },
            ) / 2f
            val titleBlurFactor = (minOf(distanceControl, distanceLyrics) /
                targetHalfDistance.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val titleTransitionBlur = (8f * titleBlurFactor).dp
            // The hint still follows the background's vertical transition blur, but with a small
            // dead zone so a short upward movement does not blur it.
            val hintDeadZone = 0.15f
            val hintBlurT = ((transitionBlurFactor - hintDeadZone) / (1f - hintDeadZone))
                .coerceIn(0f, 1f)
            val hintBackgroundBlur = (8f * (if (hintBlurT <= 0f) 0f else hintBlurT.pow(0.7f))).dp
            val hintOffsetY = if (hintAnchorY != null) {
                hintAnchorY!! - infoY
            } else {
                0.dp
            }
            val gestureDensity = LocalDensity.current
            RearTitleHeader(
                trackKey = song.id.toString(),
                title = song.title,
                artist = song.artist,
                titleSize = (13.5f * infoTextScale).sp,
                titleLineHeight = (16f * infoTextScale).sp,
                artistSize = (11f * infoTextScale).sp,
                artistLineHeight = (13f * infoTextScale).sp,
                titleColor = ink,
                artistColor = subInk,
                displayMode = displayMode,
                model = model,
                lyricOffsetMs = rearConfig.lyricOffsetMs,
                showArtistLyrics = rearConfig.showArtistLyrics,
                animateControlLyrics = !isScreenOff,
                swipeEnabled = rearConfig.swipeTracks && displayMode != RearDisplayMode.AOD,
                swipeHapticEnabled = rearConfig.hapticFeedbackEnabled && rearConfig.swipeTracksHaptic,
                swipeState = trackSwipeState,
                switchDirection = titleSwitchDirection,
                onNext = switchNext,
                onPrevious = switchPrevious,
                onVerticalDragStart = { up ->
                    lyricsDragActive = true
                    hintAnchorY = if (displayMode == RearDisplayMode.LYRICS) 3.dp else controlInfoY
                    lyricsProgress = if (up) 0f else 1f
                },
                onVerticalDragProgress = { up, _ ->
                    val offsetDp = with(gestureDensity) {
                        trackSwipeState.offsetY.toDp()
                    }.value
                    val travel = (controlInfoY - 3.dp).value.coerceAtLeast(1f)
                    lyricsProgress = if (up) {
                        (-offsetDp / travel).coerceIn(0f, 1f)
                    } else {
                        1f - (offsetDp / travel).coerceIn(0f, 1f)
                    }
                },
                onVerticalDragEnd = { up, commit ->
                    lyricsDragActive = false
                    if (commit) setRearLyricsMode(up)
                },
                onExitLyrics = { setRearLyricsMode(false) },
                titleTransitionBlur = titleTransitionBlur,
                hintBackgroundBlur = hintBackgroundBlur,
                hintOffsetY = hintOffsetY,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            headerOffsetX.roundToPx(),
                            (infoY + titleOverscrollY).roundToPx(),
                        )
                    }
                    .width(headerWidth)
                    .onGloballyPositioned { onTutorialRegion?.invoke("title", it.boundsInWindow()) }
                    .aodPreviewDrag(aodDragEnabled, aodWidthPx, aodHeightPx) { dx, dy ->
                        latestAodDrag.value?.invoke(RearAodComponent.INFO, dx, dy)
                    },
            )
            }

        }
            val batteryAodTransition = updateTransition(
                targetState = displayMode == RearDisplayMode.AOD,
                label = "rearBatteryAod",
            )
            val batteryAodProgress by batteryAodTransition.animateFloat(
                transitionSpec = { tween(450, easing = FastOutSlowInEasing) },
                label = "rearBatteryAodProgress",
            ) { aod -> if (aod) 1f else 0f }
            val batteryNormalX = maxWidth * rearConfig.batteryOffsetX.coerceIn(
                -REAR_BATTERY_OFFSET_LIMIT,
                REAR_BATTERY_OFFSET_LIMIT,
            )
            val batteryNormalY = maxHeight * rearConfig.batteryOffsetY.coerceIn(
                -REAR_BATTERY_OFFSET_LIMIT,
                REAR_BATTERY_OFFSET_LIMIT,
            )
            // +20% horizontally aligns with the system clock; in AOD the battery settles
            // just below the clock at that same horizontal position.
            val batteryDensity = LocalDensity.current
            val batteryDragWidthPx = with(batteryDensity) { maxWidth.toPx() }.coerceAtLeast(1f)
            val batteryDragHeightPx = with(batteryDensity) { maxHeight.toPx() }.coerceAtLeast(1f)
            val batteryAodScaleValue = rearConfig.aodBatteryScale.coerceIn(REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX)
            val batteryAodDragEnabled = previewMode == RearUiPreviewMode.AOD && onAodDrag != null
            val batteryLatestAodDrag = rememberUpdatedState(onAodDrag)
            val batteryAodX = (maxWidth * (REAR_BATTERY_AOD_X_FRACTION +
                rearConfig.aodBatteryOffsetX.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT)))
                .coerceIn(0.dp, maxWidth.coerceAtLeast(0.dp))
            val batteryAodY = (maxHeight * (REAR_BATTERY_AOD_Y_FRACTION +
                rearConfig.aodBatteryOffsetY.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT)))
                .coerceIn(0.dp, maxHeight.coerceAtLeast(0.dp))
            val batteryAodScale by batteryAodTransition.animateFloat(
                transitionSpec = { tween(450, easing = FastOutSlowInEasing) },
                label = "rearBatteryAodScale",
            ) { aod -> if (aod) batteryAodScaleValue else 1f }
            val batteryOffsetX = batteryNormalX +
                (batteryAodX - batteryNormalX) * batteryAodProgress
            val batteryOffsetY = batteryNormalY +
                (batteryAodY - batteryNormalY) * batteryAodProgress
            RearBatteryIndicator(
                ink = ink,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        top = safeTop + 4.dp + maxHeight * 0.045f,
                        end = safeEnd + 62.dp + maxWidth * 0.037f,
                    )
                    .offset(
                        x = batteryOffsetX,
                        y = batteryOffsetY,
                    )
                    .aodPreviewDrag(batteryAodDragEnabled, batteryDragWidthPx, batteryDragHeightPx) { dx, dy ->
                        batteryLatestAodDrag.value?.invoke(RearAodComponent.BATTERY, dx, dy)
                    }
                    .graphicsLayer {
                        alpha = batteryProgress
                        scaleX = batteryAodScale
                        scaleY = batteryAodScale
                        val blurPx = 12.dp.toPx() * (1f - batteryProgress)
                        renderEffect = if (blurPx > 0.1f) {
                            BlurEffect(blurPx, blurPx, TileMode.Decal)
                        } else {
                            null
                        }
                    },
            )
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
private fun Modifier.aodPreviewDrag(
    enabled: Boolean,
    dragWidthPx: Float,
    dragHeightPx: Float,
    onDrag: (Float, Float) -> Unit,
): Modifier {
    if (!enabled) return this
    return pointerInput(enabled, dragWidthPx, dragHeightPx) {
        detectDragGestures { change, dragAmount ->
            change.consume()
            onDrag(
                dragAmount.x / dragWidthPx.coerceAtLeast(1f),
                dragAmount.y / dragHeightPx.coerceAtLeast(1f),
            )
        }
    }
}

private fun Modifier.titleSwipeVisual(
    enabled: Boolean,
    offsetX: Float,
    transitionBlur: Dp = 0.dp,
): Modifier {
    if (!enabled) return this
    return offset { IntOffset(offsetX.roundToInt(), 0) }.graphicsLayer {
        val blurPx = transitionBlur.toPx()
        renderEffect = if (blurPx > 0.1f) {
            BlurEffect(blurPx, blurPx, TileMode.Decal)
        } else {
            null
        }
    }
}


@Composable
private fun RearControlsLayer(
    model: AuraViewModel,
    theme: PlayerTheme,
    expressiveColors: PlayerExpressiveColors?,
    oneUiColors: PlayerOneUiColors?,
    controlsAlpha: Float,
    controlsBlur: Dp,
    infoTopPaddingInControl: Dp,
    bandGap: Dp,
    ink: Color,
    subInk: Color,
    sliderHeight: Dp,
    timeLabelHeight: Dp,
    compact: Boolean,
    contentWidth: Dp,
    touchSize: Dp,
    iconSize: Dp,
    showBottomVolume: Boolean,
    hapticEnabled: Boolean,
    switchNext: () -> Unit,
    switchPrevious: () -> Unit,
    onTutorialRegion: ((String, Rect) -> Unit)?,
) {
    val haptics = LocalHapticFeedback.current
    val onPlayPause: () -> Unit = {
        if (hapticEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
        }
        model.togglePlayback()
    }
    val onNextClick: () -> Unit = {
        if (hapticEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
        }
        switchNext()
    }
    val onPreviousClick: () -> Unit = {
        if (hapticEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
        }
        switchPrevious()
    }


                val activePlaying = model.playing || model.playbackRequested
                var scrubbing by remember { mutableStateOf(false) }
                var scrubFraction by remember { mutableFloatStateOf(0f) }
                val safeDuration = model.duration.coerceAtLeast(1L)
                val progressFraction = if (scrubbing) {
                    scrubFraction
                } else {
                    (model.position.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                }
                val displayPositionMs = if (scrubbing) {
                    (scrubFraction * safeDuration).toLong().coerceIn(0L, safeDuration)
                } else {
                    model.position.coerceIn(0L, safeDuration)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = controlsAlpha }
                        .then(
                            if (controlsBlur > 0.2.dp) {
                                Modifier.blur(controlsBlur, BlurredEdgeTreatment.Unbounded)
                            } else {
                                Modifier
                            },
                        )
                        .padding(top = infoTopPaddingInControl)
                        .onGloballyPositioned { onTutorialRegion?.invoke("controls", it.boundsInWindow()) },
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(bandGap),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    when {
                        theme == PlayerTheme.MATERIAL && expressiveColors != null -> {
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
                        theme == PlayerTheme.ONE && oneUiColors != null -> {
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(timeLabelHeight),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val timeSize = if (compact) 9.sp else 10.sp
                        Text(
                            text = formatPlaybackTime(displayPositionMs),
                            color = subInk.copy(alpha = 0.86f),
                            fontSize = timeSize,
                            lineHeight = timeLabelHeight.value.sp,
                            maxLines = 1,
                        )
                        Text(
                            text = formatPlaybackTime(safeDuration),
                            color = subInk.copy(alpha = 0.66f),
                            fontSize = timeSize,
                            lineHeight = timeLabelHeight.value.sp,
                            maxLines = 1,
                        )
                    }
                    }

                    val inlineVolumeWidth = (contentWidth * 0.30f).coerceIn(72.dp, 120.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when {
                            theme == PlayerTheme.MATERIAL && expressiveColors != null -> {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    MaterialExpressiveTransportButton(
                                        icon = R.drawable.ic_player_previous,
                                        label = tr("previous_track", "上一首"),
                                        containerColor = expressiveColors.surfaceContainerHigh,
                                        contentColor = expressiveColors.iconInk,
                                        width = touchSize,
                                        height = touchSize,
                                        iconSize = iconSize,
                                        onClick = onPreviousClick,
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
                                        onClick = onPlayPause,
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
                                        onClick = onNextClick,
                                    )
                                }
                            }
                            theme == PlayerTheme.ONE && oneUiColors != null -> {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    OneUiPlayerTransportButton(
                                        icon = R.drawable.ic_player_previous,
                                        label = tr("previous_track", "上一首"),
                                        colors = oneUiColors,
                                        touchSize = touchSize,
                                        iconSize = iconSize,
                                        onClick = onPreviousClick,
                                    )
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    OneUiPlayerPlayPauseButton(
                                        playing = activePlaying,
                                        label = tr("play_pause", "播放/暂停"),
                                        colors = oneUiColors,
                                        touchSize = touchSize + 2.dp,
                                        iconSize = iconSize + 3.dp,
                                        onClick = onPlayPause,
                                    )
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    OneUiPlayerTransportButton(
                                        icon = R.drawable.ic_player_next,
                                        label = tr("next_track", "下一首"),
                                        colors = oneUiColors,
                                        touchSize = touchSize,
                                        iconSize = iconSize,
                                        onClick = onNextClick,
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
                                        onClick = onPreviousClick,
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
                                        onClick = onPlayPause,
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
                                        onClick = onNextClick,
                                    )
                                }
                            }
                        }
                    }

                    if (showBottomVolume) {
                        RearVolumeBar(
                            ink = ink,
                            subInk = subInk,
                            hapticEnabled = hapticEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp),
                        )
                    }

                }
            }

@Composable
private fun RearLyricsLayer(
    model: AuraViewModel,
    lyricsAlpha: Float,
    lyricsProgress: Float,
    lyricsBlur: Dp,
    lyricsTopPadding: Dp,
    ink: Color,
    subInk: Color,
    rearConfig: RearScreenConfig,
    lyricFont: Typeface?,
    displayMode: RearDisplayMode,
    lyricTheme: LyricTheme,
    tokyoLandmark: TokyoSceneLandmark,
    allowParentHorizontalSwipe: Boolean,
) {
    if (lyricsAlpha <= 0.01f) return
    val gestureDensity = LocalDensity.current
    val gestureSideInsetPx = with(gestureDensity) { 32.dp.toPx() }
    val gestureBottomInsetPx = with(gestureDensity) { 26.dp.toPx() }

                DisposableEffect(Unit) {
                    onDispose { RearGestureGate.clearLyricsRegion() }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = lyricsAlpha
                            translationY = (1f - lyricsProgress.coerceIn(0f, 1f)) * 16.dp.toPx()
                        }
                        .then(
                            if (lyricsBlur > 0.2.dp) {
                                Modifier.blur(lyricsBlur, BlurredEdgeTreatment.Unbounded)
                            } else {
                                Modifier
                            },
                        )
                        .padding(top = lyricsTopPadding)
                        .onGloballyPositioned { coordinates ->
                            val bounds = coordinates.boundsInWindow()
                            RearGestureGate.setLyricsRegion(
                                RectF(
                                    bounds.left + gestureSideInsetPx,
                                    bounds.top,
                                    bounds.right - gestureSideInsetPx,
                                    bounds.bottom - gestureBottomInsetPx,
                                ),
                            )
                        },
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
                            allowParentHorizontalSwipe = allowParentHorizontalSwipe,
                            customTypeface = lyricFont,
                            lyricsInteractive = displayMode == RearDisplayMode.LYRICS,
                            lyricTheme = lyricTheme,
                            tokyoLandmark = tokyoLandmark,
                            lyricBlurEnabled = rearConfig.lyricBlurEnabled,
                            lyricBlurStrength = rearConfig.lyricBlurStrength,
                            ink = ink,
                            onSeek = model::seekTo,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

@Composable
private fun RearTitleHeader(
    trackKey: String,
    title: String,
    artist: String,
    titleSize: TextUnit,
    titleLineHeight: TextUnit,
    artistSize: TextUnit,
    artistLineHeight: TextUnit,
    titleColor: Color,
    artistColor: Color,
    displayMode: RearDisplayMode,
    model: AuraViewModel,
    lyricOffsetMs: Int,
    showArtistLyrics: Boolean,
    animateControlLyrics: Boolean,
    swipeEnabled: Boolean,
    swipeHapticEnabled: Boolean,
    swipeState: TrackSwipeState,
    switchDirection: Int,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onVerticalDragStart: (up: Boolean) -> Unit,
    onVerticalDragProgress: (up: Boolean, progress: Float) -> Unit,
    onVerticalDragEnd: (up: Boolean, commit: Boolean) -> Unit,
    onExitLyrics: () -> Unit,
    titleTransitionBlur: Dp = 0.dp,
    hintBackgroundBlur: Dp = 0.dp,
    hintOffsetY: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var controlShowArtistFirst by remember { mutableStateOf(false) }
    var controlTrackKey by remember { mutableStateOf(trackKey) }
    LaunchedEffect(trackKey, animateControlLyrics, showArtistLyrics) {
        val newTrack = trackKey != controlTrackKey
        controlTrackKey = trackKey
        if (newTrack && animateControlLyrics && showArtistLyrics) {
            controlShowArtistFirst = true
            delay(700L)
            controlShowArtistFirst = false
        } else if (!animateControlLyrics || !showArtistLyrics) {
            controlShowArtistFirst = false
        }
    }
    var verticalPastThreshold by remember { mutableStateOf(false) }
    LaunchedEffect(swipeState.dragging) {
        if (!swipeState.dragging) verticalPastThreshold = false
    }
    LaunchedEffect(
        swipeState.dragging,
        swipeState.verticalLocked,
        swipeState.pastVerticalThreshold,
        swipeState.pastVerticalDownThreshold,
    ) {
        if (!swipeState.dragging) return@LaunchedEffect
        val past = swipeState.verticalLocked &&
            (swipeState.pastVerticalThreshold || swipeState.pastVerticalDownThreshold)
        // Fire on every threshold crossing, so sliding back and forth across the
        // critical point vibrates each time.
        if (past && !verticalPastThreshold && swipeHapticEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        verticalPastThreshold = past
    }
    LaunchedEffect(swipeState.dragging, swipeState.releaseTick) {
        if (!swipeState.dragging && swipeState.releaseTick > 0) {
            val startX = swipeState.offsetX
            if (startX != 0f) {
                val animX = Animatable(startX)
                animX.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    initialVelocity = swipeState.releaseVelocityX,
                ) {
                    swipeState.offsetX = value
                }
            }
        }
    }
    val swipeOffsetX = if (swipeEnabled) swipeState.offsetX else 0f
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (swipeEnabled) {
                        Modifier
                            .playerTrackSwipe(
                                enabled = true,
                                state = swipeState,
                                lyricsMode = displayMode == RearDisplayMode.LYRICS,
                                next = {
                                    if (swipeHapticEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onNext()
                                },
                                previous = {
                                    if (swipeHapticEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onPrevious()
                                },
                                onVerticalDragStart = onVerticalDragStart,
                                onVerticalDragProgress = onVerticalDragProgress,
                                onVerticalDragEnd = onVerticalDragEnd,
                            )
                    } else {
                        Modifier
                    },
                ),
            horizontalAlignment = Alignment.Start,
        ) {
            AnimatedContent(
                targetState = Triple(trackKey, title, artist),
                transitionSpec = {
                    if (!animateControlLyrics) {
                        // Screen off / AOD: no slide, fade or blur; switch the text immediately.
                        (fadeIn(snap()) togetherWith fadeOut(snap())) using SizeTransform(clip = false)
                    } else {
                        val direction = switchDirection
                        val exitOffset: (Int) -> Int = { if (direction < 0) -it else it }
                        val enterOffset: (Int) -> Int = { if (direction < 0) it else -it }
                        // Exit accelerates away; the next title decelerates in after a short
                        // hand-off delay so the two movements read as one continuous gesture.
                        (slideInHorizontally(
                            animationSpec = tween(300, delayMillis = 140, easing = LinearOutSlowInEasing),
                        ) { enterOffset(it) } +
                            fadeIn(tween(220, delayMillis = 140, easing = LinearOutSlowInEasing))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(220, easing = FastOutLinearInEasing),
                            ) { exitOffset(it) } +
                                fadeOut(tween(180, easing = FastOutLinearInEasing))) using SizeTransform(clip = false)
                    }
                },
                label = "trackTitleSwitch",
                modifier = Modifier
                    .fillMaxWidth()
                    .titleSwipeVisual(
                        enabled = swipeEnabled,
                        offsetX = swipeOffsetX,
                        transitionBlur = titleTransitionBlur,
                    ),
            ) { (_, targetTitle, targetArtist) ->
                val titleBlur by this.transition.animateFloat(
                    transitionSpec = { tween(420, easing = FastOutSlowInEasing) },
                    label = "trackTitleBlur",
                ) { state -> if (state == EnterExitState.Visible) 0f else 1f }
                val titleBlurDp = if (animateControlLyrics) (titleBlur * 8f).dp else 0.dp
                val switchBlurModifier = if (titleBlurDp > 0.1.dp) {
                    Modifier.blur(titleBlurDp, BlurredEdgeTreatment.Unbounded)
                } else {
                    Modifier
                }
                if (displayMode == RearDisplayMode.LYRICS) {
                    RearLyricHeaderMarquee(
                        title = targetTitle,
                        artist = targetArtist,
                        titleSize = titleSize,
                        titleLineHeight = titleLineHeight,
                        artistSize = artistSize,
                        artistLineHeight = artistLineHeight,
                        titleColor = titleColor,
                        artistColor = artistColor,
                        modifier = Modifier.fillMaxWidth().then(switchBlurModifier),
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().then(switchBlurModifier),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Text(
                            text = targetTitle,
                            color = titleColor,
                            fontSize = titleSize,
                            lineHeight = titleLineHeight,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(),
                        )
                        if (displayMode != RearDisplayMode.AOD) {
                            RearControlSubtitle(
                                artist = targetArtist,
                                showArtistFirst = controlShowArtistFirst,
                                model = model,
                                lyricOffsetMs = lyricOffsetMs,
                                showArtistLyrics = showArtistLyrics,
                                animate = animateControlLyrics,
                                artistColor = artistColor,
                                sungColor = titleColor,
                                artistSize = artistSize,
                                artistLineHeight = artistLineHeight,
                            )
                        }
                    }
                }
            }
        }
        if (swipeEnabled) {
            TrackSwipeHint(
                state = swipeState,
                hapticEnabled = swipeHapticEnabled,
                ink = titleColor,
                backgroundBlur = hintBackgroundBlur,
                modifier = Modifier.matchParentSize().offset(y = hintOffsetY),
            )
        }
    }
}

private sealed interface ControlSubtitleTarget {
    data class Artist(val text: String) : ControlSubtitleTarget
    data class Lyric(val index: Int, val line: LyricLine) : ControlSubtitleTarget
}

@Composable
private fun RearControlSubtitle(
    artist: String,
    showArtistFirst: Boolean,
    model: AuraViewModel,
    lyricOffsetMs: Int,
    showArtistLyrics: Boolean,
    animate: Boolean,
    artistColor: Color,
    sungColor: Color,
    artistSize: TextUnit,
    artistLineHeight: TextUnit,
) {
    val lyricState = remember(model, lyricOffsetMs, showArtistLyrics) {
        derivedStateOf {
            if (!showArtistLyrics) return@derivedStateOf null as Pair<Int, LyricLine>?
            val clock = (model.position - lyricOffsetMs.toLong()).coerceAtLeast(0L)
            var index = -1
            for (i in model.lyrics.indices) {
                if (model.lyrics[i].start <= clock) index = i else break
            }
            if (index >= 0) index to model.lyrics[index] else null
        }
    }
    if (!animate) {
        // Screen off / AOD: no blur, no crossfade, no per-word invalidation; switch directly.
        val state = lyricState.value
        val text = if (showArtistLyrics && state != null) state.second.text else artist
        Text(
            text = if (text.isBlank()) artist else text,
            color = artistColor,
            fontSize = artistSize,
            lineHeight = artistLineHeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    val state = lyricState.value
    val showLyric = showArtistLyrics && !showArtistFirst && state != null &&
        state.second.text.isNotBlank()
    val target: ControlSubtitleTarget = if (showLyric) {
        ControlSubtitleTarget.Lyric(state!!.first, state.second)
    } else {
        ControlSubtitleTarget.Artist(artist)
    }
    AnimatedContent(
        targetState = target,
        transitionSpec = {
            (fadeIn(tween(360, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(280, easing = FastOutLinearInEasing))) using SizeTransform(clip = false)
        },
        label = "controlSubtitle",
    ) { content ->
        val blur by this.transition.animateFloat(
            transitionSpec = { tween(360, easing = FastOutSlowInEasing) },
            label = "controlSubtitleBlur",
        ) { state -> if (state == EnterExitState.Visible) 0f else 1f }
        val blurDp = if (blur * 6f > 0.1f) (blur * 6f).dp else 0.dp
        val blurModifier = if (blurDp > 0.1.dp) {
            Modifier.blur(blurDp, BlurredEdgeTreatment.Unbounded)
        } else {
            Modifier
        }
        when (content) {
            is ControlSubtitleTarget.Artist -> {
                Text(
                    text = content.text,
                    color = artistColor,
                    fontSize = artistSize,
                    lineHeight = artistLineHeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().then(blurModifier),
                )
            }
            is ControlSubtitleTarget.Lyric -> {
                RearControlLyricText(
                    line = content.line,
                    model = model,
                    lyricOffsetMs = lyricOffsetMs,
                    sungColor = sungColor,
                    unsungColor = artistColor,
                    fontSize = artistSize,
                    lineHeight = artistLineHeight,
                    modifier = blurModifier,
                )
            }
        }
    }
}

@Composable
private fun RearControlLyricText(
    line: LyricLine,
    model: AuraViewModel,
    lyricOffsetMs: Int,
    sungColor: Color,
    unsungColor: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    modifier: Modifier = Modifier,
) {
    val progress by remember(line, model, lyricOffsetMs) {
        derivedStateOf {
            val clock = (model.position - lyricOffsetMs.toLong()).coerceAtLeast(0L).toInt()
            if (line.hasWordTiming()) {
                line.sungCharProgress(clock)
            } else if (clock >= line.start) {
                line.text.length.toFloat()
            } else {
                0f
            }
        }
    }
    val text = line.text
    val litCount = progress.toInt().coerceIn(0, text.length)
    val annotated = remember(text, litCount, sungColor, unsungColor) {
        buildAnnotatedString {
            if (litCount > 0) {
                withStyle(SpanStyle(color = sungColor)) { append(text.substring(0, litCount)) }
            }
            if (litCount < text.length) {
                withStyle(SpanStyle(color = unsungColor)) { append(text.substring(litCount)) }
            }
        }
    }
    Text(
        text = annotated,
        color = unsungColor,
        fontSize = fontSize,
        lineHeight = lineHeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.fillMaxWidth().basicMarquee(),
    )
}

@Composable
private fun TrackSwipeHint(
    state: TrackSwipeState,
    hapticEnabled: Boolean,
    ink: Color,
    backgroundBlur: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val direction by remember { derivedStateOf { state.direction } }
    val visibleTarget = !state.hintSuppressed && direction != 0
    val hintTransition = updateTransition(visibleTarget, label = "swipeHintVisibility")
    val hintHidden by hintTransition.animateFloat(
        transitionSpec = {
            if (targetState) {
                tween(durationMillis = 220, easing = FastOutSlowInEasing)
            } else {
                tween(durationMillis = 220, easing = FastOutLinearInEasing)
            }
        },
        label = "swipeHintHidden",
    ) { visible -> if (visible) 0f else 1f }
    var lastDirection by remember { mutableStateOf(0) }
    if (direction != 0) lastDirection = direction
    val shownDirection = if (direction != 0) direction else lastDirection
    if ((!visibleTarget && hintHidden >= 0.999f) || shownDirection == 0) return
    val pastThreshold by remember { derivedStateOf { state.pastThreshold } }
    val bounce = remember { Animatable(1f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pastThreshold, state.hintSuppressed, direction) {
        if (pastThreshold && !state.hintSuppressed && direction != 0) {
            if (hapticEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            bounce.snapTo(1.18f)
            bounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
            )
        } else {
            bounce.snapTo(1f)
        }
    }
    val bounceScale = bounce.value
    val verticalMoving = state.verticalActive
    val hintBlur by animateDpAsState(
        targetValue = when {
            state.hintSuppressed -> 8.dp
            !visibleTarget -> 0.dp
            verticalMoving -> 0.dp
            pastThreshold -> 0.dp
            else -> 6.dp
        },
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "swipeHintBlur",
    )
    // Next (left swipe) appears on the right/behind the finger; previous (right swipe)
    // appears on the left/front so the capsule is not covered while dragging.
    val hintOnLeft = shownDirection < 0
    Box(
        modifier = modifier.padding(
            start = if (hintOnLeft) 4.dp else 12.dp,
            end = if (hintOnLeft) 12.dp else 4.dp,
        ),
        contentAlignment = if (hintOnLeft) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val progress = state.progress
                    // Slide in from the hint's side; the capsule sits beside the title instead
                    // of fading/scaling in place.
                    val slide = 44.dp.toPx() * hintHidden
                    // Enter from the capsule's own side. A committed track switch leaves
                    // through the opposite side (following the title); a cancelled drag
                    // returns to the side it came from.
                    translationX = if (visibleTarget || !state.hintExitForward) {
                        if (hintOnLeft) -slide else slide
                    } else {
                        if (hintOnLeft) slide else -slide
                    }
                    alpha = (0.35f + 0.65f * progress).coerceIn(0f, 1f) * (1f - hintHidden)
                    val scale = (0.94f + 0.06f * progress) * bounceScale
                    scaleX = scale
                    scaleY = scale
                    // Follow the page's transition blur as well as the hint's own threshold blur.
                    val blurPx = maxOf(hintBlur.toPx(), backgroundBlur.toPx())
                    renderEffect = if (blurPx > 0.1f) {
                        BlurEffect(blurPx, blurPx, TileMode.Decal)
                    } else {
                        null
                    }
                }
                .drawBehind {
                    val progress = state.progress
                    drawRoundRect(
                        color = ink.copy(alpha = 0.12f + 0.12f * progress),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
                .padding(horizontal = 10.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (shownDirection > 0) "‹ 下一首" else "上一首 ›",
                color = ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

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
        val rightFadePx = with(density) { REAR_LYRIC_MARQUEE_FEATHER_DP.dp.toPx() }
            .coerceAtMost(viewportPx * 0.25f)
        val maxStartPx = (viewportPx - rightFadePx - 1f).coerceAtLeast(0f)
        val titleStartPx = with(density) { REAR_LYRIC_TITLE_START_DP.dp.toPx() }
            .coerceIn(0f, maxStartPx)
        val artistStartPx = with(density) { REAR_LYRIC_ARTIST_START_DP.dp.toPx() }
            .coerceIn(0f, maxStartPx)
        // Keep the left feather strictly before the title/artist glyphs. The old 16dp feather
        // reached into the 8dp text inset and visibly blurred the first character.
        val leftFadePx = minOf(
            with(density) { REAR_LYRIC_LEFT_FEATHER_DP.dp.toPx() },
            minOf(titleStartPx, artistStartPx) - with(density) { 1.dp.toPx() },
        ).coerceIn(0f, viewportPx * 0.35f)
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
private const val COVER_TAP_SWITCH_DELAY_MS = 400L
private const val LYRICS_TITLE_RIGHT_RESERVE_FRACTION = 0.28f
// In the current layout a +20% horizontal battery offset aligns with the system clock.
private const val REAR_BATTERY_AOD_X_FRACTION = 0.20f
// AOD places the battery just below the system clock, in the same column.
private const val REAR_BATTERY_AOD_Y_FRACTION = 0.10f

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
                // The view's timeline is the lyric clock (track time - offset). Convert a tap on
                // a lyric back to an actual track position before asking the player to seek.
                this.onSeek = { lyricMs -> latestOnSeek((lyricMs + offsetMs).coerceAtLeast(0L)) }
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
            view.onSeek = { lyricMs -> latestOnSeek((lyricMs + offsetMs).coerceAtLeast(0L)) }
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
            view.position((position - offsetMs).coerceAtLeast(0L), playing)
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
    val latestValue by rememberUpdatedState(value.coerceIn(0f, 1f))
    val clamped = value.coerceIn(0f, 1f)
    val regionKey = remember { Any() }
    var pressed by remember { mutableStateOf(false) }
    val trackThickness by animateDpAsState(
        targetValue = if (pressed) 10.dp else 6.dp,
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
        label = "pillSliderTrackThickness",
    )
    Canvas(
        modifier = modifier
            .claimHorizontalSystemGesture(regionKey)
            // Observe the raw press/release without consuming it, so the track thickens as
            // soon as the user holds the slider rather than only after drag slop is crossed.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        pressed = event.changes.any { it.pressed }
                    }
                }
            }
            .pointerInput(Unit) {
                var dragFraction = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragFraction = latestValue
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        dragFraction = (dragFraction + dragAmount / width).coerceIn(0f, 1f)
                        onChangeState(dragFraction)
                    },
                    onDragEnd = { onFinishedState() },
                    onDragCancel = { onFinishedState() },
                )
            },
    ) {
        val trackPx = trackThickness.toPx().coerceAtMost(size.height * 0.55f)
        val cy = size.height / 2f
        val radius = trackPx / 2f
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, cy - radius),
            size = Size(size.width, trackPx),
            cornerRadius = CornerRadius(radius, radius),
        )
        val fillWidth = (size.width * clamped).coerceAtLeast(if (clamped > 0f) trackPx else 0f)
        if (fillWidth > 0f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, cy - radius),
                size = Size(fillWidth, trackPx),
                cornerRadius = CornerRadius(radius, radius),
            )
        }
    }
}

private fun lerpDp(start: Dp, stop: Dp, fraction: Float): Dp =
    start + (stop - start) * fraction

private fun formatPlaybackTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

private val ChargingBatteryFill = Color(0xFF34C759)
private val ChargingBoltYellow = Color(0xFFFFD60A)

private data class RearBatteryState(
    val percent: Int,
    val charging: Boolean,
)

private fun parseRearBatteryState(intent: Intent?): RearBatteryState {
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val percent = if (level >= 0 && scale > 0) {
        ((level * 100f) / scale).toInt().coerceIn(0, 100)
    } else {
        -1
    }
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL ||
        plugged != 0
    return RearBatteryState(percent, charging)
}

private fun readRearBatteryState(context: Context): RearBatteryState {
    val intent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull()
    return parseRearBatteryState(intent)
}

@Composable
private fun rememberRearBatteryState(): RearBatteryState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(readRearBatteryState(context)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                state = parseRearBatteryState(intent)
            }
        }
        val registered = runCatching {
            context.registerReceiver(
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                Context.RECEIVER_NOT_EXPORTED,
            )
        }.isSuccess
        state = readRearBatteryState(context)
        onDispose {
            if (registered) runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return state
}

@Composable
private fun RearBatteryIndicator(
    ink: Color,
    modifier: Modifier = Modifier,
) {
    val battery = rememberRearBatteryState()
    if (battery.percent < 0) return
    val boltPath = remember { Path() }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${battery.percent}%",
            color = ink.copy(alpha = 0.92f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Spacer(Modifier.width(3.dp))
        Canvas(
            modifier = Modifier
                .size(width = 22.dp, height = 11.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val strokePx = 1.1.dp.toPx()
            val nubGap = 1.dp.toPx()
            val nubWidth = 1.7.dp.toPx()
            val bodyWidth = (size.width - nubWidth - nubGap).coerceAtLeast(1f)
            val bodyTop = strokePx / 2f
            val bodyHeight = (size.height - strokePx).coerceAtLeast(1f)
            val outline = ink.copy(alpha = 0.55f)
            drawRoundRect(
                color = outline,
                topLeft = Offset(0f, bodyTop),
                size = Size(bodyWidth, bodyHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = strokePx),
            )
            val inset = strokePx + 1.1.dp.toPx()
            val innerWidth = (bodyWidth - inset * 2f).coerceAtLeast(1f)
            val innerHeight = (size.height - inset * 2f).coerceAtLeast(1f)
            val fillWidth = innerWidth * (battery.percent / 100f)
            if (battery.charging) {
                // Faint wash behind the fill keeps the cut-out charging bolt visible even
                // when the battery percentage is low.
                drawRoundRect(
                    color = ChargingBatteryFill.copy(alpha = 0.20f),
                    topLeft = Offset(inset, inset),
                    size = Size(innerWidth, innerHeight),
                    cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx()),
                )
            }
            if (fillWidth > 0.5f) {
                drawRoundRect(
                    color = if (battery.charging) ChargingBatteryFill else ink.copy(alpha = 0.86f),
                    topLeft = Offset(inset, inset),
                    size = Size(fillWidth, innerHeight),
                    cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx()),
                )
            }
            val nubHeight = size.height * 0.42f
            drawRoundRect(
                color = outline,
                topLeft = Offset(bodyWidth + nubGap, (size.height - nubHeight) / 2f),
                size = Size(nubWidth, nubHeight),
                cornerRadius = CornerRadius(nubWidth / 2f, nubWidth / 2f),
            )
            if (battery.charging) {
                val boltW = bodyWidth * 0.42f
                val boltH = innerHeight * 0.88f
                val cx = bodyWidth * 0.5f
                val midY = size.height * 0.5f
                val topY = midY - boltH * 0.5f
                val bottomY = midY + boltH * 0.5f
                boltPath.reset()
                boltPath.moveTo(cx + boltW * 0.18f, topY)
                boltPath.lineTo(cx - boltW * 0.50f, midY + boltH * 0.06f)
                boltPath.lineTo(cx - boltW * 0.04f, midY + boltH * 0.06f)
                boltPath.lineTo(cx - boltW * 0.18f, bottomY)
                boltPath.lineTo(cx + boltW * 0.50f, midY - boltH * 0.06f)
                boltPath.lineTo(cx + boltW * 0.04f, midY - boltH * 0.06f)
                boltPath.close()
                drawPath(boltPath, color = ChargingBoltYellow)
            }
        }
    }
}

@Composable
private fun RearVolumeBar(
    ink: Color,
    subInk: Color,
    hapticEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPreview = LocalRearUiPreviewMode.current != null
    val haptics = LocalHapticFeedback.current
    val manager = remember(context) { context.getSystemService(AudioManager::class.java) }
    val max = remember(manager) { manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var systemValue by remember {
        mutableFloatStateOf(manager.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat())
    }
    var clickValue by remember { mutableStateOf<Float?>(null) }
    var previewValue by remember { mutableFloatStateOf(systemValue) }
    var dragging by remember { mutableStateOf(false) }
    var showAdjustIcons by remember { mutableStateOf(false) }
    var revealTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(manager, isPreview) {
        while (true) {
            if (!dragging && !isPreview) {
                val actual = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
                val target = clickValue
                if (target == null || (target * max).roundToInt() != actual) {
                    clickValue = null
                    systemValue = actual / max.toFloat()
                }
            }
            delay(300)
        }
    }
    LaunchedEffect(revealTick) {
        if (revealTick > 0) {
            showAdjustIcons = true
            delay(1000)
            showAdjustIcons = false
        }
    }
    val value = if (isPreview) previewValue else systemValue
    val animatedValue by animateFloatAsState(
        targetValue = value,
        animationSpec = if (dragging) snap() else tween(200, easing = FastOutSlowInEasing),
        label = "rearVolumeValue",
    )
    fun applyValue(next: Float) {
        val clamped = next.coerceIn(0f, 1f)
        if (isPreview) {
            previewValue = clamped
        } else {
            systemValue = clamped
            manager.setStreamVolume(AudioManager.STREAM_MUSIC, (clamped * max).roundToInt(), 0)
        }
    }
    fun nudge(delta: Int) {
        if (!isPreview && hapticEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
        }
        revealTick++
        if (isPreview) {
            applyValue(value + delta * VOLUME_CLICK_STEP)
        } else {
            val next = ((clickValue ?: value) + delta * VOLUME_CLICK_STEP).coerceIn(0f, 1f)
            clickValue = next
            applyValue(next)
        }
    }
    val showGlyphs = showAdjustIcons || dragging

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = { nudge(-1) })
                .semantics { contentDescription = "减小音量" },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVolumeGlyph(
                adjust = showGlyphs,
                plus = false,
                speakerRes = R.drawable.ic_player_volume_muted,
                tint = subInk,
            )
        }
        Spacer(Modifier.width(2.dp))
        RearPillSlider(
            value = animatedValue,
            activeColor = ink.copy(alpha = 0.85f),
            trackColor = ink.copy(alpha = 0.22f),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onChange = { next ->
                dragging = true
                clickValue = null
                applyValue(next)
            },
            onFinished = {
                dragging = false
                revealTick++
            },
        )
        Spacer(Modifier.width(2.dp))
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = { nudge(1) })
                .semantics { contentDescription = "增大音量" },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVolumeGlyph(
                adjust = showGlyphs,
                plus = true,
                speakerRes = R.drawable.ic_player_volume_full,
                tint = ink,
            )
        }
    }
}

@Composable
private fun AnimatedVolumeGlyph(
    adjust: Boolean,
    plus: Boolean,
    speakerRes: Int,
    tint: Color,
) {
    val transition = updateTransition(adjust, label = "volumeGlyph")
    val progress by transition.animateFloat(
        transitionSpec = { tween(320, easing = FastOutSlowInEasing) },
        label = "volumeGlyphProgress",
    ) { if (it) 1f else 0f }
    val t = progress
    Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(speakerRes),
            contentDescription = null,
            modifier = Modifier
                .size(13.dp)
                .graphicsLayer {
                    alpha = (1f - t).coerceIn(0f, 1f)
                    val blurPx = 4.dp.toPx() * t
                    renderEffect = if (blurPx > 0.1f) {
                        BlurEffect(blurPx, blurPx, TileMode.Decal)
                    } else {
                        null
                    }
                },
            colorFilter = ColorFilter.tint(tint),
        )
        Canvas(
            modifier = Modifier
                .size(11.dp)
                .graphicsLayer {
                    alpha = t.coerceIn(0f, 1f)
                    val blurPx = 4.dp.toPx() * (1f - t)
                    renderEffect = if (blurPx > 0.1f) {
                        BlurEffect(blurPx, blurPx, TileMode.Decal)
                    } else {
                        null
                    }
                },
        ) {
            val stroke = size.minDimension * 0.18f
            val r = size.minDimension * 0.36f
            val c = center
            drawLine(
                color = tint,
                start = Offset(c.x - r, c.y),
                end = Offset(c.x + r, c.y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            if (plus) {
                drawLine(
                    color = tint,
                    start = Offset(c.x, c.y - r),
                    end = Offset(c.x, c.y + r),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
