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
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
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
import top.yukonga.miuix.kmp.preference.SliderPreference as MiuixSliderPreference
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

private enum class SettingsCategory(val title: String, val summary: String) {
    APPEARANCE("外观与布局", "界面主题、颜色模式、位置宽高与电量显示"),
    LYRICS("歌词", "歌词字号、行距、主题、时机与模糊"),
    PLAYBACK("播放与交互", "音量控件与左右滑动切歌"),
    PERFORMANCE("息屏与性能", "息屏显示、帧率限制与帧率信息"),
    AOD_LAYOUT("简化息屏", "自定义简化息屏的封面、歌名和电量位置与大小"),
    SEARCH("歌词搜索与缓存", "自动搜索范围、歌词来源、缓存与重新搜索"),
    SYSTEM("系统与关于", "重启背屏服务、备份重置、更新与项目信息"),
}

private val PreferencePadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
private val FrameRateCapOptions = listOf(0, 1, 5, 10, 15, 24, 30, 45, 60, 90, 120)
private const val MODULE_VERSION = "0.3.0"
private const val LYRIC_OFFSET_STEP_MS = 50

// The same saturated badge palette as AliveSmusic's main settings page.
private val BadgePurple = Color(0xFF7464FC)
private val BadgeBlue = Color(0xFF3480FC)
private val BadgeGreen = Color(0xFF1CCC38)
private val BadgeRed = Color(0xFFFC3430)
private val BadgeYellow = Color(0xFFFCB810)
private val BadgeOrange = Color(0xFFFF9500)
private val BadgePink = Color(0xFFFF375F)
private val BadgeIndigo = Color(0xFF5E5CE6)
private val BadgeGray = Color(0xFF8C9CAC)

private const val AURAPLAYER_GITHUB = "https://github.com/ColdP/AuraPlayer"
private const val ALIVESMUSIC_GITHUB = "https://github.com/1989930042-pixel/AliveSmusic"
private const val MIUIX_GITHUB = "https://github.com/compose-miuix-ui/miuix"
private const val REAREYE_GITHUB = "https://github.com/killerprojecte/REAREye"

