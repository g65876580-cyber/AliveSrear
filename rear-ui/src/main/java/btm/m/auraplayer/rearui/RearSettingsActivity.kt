// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.provider.OpenableColumns
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.flow.collect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.activity.compose.PredictiveBackHandler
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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
class RearSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { RearSettingsScreen() }
    }
}

private enum class SettingsPage { OOBE, MAIN, AUTO_SEARCH_APPS, BLACKLIST_APPS }

/** New file-based OOBE marker. The old SharedPreferences flag is intentionally ignored so 1.0.2 shows OOBE once to everyone. */
private const val OOBE_COMPLETED_FILE = "oobe_completed"

private enum class SettingsCategory(val title: String, val summary: String) {
    APPEARANCE("外观与布局", "界面主题、颜色模式、位置宽高与电量显示"),
    LYRICS("歌词", "歌词字号、行距、主题、时机与模糊"),
    PLAYBACK("播放与交互", "音量控件与左右滑动切歌"),
    PERFORMANCE("息屏与性能", "息屏显示、帧率限制与帧率信息"),
    AOD_LAYOUT("简化息屏", "自定义简化息屏的封面、歌名和电量位置与大小"),
    SEARCH("歌词搜索与缓存", "自动搜索范围、歌词来源、缓存与重新搜索"),
    SYSTEM("系统与关于", "重启背屏服务、备份重置、更新与项目信息"),
}



private const val ALIVESREAR_GITHUB = "https://github.com/g65876580-cyber/AliveSrear"
private const val AURAPLAYER_GITHUB = "https://github.com/ColdP/AuraPlayer"
private const val ALIVESMUSIC_GITHUB = "https://github.com/1989930042-pixel/AliveSmusic"
private const val MIUIX_GITHUB = "https://github.com/compose-miuix-ui/miuix"
private const val REAREYE_GITHUB = "https://github.com/killerprojecte/REAREye"


