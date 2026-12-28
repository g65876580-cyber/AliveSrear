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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.AnimatedContent
import android.graphics.RectF
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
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

private enum class OobeCheckStatus { LOADING, PASS, WARN, FAIL }

private data class OobeCheckState(
    val status: OobeCheckStatus,
    val detail: String,
)

private const val OOBE_TUTORIAL_STEP = 2
private const val OOBE_TOTAL_STEPS = 4

private enum class OobeTutorialGesture { TAP, VERTICAL_UP, VERTICAL_DOWN, HORIZONTAL_BOTH, HOLD, DOUBLE_TAP }

private data class OobeTutorialSpec(
    val title: String,
    val description: String,
    val mode: RearUiPreviewMode,
    val regionKey: String?,
    val fallbackFocus: Rect,
    val gesture: OobeTutorialGesture,
)

private val OobeTutorialSpecs = listOf(
    OobeTutorialSpec(
        title = "点按专辑图切换页面",
        description = "在控制页和歌词页之间切换。可以直接在预览里点一下专辑图试试。",
        mode = RearUiPreviewMode.CONTROL,
        regionKey = "cover",
        fallbackFocus = Rect(0.04f, 0.04f, 0.40f, 0.46f),
        gesture = OobeTutorialGesture.TAP,
    ),
    OobeTutorialSpec(
        title = "在控制页上滑进入歌词页",
        description = "在控制页上滑歌名，页面会跟随手指进度进入歌词页。",
        mode = RearUiPreviewMode.CONTROL,
        regionKey = "title",
        fallbackFocus = Rect(0.04f, 0.36f, 0.96f, 0.66f),
        gesture = OobeTutorialGesture.VERTICAL_UP,
    ),
    OobeTutorialSpec(
        title = "在歌词页下滑回到控制页",
        description = "在歌词页下滑歌名，页面会跟随手指进度回到控制页。",
        mode = RearUiPreviewMode.LYRICS,
        regionKey = "title",
        fallbackFocus = Rect(0.04f, 0.03f, 0.96f, 0.26f),
        gesture = OobeTutorialGesture.VERTICAL_DOWN,
    ),
    OobeTutorialSpec(
        title = "左右滑歌名切歌",
        description = "控制页和歌词页都支持左右滑切歌：左滑上一首，右滑下一首。",
        mode = RearUiPreviewMode.CONTROL,
        regionKey = "title",
        fallbackFocus = Rect(0.04f, 0.36f, 0.96f, 0.66f),
        gesture = OobeTutorialGesture.HORIZONTAL_BOTH,
    ),
)

