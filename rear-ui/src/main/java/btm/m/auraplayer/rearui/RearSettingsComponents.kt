// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.withoutVisualEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import btm.m.auraplayer.lyrics.LyricSize
import btm.m.auraplayer.playback.LyricTheme
import btm.m.auraplayer.playback.PlayerTheme
import btm.m.auraplayer.playback.PlayerWeather
import btm.m.auraplayer.playback.TokyoSceneLandmark
import btm.m.auraplayer.playback.TokyoSceneTime
import btm.m.auraplayer.rear.REAR_LYRIC_BLUR_MAX
import btm.m.auraplayer.rear.REAR_LYRIC_OFFSET_LIMIT_MS
import btm.m.auraplayer.rear.REAR_UI_OFFSET_LIMIT
import btm.m.auraplayer.rear.REAR_BATTERY_OFFSET_LIMIT
import btm.m.auraplayer.rear.REAR_AOD_OFFSET_LIMIT
import btm.m.auraplayer.rear.REAR_AOD_SCALE_MAX
import btm.m.auraplayer.rear.REAR_AOD_SCALE_MIN
import btm.m.auraplayer.rear.REAR_UI_SCALE_MAX
import btm.m.auraplayer.rear.REAR_UI_SCALE_MIN
import btm.m.auraplayer.rear.RearColorMode
import btm.m.auraplayer.rear.RearLyricSpacing
import btm.m.auraplayer.rear.RearScreenConfig
import btm.m.auraplayer.rearui.RearAodComponent
import btm.m.auraplayer.rear.RearScreenOffPage
import btm.m.auraplayer.rear.RearScreenSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.preference.ArrowPreference as MiuixArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference

import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.DigitalStatistics
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Location
import top.yukonga.miuix.kmp.icon.symbol.Music1
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.icon.symbol.Sleep
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.icon.symbol.VolumeUp
import top.yukonga.miuix.kmp.icon.symbol.WorldClock
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.window.WindowDialog
import java.io.File
import java.text.Collator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/** Launcher activity: the module's Miuix settings/main screen. */


internal val PreferencePadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
internal val FrameRateCapOptions = listOf(0, 1, 5, 10, 15, 24, 30, 45, 60, 90, 120)
internal const val MODULE_VERSION = "1.0.3"
internal const val LYRIC_OFFSET_STEP_MS = 50

internal val BadgePurple = Color(0xFF7464FC)
internal val BadgeBlue = Color(0xFF3480FC)
internal val BadgeGreen = Color(0xFF1CCC38)
internal val BadgeRed = Color(0xFFFC3430)
internal val BadgeYellow = Color(0xFFFCB810)
internal val BadgeOrange = Color(0xFFFF9500)
internal val BadgePink = Color(0xFFFF375F)
internal val BadgeIndigo = Color(0xFF5E5CE6)
internal val BadgeGray = Color(0xFF8C9CAC)

@Composable
internal fun BackButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
            contentDescription = "返回",
            modifier = Modifier.size(22.dp),
            tint = MiuixTheme.colorScheme.onBackground,
        )
    }
}


@Composable
internal fun settingsCardColor(): Color {
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) Color(0xFF2A2A2D) else Color(0xFFFFFFFF)
}

internal fun settingsBackground(dark: Boolean): Color =
    if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)

internal fun matchesSettingsQuery(query: String, vararg keywords: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return keywords.any { it.contains(q, ignoreCase = true) }
}

@Composable
internal fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.5.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = settingsCardColor()),
        content = content,
    )
}