@Composable
private fun RearSettingsScreen() {
    val context = LocalContext.current
    val rearSettings = remember { RearScreenSettings(context) }
    val moduleSettings = remember { RearModuleSettings(context) }
    val rearConfig by rearSettings.state.collectAsState()
    val moduleConfig by moduleSettings.state.collectAsState()
    val dark = when (rearConfig.colorMode) {
        RearColorMode.DARK -> true
        RearColorMode.LIGHT -> false
        RearColorMode.SYSTEM -> isSystemInDarkTheme()
    }
    val oobeMarker = remember { File(context.filesDir, OOBE_COMPLETED_FILE) }
    var page by remember { mutableStateOf(if (oobeMarker.exists()) SettingsPage.MAIN else SettingsPage.OOBE) }
    var pendingOobeCompletion by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf<SettingsCategory?>(null) }
    fun skipOobe() {
        page = SettingsPage.MAIN
    }
    fun finishOobe() {
        page = SettingsPage.MAIN
        pendingOobeCompletion = true
    }
    // Persist only after the final OOBE page has actually moved to the main settings page.
    LaunchedEffect(page, pendingOobeCompletion) {
        if (page == SettingsPage.MAIN && pendingOobeCompletion) {
            runCatching {
                oobeMarker.parentFile?.mkdirs()
                oobeMarker.writeText("completed\n")
            }
            pendingOobeCompletion = false
        }
    }

    BackHandler(enabled = page == SettingsPage.OOBE) {
        page = SettingsPage.MAIN
    }
    var pageBackProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(
        enabled = page == SettingsPage.AUTO_SEARCH_APPS || page == SettingsPage.BLACKLIST_APPS,
    ) { backEvents ->
        try {
            backEvents.collect { event ->
                pageBackProgress = event.progress.coerceIn(0f, 1f)
            }
            if (page == SettingsPage.AUTO_SEARCH_APPS || page == SettingsPage.BLACKLIST_APPS) {
                notifySettingsChanged(context)
                page = SettingsPage.MAIN
            }
        } finally {
            pageBackProgress = 0f
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { window ->
                window.setBackgroundDrawable(ColorDrawable(settingsBackground(dark).toArgb()))
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }

    MiuixTheme(colors = if (dark) darkColorScheme() else lightColorScheme()) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                when {
                    targetState == SettingsPage.OOBE -> {
                        (slideInHorizontally(tween(520, easing = FastOutSlowInEasing)) { -it / 3 } +
                            fadeIn(tween(380)) +
                            scaleIn(tween(520), initialScale = 0.975f)) togetherWith
                            (slideOutHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 7 } +
                                fadeOut(tween(320)) +
                                scaleOut(tween(420), targetScale = 0.985f))
                    }
                    initialState == SettingsPage.OOBE -> {
                        (slideInHorizontally(tween(560, easing = FastOutSlowInEasing)) { it / 7 } +
                            fadeIn(tween(420)) +
                            scaleIn(tween(560), initialScale = 0.985f)) togetherWith
                            (slideOutHorizontally(tween(460, easing = FastOutSlowInEasing)) { -it / 3 } +
                                fadeOut(tween(360)) +
                                scaleOut(tween(460), targetScale = 0.975f))
                    }
                    else -> {
                        if (targetState == SettingsPage.MAIN) {
                            // Returning from a secondary page: reverse the slide direction.
                            (slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { -it / 6 } +
                                fadeIn(tween(260)) +
                                scaleIn(tween(380), initialScale = 0.985f)) togetherWith
                                (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 8 } +
                                    fadeOut(tween(220)) +
                                    scaleOut(tween(300), targetScale = 0.99f))
                        } else {
                            (slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { it / 6 } +
                                fadeIn(tween(260)) +
                                scaleIn(tween(380), initialScale = 0.985f)) togetherWith
                                (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 8 } +
                                    fadeOut(tween(220)) +
                                    scaleOut(tween(300), targetScale = 0.99f))
                        }
                    }
                }
            },
            label = "settingsPageTransition",
            modifier = Modifier
                .fillMaxSize()
                .background(settingsBackground(dark))
                .graphicsLayer {
                    val p = pageBackProgress.coerceIn(0f, 1f)
                    translationX = p * size.width * 0.14f
                    alpha = 1f - 0.2f * p
                    val blurPx = 8.dp.toPx() * p
                    renderEffect = if (blurPx > 0.1f) {
                        BlurEffect(blurPx, blurPx, TileMode.Decal)
                    } else {
                        null
                    }
                },
        ) { currentPage ->
            when (currentPage) {
                SettingsPage.OOBE -> OobePage(
                    context = context,
                    rearConfig = rearConfig,
                    dark = dark,
                    onFinish = { finishOobe() },
                    onSkip = { skipOobe() },
                )

                SettingsPage.MAIN -> MainSettingsPage(
                    context = context,
                    rearSettings = rearSettings,
                    moduleSettings = moduleSettings,
                    rearConfig = rearConfig,
                    moduleConfig = moduleConfig,
                    dark = dark,
                    // MainSettingsPage stays composed during the AnimatedContent exit transition;
                    // gate its back handlers so the incoming subpage's predictive back isn't hijacked.
                    active = page == SettingsPage.MAIN,
                    category = category,
                    onCategoryChange = { category = it },
                    onBack = { (context as? Activity)?.finish() },
                    onOpenAutoSearchApps = { page = SettingsPage.AUTO_SEARCH_APPS },
                    onOpenBlacklist = { page = SettingsPage.BLACKLIST_APPS },
                    onOpenOobe = { page = SettingsPage.OOBE },
                )

                SettingsPage.AUTO_SEARCH_APPS -> AutoSearchAppsPage(
                    context = context,
                    moduleSettings = moduleSettings,
                    moduleConfig = moduleConfig,
                    dark = dark,
                    onBack = {
                        notifySettingsChanged(context)
                        page = SettingsPage.MAIN
                    },
                )

                SettingsPage.BLACKLIST_APPS -> BlacklistAppsPage(
                    context = context,
                    moduleSettings = moduleSettings,
                    moduleConfig = moduleConfig,
                    dark = dark,
                    onBack = {
                        notifySettingsChanged(context)
                        page = SettingsPage.MAIN
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MainSettingsPage(
    context: Context,
    rearSettings: RearScreenSettings,
    moduleSettings: RearModuleSettings,
    rearConfig: RearScreenConfig,
    moduleConfig: RearModuleConfig,
    dark: Boolean,
    active: Boolean,
    category: SettingsCategory?,
    onCategoryChange: (SettingsCategory?) -> Unit,
    onBack: () -> Unit,
    onOpenAutoSearchApps: () -> Unit,
    onOpenBlacklist: () -> Unit,
    onOpenOobe: () -> Unit,
) {
    fun persistRear(transform: (RearScreenConfig) -> RearScreenConfig) {
        rearSettings.update(transform)
        notifySettingsChanged(context)
    }

    fun persistModule(transform: (RearModuleConfig) -> RearModuleConfig) {
        moduleSettings.update(transform)
        notifySettingsChanged(context)
    }

    var showLyricOptions by remember { mutableStateOf(false) }
    var showRestartConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<RearSettingsBackup?>(null) }

    val statusStore = remember(context) { RearHostStatusStore(context) }
    var hostStatus by remember { mutableStateOf(statusStore.snapshot()) }
    DisposableEffect(statusStore) {
        val dispose = statusStore.observe { hostStatus = statusStore.snapshot() }
        hostStatus = statusStore.snapshot()
        onDispose { dispose() }
    }
    val updateStore = remember(context) { RearUpdateStore(context) }
    var updateInfo by remember { mutableStateOf(updateStore.cachedInfo()) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateCheckFailed by remember { mutableStateOf(false) }

    val importScope = rememberCoroutineScope()
    fun checkForUpdates(manual: Boolean) {
        if (checkingUpdate) return
        checkingUpdate = true
        updateCheckFailed = false
        importScope.launch {
            val info = withContext(Dispatchers.IO) { RearUpdateChecker.check() }
            updateStore.markChecked(info)
            if (info != null) updateInfo = info
            checkingUpdate = false
            if (info == null) {
                if (manual) {
                    updateCheckFailed = true
                    Toast.makeText(context, "检查更新失败，请检查网络连接", Toast.LENGTH_SHORT).show()
                }
            } else if (manual) {
                val newer = RearUpdateChecker.isNewer(info.version, MODULE_VERSION)
                Toast.makeText(
                    context,
                    if (newer) "发现新版本 ${info.tagName}" else "已是最新版本 v$MODULE_VERSION",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    LaunchedEffect(Unit) {
        if (updateStore.shouldAutoCheck()) checkForUpdates(false)
    }

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            importScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = RearSettingsBackupCodec.encode(rearSettings.current(), moduleSettings.current())
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(text.toByteArray(Charsets.UTF_8))
                        } ?: error("无法打开输出文件")
                    }.isSuccess
                }
                Toast.makeText(
                    context,
                    if (ok) "设置已导出" else "设置导出失败",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importScope.launch {
                val backup = withContext(Dispatchers.IO) { readSettingsBackup(context, uri) }
                if (backup == null) {
                    Toast.makeText(context, "不是有效的 AliveSrear 设置备份", Toast.LENGTH_SHORT).show()
                } else {
                    pendingImport = backup
                }
            }
        }
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importScope.launch {
                val name = importLyricFont(context, uri)
                if (name == null) {
                    Toast.makeText(context, "字体导入失败，请选择有效的 TTF/OTF 文件", Toast.LENGTH_SHORT).show()
                } else {
                    val revision = maxOf(
                        System.currentTimeMillis(),
                        rearSettings.current().lyricFontRevision + 1L,
                    )
                    persistRear { it.copy(lyricFontName = name, lyricFontRevision = revision) }
                    Toast.makeText(context, "已导入歌词字体：$name", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val lyricOptionsSummary = buildList {
        if (rearConfig.showTranslation) add("显示翻译")
        if (rearConfig.showPronunciation) add("显示发音")
    }.ifEmpty { listOf("不显示") }.joinToString("、")

    var query by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var pageTransitionDirection by remember { mutableIntStateOf(1) }
    var pageTransitionNonce by remember { mutableIntStateOf(0) }
    var pageProgress by remember { mutableFloatStateOf(1f) }
    var listWidthPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(pageTransitionNonce) {
        if (pageTransitionNonce > 0) {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(252, easing = FastOutSlowInEasing),
            ) { value, _ ->
                pageProgress = value
            }
            pageProgress = 1f
        }
    }
    val listState = rememberLazyListState()
    val savedScrollPositions = remember { mutableMapOf<SettingsCategory?, Pair<Int, Int>>() }
    fun changeCategory(next: SettingsCategory?) {
        savedScrollPositions[category] =
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        pageTransitionDirection = if (next == null) -1 else 1
        pageProgress = 0f
        pageTransitionNonce++
        onCategoryChange(next)
    }
    var lyricOffsetDraft by remember { mutableStateOf(rearConfig.lyricOffsetMs.toFloat()) }
    LaunchedEffect(rearConfig.lyricOffsetMs) {
        lyricOffsetDraft = rearConfig.lyricOffsetMs.toFloat()
    }
    val background = settingsBackground(dark)
    val scrollBehavior = MiuixScrollBehavior()
    val view = LocalView.current
    BackHandler(enabled = active && searchExpanded) {
        searchExpanded = false
        query = ""
    }
    var categoryBackProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = active && !searchExpanded && category != null) { backEvents ->
        try {
            backEvents.collect { event ->
                categoryBackProgress = event.progress.coerceIn(0f, 1f)
            }
            if (category != null) changeCategory(null)
        } finally {
            categoryBackProgress = 0f
        }
    }
    var titleBlurDp by remember { mutableFloatStateOf(0f) }
    var titleInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(category) {
        if (!titleInitialized) {
            titleInitialized = true
        } else {
            titleBlurDp = 8f
            animate(
                initialValue = 8f,
                targetValue = 0f,
                animationSpec = tween(420, easing = FastOutSlowInEasing),
            ) { value, _ ->
                titleBlurDp = value
            }
            titleBlurDp = 0f
        }
    }
    val rawCollapseProgress by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / 280f).coerceIn(0f, 1f)
            }
        }
    }
    val collapseProgress by animateFloatAsState(
        targetValue = rawCollapseProgress,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "previewCollapse",
    )
    LaunchedEffect(category) {
        val saved = savedScrollPositions[category]
        if (saved != null) {
            listState.scrollToItem(saved.first, saved.second)
            scrollBehavior.state.heightOffset = if (saved.first > 0) {
                scrollBehavior.state.heightOffsetLimit
            } else {
                0f
            }
        } else {
            listState.scrollToItem(0)
            scrollBehavior.state.heightOffset = 0f
        }
    }
    var previewHeaderHeightPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val statusBarHeightPx = WindowInsets.statusBars.getTop(density)
    var topBarHeightPx by remember { mutableStateOf(0) }
    val overscrollEffect = rememberOverscrollEffect()
    val listOverscrollEffect = remember(overscrollEffect) {
        overscrollEffect?.withoutVisualEffect()
    }
    fun LazyListScope.pageItem(key: String, content: @Composable () -> Unit) {
        item(key = key) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val p = pageProgress.coerceIn(0f, 1f)
                    alpha = p
                    translationX = pageTransitionDirection * listWidthPx * (1f / 7f) * (1f - p)
                    val blurPx = 8.dp.toPx() * (1f - p)
                    renderEffect = if (blurPx > 0.1f) {
                        BlurEffect(blurPx, blurPx, TileMode.Decal)
                    } else {
                        null
                    }
                },
            ) {
                content()
            }
        }
    }

    val showPreview = matchesSettingsQuery(
        query, "预览", "界面", "边界", "拖动", "缩放", "摄像头", "位置",
    )
    val showAppearance = matchesSettingsQuery(
        query, "外观", "界面主题", "AMOLED", "纯黑", "颜色模式",
    )
    val showLyrics = matchesSettingsQuery(
        query, "歌词", "字号", "大小", "行距", "翻译", "发音", "字体", "歌词主题",
        "东京", "景色", "特效", "特殊效果", "歌词时机", "时机", "偏移", "提前", "延后",
        "歌词模糊", "模糊", "虚化",
    )
    val showPlayback = matchesSettingsQuery(
        query, "播放", "交互", "显示音量控件", "音量", "左右滑动切歌", "切歌",
        "Logo", "logo", "播放器图标", "黑名单", "播放器黑名单", "系统播放器",
    )
    val showPerformance = matchesSettingsQuery(
        query, "息屏", "性能", "帧率", "简化息屏显示", "显示帧率信息", "AOD",
    )
    val showAutoSearch = matchesSettingsQuery(
        query, "歌词自动搜索", "自动搜索", "应用", "白名单",
        "歌词来源", "来源", "重新搜索", "上次歌词", "缓存",
    )
    val showService = matchesSettingsQuery(
        query, "背屏服务", "重启背屏应用", "重启", "root", "服务",
    )
    val showAbout = matchesSettingsQuery(
        query, "开源", "致谢", "Aura Player", "Aura", "AliveSmusic", "REAREye", "Miuix", "项目",
        "仓库", "GitHub", "更新", "版本", "检查更新", "新版本",
    )
    val showBackup = matchesSettingsQuery(
        query, "备份", "导入", "导出", "重置", "恢复默认", "配置",
    )
    val showAodLayout = matchesSettingsQuery(
        query, "简化息屏", "息屏布局", "封面位置", "歌名位置", "电量位置",
        "封面大小", "歌名大小", "电量大小", "AOD",
    )
    val anySectionVisible = showPreview || showAppearance || showLyrics || showPlayback ||
        showPerformance || showAodLayout || showAutoSearch || showService || showAbout ||
        showBackup
    val searching = query.isNotBlank()
    val previewVisible = when {
        searchExpanded -> false
        searching -> showPreview
        category == null -> true
        category == SettingsCategory.SYSTEM -> false
        else -> true
    }
    val previewBoundaryVisible = if (searching) showPreview else category == SettingsCategory.APPEARANCE
    val appearanceVisible = if (searching) showAppearance else category == SettingsCategory.APPEARANCE
    val lyricsVisible = if (searching) showLyrics else category == SettingsCategory.LYRICS
    val playbackVisible = if (searching) showPlayback else category == SettingsCategory.PLAYBACK
    val performanceVisible = if (searching) showPerformance else category == SettingsCategory.PERFORMANCE
    val aodLayoutVisible = if (searching) showAodLayout else category == SettingsCategory.AOD_LAYOUT
    val autoSearchVisible = if (searching) showAutoSearch else category == SettingsCategory.SEARCH
    val serviceVisible = if (searching) showService else category == SettingsCategory.SYSTEM
    val aboutVisible = if (searching) showAbout else category == SettingsCategory.SYSTEM
    val backupVisible = if (searching) showBackup else category == SettingsCategory.SYSTEM
    val pageTitle = category?.title ?: "AliveSrear"
    val updateIsNewer = updateInfo?.let {
        RearUpdateChecker.isNewer(it.version, MODULE_VERSION)
    } == true
    val updateSummary = when {
        checkingUpdate -> "正在检查…"
        updateIsNewer -> "发现新版本 ${updateInfo?.tagName}，点按前往 GitHub Release"
        updateCheckFailed -> "检查失败，点按重试"
        updateInfo != null -> "当前 v$MODULE_VERSION · 已是最新"
        else -> "当前 v$MODULE_VERSION · 点按检查"
    }
    // Keep the draw lambda identity stable so the layer backdrop isn't recreated on
    // every scroll/title recomposition; only rebuild it when the theme background changes.
    val previewBackdropDraw: ContentDrawScope.() -> Unit = remember(background) {
        {
            drawRect(background)
            drawContent()
        }
    }
    val previewBackdrop = rememberLayerBackdrop(onDraw = previewBackdropDraw)
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = background,
        topBar = {
            if (searchExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(background)
                        .onSizeChanged {
                            topBarHeightPx = maxOf(topBarHeightPx, it.height)
                        },
                ) {
                    SmallTopAppBar(
                        title = "",
                        color = background,
                        navigationIcon = {
                            BackButton {
                                searchExpanded = false
                                query = ""
                            }
                        },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    ) {
                        SettingsSearchField(query = query, onQueryChange = { query = it })
                    }
                }
            } else if (!previewVisible) {
                TopAppBar(
                    title = pageTitle,
                    largeTitle = pageTitle,
                    color = background,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        if (category != null) BackButton { changeCategory(null) }
                    },
                    actions = {
                        if (category == null) {
                            IconButton(
                                onClick = { searchExpanded = true },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                                    contentDescription = "搜索设置",
                                    modifier = Modifier.size(22.dp),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .onSizeChanged {
                            topBarHeightPx = maxOf(topBarHeightPx, it.height)
                        },
                )
            }
        },
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                // Render the stretch effect on the container so the frosted band moves together
                // with the list and its pinned preview during overscroll.
                .overscroll(overscrollEffect),
        ) {
            LazyColumn(
                state = listState,
                overscrollEffect = listOverscrollEffect,
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { listWidthPx = it.width }
                    .graphicsLayer {
                        val p = categoryBackProgress.coerceIn(0f, 1f)
                        translationX = p * size.width * 0.14f
                        alpha = 1f - 0.18f * p
                        val blurPx = 8.dp.toPx() * p
                        renderEffect = if (blurPx > 0.1f) {
                            BlurEffect(blurPx, blurPx, TileMode.Decal)
                        } else {
                            null
                        }
                    }
                    .then(
                        if (previewVisible) {
                            Modifier.layerBackdrop(previewBackdrop)
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (previewVisible) {
                            Modifier
                        } else {
                            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        },
                    ),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = with(density) {
                        if (previewVisible) {
                            previewHeaderHeightPx.toDp() + 10.dp
                        } else {
                            (topBarHeightPx - statusBarHeightPx)
                                .coerceAtLeast(0)
                                .toDp() + 10.dp
                        }
                    },
                    bottom = 10.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            if (category == null) {
                pageItem(key = "master_switch") {
                    SettingsCard {
                        SettingsSwitchPreference(
                            title = "启用 AliveSrear",
                            summary = "关闭后实时恢复系统音乐页；重新打开后立即生效，无需重启背屏服务",
                            checked = moduleConfig.moduleEnabled,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                            accent = BadgeGreen,
                        ) { checked -> persistModule { it.copy(moduleEnabled = checked) } }
                    }
                }

                pageItem(key = "host_status") {
                    HostStatusCard(hostStatus)
                }

                if (updateIsNewer && updateInfo != null) {
                    pageItem(key = "update_banner") {
                        SettingsCard {
                            SettingsArrowPreference(
                                title = "发现新版本 ${updateInfo!!.tagName}",
                                summary = "当前 v$MODULE_VERSION，点按查看 GitHub Release",
                                icon = MiuixIcons.Symbol.Update.toImageVector(),
                                accent = BadgeGreen,
                            ) { openExternalUrl(context, updateInfo!!.releaseUrl) }
                        }
                    }
                }
            }

            if (previewBoundaryVisible) {
                pageItem(key = "preview_boundary") {
                    SettingsSection("界面位置与宽高") {
                        SettingsSwitchPreference(
                            title = "在预览中编辑界面",
                            summary = "开启后显示边界框并可拖动调整位置和大小；关闭后预览可像背屏一样点击操作控件",
                            checked = moduleConfig.previewEditBoundary,
                            icon = MiuixIcons.Symbol.Location.toImageVector(),
                            accent = BadgeBlue,
                        ) { checked ->
                            persistModule { it.copy(previewEditBoundary = checked) }
                        }
                        RearPreviewPanel(
                            config = rearConfig,
                            onTransformChange = { offsetX, offsetY, scaleX, scaleY ->
                                persistRear {
                                    it.copy(
                                        uiOffsetX = offsetX,
                                        uiOffsetY = offsetY,
                                        uiWidthScale = scaleX,
                                        uiHeightScale = scaleY,
                                    )
                                }
                            },
                            showPreviewSurface = false,
                            showBoundaryControls = true,
                            onAodDrag = { component, dx, dy ->
                                persistRear { cfg -> cfg.withAodDrag(component, dx, dy) }
                            },
                        )
                        SettingsSwitchPreference(
                            title = "显示电量",
                            summary = "在背屏上显示电量百分比，位置可独立调整",
                            checked = rearConfig.showBattery,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_speed),
                            accent = BadgeGreen,
                        ) { checked ->
                            persistRear { it.copy(showBattery = checked) }
                        }
                        if (rearConfig.showBattery) {
                            ZeroTickSliderPreference(
                                value = rearConfig.batteryOffsetX * 100f,
                                onValueChange = { raw ->
                                    val next = (raw.roundToInt() / 100f)
                                        .coerceIn(-REAR_BATTERY_OFFSET_LIMIT, REAR_BATTERY_OFFSET_LIMIT)
                                    if (next != rearConfig.batteryOffsetX) {
                                        persistRear { it.copy(batteryOffsetX = next) }
                                    }
                                },
                                onValueChangeFinished = {},
                                title = "电量水平位置",
                                summary = "正值向右、负值向左（±50% 屏宽）",
                                valueText = uiOffsetPercentLabel(rearConfig.batteryOffsetX),
                                valueRange = (-REAR_BATTERY_OFFSET_LIMIT * 100f)..(REAR_BATTERY_OFFSET_LIMIT * 100f),
                                centerValue = 0f,
                                startAction = {
                                    SettingsIconBadge(
                                        ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                                        BadgeGreen,
                                    )
                                },
                                insideMargin = PreferencePadding,
                            )
                            ZeroTickSliderPreference(
                                value = rearConfig.batteryOffsetY * 100f,
                                onValueChange = { raw ->
                                    val next = (raw.roundToInt() / 100f)
                                        .coerceIn(-REAR_BATTERY_OFFSET_LIMIT, REAR_BATTERY_OFFSET_LIMIT)
                                    if (next != rearConfig.batteryOffsetY) {
                                        persistRear { it.copy(batteryOffsetY = next) }
                                    }
                                },
                                onValueChangeFinished = {},
                                title = "电量垂直位置",
                                summary = "正值向下、负值向上（±50% 屏高）",
                                valueText = uiOffsetPercentLabel(rearConfig.batteryOffsetY),
                                valueRange = (-REAR_BATTERY_OFFSET_LIMIT * 100f)..(REAR_BATTERY_OFFSET_LIMIT * 100f),
                                centerValue = 0f,
                                startAction = {
                                    SettingsIconBadge(
                                        ImageVector.vectorResource(R.drawable.ic_rear_line_spacing),
                                        BadgePurple,
                                    )
                                },
                                insideMargin = PreferencePadding,
                            )
                        }
                    }
                }
            }
            if (category == null && !searching) {
                val categoryGroups = listOf(
                    listOf(SettingsCategory.APPEARANCE, SettingsCategory.LYRICS, SettingsCategory.PLAYBACK),
                    listOf(SettingsCategory.PERFORMANCE, SettingsCategory.AOD_LAYOUT),
                    listOf(SettingsCategory.SEARCH, SettingsCategory.SYSTEM),
                )
                categoryGroups.forEachIndexed { groupIndex, group ->
                    pageItem(key = "settings_categories_$groupIndex") {
                        SettingsCard {
                            group.forEach { itemCategory ->
                                SettingsArrowPreference(
                                    title = itemCategory.title,
                                    summary = null,
                                    icon = when (itemCategory) {
                                        SettingsCategory.APPEARANCE ->
                                            MiuixIcons.Symbol.Theme.toImageVector()
                                        SettingsCategory.LYRICS ->
                                            MiuixIcons.Symbol.Music1.toImageVector()
                                        SettingsCategory.PLAYBACK ->
                                            MiuixIcons.Symbol.VolumeUp.toImageVector()
                                        SettingsCategory.PERFORMANCE ->
                                            MiuixIcons.Symbol.Sleep.toImageVector()
                                        SettingsCategory.AOD_LAYOUT ->
                                            MiuixIcons.Symbol.Show.toImageVector()
                                        SettingsCategory.SEARCH ->
                                            MiuixIcons.Symbol.Search.toImageVector()
                                        SettingsCategory.SYSTEM ->
                                            MiuixIcons.Symbol.AppSettings.toImageVector()
                                    },
                                    accent = when (itemCategory) {
                                        SettingsCategory.APPEARANCE -> BadgePurple
                                        SettingsCategory.LYRICS -> BadgeBlue
                                        SettingsCategory.PLAYBACK -> BadgeRed
                                        SettingsCategory.PERFORMANCE -> BadgeIndigo
                                        SettingsCategory.AOD_LAYOUT -> BadgeOrange
                                        SettingsCategory.SEARCH -> BadgeGreen
                                        SettingsCategory.SYSTEM -> BadgeGray
                                    },
                                ) { changeCategory(itemCategory) }
                            }
                        }
                    }
                }
            }

            if (appearanceVisible) {
                pageItem(key = "appearance") {
                    SettingsSection("外观") {
                        OptionDropdownPreference(
                            title = "界面主题",
                            options = PlayerTheme.entries,
                            selected = rearConfig.theme,
                            label = ::themeLabel,
                            icon = MiuixIcons.Symbol.Theme.toImageVector(),
                            accent = BadgeBlue,
                        ) { theme -> persistRear { it.copy(theme = theme) } }
                        if (rearConfig.theme == PlayerTheme.BLUR) {
                            ZeroTickSliderPreference(
                                value = rearConfig.controlBlurStrength * 100f,
                                onValueChange = { raw ->
                                    val next = (raw.roundToInt() / 100f).coerceIn(0f, 3f)
                                    if (next != rearConfig.controlBlurStrength) {
                                        persistRear { it.copy(controlBlurStrength = next) }
                                    }
                                },
                                onValueChangeFinished = {},
                                title = "模糊强度",
                                summary = "仅「模糊」界面主题生效",
                                valueText = "${(rearConfig.controlBlurStrength * 100f).roundToInt()}%",
                                valueRange = 0f..300f,
                                centerValue = 100f,
                                startAction = {
                                    SettingsIconBadge(
                                        ImageVector.vectorResource(R.drawable.ic_rear_auto_awesome),
                                        BadgeBlue,
                                    )
                                },
                                insideMargin = PreferencePadding,
                            )
                        }
                        SettingsSwitchPreference(
                            title = "AMOLED 纯黑背景",
                            checked = rearConfig.amoledBlack,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_dark_mode),
                            accent = BadgeIndigo,
                        ) { checked ->
                            persistRear { it.copy(amoledBlack = checked) }
                        }
                        OptionDropdownPreference(
                            title = "颜色模式",
                            options = RearColorMode.entries,
                            selected = rearConfig.colorMode,
                            label = ::colorModeLabel,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_contrast),
                            accent = BadgeYellow,
                        ) { mode -> persistRear { it.copy(colorMode = mode) } }
                    }
                }
            }

            if (lyricsVisible) {
                pageItem(key = "lyrics") {
                    SettingsSection("歌词") {
                        OptionDropdownPreference(
                            title = "歌词大小",
                            options = LyricSize.entries,
                            selected = rearConfig.lyricSize,
                            label = ::lyricSizeLabel,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_format_size),
                            accent = BadgeBlue,
                        ) { size -> persistRear { it.copy(lyricSize = size) } }
                        OptionDropdownPreference(
                            title = "歌词行距",
                            options = RearLyricSpacing.entries,
                            selected = rearConfig.lyricSpacing,
                            label = ::lyricSpacingLabel,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_line_spacing),
                            accent = BadgeGreen,
                        ) { spacing -> persistRear { it.copy(lyricSpacing = spacing) } }
                        ZeroTickSliderPreference(
                            value = lyricOffsetDraft,
                            onValueChange = { raw ->
                                val snapped = (raw / LYRIC_OFFSET_STEP_MS).roundToInt() * LYRIC_OFFSET_STEP_MS
                                lyricOffsetDraft = snapped
                                    .coerceIn(-REAR_LYRIC_OFFSET_LIMIT_MS, REAR_LYRIC_OFFSET_LIMIT_MS)
                                    .toFloat()
                                // Persist on every stepped change rather than waiting for a drag-end
                                // callback: Miuix's slider does not report taps on its track that way.
                                if (lyricOffsetDraft.roundToInt() != rearConfig.lyricOffsetMs) {
                                    persistRear { it.copy(lyricOffsetMs = lyricOffsetDraft.roundToInt()) }
                                }
                            },
                            onValueChangeFinished = {
                                val settled = lyricOffsetDraft.roundToInt()
                                if (settled != rearConfig.lyricOffsetMs) {
                                    persistRear { it.copy(lyricOffsetMs = settled) }
                                }
                            },
                            title = "歌词时机调整",
                            summary = "正值让歌词高亮延后，负值让它提前（±2000 ms）",
                            valueText = lyricOffsetLabel(lyricOffsetDraft.roundToInt()),
                            valueRange = -REAR_LYRIC_OFFSET_LIMIT_MS.toFloat()..REAR_LYRIC_OFFSET_LIMIT_MS.toFloat(),
                            centerValue = 0f,
                            startAction = {
                                SettingsIconBadge(
                                    ImageVector.vectorResource(R.drawable.ic_rear_schedule),
                                    BadgeOrange,
                                )
                            },
                            insideMargin = PreferencePadding,
                        )
                        WindowDropdownPreference(
                            title = "歌词主题",
                            items = LyricTheme.entries.map(::lyricThemeLabel),
                            selectedIndex = LyricTheme.entries.indexOf(rearConfig.lyricTheme).coerceAtLeast(0),
                            showValue = true,
                            insideMargin = PreferencePadding,
                            startAction = {
                                SettingsIconBadge(
                                    ImageVector.vectorResource(R.drawable.ic_rear_palette),
                                    BadgePurple,
                                )
                            },
                            onSelectedIndexChange = { index ->
                                LyricTheme.entries.getOrNull(index)?.let { theme ->
                                    persistRear { it.copy(lyricTheme = theme) }
                                }
                            },
                        )
                        if (rearConfig.lyricTheme == LyricTheme.TOKYO_CITYSCAPE) {
                            OptionDropdownPreference(
                                title = "东京景色时段",
                                options = TokyoSceneTime.entries,
                                selected = rearConfig.tokyoSceneTime,
                                label = ::tokyoTimeLabel,
                                icon = MiuixIcons.Symbol.WorldClock.toImageVector(),
                                accent = BadgeOrange,
                            ) { time -> persistRear { it.copy(tokyoSceneTime = time) } }
                            OptionDropdownPreference(
                                title = "东京景色",
                                options = TokyoSceneLandmark.entries,
                                selected = rearConfig.tokyoSceneLandmark,
                                label = ::tokyoLandmarkLabel,
                                icon = MiuixIcons.Symbol.Location.toImageVector(),
                                accent = BadgeGreen,
                            ) { landmark -> persistRear { it.copy(tokyoSceneLandmark = landmark) } }
                        }
                        OptionDropdownPreference(
                            title = "特殊效果",
                            options = PlayerWeather.entries,
                            selected = rearConfig.weather,
                            label = ::weatherLabel,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_auto_awesome),
                            accent = BadgePink,
                        ) { weather -> persistRear { it.copy(weather = weather) } }
                        SettingsSwitchPreference(
                            title = "歌词模糊",
                            summary = "开启后所有歌词主题统一使用下方模糊强度",
                            checked = rearConfig.lyricBlurEnabled,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_auto_awesome),
                            accent = BadgePink,
                        ) { checked -> persistRear { it.copy(lyricBlurEnabled = checked) } }
                        if (rearConfig.lyricBlurEnabled) {
                            ZeroTickSliderPreference(
                                value = rearConfig.lyricBlurStrength * 100f,
                                onValueChange = { raw ->
                                    val next = (raw.roundToInt() / 100f)
                                        .coerceIn(0f, REAR_LYRIC_BLUR_MAX)
                                    if (next != rearConfig.lyricBlurStrength) {
                                        persistRear { it.copy(lyricBlurStrength = next) }
                                    }
                                },
                                onValueChangeFinished = {},
                                title = "模糊强度",
                                summary = "0%–${(REAR_LYRIC_BLUR_MAX * 100f).roundToInt()}%，100% 为默认强度",
                                valueText = "${(rearConfig.lyricBlurStrength * 100f).roundToInt()}%",
                                valueRange = 0f..(REAR_LYRIC_BLUR_MAX * 100f),
                                centerValue = 100f,
                                startAction = {
                                    SettingsIconBadge(
                                        ImageVector.vectorResource(R.drawable.ic_rear_auto_awesome),
                                        BadgePink,
                                    )
                                },
                                insideMargin = PreferencePadding,
                            )
                        }
                        SettingsArrowPreference(
                            title = "歌词选项",
                            summary = lyricOptionsSummary,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_translate),
                            accent = BadgeIndigo,
                        ) { showLyricOptions = true }
                        SettingsArrowPreference(
                            title = "歌词字体",
                            summary = if (rearConfig.lyricFontRevision > 0) {
                                rearConfig.lyricFontName.ifBlank { "自定义字体" }
                            } else {
                                "跟随歌词主题，点击导入 TTF/OTF 文件"
                            },
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_text_format),
                            accent = BadgeOrange,
                        ) { fontPicker.launch(arrayOf("*/*")) }
                        if (rearConfig.lyricFontRevision > 0) {
                            SettingsArrowPreference(
                                title = "恢复默认字体",
                                icon = MiuixIcons.Symbol.Reset.toImageVector(),
                                accent = BadgeGray,
                            ) {
                                persistRear { it.copy(lyricFontName = "", lyricFontRevision = 0L) }
                                runCatching { File(context.filesDir, "lyrics_font").delete() }
                                Toast.makeText(context, "已恢复默认歌词字体", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }

            if (playbackVisible) {
                pageItem(key = "playback") {
                    SettingsSection("播放与交互") {
                        SettingsSwitchPreference(
                            title = "显示音量控件",
                            checked = rearConfig.showVolume,
                            icon = MiuixIcons.Symbol.VolumeUp.toImageVector(),
                            accent = BadgeRed,
                        ) { checked -> persistRear { it.copy(showVolume = checked) } }
                        SettingsSwitchPreference(
                            title = "控制页歌手行显示歌词",
                            summary = "开启后，控制页歌手行优先显示当前歌词；没有歌词时显示歌手",
                            checked = rearConfig.showArtistLyrics,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_translate),
                            accent = BadgeBlue,
                        ) { checked -> persistRear { it.copy(showArtistLyrics = checked) } }
                        SettingsSwitchPreference(
                            title = "左右滑动切歌",
                            summary = "切上一首建议先往右轻划一点再往左，避免误触发系统的打开相机手势",
                            checked = rearConfig.swipeTracks,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                            accent = BadgeGreen,
                        ) { checked -> persistRear { it.copy(swipeTracks = checked) } }
                        SettingsSwitchPreference(
                            title = "震动反馈",
                            summary = "总开关：播放/暂停、切歌按钮、滑动切歌和音量按钮的震动；关闭后全部不震动",
                            checked = rearConfig.hapticFeedbackEnabled,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                            accent = BadgePurple,
                        ) { checked -> persistRear { it.copy(hapticFeedbackEnabled = checked) } }
                        SettingsSwitchPreference(
                            title = "滑动切歌震动",
                            summary = "仅在总开关开启时生效；滑过切歌阈值时震动一次提示",
                            checked = rearConfig.swipeTracksHaptic,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                            accent = BadgePurple,
                        ) { checked -> persistRear { it.copy(swipeTracksHaptic = checked) } }
                        SettingsSwitchPreference(
                            title = "显示播放器 Logo",
                            summary = "在封面右下角显示当前播放器的应用图标",
                            checked = rearConfig.showPlayerLogo,
                            icon = MiuixIcons.Symbol.Music1.toImageVector(),
                            accent = BadgeBlue,
                        ) { checked -> persistRear { it.copy(showPlayerLogo = checked) } }
                        SettingsArrowPreference(
                            title = "播放器黑名单",
                            summary = "已选 ${moduleConfig.blacklistApps.size} 个应用；这些播放器播放时回归系统音乐页",
                            icon = MiuixIcons.Symbol.Clear.toImageVector(),
                            accent = BadgeRed,
                        ) { onOpenBlacklist() }
                    }
                }
            }

            if (performanceVisible) {
                pageItem(key = "performance") {
                    SettingsSection("息屏与性能") {
                        ScreenOffPagePreference(
                            selected = rearConfig.screenOffPage,
                            onSelect = { page -> persistRear { it.copy(screenOffPage = page) } },
                        )
                        SettingsSwitchPreference(
                            title = "点亮后恢复先前界面",
                            summary = "开启后点亮背屏会回到熄屏前的页面；关闭时按「熄屏后页面」重置",
                            checked = rearConfig.restorePageOnWake,
                            icon = MiuixIcons.Symbol.Reset.toImageVector(),
                            accent = BadgeOrange,
                        ) { checked -> persistRear { it.copy(restorePageOnWake = checked) } }
                        OptionDropdownPreference(
                            title = "AOD 帧率",
                            options = FrameRateCapOptions,
                            selected = rearConfig.aodFrameRateCap,
                            label = ::frameRateCapLabel,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_speed),
                            accent = BadgeOrange,
                        ) { cap -> persistRear { it.copy(aodFrameRateCap = cap) } }
                        OptionDropdownPreference(
                            title = "亮屏帧率",
                            options = FrameRateCapOptions,
                            selected = rearConfig.screenOnFrameRateCap,
                            label = ::frameRateCapLabel,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_speed),
                            accent = BadgeBlue,
                        ) { cap -> persistRear { it.copy(screenOnFrameRateCap = cap) } }
                        SettingsSwitchPreference(
                            title = "显示帧率信息",
                            summary = "在背屏角落显示实际绘制帧率，用于确认限制是否生效",
                            checked = rearConfig.showFps,
                            icon = MiuixIcons.Symbol.DigitalStatistics.toImageVector(),
                            accent = BadgeGreen,
                        ) { checked -> persistRear { it.copy(showFps = checked) } }
                    }
                }
            }

            if (aodLayoutVisible) {
                pageItem(key = "aod_layout") {
                    SettingsSection("简化息屏布局") {
                        Text(
                            text = "把上方预览切到「息屏」后，可直接拖动封面、歌名/歌手或电量调整位置；也可以用下面的滑杆精调。",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                        AodLayoutGroup(
                            title = "封面",
                            offsetX = rearConfig.aodCoverOffsetX,
                            offsetY = rearConfig.aodCoverOffsetY,
                            scale = rearConfig.aodCoverScale,
                            accent = BadgeBlue,
                            onOffsetX = { value -> persistRear { it.copy(aodCoverOffsetX = value) } },
                            onOffsetY = { value -> persistRear { it.copy(aodCoverOffsetY = value) } },
                            onScale = { value -> persistRear { it.copy(aodCoverScale = value) } },
                        )
                        AodLayoutGroup(
                            title = "歌名/歌手",
                            offsetX = rearConfig.aodInfoOffsetX,
                            offsetY = rearConfig.aodInfoOffsetY,
                            scale = rearConfig.aodInfoScale,
                            accent = BadgePurple,
                            onOffsetX = { value -> persistRear { it.copy(aodInfoOffsetX = value) } },
                            onOffsetY = { value -> persistRear { it.copy(aodInfoOffsetY = value) } },
                            onScale = { value -> persistRear { it.copy(aodInfoScale = value) } },
                        )
                        AodLayoutGroup(
                            title = "电量",
                            offsetX = rearConfig.aodBatteryOffsetX,
                            offsetY = rearConfig.aodBatteryOffsetY,
                            scale = rearConfig.aodBatteryScale,
                            accent = BadgeGreen,
                            onOffsetX = { value -> persistRear { it.copy(aodBatteryOffsetX = value) } },
                            onOffsetY = { value -> persistRear { it.copy(aodBatteryOffsetY = value) } },
                            onScale = { value -> persistRear { it.copy(aodBatteryScale = value) } },
                        )
                        SettingsArrowPreference(
                            title = "重置简化息屏布局",
                            summary = "恢复各组件的默认位置和大小",
                            icon = MiuixIcons.Symbol.Reset.toImageVector(),
                            accent = BadgeGray,
                        ) {
                            persistRear {
                                it.copy(
                                    aodCoverOffsetX = 0f,
                                    aodCoverOffsetY = 0f,
                                    aodCoverScale = 1f,
                                    aodInfoOffsetX = 0f,
                                    aodInfoOffsetY = 0f,
                                    aodInfoScale = 1f,
                                    aodBatteryOffsetX = 0f,
                                    aodBatteryOffsetY = 0f,
                                    aodBatteryScale = 1f,
                                )
                            }
                        }
                    }
                }
            }

            if (autoSearchVisible) {
                pageItem(key = "auto_search") {
                    SettingsSection("歌词自动搜索") {
                        SettingsInfoRow(
                            title = "提示",
                            summary = "请关闭音乐 App 的车载歌词，避免歌词无法正常搜索加载。",
                            icon = MiuixIcons.Symbol.Search.toImageVector(),
                            accent = BadgeOrange,
                        )
                        SettingsSwitchPreference(
                            title = "仅对所选应用自动搜索",
                            summary = "关闭时自动搜索所有应用",
                            checked = moduleConfig.autoSearchOnlySelected,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_fact_check),
                            accent = BadgePurple,
                        ) { checked -> persistModule { it.copy(autoSearchOnlySelected = checked) } }
                        SettingsArrowPreference(
                            title = "自动搜索应用",
                            summary = autoSearchAppsSummary(moduleConfig),
                            icon = MiuixIcons.Symbol.AppSettings.toImageVector(),
                            accent = BadgeBlue,
                            onClick = onOpenAutoSearchApps,
                        )
                        OptionDropdownPreference(
                            title = "歌词来源",
                            options = RearLyricSource.entries,
                            selected = moduleConfig.lyricSource,
                            label = ::lyricSourceLabel,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_translate),
                            accent = BadgeIndigo,
                        ) { source -> persistModule { it.copy(lyricSource = source) } }
                        SettingsInfoRow(
                            title = "上次歌词搜索",
                            summary = lyricStatusSummary(hostStatus.lastLyric),
                            icon = MiuixIcons.Symbol.Search.toImageVector(),
                            accent = BadgeGreen,
                        )
                        SettingsArrowPreference(
                            title = "重新搜索当前歌词",
                            summary = "按当前来源重新匹配当前歌曲，跳过本地缓存",
                            icon = MiuixIcons.Symbol.Search.toImageVector(),
                            accent = BadgeOrange,
                        ) {
                            when {
                                !hostStatus.loaded -> Toast.makeText(
                                    context,
                                    "尚未检测到背屏服务加载，请先打开背屏音乐页",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                hostStatus.hostVersion != MODULE_VERSION -> Toast.makeText(
                                    context,
                                    "背屏服务仍运行旧版本，请重启背屏服务或手机后再试",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                else -> {
                                    persistModule { it.copy(lyricSearchRevision = it.lyricSearchRevision + 1L) }
                                    Toast.makeText(context, "已请求背屏服务重新搜索当前歌词", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            }

            if (serviceVisible) {
                pageItem(key = "diagnostics") {
                    SettingsSection("运行状态") {
                        SettingsInfoRow(
                            title = "手势接管",
                            summary = when {
                                !hostStatus.loaded -> "未检测到背屏服务"
                                hostStatus.gestureHookInstalled -> "已安装（控制页/歌词页手势优先）"
                                else -> "未安装（系统版本可能不兼容）"
                            },
                            icon = MiuixIcons.Symbol.Show.toImageVector(),
                            accent = if (hostStatus.gestureHookInstalled) BadgeGreen else BadgeOrange,
                        )
                        SettingsInfoRow(
                            title = "底部手势保护",
                            summary = when {
                                !hostStatus.loaded -> "未检测到背屏服务"
                                hostStatus.homeOverlayHookInstalled -> "已安装（歌词页底部上滑保护）"
                                else -> "未安装（系统版本可能不兼容）"
                            },
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                            accent = if (hostStatus.homeOverlayHookInstalled) BadgeGreen else BadgeOrange,
                        )
                        SettingsInfoRow(
                            title = "双击熄屏",
                            summary = when {
                                !hostStatus.loaded -> "未检测到背屏服务"
                                hostStatus.doubleTapSleepAvailable -> "系统背屏息屏接口可用"
                                else -> "不可用（无法调用背屏息屏接口）"
                            },
                            icon = MiuixIcons.Symbol.Sleep.toImageVector(),
                            accent = if (hostStatus.doubleTapSleepAvailable) BadgeGreen else BadgeOrange,
                        )
                        SettingsInfoRow(
                            title = "宿主联网",
                            summary = "已禁用；封面与歌词只在模块主进程联网获取",
                            icon = MiuixIcons.Symbol.Download.toImageVector(),
                            accent = BadgeBlue,
                        )
                    }
                }
                pageItem(key = "service") {
                    SettingsSection("背屏服务") {
                        SettingsArrowPreference(
                            title = "重启背屏应用",
                            summary = "通过 root 强制重启系统背屏服务（需要授权）",
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_restart),
                            accent = BadgeOrange,
                        ) { showRestartConfirm = true }
                    }
                }
            }

            if (aboutVisible) {
                pageItem(key = "about") {
                    SettingsSection("关于与更新") {
                        SettingsArrowPreference(
                            title = "AliveSrear 仓库",
                            summary = "本项目源码、更新与问题反馈（GitHub）",
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_code),
                            accent = BadgeGreen,
                        ) { openExternalUrl(context, ALIVESREAR_GITHUB) }
                        SettingsArrowPreference(
                            title = "初始引导",
                            summary = "重新查看环境检查和背屏预览使用提示",
                            icon = MiuixIcons.Symbol.Show.toImageVector(),
                            accent = BadgeBlue,
                            onClick = onOpenOobe,
                        )
                        SettingsArrowPreference(
                            title = "检查更新",
                            summary = updateSummary,
                            icon = MiuixIcons.Symbol.Update.toImageVector(),
                            accent = BadgeGreen,
                        ) {
                            val info = updateInfo
                            if (updateIsNewer && info != null) {
                                openExternalUrl(context, info.releaseUrl)
                            } else {
                                checkForUpdates(true)
                            }
                        }
                        SettingsArrowPreference(
                            title = "Aura Player",
                            summary = "背屏界面与视觉样式来源（AGPL-3.0-or-later）",
                            icon = MiuixIcons.Symbol.Music1.toImageVector(),
                            accent = BadgePink,
                        ) { openExternalUrl(context, AURAPLAYER_GITHUB) }
                        SettingsArrowPreference(
                            title = "AliveSmusic",
                            summary = "界面提取来源（AGPL-3.0-or-later）",
                            icon = MiuixIcons.Symbol.Music1.toImageVector(),
                            accent = BadgeBlue,
                        ) { openExternalUrl(context, ALIVESMUSIC_GITHUB) }
                        SettingsArrowPreference(
                            title = "REAREye",
                            summary = "音乐白名单定位参考（GPL-3.0）",
                            icon = MiuixIcons.Symbol.Show.toImageVector(),
                            accent = BadgeOrange,
                        ) { openExternalUrl(context, REAREYE_GITHUB) }
                        SettingsArrowPreference(
                            title = "Miuix",
                            summary = "界面组件库（Apache-2.0）",
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_code),
                            accent = BadgeBlue,
                        ) { openExternalUrl(context, MIUIX_GITHUB) }
                    }
                }
            }

            if (backupVisible) {
                pageItem(key = "backup") {
                    SettingsSection("备份与重置") {
                        SettingsArrowPreference(
                            title = "导出设置",
                            summary = "保存外观、歌词、边界和自动搜索设置为 JSON（不含字体文件与歌词缓存）",
                            icon = MiuixIcons.Symbol.Share.toImageVector(),
                            accent = BadgeBlue,
                        ) { exportPicker.launch("AliveSrear-settings-${System.currentTimeMillis()}.json") }
                        SettingsArrowPreference(
                            title = "导入设置",
                            summary = "从 AliveSrear 导出的 JSON 恢复设置（会先确认覆盖）",
                            icon = MiuixIcons.Symbol.Download.toImageVector(),
                            accent = BadgeGreen,
                        ) { importPicker.launch(arrayOf("*/*")) }
                        SettingsArrowPreference(
                            title = "恢复默认设置",
                            summary = "重置全部模块设置并清除已导入的歌词字体",
                            icon = MiuixIcons.Symbol.Reset.toImageVector(),
                            accent = BadgeRed,
                        ) { showResetConfirm = true }
                    }
                }
            }

            if (category == null && searching && !anySectionVisible) {
                pageItem(key = "search_empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 26.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = CardDefaults.defaultColors(color = settingsCardColor()),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                            Text(
                                text = "未找到相关设置",
                                style = MiuixTheme.textStyles.title3,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "换一个关键词试试，比如“歌词”“主题”或“字体”",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            if (category == null || category == SettingsCategory.SYSTEM) {
            pageItem(key = "brand_footer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.alives_rear_logo),
                        contentDescription = "AliveSrear",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp)),
                    )
                    Spacer(Modifier.width(11.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "AliveSrear",
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "版本 $MODULE_VERSION · 背屏界面来自 Aura Player",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Text(
                            text = "非官方模块 · 与 AliveSmusic / Aura Player 无隶属关系",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.78f),
                        )
                    }
                }
            }
            }
        }
        if (previewVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val back = categoryBackProgress.coerceIn(0f, 1f)
                        translationX = back * size.width * 0.08f
                        alpha = 1f - 0.18f * back
                    }
                    .onSizeChanged { previewHeaderHeightPx = maxOf(previewHeaderHeightPx, it.height) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .drawBackdrop(
                        backdrop = previewBackdrop,
                        shape = { RoundedCornerShape(24.dp) },
                        effects = {
                            vibrancy()
                            blur(4.dp.toPx())
                            lens(10.dp.toPx(), 24.dp.toPx(), depthEffect = true, chromaticAberration = true)
                        },
                        highlight = { Highlight.Default.copy(alpha = 0.65f) },
                        shadow = { Shadow.Default },
                    )
                    .zIndex(2f),
            ) {
                val collapse = collapseProgress.coerceIn(0f, 1f)
                val titleRowHeight = (56f - 28f * collapse).dp
                val titleFontSize = (32f - 17f * collapse).sp
                val titleLineHeight = (38f - 20f * collapse).sp
                val titleSlidePx = with(density) { 32.dp.roundToPx() }
                val searchVisibility = if (category == null) {
                    ((0.8f - collapse) / 0.3f).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(titleRowHeight)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    AnimatedContent(
                        targetState = pageTitle to (category != null),
                        transitionSpec = {
                            val direction = pageTransitionDirection
                            (slideInHorizontally(tween(252, easing = FastOutSlowInEasing)) { direction * titleSlidePx } +
                                fadeIn(tween(189))) togetherWith
                                (slideOutHorizontally(tween(252, easing = FastOutSlowInEasing)) { -direction * titleSlidePx } +
                                    fadeOut(tween(189)))
                        },
                        label = "previewTitleTransition",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 4.dp,
                                end = if (category == null && searchVisibility > 0.05f) 48.dp else 4.dp,
                            )
                            .graphicsLayer {
                                val blurPx = titleBlurDp.dp.toPx()
                                renderEffect = if (blurPx > 0.1f) {
                                    BlurEffect(blurPx, blurPx, TileMode.Decal)
                                } else {
                                    null
                                }
                            },
                    ) { (title, showBack) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showBack) {
                                BackButton { changeCategory(null) }
                            }
                            Text(
                                text = title,
                                fontSize = titleFontSize,
                                lineHeight = titleLineHeight,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = if (showBack) 0.dp else 4.dp),
                            )
                        }
                    }
                    if (category == null) {
                        IconButton(
                            onClick = { searchExpanded = true },
                            enabled = searchVisibility > 0.05f,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(48.dp)
                                .graphicsLayer {
                                    alpha = searchVisibility
                                    scaleX = 0.7f + 0.3f * searchVisibility
                                    scaleY = 0.7f + 0.3f * searchVisibility
                                },
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                                contentDescription = "搜索设置",
                                modifier = Modifier.size(22.dp),
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
                RearPreviewPanel(
                    config = rearConfig,
                    onTransformChange = { offsetX, offsetY, scaleX, scaleY ->
                        persistRear {
                            it.copy(
                                uiOffsetX = offsetX,
                                uiOffsetY = offsetY,
                                uiWidthScale = scaleX,
                                uiHeightScale = scaleY,
                            )
                        }
                    },
                    showPreviewSurface = true,
                    showBoundaryControls = false,
                    editBoundary = moduleConfig.previewEditBoundary,
                    onAodDrag = { component, dx, dy ->
                        persistRear { cfg -> cfg.withAodDrag(component, dx, dy) }
                    },
                )
            }
        }
        }
    }

    if (showRestartConfirm) {
        RestartConfirmDialog(
            onDismiss = { showRestartConfirm = false },
            onConfirm = {
                showRestartConfirm = false
                Toast.makeText(context, "正在请求 root 权限并重启背屏…", Toast.LENGTH_SHORT).show()
                importScope.launch {
                    val ok = restartBackScreenWithRoot()
                    Toast.makeText(
                        context,
                        if (ok) "背屏应用已重启" else "Root 重启失败，请确认已授权 root",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
    }
    if (showLyricOptions) {
        LyricOptionsDialog(
            showTranslation = rearConfig.showTranslation,
            showPronunciation = rearConfig.showPronunciation,
            onTranslationChange = { checked -> persistRear { it.copy(showTranslation = checked) } },
            onPronunciationChange = { checked -> persistRear { it.copy(showPronunciation = checked) } },
            onDismiss = { showLyricOptions = false },
        )
    }
    pendingImport?.let { backup ->
        ImportSettingsDialog(
            backup = backup,
            onDismiss = { pendingImport = null },
            onConfirm = {
                pendingImport = null
                rearSettings.update { current ->
                    backup.rearConfig.copy(
                        lyricFontName = current.lyricFontName,
                        lyricFontRevision = current.lyricFontRevision,
                    )
                }
                moduleSettings.update { current ->
                    backup.moduleConfig.copy(lyricSearchRevision = current.lyricSearchRevision + 1L)
                }
                notifySettingsChanged(context)
                Toast.makeText(context, "设置已导入", Toast.LENGTH_SHORT).show()
            },
        )
    }
    if (showResetConfirm) {
        ResetSettingsDialog(
            onDismiss = { showResetConfirm = false },
            onConfirm = {
                showResetConfirm = false
                rearSettings.update { RearScreenConfig() }
                moduleSettings.update { RearModuleConfig() }
                runCatching { File(context.filesDir, "lyrics_font").delete() }
                notifySettingsChanged(context)
                Toast.makeText(context, "已恢复默认设置", Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun RearPreviewPanel(
    config: RearScreenConfig,
    onTransformChange: (Float, Float, Float, Float) -> Unit,
    showPreviewSurface: Boolean = true,
    showBoundaryControls: Boolean = true,
    editBoundary: Boolean = true,
    onAodDrag: ((RearAodComponent, Float, Float) -> Unit)? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var mode by remember { mutableStateOf(RearUiPreviewMode.CONTROL) }
    val latestConfig = rememberUpdatedState(config)
    val latestTransform = rememberUpdatedState(onTransformChange)
    val previewSize = remember { mutableStateOf(IntSize.Zero) }
    val metrics = remember(context) { RearPreviewMetricsResolver.resolve(context) }
    val boundary = remember(metrics) { metrics.boundary() }
    val activityLifecycle = (context as? ComponentActivity)?.lifecycle
    var previewActive by remember(activityLifecycle) {
        mutableStateOf(activityLifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true)
    }
    DisposableEffect(activityLifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            previewActive = activityLifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true
        }
        activityLifecycle?.addObserver(observer)
        previewActive = activityLifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true
        onDispose { activityLifecycle?.removeObserver(observer) }
    }
    val frame = remember(
        boundary,
        config.uiWidthScale,
        config.uiHeightScale,
        config.uiOffsetX,
        config.uiOffsetY,
        previewSize.value,
    ) {
        boundary.viewportRectPx(config, previewSize.value)
    }
    val latestFrame = rememberUpdatedState(frame)
    val fitMaxWidthScale = boundary.fitMaxWidthScale()
    val fitMaxHeightScale = boundary.fitMaxHeightScale()
    LaunchedEffect(
        config.uiWidthScale,
        config.uiHeightScale,
        config.uiOffsetX,
        config.uiOffsetY,
        fitMaxWidthScale,
        fitMaxHeightScale,
    ) {
        val clamped = config.clampedToScreen(boundary)
        if (clamped != config) {
            onTransformChange(
                clamped.uiOffsetX,
                clamped.uiOffsetY,
                clamped.uiWidthScale,
                clamped.uiHeightScale,
            )
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showPreviewSurface) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(20.dp))
                .onSizeChanged { previewSize.value = it },
        ) {
            if (previewActive) {
                RearUiPreview(
                    config = config,
                    mode = mode,
                    modifier = Modifier.fillMaxWidth(),
                    onModeChange = { mode = it },
                    onAodDrag = onAodDrag,
                )
            } else {
                // Leaving the Activity stops the preview's sample playback and all its animation
                // loops; only a plain black frame stays in the background.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(metrics.aspectRatio)
                        .background(Color.Black),
                )
            }
            if (frame != null && editBoundary && mode != RearUiPreviewMode.AOD) {
                CropFrameOverlay(frame = frame, modifier = Modifier.matchParentSize())
                // Crop-style editor: drag inside to move, drag an edge or corner handle to resize.
                // It deliberately consumes touches so the sample player's buttons never act.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .pointerInput(Unit) {
                            val hitRadius = 18.dp.toPx()
                            var editMode = CropEditMode.NONE
                            var startConfig: RearScreenConfig? = null
                            var dragTotal = Offset.Zero
                            detectDragGestures(
                                onDragStart = { start ->
                                    val f = latestFrame.value
                                    startConfig = latestConfig.value.clampedToScreen(boundary)
                                    dragTotal = Offset.Zero
                                    editMode = if (f == null) {
                                        CropEditMode.NONE
                                    } else {
                                        cropModeAt(start, f, hitRadius)
                                    }
                                },
                                onDrag = { _, dragAmount ->
                                    val startCfg = startConfig ?: return@detectDragGestures
                                    if (editMode == CropEditMode.NONE) return@detectDragGestures
                                    dragTotal += dragAmount
                                    val size = previewSize.value
                                    if (size.width <= 0 || size.height <= 0) {
                                        return@detectDragGestures
                                    }
                                    val scaleX = boundary.metrics.widthPx.toFloat() / size.width
                                    val scaleY = boundary.metrics.heightPx.toFloat() / size.height
                                    val dx = dragTotal.x * scaleX
                                    val dy = dragTotal.y * scaleY

                                    val minWidth = boundary.availableWidthPx * REAR_UI_SCALE_MIN
                                    val maxWidth = boundary.availableWidthPx * boundary.fitMaxWidthScale()
                                    val minHeight = boundary.availableHeightPx * REAR_UI_SCALE_MIN
                                    val maxHeight = boundary.availableHeightPx * boundary.fitMaxHeightScale()
                                    val startWidth = boundary.availableWidthPx *
                                        startCfg.uiWidthScale.coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
                                    val startHeight = boundary.availableHeightPx *
                                        startCfg.uiHeightScale.coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
                                    val startLeft = boundary.safeLeftPx +
                                        (boundary.availableWidthPx - startWidth) / 2f +
                                        boundary.metrics.widthPx *
                                        startCfg.uiOffsetX.coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)
                                    val startTop = boundary.safeTopPx +
                                        (boundary.availableHeightPx - startHeight) / 2f +
                                        boundary.metrics.heightPx *
                                        startCfg.uiOffsetY.coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)

                                    var newWidth = startWidth
                                    var newHeight = startHeight
                                    var newLeft = startLeft
                                    var newTop = startTop
                                    when (editMode) {
                                        CropEditMode.MOVE -> {
                                            newLeft = startLeft + dx
                                            newTop = startTop + dy
                                        }
                                        CropEditMode.LEFT -> {
                                            newWidth = (startWidth - dx).coerceIn(minWidth, maxWidth)
                                            newLeft = startLeft + (startWidth - newWidth)
                                        }
                                        CropEditMode.RIGHT -> {
                                            newWidth = (startWidth + dx).coerceIn(minWidth, maxWidth)
                                        }
                                        CropEditMode.TOP -> {
                                            newHeight = (startHeight - dy).coerceIn(minHeight, maxHeight)
                                            newTop = startTop + (startHeight - newHeight)
                                        }
                                        CropEditMode.BOTTOM -> {
                                            newHeight = (startHeight + dy).coerceIn(minHeight, maxHeight)
                                        }
                                        CropEditMode.TOP_LEFT -> {
                                            newWidth = (startWidth - dx).coerceIn(minWidth, maxWidth)
                                            newLeft = startLeft + (startWidth - newWidth)
                                            newHeight = (startHeight - dy).coerceIn(minHeight, maxHeight)
                                            newTop = startTop + (startHeight - newHeight)
                                        }
                                        CropEditMode.TOP_RIGHT -> {
                                            newWidth = (startWidth + dx).coerceIn(minWidth, maxWidth)
                                            newHeight = (startHeight - dy).coerceIn(minHeight, maxHeight)
                                            newTop = startTop + (startHeight - newHeight)
                                        }
                                        CropEditMode.BOTTOM_LEFT -> {
                                            newWidth = (startWidth - dx).coerceIn(minWidth, maxWidth)
                                            newLeft = startLeft + (startWidth - newWidth)
                                            newHeight = (startHeight + dy).coerceIn(minHeight, maxHeight)
                                        }
                                        CropEditMode.BOTTOM_RIGHT -> {
                                            newWidth = (startWidth + dx).coerceIn(minWidth, maxWidth)
                                            newHeight = (startHeight + dy).coerceIn(minHeight, maxHeight)
                                        }
                                        CropEditMode.NONE -> return@detectDragGestures
                                    }
                                    newLeft = newLeft.coerceIn(
                                        0f,
                                        (boundary.metrics.widthPx - newWidth).coerceAtLeast(0f),
                                    )
                                    newTop = newTop.coerceIn(
                                        0f,
                                        (boundary.metrics.heightPx - newHeight).coerceAtLeast(0f),
                                    )
                                    val nextWidthScale = snapUiScale(newWidth / boundary.availableWidthPx)
                                    val nextHeightScale = snapUiScale(newHeight / boundary.availableHeightPx)
                                    val nextOffsetX = ((newLeft - boundary.safeLeftPx -
                                        (boundary.availableWidthPx - newWidth) / 2f) /
                                        boundary.metrics.widthPx)
                                        .coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)
                                        .let(::snapUiOffset)
                                    val nextOffsetY = ((newTop - boundary.safeTopPx -
                                        (boundary.availableHeightPx - newHeight) / 2f) /
                                        boundary.metrics.heightPx)
                                        .coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)
                                        .let(::snapUiOffset)
                                    if (nextOffsetX != startCfg.uiOffsetX ||
                                        nextOffsetY != startCfg.uiOffsetY ||
                                        nextWidthScale != startCfg.uiWidthScale ||
                                        nextHeightScale != startCfg.uiHeightScale
                                    ) {
                                        latestTransform.value(
                                            nextOffsetX,
                                            nextOffsetY,
                                            nextWidthScale,
                                            nextHeightScale,
                                        )
                                    }
                                },
                                onDragEnd = { editMode = CropEditMode.NONE },
                                onDragCancel = { editMode = CropEditMode.NONE },
                            )
                        },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PreviewModeChip("控制", mode == RearUiPreviewMode.CONTROL) {
                mode = RearUiPreviewMode.CONTROL
            }
            PreviewModeChip("歌词", mode == RearUiPreviewMode.LYRICS) {
                mode = RearUiPreviewMode.LYRICS
            }
            PreviewModeChip("息屏", mode == RearUiPreviewMode.AOD) {
                mode = RearUiPreviewMode.AOD
            }
        }
        Spacer(Modifier.height(12.dp))
        }
        if (showBoundaryControls) {
        Text(
            text = "拖动框内移动；拖动边框或四角调整宽高（内容会自适应重排）；也可以用下方滑杆精调。半透明黑色区域是摄像头遮挡区。",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        )

        ZeroTickSliderPreference(
            value = config.uiWidthScale * 100f,
            onValueChange = { raw ->
                val next = (raw.roundToInt() / 100f)
                    .coerceIn(REAR_UI_SCALE_MIN, fitMaxWidthScale)
                if (next != config.uiWidthScale) {
                    val clamped = config.copy(uiWidthScale = next).clampedToScreen(boundary)
                    onTransformChange(
                        clamped.uiOffsetX,
                        clamped.uiOffsetY,
                        clamped.uiWidthScale,
                        clamped.uiHeightScale,
                    )
                }
            },
            onValueChangeFinished = {},
            title = "界面宽度",
            summary = "宽度比例，50%–${(fitMaxWidthScale * 100f).roundToInt()}%，内容自适应重排",
            valueText = "${(config.uiWidthScale * 100f).roundToInt()}%",
            valueRange = (REAR_UI_SCALE_MIN * 100f)..(fitMaxWidthScale * 100f),
            centerValue = 100f,
            startAction = {
                SettingsIconBadge(
                    ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                    BadgeBlue,
                )
            },
            insideMargin = PreferencePadding,
        )
        ZeroTickSliderPreference(
            value = config.uiHeightScale * 100f,
            onValueChange = { raw ->
                val next = (raw.roundToInt() / 100f)
                    .coerceIn(REAR_UI_SCALE_MIN, fitMaxHeightScale)
                if (next != config.uiHeightScale) {
                    val clamped = config.copy(uiHeightScale = next).clampedToScreen(boundary)
                    onTransformChange(
                        clamped.uiOffsetX,
                        clamped.uiOffsetY,
                        clamped.uiWidthScale,
                        clamped.uiHeightScale,
                    )
                }
            },
            onValueChangeFinished = {},
            title = "界面高度",
            summary = "高度比例，50%–${(fitMaxHeightScale * 100f).roundToInt()}%，内容自适应重排",
            valueText = "${(config.uiHeightScale * 100f).roundToInt()}%",
            valueRange = (REAR_UI_SCALE_MIN * 100f)..(fitMaxHeightScale * 100f),
            centerValue = 100f,
            startAction = {
                SettingsIconBadge(
                    ImageVector.vectorResource(R.drawable.ic_rear_line_spacing),
                    BadgeGreen,
                )
            },
            insideMargin = PreferencePadding,
        )
        ZeroTickSliderPreference(
            value = config.uiOffsetX * 100f,
            onValueChange = { raw ->
                val previous = config.uiOffsetX
                val next = (raw.roundToInt() / 100f)
                    .coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)
                if (next != config.uiOffsetX) {
                    val clamped = config.copy(uiOffsetX = next).clampedToScreen(boundary)
                    val settled = clamped.uiOffsetX
                    if (settled != config.uiOffsetX) {
                        if (settled == 0f && previous != 0f) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        onTransformChange(
                            settled,
                            clamped.uiOffsetY,
                            clamped.uiWidthScale,
                            clamped.uiHeightScale,
                        )
                    }
                }
            },
            onValueChangeFinished = {},
            title = "水平位置",
            summary = "正值向右、负值向左（±75% 屏宽）",
            valueText = uiOffsetPercentLabel(config.uiOffsetX),
            valueRange = (-REAR_UI_OFFSET_LIMIT * 100f)..(REAR_UI_OFFSET_LIMIT * 100f),
            centerValue = 0f,
            startAction = {
                SettingsIconBadge(
                    ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                    BadgeGreen,
                )
            },
            insideMargin = PreferencePadding,
        )
        ZeroTickSliderPreference(
            value = config.uiOffsetY * 100f,
            onValueChange = { raw ->
                val previous = config.uiOffsetY
                val next = (raw.roundToInt() / 100f)
                    .coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)
                if (next != config.uiOffsetY) {
                    val clamped = config.copy(uiOffsetY = next).clampedToScreen(boundary)
                    val settled = clamped.uiOffsetY
                    if (settled != config.uiOffsetY) {
                        if (settled == 0f && previous != 0f) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        onTransformChange(
                            clamped.uiOffsetX,
                            settled,
                            clamped.uiWidthScale,
                            clamped.uiHeightScale,
                        )
                    }
                }
            },
            onValueChangeFinished = {},
            title = "垂直位置",
            summary = "正值向下、负值向上（±75% 屏高）",
            valueText = uiOffsetPercentLabel(config.uiOffsetY),
            valueRange = (-REAR_UI_OFFSET_LIMIT * 100f)..(REAR_UI_OFFSET_LIMIT * 100f),
            centerValue = 0f,
            startAction = {
                SettingsIconBadge(
                    ImageVector.vectorResource(R.drawable.ic_rear_line_spacing),
                    BadgePurple,
                )
            },
            insideMargin = PreferencePadding,
        )
        SettingsArrowPreference(
            title = "重置界面位置",
            summary = "恢复居中与 100% 缩放",
            icon = MiuixIcons.Symbol.Reset.toImageVector(),
            accent = BadgeGray,
        ) {
            onTransformChange(0f, 0f, 1f, 1f)
        }
        }
    }
}