private val PreviewGlassBandHeight = 40.dp
private val PreviewGlassBlur = 20.dp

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
    val oobePrefs = remember { context.getSharedPreferences("rear_oobe", Context.MODE_PRIVATE) }
    var oobeCompleted by remember { mutableStateOf(oobePrefs.getBoolean("completed", false)) }
    var page by remember { mutableStateOf(if (oobeCompleted) SettingsPage.MAIN else SettingsPage.OOBE) }
    fun completeOobe() {
        oobePrefs.edit().putBoolean("completed", true).apply()
        oobeCompleted = true
        page = SettingsPage.MAIN
    }

    BackHandler(enabled = page != SettingsPage.MAIN) {
        if (page == SettingsPage.AUTO_SEARCH_APPS || page == SettingsPage.BLACKLIST_APPS) {
            notifySettingsChanged(context)
        }
        page = SettingsPage.MAIN
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }

    MiuixTheme(colors = if (dark) darkColorScheme() else lightColorScheme()) {
        when (page) {
            SettingsPage.OOBE -> OobePage(
                context = context,
                rearConfig = rearConfig,
                dark = dark,
                onFinish = { completeOobe() },
                onSkip = { completeOobe() },
            )

            SettingsPage.MAIN -> MainSettingsPage(
                context = context,
                rearSettings = rearSettings,
                moduleSettings = moduleSettings,
                rearConfig = rearConfig,
                moduleConfig = moduleConfig,
                dark = dark,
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

private enum class OobeCheckStatus { LOADING, PASS, WARN, FAIL }

private data class OobeCheckState(
    val status: OobeCheckStatus,
    val detail: String,
)

@Composable
private fun OobePage(
    context: Context,
    rearConfig: RearScreenConfig,
    dark: Boolean,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
) {
    val background = settingsBackground(dark)
    var step by remember { mutableIntStateOf(0) }
    var previousStep by remember { mutableStateOf<Int?>(null) }
    var slideDirection by remember { mutableIntStateOf(1) }
    var stepProgressValue by remember { mutableFloatStateOf(1f) }
    val totalSteps = 4
    fun goToStep(target: Int) {
        if (target == step) return
        slideDirection = if (target > step) 1 else -1
        stepProgressValue = 0f
        previousStep = step
        step = target
    }
    LaunchedEffect(step) {
        if (previousStep != null) {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(380, easing = FastOutSlowInEasing),
            ) { value, _ ->
                stepProgressValue = value
            }
            previousStep = null
            stepProgressValue = 1f
        }
    }
    val statusStore = remember(context) { RearHostStatusStore(context) }
    var hostStatus by remember { mutableStateOf(statusStore.snapshot()) }
    DisposableEffect(statusStore) {
        val dispose = statusStore.observe { hostStatus = statusStore.snapshot() }
        hostStatus = statusStore.snapshot()
        onDispose { dispose() }
    }
    var checkTick by remember { mutableIntStateOf(0) }
    val appListCheck by produceState(
        initialValue = OobeCheckState(OobeCheckStatus.LOADING, "正在检测应用列表…"),
        context,
        checkTick,
    ) {
        val count = withContext(Dispatchers.IO) {
            runCatching { loadApps(context).size }.getOrNull()
        }
        value = when {
            count == null ->
                OobeCheckState(OobeCheckStatus.FAIL, "无法读取应用列表，自动搜索白名单将不可用")
            count > 0 ->
                OobeCheckState(OobeCheckStatus.PASS, "应用列表可用（已读取 $count 个应用）")
            else ->
                OobeCheckState(OobeCheckStatus.WARN, "没有读取到可列出的应用")
        }
    }
    val rootCheck by produceState(
        initialValue = OobeCheckState(OobeCheckStatus.LOADING, "正在检测 Root 权限…"),
        context,
        checkTick,
    ) {
        value = if (checkRootAccess()) {
            OobeCheckState(OobeCheckStatus.PASS, "已授权（用于重启系统背屏服务）")
        } else {
            OobeCheckState(OobeCheckStatus.WARN, "未授权；不影响背屏显示，只影响一键重启背屏服务")
        }
    }
    val hostCurrent = hostStatus.loaded && hostStatus.hostVersion == MODULE_VERSION
    val hostCheck = when {
        hostCurrent ->
            OobeCheckState(OobeCheckStatus.PASS, "已注入背屏服务 v${hostStatus.hostVersion}")
        hostStatus.loaded ->
            OobeCheckState(
                OobeCheckStatus.WARN,
                "背屏服务仍运行旧版本 ${hostStatus.hostVersion.ifBlank { "?" }}，请重启背屏服务",
            )
        else ->
            OobeCheckState(OobeCheckStatus.FAIL, "未检测到 hook 加载")
    }
    var restarting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val onRecheck: () -> Unit = {
        hostStatus = statusStore.snapshot()
        checkTick++
    }
    val onRestart: () -> Unit = {
        restarting = true
        scope.launch {
            val ok = restartBackScreenWithRoot()
            restarting = false
            Toast.makeText(
                context,
                if (ok) "已重启背屏服务" else "Root 重启失败，请手动重启背屏服务或手机",
                Toast.LENGTH_SHORT,
            ).show()
            hostStatus = statusStore.snapshot()
        }
        Unit
    }

    val accent = MiuixTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.12f),
                        background.copy(alpha = 0f),
                        background,
                        background,
                    ),
                    startY = 0f,
                    endY = 900f,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "AliveSrear",
                    style = MiuixTheme.textStyles.title2,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.weight(1f))
                if (step < totalSteps - 1) {
                    Text(
                        text = "跳过",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f))
                            .clickable(onClick = onSkip)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                previousStep?.let { oldStep ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val p = stepProgressValue
                                alpha = (1f - p).coerceIn(0f, 1f)
                                translationX = -slideDirection * size.width * 0.18f * p
                                val blurPx = 10.dp.toPx() * p
                                renderEffect = if (blurPx > 0.1f) {
                                    BlurEffect(blurPx, blurPx, TileMode.Decal)
                                } else {
                                    null
                                }
                            },
                    ) {
                        OobeStepContent(
                            step = oldStep,
                            hostCheck = hostCheck,
                            appListCheck = appListCheck,
                            rootCheck = rootCheck,
                            rootGranted = rootCheck.status == OobeCheckStatus.PASS,
                            hostCurrent = hostCurrent,
                            restarting = restarting,
                            rearConfig = rearConfig,
                            onRecheck = onRecheck,
                            onRestart = onRestart,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val p = stepProgressValue
                            val animating = previousStep != null
                            alpha = if (animating) p.coerceIn(0f, 1f) else 1f
                            translationX = if (animating) {
                                slideDirection * size.width * 0.18f * (1f - p)
                            } else {
                                0f
                            }
                            val blurPx = if (animating) 10.dp.toPx() * (1f - p) else 0f
                            renderEffect = if (blurPx > 0.1f) {
                                BlurEffect(blurPx, blurPx, TileMode.Decal)
                            } else {
                                null
                            }
                        },
                ) {
                    OobeStepContent(
                        step = step,
                        hostCheck = hostCheck,
                        appListCheck = appListCheck,
                        rootCheck = rootCheck,
                        rootGranted = rootCheck.status == OobeCheckStatus.PASS,
                        hostCurrent = hostCurrent,
                        restarting = restarting,
                        rearConfig = rearConfig,
                        onRecheck = onRecheck,
                        onRestart = onRestart,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(totalSteps) { index ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = if (index == step) 22.dp else 6.dp, height = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (index == step) {
                                    MiuixTheme.colorScheme.primary
                                } else {
                                    MiuixTheme.colorScheme.onBackground.copy(alpha = 0.18f)
                                },
                            ),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (step > 0) {
                    Button(
                        onClick = { goToStep(step - 1) },
                        modifier = Modifier.weight(1f),
                        cornerRadius = 22.dp,
                    ) {
                        Text("上一步")
                    }
                }
                Button(
                    onClick = {
                        if (step == totalSteps - 1) onFinish() else goToStep(step + 1)
                    },
                    modifier = Modifier.weight(1f),
                    cornerRadius = 22.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(if (step == totalSteps - 1) "进入设置" else "下一步")
                }
            }
        }
    }
}