@Composable
internal fun OobePage(
    context: Context,
    rearConfig: RearScreenConfig,
    dark: Boolean,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
) {
    val background = settingsBackground(dark)
    var step by remember { mutableIntStateOf(0) }
    var tutorialIndex by remember { mutableIntStateOf(0) }
    var previousStep by remember { mutableStateOf<Int?>(null) }
    var slideDirection by remember { mutableIntStateOf(1) }
    var stepProgressValue by remember { mutableFloatStateOf(1f) }
    val totalSteps = OOBE_TOTAL_STEPS
    fun goToStep(target: Int) {
        if (target == step) return
        if (target == OOBE_TUTORIAL_STEP) tutorialIndex = 0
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
                            tutorialIndex = tutorialIndex,
                            onTutorialIndexChange = { tutorialIndex = it },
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
                        tutorialIndex = tutorialIndex,
                        onTutorialIndexChange = { tutorialIndex = it },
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
                        onClick = {
                            if (step == OOBE_TUTORIAL_STEP && tutorialIndex > 0) {
                                tutorialIndex--
                            } else {
                                goToStep(step - 1)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        cornerRadius = 22.dp,
                    ) {
                        Text("上一步")
                    }
                }
                Button(
                    onClick = {
                        when {
                            step == OOBE_TUTORIAL_STEP &&
                                tutorialIndex < OobeTutorialSpecs.lastIndex -> tutorialIndex++
                            step == totalSteps - 1 -> onFinish()
                            else -> goToStep(step + 1)
                        }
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
    tutorialIndex: Int,
    onTutorialIndexChange: (Int) -> Unit,
    onRecheck: () -> Unit,
    onRestart: () -> Unit,
) {
    when {
        step == 0 -> OobeWelcomeStep()
        step == 1 -> OobeCheckStep(
            hostCheck = hostCheck,
            appListCheck = appListCheck,
            rootCheck = rootCheck,
            rootGranted = rootGranted,
            hostCurrent = hostCurrent,
            restarting = restarting,
            onRecheck = onRecheck,
            onRestart = onRestart,
        )
        step == OOBE_TUTORIAL_STEP -> OobeTutorialStep(
            index = tutorialIndex,
            rearConfig = rearConfig,
            onTutorialIndexChange = onTutorialIndexChange,
        )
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
private fun OobeTutorialStep(
    index: Int,
    rearConfig: RearScreenConfig,
    onTutorialIndexChange: (Int) -> Unit,
) {
    val spec = OobeTutorialSpecs.getOrNull(index) ?: return
    val context = LocalContext.current
    val metrics = remember(context) { RearPreviewMetricsResolver.resolve(context) }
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
    val regions = remember { mutableStateMapOf<String, Rect>() }
    var previewBounds by remember { mutableStateOf(Rect.Zero) }
    var previewMode by remember { mutableStateOf(spec.mode) }
    var modeSyncedForIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(index) {
        previewMode = OobeTutorialSpecs.getOrNull(index)?.mode ?: RearUiPreviewMode.CONTROL
        modeSyncedForIndex = index
    }
    // The vertical tutorial pages follow the page the user actually lands on:
    // entering lyrics on the "up" page advances to the "down" page, and returning
    // to control on the "down" page advances back to the "up" page.
    LaunchedEffect(previewMode, index, modeSyncedForIndex) {
        if (modeSyncedForIndex != index) return@LaunchedEffect
        when {
            index == 1 && previewMode == RearUiPreviewMode.LYRICS -> onTutorialIndexChange(2)
            index == 2 && previewMode == RearUiPreviewMode.CONTROL -> onTutorialIndexChange(1)
        }
    }
    val region = spec.regionKey?.let { regions[it] }
    val targetFocus = remember(spec, region, previewBounds) {
        if (region != null && previewBounds.width > 0f && previewBounds.height > 0f) {
            val margin = 0.015f
            Rect(
                ((region.left - previewBounds.left) / previewBounds.width - margin)
                    .coerceIn(0f, 1f),
                ((region.top - previewBounds.top) / previewBounds.height - margin)
                    .coerceIn(0f, 1f),
                ((region.right - previewBounds.left) / previewBounds.width + margin)
                    .coerceIn(0f, 1f),
                ((region.bottom - previewBounds.top) / previewBounds.height + margin)
                    .coerceIn(0f, 1f),
            )
        } else {
            spec.fallbackFocus
        }
    }
    val focusLeft by animateFloatAsState(
        targetValue = targetFocus.left,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "oobeFocusLeft",
    )
    val focusTop by animateFloatAsState(
        targetValue = targetFocus.top,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "oobeFocusTop",
    )
    val focusRight by animateFloatAsState(
        targetValue = targetFocus.right,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "oobeFocusRight",
    )
    val focusBottom by animateFloatAsState(
        targetValue = targetFocus.bottom,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "oobeFocusBottom",
    )
    val animatedFocus = Rect(focusLeft, focusTop, focusRight, focusBottom)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                (fadeIn(tween(260, delayMillis = 60, easing = FastOutSlowInEasing)) +
                    fadeIn(tween(260, delayMillis = 60, easing = FastOutSlowInEasing))) togetherWith
                    (fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                        fadeOut(tween(180, easing = FastOutSlowInEasing)))
            },
            label = "oobeTutorialText",
        ) { currentIndex ->
            val current = OobeTutorialSpecs.getOrNull(currentIndex) ?: return@AnimatedContent
            val textBlur by this.transition.animateFloat(
                transitionSpec = { tween(220, easing = FastOutSlowInEasing) },
                label = "oobeTutorialTextBlur",
            ) { state -> if (state == EnterExitState.Visible) 0f else 1f }
            val blurModifier = Modifier.graphicsLayer {
                val blurPx = textBlur * 5.dp.toPx()
                renderEffect = if (blurPx > 0.1f) {
                    BlurEffect(blurPx, blurPx, TileMode.Decal)
                } else {
                    null
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "操作引导 ${currentIndex + 1}/${OobeTutorialSpecs.size}",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = blurModifier,
                )
                Text(
                    text = current.title,
                    style = MiuixTheme.textStyles.title2,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = blurModifier,
                )
                Text(
                    text = current.description,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = blurModifier.padding(horizontal = 8.dp),
                )
            }
        }
        SettingsCard {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .onGloballyPositioned { previewBounds = it.boundsInWindow() }
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                if (previewActive) {
                    RearUiPreview(
                        config = rearConfig,
                        mode = previewMode,
                        onModeChange = { previewMode = it },
                        onTutorialRegion = { key, rect -> regions[key] = rect },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OobeTutorialOverlay(
                        spec = spec,
                        focus = animatedFocus,
                        modifier = Modifier.matchParentSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(metrics.aspectRatio)
                            .background(Color.Black),
                    )
                }
            }
        }
        Text(
            text = "可以直接在预览上跟着试一下，或者点「下一步」继续。",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun OobeTutorialOverlay(
    spec: OobeTutorialSpec,
    focus: Rect,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "oobeTutorial")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "oobeTutorialPhase",
    )
    val accent = MiuixTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val focusRect = Rect(
            left = focus.left * w,
            top = focus.top * h,
            right = focus.right * w,
            bottom = focus.bottom * h,
        )
        val scrim = Color.Black.copy(alpha = 0.42f)
        val corner = CornerRadius(14.dp.toPx())
        val scrimPath = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(0f, 0f, w, h))
            addRoundRect(RoundRect(focusRect, corner))
        }
        drawPath(scrimPath, scrim)
        drawRoundRect(
            color = accent.copy(alpha = 0.10f),
            topLeft = focusRect.topLeft,
            size = focusRect.size,
            cornerRadius = CornerRadius(14.dp.toPx()),
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.92f),
            topLeft = focusRect.topLeft,
            size = focusRect.size,
            cornerRadius = CornerRadius(14.dp.toPx()),
            style = Stroke(width = 2.dp.toPx()),
        )

        val center = focusRect.center
        fun drawTouch(point: Offset, ripple: Float, pressed: Float = 0f) {
            val r = ripple.coerceIn(0f, 1f)
            drawCircle(
                color = accent.copy(alpha = (1f - r) * 0.32f),
                radius = (10f + 28f * r).dp.toPx(),
                center = point,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = (8.5f - 1.5f * pressed).dp.toPx(),
                center = point,
            )
            drawCircle(
                color = accent,
                radius = (5.8f - 1f * pressed).dp.toPx(),
                center = point,
            )
        }

        when (spec.gesture) {
            OobeTutorialGesture.TAP -> {
                drawTouch(center, (phase * 1.4f) % 1f)
            }
            OobeTutorialGesture.DOUBLE_TAP -> {
                drawTouch(center, (phase * 2.2f) % 1f)
                drawTouch(center, (phase * 2.2f + 0.5f) % 1f)
            }
            OobeTutorialGesture.HOLD -> {
                drawTouch(center, (phase * 0.8f) % 1f, pressed = 0.55f)
            }
            OobeTutorialGesture.VERTICAL_UP,
            OobeTutorialGesture.VERTICAL_DOWN,
            -> {
                val up = spec.gesture == OobeTutorialGesture.VERTICAL_UP
                val start = if (up) {
                    Offset(center.x, focusRect.bottom - 8.dp.toPx())
                } else {
                    Offset(center.x, focusRect.top + 8.dp.toPx())
                }
                val end = if (up) {
                    Offset(center.x, focusRect.top + 8.dp.toPx())
                } else {
                    Offset(center.x, focusRect.bottom - 8.dp.toPx())
                }
                val local = (phase / 0.72f).coerceIn(0f, 1f)
                val point = Offset(
                    start.x + (end.x - start.x) * local,
                    start.y + (end.y - start.y) * local,
                )
                drawLine(
                    color = accent.copy(alpha = 0.35f),
                    start = start,
                    end = point,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawTouch(point, (phase * 2f) % 1f)
            }
            OobeTutorialGesture.HORIZONTAL_BOTH -> {
                val start = Offset(focusRect.right - 8.dp.toPx(), center.y)
                val end = Offset(focusRect.left + 8.dp.toPx(), center.y)
                val local = if (phase < 0.5f) phase * 2f else (1f - phase) * 2f
                val point = Offset(
                    start.x + (end.x - start.x) * local,
                    start.y + (end.y - start.y) * local,
                )
                drawLine(
                    color = accent.copy(alpha = 0.35f),
                    start = start,
                    end = point,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawTouch(point, (phase * 2f) % 1f)
            }
        }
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
        SettingsCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "歌词搜索提示",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onBackground,
                )
                Text(
                    text = "请关闭音乐 App 的车载歌词，避免歌词无法正常搜索加载。",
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