private enum class CropEditMode {
    NONE,
    MOVE,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
}

private fun cropModeAt(pos: Offset, frame: Rect, hitRadius: Float): CropEditMode {
    val nearLeft = abs(pos.x - frame.left) <= hitRadius
    val nearRight = abs(pos.x - frame.right) <= hitRadius
    val nearTop = abs(pos.y - frame.top) <= hitRadius
    val nearBottom = abs(pos.y - frame.bottom) <= hitRadius
    val inBandX = pos.x in (frame.left - hitRadius)..(frame.right + hitRadius)
    val inBandY = pos.y in (frame.top - hitRadius)..(frame.bottom + hitRadius)
    if (!inBandX || !inBandY) return CropEditMode.NONE
    return when {
        nearLeft && nearTop -> CropEditMode.TOP_LEFT
        nearRight && nearTop -> CropEditMode.TOP_RIGHT
        nearLeft && nearBottom -> CropEditMode.BOTTOM_LEFT
        nearRight && nearBottom -> CropEditMode.BOTTOM_RIGHT
        nearLeft -> CropEditMode.LEFT
        nearRight -> CropEditMode.RIGHT
        nearTop -> CropEditMode.TOP
        nearBottom -> CropEditMode.BOTTOM
        pos.x in frame.left..frame.right && pos.y in frame.top..frame.bottom -> CropEditMode.MOVE
        else -> CropEditMode.NONE
    }
}