@Composable
private fun OobeStepContent(
    step: Int,
    hostCheck: OobeCheckState,
    appListCheck: OobeCheckState,
    rootCheck: OobeCheckState,
    rootGranted: Boolean,
    hostCurrent: Boolean,
    restarting: Boolean,
    rearConfig: RearScreenConfig,
    onRecheck: () -> Unit,
    onRestart: () -> Unit,
) {
    when (step) {
        0 -> OobeWelcomeStep()
        1 -> OobeCheckStep(
            hostCheck = hostCheck,
            appListCheck = appListCheck,
            rootCheck = rootCheck,
            rootGranted = rootGranted,
            hostCurrent = hostCurrent,
            restarting = restarting,
            onRecheck = onRecheck,
            onRestart = onRestart,
        )
        2 -> OobePreviewStep(rearConfig)
        else -> OobeDoneStep(hostCheck)
    }
}

@Composable
private fun OobeWelcomeStep() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(108.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            BadgePurple.copy(alpha = 0.24f),
                            BadgeBlue.copy(alpha = 0.16f),
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.alives_rear_logo),
                contentDescription = "AliveSrear",
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(22.dp)),
            )
        }
        Text(
            text = "欢迎使用 AliveSrear",
            style = MiuixTheme.textStyles.title2,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground,
        )
        Text(
            text = "把好看的背屏界面，带到系统音乐页。",
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        SettingsCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "开始之前会检查",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onBackground,
                )
                Text(
                    text = "· LSPosed 是否已把 AliveSrear 注入背屏服务\n" +
                        "· 应用列表查询是否正常\n" +
                        "· Root 权限（可选，仅用于重启背屏服务）",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun OobeCheckRow(
    title: String,
    summary: String,
    state: OobeCheckState,
    icon: ImageVector,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
            Text(
                text = state.detail,
                style = MiuixTheme.textStyles.footnote1,
                color = when (state.status) {
                    OobeCheckStatus.PASS -> BadgeGreen
                    OobeCheckStatus.WARN -> BadgeOrange
                    OobeCheckStatus.FAIL -> BadgeRed
                    OobeCheckStatus.LOADING -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
            )
        }
    }
}