@Composable
internal fun HostStatusCard(status: RearHostStatus) {
    val current = status.loaded && status.hostVersion == MODULE_VERSION
    val dotColor = when {
        !status.loaded -> Color(0xFFFFB020)
        current -> BadgeGreen
        else -> BadgeOrange
    }
    val title = when {
        !status.loaded -> "尚未检测到模块 hook 加载"
        current -> "模块 hook 已加载 · v$MODULE_VERSION"
        status.hostVersion.isNotBlank() -> "模块 hook 仍运行旧版本 v${status.hostVersion}"
        else -> "模块 hook 仍运行旧版本"
    }
    val detail = when {
        !status.loaded ->
            "请确认 LSPosed 已启用 AliveSrear，且只勾选作用域 com.xiaomi.subscreencenter，然后重启背屏服务或手机。"
        current -> "hook 注入时间：${formatStatusTime(status.loadedAt)}"
        else -> "当前已安装 v$MODULE_VERSION，请重启背屏服务或手机。"
    }
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onBackground,
                )
                Text(
                    text = detail,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
internal fun SettingsInfoRow(
    title: String,
    summary: String,
    icon: ImageVector,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(PreferencePadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBadge(icon, accent)
        Spacer(Modifier.width(4.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onBackground,
            )
            Text(
                text = summary,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
internal fun ZeroTickSliderPreference(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    title: String,
    summary: String,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    startAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = PreferencePadding,
    centerValue: Float? = null,
) {
    val view = LocalView.current
    val markerValue = centerValue ?: ((valueRange.start + valueRange.endInclusive) / 2f)
    var lastValue by remember { mutableFloatStateOf(value) }
    BasicComponent(
        insideMargin = insideMargin,
        title = title,
        summary = summary,
        startAction = startAction,
        endActions = {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .weight(1f, fill = false),
            ) {
                Text(
                    text = valueText,
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            }
        },
        bottomAction = {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = value,
                    onValueChange = { next ->
                        val crossedCenter = (lastValue < markerValue && next >= markerValue) ||
                            (lastValue > markerValue && next <= markerValue)
                        if (crossedCenter && next != lastValue) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        lastValue = next
                        onValueChange(next)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    valueRange = valueRange,
                    onValueChangeFinished = onValueChangeFinished,
                )
                // Marker line and haptic both sit at the slider's declared default value.
                val rangeSpan = (valueRange.endInclusive - valueRange.start).takeIf { it != 0f } ?: 1f
                val markerFraction = ((markerValue - valueRange.start) / rangeSpan).coerceIn(0f, 1f)
                val markerWidth = 10.dp
                val markerOffset = (maxWidth * markerFraction - markerWidth / 2f)
                    .coerceIn(0.dp, (maxWidth - markerWidth).coerceAtLeast(0.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = markerOffset)
                        .width(markerWidth)
                        .height(1.5.dp)
                        .background(MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.58f)),
                )
            }
        },
    )
}

@Composable
internal fun ScreenOffPagePreference(
    selected: RearScreenOffPage,
    onSelect: (RearScreenOffPage) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(PreferencePadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsIconBadge(
                ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                BadgeBlue,
            )
            Spacer(Modifier.width(4.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "熄屏后页面",
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onBackground,
                )
                Text(
                    text = "熄屏时显示所选页面；选择控制或歌词界面时，点亮后也会重置到该页面。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RearScreenOffPage.entries.forEach { page ->
                PreviewModeChip(
                    label = screenOffPageLabel(page),
                    selected = selected == page,
                    onClick = { onSelect(page) },
                )
            }
        }
    }
}

internal fun RearScreenConfig.withAodDrag(
    component: RearAodComponent,
    dx: Float,
    dy: Float,
): RearScreenConfig {
    fun clampOffset(value: Float) = value.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT)
    return when (component) {
        RearAodComponent.COVER -> copy(
            aodCoverOffsetX = clampOffset(aodCoverOffsetX + dx),
            aodCoverOffsetY = clampOffset(aodCoverOffsetY + dy),
        )
        RearAodComponent.INFO -> copy(
            aodInfoOffsetX = clampOffset(aodInfoOffsetX + dx),
            aodInfoOffsetY = clampOffset(aodInfoOffsetY + dy),
        )
        RearAodComponent.BATTERY -> copy(
            aodBatteryOffsetX = clampOffset(aodBatteryOffsetX + dx),
            aodBatteryOffsetY = clampOffset(aodBatteryOffsetY + dy),
        )
    }
}

@Composable
internal fun AodLayoutGroup(
    title: String,
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    accent: Color,
    onOffsetX: (Float) -> Unit,
    onOffsetY: (Float) -> Unit,
    onScale: (Float) -> Unit,
) {
    ZeroTickSliderPreference(
        value = offsetX * 100f,
        onValueChange = { raw -> onOffsetX((raw.roundToInt() / 100f).coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT)) },
        onValueChangeFinished = {},
        title = "$title 水平位置",
        summary = "正值向右、负值向左（±50%）",
        valueText = uiOffsetPercentLabel(offsetX),
        valueRange = (-REAR_AOD_OFFSET_LIMIT * 100f)..(REAR_AOD_OFFSET_LIMIT * 100f),
        centerValue = 0f,
        startAction = {
            SettingsIconBadge(ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz), accent)
        },
        insideMargin = PreferencePadding,
    )
    ZeroTickSliderPreference(
        value = offsetY * 100f,
        onValueChange = { raw -> onOffsetY((raw.roundToInt() / 100f).coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT)) },
        onValueChangeFinished = {},
        title = "$title 垂直位置",
        summary = "正值向下、负值向上（±50%）",
        valueText = uiOffsetPercentLabel(offsetY),
        valueRange = (-REAR_AOD_OFFSET_LIMIT * 100f)..(REAR_AOD_OFFSET_LIMIT * 100f),
        centerValue = 0f,
        startAction = {
            SettingsIconBadge(ImageVector.vectorResource(R.drawable.ic_rear_line_spacing), accent)
        },
        insideMargin = PreferencePadding,
    )
    SimpleSliderPreference(
        value = scale * 100f,
        onValueChange = { raw -> onScale((raw.roundToInt() / 100f).coerceIn(REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX)) },
        onValueChangeFinished = {},
        title = "$title 大小",
        summary = "50%–200%",
        valueText = "${(scale * 100f).roundToInt()}%",
        valueRange = (REAR_AOD_SCALE_MIN * 100f)..(REAR_AOD_SCALE_MAX * 100f),
        centerValue = 100f,
        startAction = {
            SettingsIconBadge(ImageVector.vectorResource(R.drawable.ic_rear_speed), accent)
        },
        insideMargin = PreferencePadding,
    )
}

