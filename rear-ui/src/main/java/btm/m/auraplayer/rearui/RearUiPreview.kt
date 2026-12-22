// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import btm.m.auraplayer.AuraApplication
import btm.m.auraplayer.AuraViewModel
import btm.m.auraplayer.data.Song
import btm.m.auraplayer.lyrics.LyricLine
import btm.m.auraplayer.rear.LocalRearSafeInsetsOverride
import btm.m.auraplayer.rear.REAR_UI_OFFSET_LIMIT
import btm.m.auraplayer.rear.REAR_UI_SCALE_MAX
import btm.m.auraplayer.rear.REAR_UI_SCALE_MIN
import btm.m.auraplayer.rear.RearCutoutRect
import btm.m.auraplayer.rear.RearSafeInsetsPx
import btm.m.auraplayer.rear.RearScreenConfig
import btm.m.auraplayer.rear.RearScreenDevice
import kotlin.math.roundToInt

internal enum class RearUiPreviewMode { CONTROL, LYRICS, AOD }

/** Forces the shared player composable into a preview state without touching host state. */
internal val LocalRearUiPreviewMode = compositionLocalOf<RearUiPreviewMode?> { null }

private const val CAMERA_MASK_RIGHT_TRIM_PX = 8

private val PreviewSampleTitles = listOf(
    "把喜欢的背屏，装进口袋",
    "让每一首歌，都有自己的颜色",
    "歌词跟着旋律，一句句亮起来",
    "这一次，背屏也可以很好看",
)

/**
 * Renders the real rear-screen player with the current module settings and sample media.
 * The internal density is chosen so the preview has the same dp layout as the physical rear
 * screen, then scales to the available width. It never touches the active MediaSession.
 */
@Composable
internal fun RearUiPreview(
    config: RearScreenConfig,
    mode: RearUiPreviewMode,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val metrics = remember(context) { RearPreviewMetricsResolver.resolve(context) }
    val previewApp = remember(context) {
        AuraApplication().apply { attachHost(context.applicationContext) }
    }
    val model = remember(context) { previewModel(context) }
    val previewContext = remember(context, previewApp) {
        PreviewApplicationContext(context, previewApp)
    }
    SideEffect { previewApp.rearScreen.state.value = config }
    LaunchedEffect(Unit) { AuraImageLoader.install() }

    BoxWithConstraints(
        modifier = modifier.aspectRatio(metrics.aspectRatio),
    ) {
        val outerDensity = LocalDensity.current
        val previewWidthPx = with(outerDensity) { maxWidth.toPx() }.coerceAtLeast(1f)
        val innerDensity = Density(
            density = (previewWidthPx / metrics.widthDp).coerceAtLeast(0.1f),
            fontScale = 1f,
        )
        CompositionLocalProvider(
            LocalDensity provides innerDensity,
            LocalContext provides previewContext,
            LocalRearUiPreviewMode provides mode,
        ) {
            val density = LocalDensity.current
            val safePadding = remember(metrics) {
                // computeSafeInsetsPx works in real panel pixels. Convert the resulting
                // screen insets with the *screen* density, not the preview's inner
                // density, or the preview UI shifts left of its crop frame.
                val extra = (10f * metrics.density).roundToInt()
                val insets = if (metrics.hasCutout) {
                    RearScreenDevice.computeSafeInsetsPx(
                        screenWidthPx = metrics.widthPx,
                        screenHeightPx = metrics.heightPx,
                        safeLeft = metrics.safeLeftPx,
                        safeTop = metrics.safeTopPx,
                        safeRight = metrics.safeRightPx,
                        safeBottom = metrics.safeBottomPx,
                        boundingRects = metrics.cutoutRects,
                        extraMarginPx = extra,
                    )
                } else {
                    RearSafeInsetsPx(extra, extra, extra, extra)
                }
                val screenDensity = metrics.density
                PaddingValues(
                    start = (insets.left / screenDensity).dp,
                    top = (insets.top / screenDensity).dp,
                    end = (insets.right / screenDensity).dp,
                    bottom = (insets.bottom / screenDensity).dp,
                )
            }
            CompositionLocalProvider(LocalRearSafeInsetsOverride provides safePadding) {
                RearUiContent(
                    model = model,
                    isAodMode = mode == RearUiPreviewMode.AOD,
                )
                if (metrics.hasCutout) {
                    CameraCutoutOverlay(metrics)
                }
            }
        }
    }
}