@Composable
private fun OobeCheckStep(
    hostCheck: OobeCheckState,
    appListCheck: OobeCheckState,
    rootCheck: OobeCheckState,
    rootGranted: Boolean,
    hostCurrent: Boolean,
    restarting: Boolean,
    onRecheck: () -> Unit,
    onRestart: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "环境检查",
            style = MiuixTheme.textStyles.title2,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground,
        )
        SettingsCard {
            Column(modifier = Modifier.fillMaxWidth()) {
                OobeCheckRow(
                    title = "LSPosed 注入",
                    summary = "AliveSrear 是否运行在背屏服务进程",
                    state = hostCheck,
                    icon = MiuixIcons.Symbol.Show.toImageVector(),
                    accent = BadgeBlue,
                )
                OobeCheckRow(
                    title = "应用列表",
                    summary = "用于「歌词自动搜索」的应用白名单",
                    state = appListCheck,
                    icon = MiuixIcons.Symbol.AppSettings.toImageVector(),
                    accent = BadgeGreen,
                )
                OobeCheckRow(
                    title = "Root 权限（可选）",
                    summary = "仅「重启背屏服务」需要",
                    state = rootCheck,
                    icon = MiuixIcons.Symbol.Reset.toImageVector(),
                    accent = BadgeOrange,
                )
            }
        }
        if (!hostCurrent) {
            Text(
                text = "请在 LSPosed 中启用 AliveSrear，作用域只勾选 com.xiaomi.subscreencenter，" +
                    "然后重启背屏服务或手机后重试。",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onRecheck,
                cornerRadius = 16.dp,
            ) {
                Text("重新检测")
            }
            if (!hostCurrent && rootGranted) {
                Button(
                    onClick = onRestart,
                    enabled = !restarting,
                    cornerRadius = 16.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(if (restarting) "正在重启…" else "重启背屏服务")
                }
            }
        }
    }
}