@Composable
internal fun SimpleSliderPreference(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    title: String,
    summary: String,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    startAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = PreferencePadding,
    centerValue: Float? = null,
) {
    // Kept as an alias so every settings slider uses the same track, center marker and haptic.
    ZeroTickSliderPreference(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        title = title,
        summary = summary,
        valueText = valueText,
        valueRange = valueRange,
        startAction = startAction,
        insideMargin = insideMargin,
        centerValue = centerValue,
    )
}

@Composable
internal fun PreviewModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.surfaceContainerHigh
    }
    val foreground = if (selected) {
        MiuixTheme.colorScheme.onPrimary
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = foreground,
        )
    }
}

internal fun snapUiOffset(value: Float): Float =
    (value.coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT) * 100f).roundToInt() / 100f

internal fun snapUiScale(value: Float): Float =
    (value.coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX) * 100f).roundToInt() / 100f

internal fun uiOffsetPercentLabel(offset: Float): String {
    val percent = (offset * 100f).roundToInt()
    return if (percent > 0) "+$percent%" else "$percent%"
}

@Composable
internal fun SettingsSection(
    title: String,
    cardModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.SemiBold,
            color = if (dark) Color(0xFF98989F) else Color(0xFF6D6D78),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 4.dp),
        )
        SettingsCard(modifier = cardModifier, content = content)
    }
}