@Composable
private fun CameraCutoutOverlay(metrics: RearPreviewMetrics) {
    Canvas(Modifier.fillMaxSize()) {
        val scaleX = size.width / metrics.widthPx.coerceAtLeast(1)
        val scaleY = size.height / metrics.heightPx.coerceAtLeast(1)
        metrics.cutoutRects.forEach { rect ->
            val left = rect.left * scaleX
            val top = rect.top * scaleY
            // The system cutout rect is slightly wider than the physical camera island
            // on the supported Xiaomi back panel; trim the right edge so the preview
            // mask ends where the visible camera module ends.
            val maskRight = (rect.right - CAMERA_MASK_RIGHT_TRIM_PX).coerceAtLeast(rect.left)
            val width = (maskRight - rect.left) * scaleX
            val height = (rect.bottom - rect.top) * scaleY
            // Plain translucent rectangle: no lens artwork and no rounded corners. The
            // trimmed right edge is the visible non-display boundary; content under it
            // stays visible only through this preview mask.
            drawRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = Offset(left, top),
                size = Size(width, height),
            )
        }
    }
}

private class PreviewApplicationContext(
    base: Context,
    private val previewApplication: AuraApplication,
) : ContextWrapper(base) {
    override fun getApplicationContext(): Context = previewApplication
}

private fun previewModel(context: Context): AuraViewModel {
    val packageName = context.packageName
    val artwork = "android.resource://$packageName/${R.drawable.alives_rear_logo}"
    return AuraViewModel().apply {
        current = Song(
            id = 1L,
            title = "AliveSrear",
            artist = "背屏音乐预览",
            artwork = artwork,
        )
        duration = 180_000L
        position = 4_200L
        playing = true
        lyrics = previewLyrics()
    }
}

private fun previewLyrics(): List<LyricLine> {
    val lines = PreviewSampleTitles.mapIndexed { index, text ->
        val start = index * 3_000
        val end = start + 3_000
        val translations = listOf(
            "The back screen you love, now in your pocket.",
            "Every song gets its own colour.",
            "Lyrics light up, word by word.",
            "This time, the back screen can be this beautiful too.",
        )
        previewWordTimedLine(text, translations[index], start, end)
    }
    return lines
}

private fun previewWordTimedLine(
    text: String,
    translation: String,
    startMs: Int,
    endMs: Int,
): LyricLine {
    val charCount = text.length.coerceAtLeast(1)
    val charEnd = IntArray(charCount) { it + 1 }
    val sylStart = IntArray(charCount) { idx ->
        startMs + ((endMs - startMs).toLong() * idx / charCount).toInt()
    }
    val sylEnd = IntArray(charCount) { idx ->
        startMs + ((endMs - startMs).toLong() * (idx + 1) / charCount).toInt()
    }
    return LyricLine(text, translation, startMs, endMs, false, sylStart, sylEnd, charEnd)
}

internal data class RearPreviewMetrics(
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val safeLeftPx: Int = 0,
    val safeTopPx: Int = 0,
    val safeRightPx: Int = 0,
    val safeBottomPx: Int = 0,
    val cutoutRects: List<RearCutoutRect> = emptyList(),
) {
    val density: Float get() = densityDpi / 160f
    val widthDp: Float get() = widthPx / density
    val heightDp: Float get() = heightPx / density
    val aspectRatio: Float get() = widthPx.toFloat() / heightPx.coerceAtLeast(1)
    val hasCutout: Boolean get() = cutoutRects.isNotEmpty()
}