@Composable
private fun OobePreviewStep(rearConfig: RearScreenConfig) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "背屏预览",
            style = MiuixTheme.textStyles.title2,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground,
        )
        Text(
            text = "点击专辑图，即可在控制界面和歌词界面之间切换",
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
        SettingsCard {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                RearUiPreview(
                    config = rearConfig,
                    mode = RearUiPreviewMode.CONTROL,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Text(
            text = "关闭设置页的「在预览中编辑界面」开关后，预览里的播放、进度、音量等控件也可以直接操作。",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun OobeDoneStep(hostCheck: OobeCheckState) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "一切准备就绪",
            style = MiuixTheme.textStyles.title2,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground,
        )
        Text(
            text = hostCheck.detail,
            style = MiuixTheme.textStyles.body2,
            color = when (hostCheck.status) {
                OobeCheckStatus.PASS -> BadgeGreen
                OobeCheckStatus.WARN -> BadgeOrange
                OobeCheckStatus.FAIL -> BadgeRed
                OobeCheckStatus.LOADING -> MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
            textAlign = TextAlign.Center,
        )
        if (hostCheck.status != OobeCheckStatus.PASS) {
            Text(
                text = "当前 LSPosed 注入还未就绪，你仍可以先进入设置；设置页顶部也会继续显示模块加载状态。",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }
        SettingsCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "如果背屏音乐页没有显示 AliveSrear",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onBackground,
                )
                Text(
                    text = "请确认系统背屏设置中的「音乐服务」已开启。如果你正在使用 QQ 音乐、网易云音乐等主流播放器之外的播放器，" +
                        "则需要使用支持修改白名单的模块，把自己的播放器加入白名单。",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

private suspend fun checkRootAccess(): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val process = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
        val finished = process.waitFor(3, TimeUnit.SECONDS)
        if (!finished) {
            process.destroy()
            return@runCatching false
        }
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.exitValue() == 0 && output.contains("uid=0")
    }.getOrDefault(false)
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
    var category by remember { mutableStateOf<SettingsCategory?>(null) }
    val previewTopYRef = remember { floatArrayOf(0f) }
    var previewAnimFromY by remember { mutableStateOf<Float?>(null) }
    var previewAnimNonce by remember { mutableIntStateOf(0) }
    var previewTranslationY by remember { mutableFloatStateOf(0f) }
    var pageTransitionDirection by remember { mutableIntStateOf(1) }
    var pageTransitionNonce by remember { mutableIntStateOf(0) }
    var pageProgress by remember { mutableFloatStateOf(1f) }
    var listWidthPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(pageTransitionNonce) {
        if (pageTransitionNonce > 0) {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(340, easing = FastOutSlowInEasing),
            ) { value, _ ->
                pageProgress = value
            }
            pageProgress = 1f
        }
    }
    LaunchedEffect(previewAnimNonce) {
        if (previewAnimNonce > 0) {
            val start = previewTranslationY
            animate(
                initialValue = start,
                targetValue = 0f,
                animationSpec = tween(360, easing = FastOutSlowInEasing),
            ) { value, _ ->
                previewTranslationY = value
            }
            previewTranslationY = 0f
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
        val oldHasPreview = category != SettingsCategory.SYSTEM
        val newHasPreview = next != SettingsCategory.SYSTEM
        previewAnimFromY = if (
            oldHasPreview && newHasPreview && previewTopYRef[0] > 0f
        ) {
            previewTopYRef[0]
        } else {
            null
        }
        category = next
    }
    var lyricOffsetDraft by remember { mutableStateOf(rearConfig.lyricOffsetMs.toFloat()) }
    LaunchedEffect(rearConfig.lyricOffsetMs) {
        lyricOffsetDraft = rearConfig.lyricOffsetMs.toFloat()
    }
    val background = settingsBackground(dark)
    val scrollBehavior = MiuixScrollBehavior()
    val view = LocalView.current
    BackHandler(enabled = searchExpanded || category != null) {
        if (searchExpanded) {
            searchExpanded = false
            query = ""
        } else {
            changeCategory(null)
        }
    }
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
    val previewPinned by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val header = info.visibleItemsInfo.firstOrNull { it.key == "preview" }
                ?: return@derivedStateOf false
            header.offset <= info.viewportStartOffset
        }
    }
    val previewTopDistancePx = remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val header = info.visibleItemsInfo.firstOrNull { it.key == "preview" }
            if (header == null) Int.MAX_VALUE else header.offset - info.viewportStartOffset
        }
    }
    val topBarFadeDistancePx = with(density) { 48.dp.toPx() }
    val overscrollEffect = rememberOverscrollEffect()
    val listOverscrollEffect = remember(overscrollEffect) {
        overscrollEffect?.withoutVisualEffect()
    }
    fun LazyListScope.pageItem(key: String, content: @Composable () -> Unit) {
        item(key = key) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val p = pageProgress
                    alpha = p.coerceIn(0f, 1f)
                    translationX = pageTransitionDirection * listWidthPx * 0.14f * (1f - p)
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
        "更新", "版本", "检查更新", "新版本",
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
    val previewTitle = category?.let { "背屏预览 · ${it.title}" } ?: "背屏预览"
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
            } else if (!previewPinned) {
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
                        .graphicsLayer {
                            alpha = (previewTopDistancePx.value / topBarFadeDistancePx)
                                .coerceIn(0f, 1f)
                        }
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
            val previewBackdrop = rememberLayerBackdrop {
                drawRect(background)
                drawContent()
            }
            LazyColumn(
                state = listState,
                overscrollEffect = listOverscrollEffect,
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { listWidthPx = it.width }
                    .layerBackdrop(previewBackdrop)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = with(density) {
                        (topBarHeightPx - statusBarHeightPx)
                            .coerceAtLeast(0)
                            .toDp()
                    } + 10.dp,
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

            if (previewVisible) {
                stickyHeader(key = "preview") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(background)
                            .onSizeChanged { previewHeaderHeightPx = it.height }
                            .onGloballyPositioned { coordinates ->
                                val y = coordinates.positionInRoot().y
                                if (y != previewTopYRef[0]) {
                                    previewTopYRef[0] = y
                                    val from = previewAnimFromY
                                    if (from != null) {
                                        previewAnimFromY = null
                                        previewTranslationY = from - y
                                        previewAnimNonce++
                                    }
                                }
                            }
                            .zIndex(2f)
                            .graphicsLayer {
                                translationY = previewTranslationY
                            },
                    ) {
                        SettingsSection(
                            title = previewTitle,
                        ) {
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
                            MiuixSliderPreference(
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
                                val previous = lyricOffsetDraft.roundToInt()
                                val snapped = (raw / LYRIC_OFFSET_STEP_MS).roundToInt() * LYRIC_OFFSET_STEP_MS
                                lyricOffsetDraft = snapped
                                    .coerceIn(-REAR_LYRIC_OFFSET_LIMIT_MS, REAR_LYRIC_OFFSET_LIMIT_MS)
                                    .toFloat()
                                if (snapped == 0 && previous != 0) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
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
                            MiuixSliderPreference(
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
                            title = "左右滑动切歌",
                            summary = "切上一首建议先往右轻划一点再往左，避免误触发系统的打开相机手势",
                            checked = rearConfig.swipeTracks,
                            icon = ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                            accent = BadgeGreen,
                        ) { checked -> persistRear { it.copy(swipeTracks = checked) } }
                        SettingsSwitchPreference(
                            title = "滑动切歌震动",
                            summary = "滑过切歌阈值时震动一次提示，可单独关闭",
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
            if (previewPinned && previewHeaderHeightPx > 0) {
                // Frosted band right below the pinned preview card: the page background
                // extends downwards and fades into the content scrolling underneath.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .offset {
                            IntOffset(
                                x = 0,
                                y = previewHeaderHeightPx + previewTranslationY.roundToInt(),
                            )
                        }
                        .height(PreviewGlassBandHeight)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            // Reading the scroll offset keeps the blurred backdrop in sync
                            // with the content scrolling underneath the pinned preview.
                            listState.firstVisibleItemIndex
                            listState.firstVisibleItemScrollOffset
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Black,
                                        0.35f to Color.Black,
                                        1f to Color.Transparent,
                                    ),
                                    startY = 0f,
                                    endY = size.height,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        .drawPlainBackdrop(
                            backdrop = previewBackdrop,
                            shape = { RectangleShape },
                            effects = { blur(PreviewGlassBlur.toPx()) },
                            onDrawSurface = {
                                drawRect(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            background,
                                            background.copy(alpha = 0f),
                                        ),
                                        startY = 0f,
                                        endY = size.height,
                                    ),
                                )
                            },
                        ),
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
private fun AutoSearchAppsPage(
    context: Context,
    moduleSettings: RearModuleSettings,
    moduleConfig: RearModuleConfig,
    dark: Boolean,
    onBack: () -> Unit,
) {
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val background = settingsBackground(dark)

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadApps(context) }
        loading = false
    }

    fun toggle(packageName: String) {
        moduleSettings.update { current ->
            val next = if (packageName in current.autoSearchApps) {
                current.autoSearchApps - packageName
            } else {
                current.autoSearchApps + packageName
            }
            current.copy(autoSearchApps = next)
        }
        notifySettingsChanged(context)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = background,
        topBar = {
            SmallTopAppBar(
                title = "自动搜索应用",
                color = background,
                navigationIcon = { BackButton(onBack) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Text(
                "勾选后，在“仅对所选应用自动搜索”开启时生效。当前已选 ${moduleConfig.autoSearchApps.size} 个。",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (loading) {
                Text(
                    "正在读取应用…",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        val checked = app.packageName in moduleConfig.autoSearchApps
                        SettingsCard {
                            CheckboxPreference(
                                title = app.label,
                                summary = app.packageName,
                                checked = checked,
                                onCheckedChange = { toggle(app.packageName) },
                                insideMargin = PreferencePadding,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlacklistAppsPage(
    context: Context,
    moduleSettings: RearModuleSettings,
    moduleConfig: RearModuleConfig,
    dark: Boolean,
    onBack: () -> Unit,
) {
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val background = settingsBackground(dark)

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadApps(context) }
        loading = false
    }

    fun toggle(packageName: String) {
        moduleSettings.update { current ->
            val next = if (packageName in current.blacklistApps) {
                current.blacklistApps - packageName
            } else {
                current.blacklistApps + packageName
            }
            current.copy(blacklistApps = next)
        }
        notifySettingsChanged(context)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = background,
        topBar = {
            SmallTopAppBar(
                title = "播放器黑名单",
                color = background,
                navigationIcon = { BackButton(onBack) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Text(
                "勾选后，这些播放器播放时背屏会实时恢复系统音乐页；切换到其他播放器后自动恢复 AliveSrear 界面。当前已选 ${moduleConfig.blacklistApps.size} 个。",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (loading) {
                Text(
                    "正在读取应用…",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        val checked = app.packageName in moduleConfig.blacklistApps
                        SettingsCard {
                            CheckboxPreference(
                                title = app.label,
                                summary = app.packageName,
                                checked = checked,
                                onCheckedChange = { toggle(app.packageName) },
                                insideMargin = PreferencePadding,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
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
private fun settingsCardColor(): Color {
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) Color(0xFF2A2A2D) else Color(0xFFFFFFFF)
}

private fun settingsBackground(dark: Boolean): Color =
    if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)

private fun matchesSettingsQuery(query: String, vararg keywords: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return keywords.any { it.contains(q, ignoreCase = true) }
}

@Composable
private fun SettingsCard(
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
private fun HostStatusCard(status: RearHostStatus) {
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
private fun SettingsInfoRow(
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
                .background(Color.Black)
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

        MiuixSliderPreference(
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
            startAction = {
                SettingsIconBadge(
                    ImageVector.vectorResource(R.drawable.ic_rear_swap_horiz),
                    BadgeBlue,
                )
            },
            insideMargin = PreferencePadding,
        )
        MiuixSliderPreference(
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

@Composable
private fun ZeroTickSliderPreference(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    title: String,
    summary: String,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    startAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = PreferencePadding,
) {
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
            Box(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    valueRange = valueRange,
                    onValueChangeFinished = onValueChangeFinished,
                )
                // Zero marker: a short horizontal dash over the centre of the track.
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(10.dp)
                        .height(1.5.dp)
                        .background(MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.58f)),
                )
            }
        },
    )
}

@Composable
private fun ScreenOffPagePreference(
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

private fun RearScreenConfig.withAodDrag(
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
private fun AodLayoutGroup(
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
        startAction = {
            SettingsIconBadge(ImageVector.vectorResource(R.drawable.ic_rear_speed), accent)
        },
        insideMargin = PreferencePadding,
    )
}

@Composable
private fun SimpleSliderPreference(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    title: String,
    summary: String,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    startAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = PreferencePadding,
) {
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
            Slider(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                valueRange = valueRange,
                onValueChangeFinished = onValueChangeFinished,
            )
        },
    )
}

@Composable
private fun PreviewModeChip(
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

private fun snapUiOffset(value: Float): Float =
    (value.coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT) * 100f).roundToInt() / 100f

private fun snapUiScale(value: Float): Float =
    (value.coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX) * 100f).roundToInt() / 100f

private fun uiOffsetPercentLabel(offset: Float): String {
    val percent = (offset * 100f).roundToInt()
    return if (percent > 0) "+$percent%" else "$percent%"
}

@Composable
private fun SettingsSection(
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
private fun SettingsIconBadge(icon: ImageVector, accent: Color) {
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
private fun SettingsSearchField(query: String, onQueryChange: (String) -> Unit) {
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(26.dp)
    val surface = if (dark) Color(0xFF242426) else Color(0xFFFFFFFF)
    val stroke = if (dark) Color(0xFF3B3B3E) else Color(0xFFE2E2E8)
    val muted = if (dark) Color(0xFF9B9BA6) else Color(0xFF797981)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(surface)
            .border(1.dp, stroke, shape)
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
                            text = "搜索设置项",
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
private fun SettingsSwitchPreference(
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
private fun SettingsArrowPreference(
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
private fun <T> OptionDropdownPreference(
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
private fun LyricOptionsDialog(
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
private fun ImportSettingsDialog(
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
private fun ResetSettingsDialog(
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
private fun RestartConfirmDialog(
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

private suspend fun importLyricFont(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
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

private data class AppEntry(val label: String, val packageName: String)

private fun loadApps(context: Context): List<AppEntry> {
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

private fun notifySettingsChanged(context: Context) {
    runCatching {
        context.contentResolver.notifyChange(Uri.parse(RearSyncContract.SETTINGS_URI), null)
    }
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "无法打开链接", Toast.LENGTH_SHORT).show() }
}

private suspend fun restartBackScreenWithRoot(): Boolean = withContext(Dispatchers.IO) {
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

private fun frameRateCapLabel(cap: Int): String = if (cap <= 0) "跟随系统" else "$cap 帧"

private fun screenOffPageLabel(page: RearScreenOffPage): String = when (page) {
    RearScreenOffPage.KEEP -> "保持当前"
    RearScreenOffPage.CONTROL -> "控制"
    RearScreenOffPage.LYRICS -> "歌词"
    RearScreenOffPage.SIMPLIFIED -> "简化息屏"
}

private fun lyricOffsetLabel(ms: Int): String = when {
    ms > 0 -> "延后 ${ms} ms"
    ms < 0 -> "提前 ${-ms} ms"
    else -> "0 ms · 同步"
}

private fun formatStatusTime(at: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(at))

private fun lyricSourceLabel(source: RearLyricSource): String = when (source) {
    RearLyricSource.AUTO -> "自动（QQ → 网易云 → LRCLIB）"
    RearLyricSource.QQ -> "QQ 音乐（优先 QRC 逐字）"
    RearLyricSource.NETEASE -> "网易云音乐"
    RearLyricSource.LRCLIB -> "LRCLIB"
}

private fun lyricSourceName(source: String): String = when (source) {
    "qq-qrc" -> "QQ 音乐 QRC"
    "qq-lrc" -> "QQ 音乐"
    "netease" -> "网易云音乐"
    "lrclib" -> "LRCLIB"
    else -> source.ifBlank { "未知来源" }
}

private fun lyricStatusSummary(status: RearLyricStatus): String {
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

private fun autoSearchAppsSummary(config: RearModuleConfig): String = when {
    !config.autoSearchOnlySelected -> "所有应用"
    config.autoSearchApps.isEmpty() -> "未选择应用"
    else -> "已选 ${config.autoSearchApps.size} 个应用"
}

private fun colorModeLabel(mode: RearColorMode): String = when (mode) {
    RearColorMode.SYSTEM -> "跟随系统"
    RearColorMode.LIGHT -> "浅色模式"
    RearColorMode.DARK -> "深色模式"
}

private fun themeLabel(theme: PlayerTheme): String = when (theme) {
    PlayerTheme.AURORA -> "流光"
    PlayerTheme.AURORA_BLUR -> "流光模糊"
    PlayerTheme.BLUR -> "模糊"
    PlayerTheme.COLOR -> "颜色"
    PlayerTheme.FULLSCREEN -> "全屏"
    PlayerTheme.MATERIAL -> "Material"
    PlayerTheme.ONE -> "One"
}

private fun lyricSizeLabel(size: LyricSize): String = when (size) {
    LyricSize.TINY -> "超小"
    LyricSize.EXTRA_SMALL -> "极小"
    LyricSize.SMALL -> "小"
    LyricSize.REGULAR -> "常规"
    LyricSize.LARGE -> "大"
    LyricSize.EXTRA_LARGE -> "极大"
}

private fun lyricSpacingLabel(spacing: RearLyricSpacing): String = when (spacing) {
    RearLyricSpacing.COMPACT -> "紧凑"
    RearLyricSpacing.NORMAL -> "标准"
    RearLyricSpacing.RELAXED -> "宽松"
    RearLyricSpacing.WIDE -> "极宽"
}

private fun lyricThemeLabel(theme: LyricTheme): String = when (theme) {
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

private fun tokyoTimeLabel(time: TokyoSceneTime): String = when (time) {
    TokyoSceneTime.FOLLOW_SYSTEM -> "跟随系统时间"
    TokyoSceneTime.DAWN -> "清晨"
    TokyoSceneTime.MORNING -> "上午"
    TokyoSceneTime.NOON -> "正午"
    TokyoSceneTime.DUSK -> "黄昏"
    TokyoSceneTime.NIGHT -> "夜晚"
}

private fun tokyoLandmarkLabel(landmark: TokyoSceneLandmark): String = when (landmark) {
    TokyoSceneLandmark.CITY_WALK -> "城市漫步"
    TokyoSceneLandmark.SHIBUYA_CROSSING -> "涩谷十字路口"
    TokyoSceneLandmark.TOKYO_TOWER -> "东京塔"
    TokyoSceneLandmark.SHINJUKU_NEON -> "新宿不夜街"
    TokyoSceneLandmark.ASAKUSA_LANTERN -> "浅草仲见世"
    TokyoSceneLandmark.ODAIBA_BAY -> "台场彩虹湾"
}

private fun weatherLabel(weather: PlayerWeather): String = when (weather) {
    PlayerWeather.NONE -> "不显示"
    PlayerWeather.SNOW -> "降雪"
    PlayerWeather.RAIN -> "降雨"
}