/** A 29 dp rounded colour tile, modelled on AliveSmusic's main settings icons. */
@Composable
internal fun SettingsIconBadge(icon: ImageVector, accent: Color) {
    Box(
        modifier = Modifier
            .padding(end = 4.dp)
            .size(29.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(accent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = Color.White,
        )
    }
}

@Composable
internal fun SettingsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索设置项",
    backdrop: Backdrop? = null,
) {
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(26.dp)
    val surface = if (dark) Color(0xFF242426) else Color(0xFFFFFFFF)
    val stroke = if (dark) Color(0xFF3B3B3E) else Color(0xFFE2E2E8)
    val muted = if (dark) Color(0xFF9B9BA6) else Color(0xFF797981)
    val fieldModifier = if (backdrop != null) {
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(4.dp.toPx())
                    lens(10.dp.toPx(), 24.dp.toPx(), depthEffect = true, chromaticAberration = true)
                },
                highlight = { Highlight.Default.copy(alpha = 0.65f) },
                shadow = { Shadow.Default },
            )
    } else {
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(surface)
            .border(1.dp, stroke, shape)
    }
    Row(
        modifier = modifier
            .then(fieldModifier)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MiuixIcons.Symbol.Search.toImageVector(),
            contentDescription = null,
            modifier = Modifier.size(21.dp),
            tint = muted,
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(
                color = MiuixTheme.colorScheme.onBackground,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
            decorationBox = { innerTextField ->
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MiuixTheme.textStyles.body2,
                            color = muted,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = MiuixIcons.Symbol.Clear.toImageVector(),
                    contentDescription = "清除搜索",
                    modifier = Modifier.size(19.dp),
                    tint = muted,
                )
            }
        }
    }
}

@Composable
internal fun SettingsSwitchPreference(
    title: String,
    checked: Boolean,
    icon: ImageVector,
    accent: Color,
    summary: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    SwitchPreference(
        title = title,
        summary = summary,
        checked = checked,
        insideMargin = PreferencePadding,
        startAction = { SettingsIconBadge(icon, accent) },
        onCheckedChange = onCheckedChange,
    )
}

@Composable
internal fun SettingsArrowPreference(
    title: String,
    icon: ImageVector,
    accent: Color,
    summary: String? = null,
    onClick: () -> Unit,
) {
    MiuixArrowPreference(
        title = title,
        summary = summary,
        insideMargin = PreferencePadding,
        startAction = { SettingsIconBadge(icon, accent) },
        onClick = onClick,
    )
}

@Composable
internal fun <T> OptionDropdownPreference(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    icon: ImageVector,
    accent: Color,
    onSelect: (T) -> Unit,
) {
    WindowDropdownPreference(
        items = options.map(label),
        selectedIndex = options.indexOf(selected).coerceAtLeast(0),
        title = title,
        insideMargin = PreferencePadding,
        startAction = { SettingsIconBadge(icon, accent) },
        onSelectedIndexChange = { index ->
            options.getOrNull(index)?.let(onSelect)
        },
    )
}

@Composable
internal fun LyricOptionsDialog(
    showTranslation: Boolean,
    showPronunciation: Boolean,
    onTranslationChange: (Boolean) -> Unit,
    onPronunciationChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    WindowDialog(
        show = true,
        title = "歌词选项",
        onDismissRequest = onDismiss,
    ) {
        Column {
            SwitchPreference(
                title = "显示翻译",
                checked = showTranslation,
                insideMargin = PreferencePadding,
                onCheckedChange = onTranslationChange,
            )
            SwitchPreference(
                title = "显示发音",
                checked = showPronunciation,
                insideMargin = PreferencePadding,
                onCheckedChange = onPronunciationChange,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("完成")
            }
        }
    }
}