internal object RearPreviewMetricsResolver {
    /**
     * 450 dpi is what the Xiaomi 17 Pro's rear panel reports; it is only a fallback when the
     * secondary display cannot be queried from the settings process.
     */
    private const val FALLBACK_REAR_DENSITY_DPI = 450

    fun resolve(context: Context): RearPreviewMetrics {
        val profile = RearScreenDevice.findProfile()
        val display = runCatching {
            val manager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val candidates = manager?.displays.orEmpty()
                .filter { it.displayId != Display.DEFAULT_DISPLAY }
            candidates.firstOrNull { candidate ->
                val size = Point().also(candidate::getRealSize)
                profile != null && size.x == profile.widthPx && size.y == profile.heightPx
            } ?: candidates.firstOrNull()
        }.getOrNull()
        val metrics = DisplayMetrics()
        val cutout = runCatching {
            display?.let { d ->
                d.getRealMetrics(metrics)
                d.cutout
            }
        }.getOrNull()
        if (display != null && metrics.widthPixels > 0 && cutout != null) {
            return RearPreviewMetrics(
                widthPx = metrics.widthPixels,
                heightPx = metrics.heightPixels,
                densityDpi = metrics.densityDpi,
                safeLeftPx = cutout.safeInsetLeft,
                safeTopPx = cutout.safeInsetTop,
                safeRightPx = cutout.safeInsetRight,
                safeBottomPx = cutout.safeInsetBottom,
                cutoutRects = cutout.boundingRects
                    .filter { it.width() > 0 && it.height() > 0 }
                    .map { RearCutoutRect(it.left, it.top, it.right, it.bottom) },
            )
        }
        if (display != null && metrics.widthPixels > 0) {
            return RearPreviewMetrics(
                widthPx = metrics.widthPixels,
                heightPx = metrics.heightPixels,
                densityDpi = metrics.densityDpi,
            )
        }
        if (profile != null) {
            return RearPreviewMetrics(
                widthPx = profile.widthPx,
                heightPx = profile.heightPx,
                densityDpi = FALLBACK_REAR_DENSITY_DPI,
            )
        }
        val fallback = context.resources.displayMetrics
        return RearPreviewMetrics(
            widthPx = fallback.widthPixels,
            heightPx = fallback.heightPixels,
            densityDpi = fallback.densityDpi,
        )
    }
}


/** Shared geometry for the preview and its crop-style boundary editor. */
internal data class RearPreviewBoundary(
    val metrics: RearPreviewMetrics,
    val safeLeftPx: Int,
    val safeTopPx: Int,
    val safeRightPx: Int,
    val safeBottomPx: Int,
) {
    val availableWidthPx: Int
        get() = (metrics.widthPx - safeLeftPx - safeRightPx).coerceAtLeast(1)
    val availableHeightPx: Int
        get() = (metrics.heightPx - safeTopPx - safeBottomPx).coerceAtLeast(1)

    fun viewportRectPx(config: RearScreenConfig, previewSize: IntSize): Rect? {
        if (previewSize.width <= 0 || previewSize.height <= 0) return null
        val maxWidthScale = if (availableWidthPx > 0) {
            (metrics.widthPx.toFloat() / availableWidthPx).coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
        } else {
            REAR_UI_SCALE_MIN
        }
        val maxHeightScale = if (availableHeightPx > 0) {
            (metrics.heightPx.toFloat() / availableHeightPx).coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
        } else {
            REAR_UI_SCALE_MIN
        }
        val widthScale = config.uiWidthScale.coerceIn(0.5f, maxWidthScale)
        val heightScale = config.uiHeightScale.coerceIn(0.5f, maxHeightScale)
        val width = availableWidthPx * widthScale
        val height = availableHeightPx * heightScale
        val left = (safeLeftPx + (availableWidthPx - width) / 2f +
            metrics.widthPx * config.uiOffsetX.coerceIn(-0.75f, 0.75f))
            .coerceIn(0f, (metrics.widthPx - width).coerceAtLeast(0f))
        val top = (safeTopPx + (availableHeightPx - height) / 2f +
            metrics.heightPx * config.uiOffsetY.coerceIn(-0.75f, 0.75f))
            .coerceIn(0f, (metrics.heightPx - height).coerceAtLeast(0f))
        val scaleX = previewSize.width.toFloat() / metrics.widthPx.coerceAtLeast(1)
        val scaleY = previewSize.height.toFloat() / metrics.heightPx.coerceAtLeast(1)
        return Rect(
            left = left * scaleX,
            top = top * scaleY,
            right = (left + width) * scaleX,
            bottom = (top + height) * scaleY,
        )
    }
}