@Composable
private fun CropFrameOverlay(frame: Rect, modifier: Modifier = Modifier) {
    val accent = MiuixTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val stroke = 1.5.dp.toPx()
        // Dark under-stroke keeps the white boundary readable on bright artwork.
        drawRect(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = frame.topLeft,
            size = frame.size,
            style = Stroke(stroke * 3f),
        )
        drawRect(
            color = Color.White,
            topLeft = frame.topLeft,
            size = frame.size,
            style = Stroke(stroke),
        )
        val radius = 6.dp.toPx()
        listOf(frame.topLeft, frame.topRight, frame.bottomLeft, frame.bottomRight).forEach { center ->
            drawCircle(color = Color.White, radius = radius, center = center)
            drawCircle(color = accent, radius = radius, center = center, style = Stroke(stroke))
        }
        val bar = 16.dp.toPx()
        val thickness = 4.dp.toPx()
        drawRect(
            color = Color.White,
            topLeft = Offset(frame.center.x - bar / 2f, frame.top - thickness / 2f),
            size = Size(bar, thickness),
        )
        drawRect(
            color = Color.White,
            topLeft = Offset(frame.center.x - bar / 2f, frame.bottom - thickness / 2f),
            size = Size(bar, thickness),
        )
        drawRect(
            color = Color.White,
            topLeft = Offset(frame.left - thickness / 2f, frame.center.y - bar / 2f),
            size = Size(thickness, bar),
        )
        drawRect(
            color = Color.White,
            topLeft = Offset(frame.right - thickness / 2f, frame.center.y - bar / 2f),
            size = Size(thickness, bar),
        )
    }
}