@Composable
internal fun ImportSettingsDialog(
    backup: RearSettingsBackup,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    WindowDialog(
        show = true,
        title = "导入设置？",
        summary = "将用备份覆盖当前的外观、歌词、预览边界、自动搜索白名单和歌词来源设置。"
            + "已导入的歌词字体文件会保留，歌词缓存不受影响。",
        onDismissRequest = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                cornerRadius = 16.dp,
            ) { Text("取消") }
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                cornerRadius = 16.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("导入") }
        }
    }
}

@Composable
internal fun ResetSettingsDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    WindowDialog(
        show = true,
        title = "恢复默认设置？",
        summary = "会重置外观、歌词、预览边界与位置、自动搜索白名单和歌词来源等全部模块设置，"
            + "并删除已导入的歌词字体。此操作不可撤销；不影响 LSPosed 作用域。",
        onDismissRequest = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                cornerRadius = 16.dp,
            ) { Text("取消") }
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                cornerRadius = 16.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("恢复默认") }
        }
    }
}

@Composable
internal fun RestartConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    WindowDialog(
        show = true,
        title = "重启背屏应用（Root）？",
        summary = "将通过 root 强制停止并重新启动系统背屏服务；需要授予本模块 root 权限。"
            + "正在播放的音乐不会停止；重启后如果背屏页面没有自动恢复，请重新打开背屏音乐页。",
        onDismissRequest = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                cornerRadius = 16.dp,
            ) {
                Text("取消")
            }
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                cornerRadius = 16.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("重启")
            }
        }
    }
}

internal suspend fun importLyricFont(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    val displayName = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: "自定义字体"
    val temp = File(context.cacheDir, "lyric_font_import.tmp")
    val ok = runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return@runCatching false
        input.use { source ->
            temp.outputStream().use { target -> source.copyTo(target) }
        }
        if (temp.length() !in 4L..(32L * 1024 * 1024)) return@runCatching false
        val header = ByteArray(4)
        temp.inputStream().use { it.read(header) }
        val tag = String(header, Charsets.ISO_8859_1)
        val validMagic = tag == "OTTO" || tag == "ttcf" || tag == "true" || tag == "typ1" ||
            (header[0].toInt() == 0 && header[1].toInt() == 1 && header[2].toInt() == 0 && header[3].toInt() == 0)
        if (!validMagic) return@runCatching false
        Typeface.createFromFile(temp)
        temp.copyTo(File(context.filesDir, "lyrics_font"), overwrite = true)
        true
    }.onFailure {
        // The caller shows the failure toast on the main thread.
    }.getOrDefault(false)
    temp.delete()
    if (ok) displayName else null
}

internal data class AppEntry(val label: String, val packageName: String)

internal fun loadApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val ownPackage = context.packageName
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val launcherPackages = runCatching {
        pm.queryIntentActivities(launcherIntent, 0).map { it.activityInfo.packageName }.toSet()
    }.getOrDefault(emptySet())
    val mediaBrowserPackages = runCatching {
        pm.queryIntentServices(Intent("android.media.browse.MediaBrowserService"), 0)
            .map { it.serviceInfo.packageName }.toSet()
    }.getOrDefault(emptySet())
    val knownMusicPackages = setOf(
        "com.netease.cloudmusic", "com.tencent.qqmusic", "com.kugou.android",
        "com.kugou.android.lite", "cn.kuwo.player", "cn.kuwo.kwmusiccar",
        "com.miui.player", "com.apple.android.music", "com.spotify.music",
        "com.maxmpz.audioplayer", "com.salt.music", "com.luna.music",
        "com.google.android.apps.youtube.music", "com.ss.android.ugc.aweme",
        "com.wenyu.bodian", "cmccwm.mobilemusic",
    )
    val entries = pm.getInstalledApplications(PackageManager.GET_META_DATA).mapNotNull { info ->
        val pkg = info.packageName
        if (pkg == ownPackage || !info.enabled) return@mapNotNull null
        if (pkg !in launcherPackages && pkg !in mediaBrowserPackages && pkg !in knownMusicPackages) {
            return@mapNotNull null
        }
        val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(pkg)
        AppEntry(label, pkg)
    }.distinctBy { it.packageName }
    val collator = Collator.getInstance()
    return entries.sortedWith { a, b -> collator.compare(a.label, b.label) }
}