internal fun RearPreviewMetrics.boundary(): RearPreviewBoundary {
    val extra = (10f * density).roundToInt()
    val insets = if (hasCutout) {
        RearScreenDevice.computeSafeInsetsPx(
            screenWidthPx = widthPx,
            screenHeightPx = heightPx,
            safeLeft = safeLeftPx,
            safeTop = safeTopPx,
            safeRight = safeRightPx,
            safeBottom = safeBottomPx,
            boundingRects = cutoutRects,
            extraMarginPx = extra,
        )
    } else {
        RearSafeInsetsPx(extra, extra, extra, extra)
    }
    return RearPreviewBoundary(
        metrics = this,
        safeLeftPx = insets.left,
        safeTopPx = insets.top,
        safeRightPx = insets.right,
        safeBottomPx = insets.bottom,
    )
}


internal fun RearPreviewBoundary.fitMaxWidthScale(): Float =
    minOf(REAR_UI_SCALE_MAX, metrics.widthPx.toFloat() / availableWidthPx)

internal fun RearPreviewBoundary.fitMaxHeightScale(): Float =
    minOf(REAR_UI_SCALE_MAX, metrics.heightPx.toFloat() / availableHeightPx)

/** Keeps the resized UI, its crop frame and its handles inside the panel bounds. */
internal fun RearScreenConfig.clampedToScreen(boundary: RearPreviewBoundary): RearScreenConfig {
    val widthScale = uiWidthScale.coerceIn(REAR_UI_SCALE_MIN, boundary.fitMaxWidthScale())
    val heightScale = uiHeightScale.coerceIn(REAR_UI_SCALE_MIN, boundary.fitMaxHeightScale())
    val width = boundary.availableWidthPx * widthScale
    val height = boundary.availableHeightPx * heightScale
    val baseLeft = boundary.safeLeftPx + (boundary.availableWidthPx - width) / 2f
    val baseTop = boundary.safeTopPx + (boundary.availableHeightPx - height) / 2f
    val minOffsetX = -baseLeft / boundary.metrics.widthPx
    val maxOffsetX = (boundary.metrics.widthPx - width - baseLeft) / boundary.metrics.widthPx
    val minOffsetY = -baseTop / boundary.metrics.heightPx
    val maxOffsetY = (boundary.metrics.heightPx - height - baseTop) / boundary.metrics.heightPx
    val offsetX = uiOffsetX
        .coerceIn(minOffsetX, maxOffsetX)
        .coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)
    val offsetY = uiOffsetY
        .coerceIn(minOffsetY, maxOffsetY)
        .coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)
    if (widthScale == uiWidthScale && heightScale == uiHeightScale &&
        offsetX == uiOffsetX && offsetY == uiOffsetY
    ) {
        return this
    }
    return copy(
        uiWidthScale = widthScale,
        uiHeightScale = heightScale,
        uiOffsetX = offsetX,
        uiOffsetY = offsetY,
    )
}