internal fun notifySettingsChanged(context: Context) {
    runCatching {
        context.contentResolver.notifyChange(Uri.parse(RearSyncContract.SETTINGS_URI), null)
    }
}

internal fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "无法打开链接", Toast.LENGTH_SHORT).show() }
}

internal suspend fun restartBackScreenWithRoot(): Boolean = withContext(Dispatchers.IO) {
    val command = "am force-stop com.xiaomi.subscreencenter; sleep 1; " +
        "am start --user 0 --display 1 -f 0x10000000 " +
        "-n com.xiaomi.subscreencenter/com.xiaomi.subscreencenter.SubScreenLauncher"
    runCatching {
        val process = ProcessBuilder("su", "-c", command)
            .redirectErrorStream(true)
            .start()
        val finished = process.waitFor(60, TimeUnit.SECONDS)
        if (!finished) {
            process.destroy()
            return@runCatching false
        }
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exit = process.exitValue()
        Log.i("AliveSmusicRear", "root restart exit=$exit output=$output")
        exit == 0 && !output.contains("Error:") && !output.contains("Exception")
    }.getOrDefault(false)
}

internal fun frameRateCapLabel(cap: Int): String = if (cap <= 0) "跟随系统" else "$cap 帧"

internal fun screenOffPageLabel(page: RearScreenOffPage): String = when (page) {
    RearScreenOffPage.KEEP -> "保持当前"
    RearScreenOffPage.CONTROL -> "控制"
    RearScreenOffPage.LYRICS -> "歌词"
    RearScreenOffPage.SIMPLIFIED -> "简化息屏"
}

internal fun lyricOffsetLabel(ms: Int): String = when {
    ms > 0 -> "延后 ${ms} ms"
    ms < 0 -> "提前 ${-ms} ms"
    else -> "0 ms · 同步"
}

internal fun formatStatusTime(at: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(at))

internal fun lyricSourceLabel(source: RearLyricSource): String = when (source) {
    RearLyricSource.AUTO -> "自动（QQ → 网易云 → LRCLIB）"
    RearLyricSource.QQ -> "QQ 音乐（优先 QRC 逐字）"
    RearLyricSource.NETEASE -> "网易云音乐"
    RearLyricSource.LRCLIB -> "LRCLIB"
}

internal fun lyricSourceName(source: String): String = when (source) {
    "qq-qrc" -> "QQ 音乐 QRC"
    "qq-lrc" -> "QQ 音乐"
    "netease" -> "网易云音乐"
    "lrclib" -> "LRCLIB"
    else -> source.ifBlank { "未知来源" }
}

internal fun lyricStatusSummary(status: RearLyricStatus): String {
    if (status.at <= 0L) {
        return "还没有歌词搜索结果。打开背屏音乐页并播放歌曲后，这里会显示来源与逐字时间信息。"
    }
    val song = listOf(status.title, status.artist).filter { it.isNotBlank() }.joinToString(" · ")
    if (!status.error.isNullOrBlank()) {
        return "《$song》\n搜索失败：${status.error}"
    }
    val timing = if (status.wordLines > 0) {
        "逐字时间轴（${status.wordLines}/${status.lineCount} 行）"
    } else {
        "仅句级（${status.lineCount} 行）"
    }
    val cache = if (status.fromCache) " · 缓存" else ""
    return "《$song》\n${lyricSourceName(status.source)}$cache · $timing"
}

internal fun autoSearchAppsSummary(config: RearModuleConfig): String = when {
    !config.autoSearchOnlySelected -> "所有应用"
    config.autoSearchApps.isEmpty() -> "未选择应用"
    else -> "已选 ${config.autoSearchApps.size} 个应用"
}

internal fun colorModeLabel(mode: RearColorMode): String = when (mode) {
    RearColorMode.SYSTEM -> "跟随系统"
    RearColorMode.LIGHT -> "浅色模式"
    RearColorMode.DARK -> "深色模式"
}

internal fun themeLabel(theme: PlayerTheme): String = when (theme) {
    PlayerTheme.AURORA -> "流光"
    PlayerTheme.AURORA_BLUR -> "流光模糊"
    PlayerTheme.BLUR -> "模糊"
    PlayerTheme.COLOR -> "颜色"
    PlayerTheme.FULLSCREEN -> "全屏"
    PlayerTheme.MATERIAL -> "Material"
    PlayerTheme.ONE -> "One"
}

internal fun lyricSizeLabel(size: LyricSize): String = when (size) {
    LyricSize.TINY -> "超小"
    LyricSize.EXTRA_SMALL -> "极小"
    LyricSize.SMALL -> "小"
    LyricSize.REGULAR -> "常规"
    LyricSize.LARGE -> "大"
    LyricSize.EXTRA_LARGE -> "极大"
}

internal fun lyricSpacingLabel(spacing: RearLyricSpacing): String = when (spacing) {
    RearLyricSpacing.COMPACT -> "紧凑"
    RearLyricSpacing.NORMAL -> "标准"
    RearLyricSpacing.RELAXED -> "宽松"
    RearLyricSpacing.WIDE -> "极宽"
}

internal fun lyricThemeLabel(theme: LyricTheme): String = when (theme) {
    LyricTheme.BLUR -> "模糊"
    LyricTheme.DEEP_STAR_SEA -> "深潜星海"
    LyricTheme.AFTERGLOW_SHORE -> "余晖漫岸"
    LyricTheme.STREAMING_SHADOWS -> "流光碎影"
    LyricTheme.LIGHT_YEAR_DRIFT -> "光年漫溯"
    LyricTheme.NEON_CITY -> "霓虹城市"
    LyricTheme.WIND_LETTER -> "风起信笺"
    LyricTheme.STAR_MOON -> "碎星揽月"
    LyricTheme.LIME_SODA -> "青柠苏打"
    LyricTheme.MONET_GARDEN -> "莫奈花园"
    LyricTheme.FADED_FILM -> "褪色胶片"
    LyricTheme.TOKYO_CITYSCAPE -> "3D 东京"
}

internal fun tokyoTimeLabel(time: TokyoSceneTime): String = when (time) {
    TokyoSceneTime.FOLLOW_SYSTEM -> "跟随系统时间"
    TokyoSceneTime.DAWN -> "清晨"
    TokyoSceneTime.MORNING -> "上午"
    TokyoSceneTime.NOON -> "正午"
    TokyoSceneTime.DUSK -> "黄昏"
    TokyoSceneTime.NIGHT -> "夜晚"
}

internal fun tokyoLandmarkLabel(landmark: TokyoSceneLandmark): String = when (landmark) {
    TokyoSceneLandmark.CITY_WALK -> "城市漫步"
    TokyoSceneLandmark.SHIBUYA_CROSSING -> "涩谷十字路口"
    TokyoSceneLandmark.TOKYO_TOWER -> "东京塔"
    TokyoSceneLandmark.SHINJUKU_NEON -> "新宿不夜街"
    TokyoSceneLandmark.ASAKUSA_LANTERN -> "浅草仲见世"
    TokyoSceneLandmark.ODAIBA_BAY -> "台场彩虹湾"
}

internal fun weatherLabel(weather: PlayerWeather): String = when (weather) {
    PlayerWeather.NONE -> "不显示"
    PlayerWeather.SNOW -> "降雪"
    PlayerWeather.RAIN -> "降雨"
}
