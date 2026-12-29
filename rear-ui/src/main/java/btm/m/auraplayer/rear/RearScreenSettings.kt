// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rear

import android.content.Context
import btm.m.auraplayer.lyrics.LyricSize
import btm.m.auraplayer.playback.CoverAnimation
import btm.m.auraplayer.playback.LyricTheme
import btm.m.auraplayer.playback.MaterialPlayerBackground
import btm.m.auraplayer.playback.NowPlayingConfig
import btm.m.auraplayer.playback.PlayerTheme
import btm.m.auraplayer.playback.PlayerWeather
import btm.m.auraplayer.playback.TokyoSceneLandmark
import btm.m.auraplayer.playback.TokyoSceneTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import kotlin.math.roundToInt

/** The lyric clock can be nudged at most this far ahead of or behind playback. */
const val REAR_LYRIC_OFFSET_LIMIT_MS = 2000

/** Global lyric depth-blur strength, independent of the selected lyric theme. */
const val REAR_LYRIC_BLUR_MAX = 2f

/** Free-position bounds for the rear-screen foreground UI. Offsets are fractions of the screen. */
const val REAR_UI_SCALE_MIN = 0.5f
const val REAR_UI_SCALE_MAX = 4f
const val REAR_UI_OFFSET_LIMIT = 0.75f
const val REAR_BATTERY_OFFSET_LIMIT = 0.5f
const val REAR_AOD_OFFSET_LIMIT = 0.5f
const val REAR_AOD_SCALE_MIN = 0.5f
const val REAR_AOD_SCALE_MAX = 2f

enum class RearLyricSpacing(val multiplier: Float) {
    COMPACT(0.60f),
    NORMAL(0.95f),
    RELAXED(1.30f),
    WIDE(1.70f),
}

enum class RearColorMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class RearScreenOffPage {
    KEEP,
    CONTROL,
    LYRICS,
    SIMPLIFIED,
}

data class RearScreenConfig(
    val theme: PlayerTheme = PlayerTheme.AURORA,
    val colorMode: RearColorMode = RearColorMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val screenOffPage: RearScreenOffPage = RearScreenOffPage.SIMPLIFIED,
    val restorePageOnWake: Boolean = false,
    val aodFrameRateCap: Int = 0,
    val screenOnFrameRateCap: Int = 0,
    val showFps: Boolean = false,
    val lyricFontName: String = "",
    val lyricFontRevision: Long = 0L,
    val showVolume: Boolean = true,
    val swipeTracks: Boolean = true,
    val swipeTracksHaptic: Boolean = true,
    /** Master switch for all back-screen player haptics (buttons, swipe, volume). */
    val hapticFeedbackEnabled: Boolean = true,
    /** Show the current player's app icon at the bottom-right corner of the cover art. */
    val showPlayerLogo: Boolean = true,
    /** Replace the control-page artist line with the current lyric line when lyrics are available. */
    val showArtistLyrics: Boolean = true,
    val lyricSize: LyricSize = LyricSize.EXTRA_SMALL,
    val lyricSpacing: RearLyricSpacing = RearLyricSpacing.NORMAL,
    /**
     * Added to the playback clock before the lyric renderer sees it. Positive values make every
     * line and word highlight later (歌词延后), negative values make them earlier (歌词提前).
     */
    val lyricOffsetMs: Int = 0,
    val showTranslation: Boolean = true,
    val showPronunciation: Boolean = false,
    val weather: PlayerWeather = PlayerWeather.NONE,
    val lyricTheme: LyricTheme = LyricTheme.BLUR,
    /** Global depth blur for non-active lyric lines; overrides each theme's built-in multiplier. */
    val lyricBlurEnabled: Boolean = true,
    val lyricBlurStrength: Float = 1f,
    /** Background blur strength for the BLUR control-page theme: 0=clear, 1=default, 3=maximum. */
    val controlBlurStrength: Float = 1f,
    val tokyoSceneTime: TokyoSceneTime = TokyoSceneTime.FOLLOW_SYSTEM,
    val tokyoSceneLandmark: TokyoSceneLandmark = TokyoSceneLandmark.CITY_WALK,
    /** Foreground UI viewport width as a fraction of the available safe width, clamped to 0.5..1.5. */
    val uiWidthScale: Float = 1f,
    /** Foreground UI viewport height as a fraction of the available safe height, clamped to 0.5..1.5. */
    val uiHeightScale: Float = 1f,
    /** Foreground UI horizontal offset as a fraction of screen width, clamped to ±0.75. */
    val uiOffsetX: Float = 0f,
    /** Foreground UI vertical offset as a fraction of screen height, clamped to ±0.75. */
    val uiOffsetY: Float = 0f,
    /** Whether the battery percentage indicator is shown on the rear screen. */
    val showBattery: Boolean = true,
    /** Battery indicator horizontal offset as a fraction of screen width. */
    val batteryOffsetX: Float = 0f,
    /** Battery indicator vertical offset as a fraction of screen height. */
    val batteryOffsetY: Float = 0f,
    /** Simplified AOD component positions and scales. Offsets are fractions of screen size. */
    val aodCoverOffsetX: Float = 0f,
    val aodCoverOffsetY: Float = 0f,
    val aodCoverScale: Float = 1f,
    val aodInfoOffsetX: Float = 0f,
    val aodInfoOffsetY: Float = 0f,
    val aodInfoScale: Float = 1f,
    val aodBatteryOffsetX: Float = 0f,
    val aodBatteryOffsetY: Float = 0f,
    val aodBatteryScale: Float = 1f,
)

data class RearScreenResolvedAppearance(
    val theme: PlayerTheme,
    val weather: PlayerWeather,
    val lyricTheme: LyricTheme,
    val tokyoSceneTime: TokyoSceneTime = TokyoSceneTime.FOLLOW_SYSTEM,
    val tokyoSceneLandmark: TokyoSceneLandmark = TokyoSceneLandmark.CITY_WALK,
    val blur: Int,
    val materialBackground: MaterialPlayerBackground,
    val materialColorMix: Int,
    val coverAnimation: CoverAnimation,
    val fullscreenGlass: Boolean,
) {
    fun toNowPlayingConfig(base: NowPlayingConfig, rear: RearScreenConfig): NowPlayingConfig =
        base.copy(
            theme = theme,
            weather = weather,
            lyricTheme = lyricTheme,
            tokyoSceneTime = tokyoSceneTime,
            tokyoSceneLandmark = tokyoSceneLandmark,
            blur = blur,
            materialBackground = materialBackground,
            materialColorMix = materialColorMix,
            coverAnimation = coverAnimation,
            fullscreenGlass = fullscreenGlass,
            showVolume = rear.showVolume,
            swipeTracks = rear.swipeTracks,
        )
}

private fun controlPageBlurValue(strength: Float): Int {
    val s = strength.coerceIn(0f, 3f)
    return if (s <= 1f) {
        (64f * (s - 1f)).roundToInt()
    } else {
        (48f * (s - 1f)).roundToInt()
    }
}

fun RearScreenConfig.resolveAppearance(main: NowPlayingConfig): RearScreenResolvedAppearance {
    // Player theme, lyric theme, weather and Tokyo scene are always chosen on this screen's own
    // settings. Only the unexposed rendering details (blur, material mixing, cover motion, glass)
    // keep using the main player's values as their defaults.
    return RearScreenResolvedAppearance(
        theme = theme,
        weather = weather,
        lyricTheme = lyricTheme,
        tokyoSceneTime = tokyoSceneTime,
        tokyoSceneLandmark = tokyoSceneLandmark,
        blur = controlPageBlurValue(controlBlurStrength),
        materialBackground = main.materialBackground,
        materialColorMix = main.materialColorMix,
        coverAnimation = main.coverAnimation,
        fullscreenGlass = main.fullscreenGlass,
    )
}

object RearScreenCodec {
    private const val SCHEMA_VERSION = 2

    fun encode(config: RearScreenConfig): String = JSONObject()
        .put("schemaVersion", SCHEMA_VERSION)
        .put("theme", config.theme.name)
        .put("colorMode", config.colorMode.name)
        .put("amoledBlack", config.amoledBlack)
        .put("screenOffPage", config.screenOffPage.name)
        .put("restorePageOnWake", config.restorePageOnWake)
        .put("aodFrameRateCap", config.aodFrameRateCap)
        .put("screenOnFrameRateCap", config.screenOnFrameRateCap)
        .put("showFps", config.showFps)
        .put("lyricFontName", config.lyricFontName)
        .put("lyricFontRevision", config.lyricFontRevision)
        .put("showVolume", config.showVolume)
        .put("swipeTracks", config.swipeTracks)
        .put("swipeTracksHaptic", config.swipeTracksHaptic)
        .put("hapticFeedbackEnabled", config.hapticFeedbackEnabled)
        .put("showPlayerLogo", config.showPlayerLogo)
        .put("showArtistLyrics", config.showArtistLyrics)
        .put("lyricSize", config.lyricSize.name)
        .put("lyricSpacing", config.lyricSpacing.name)
        .put("lyricOffsetMs", config.lyricOffsetMs.coerceIn(-REAR_LYRIC_OFFSET_LIMIT_MS, REAR_LYRIC_OFFSET_LIMIT_MS))
        .put("showTranslation", config.showTranslation)
        .put("showPronunciation", config.showPronunciation)
        .put("weather", config.weather.name)
        .put("lyricTheme", config.lyricTheme.name)
        .put("lyricBlurEnabled", config.lyricBlurEnabled)
        .put("lyricBlurStrength", config.lyricBlurStrength.coerceIn(0f, REAR_LYRIC_BLUR_MAX))
        .put("controlBlurStrength", config.controlBlurStrength.coerceIn(0f, 3f))
        .put("tokyoSceneTime", config.tokyoSceneTime.name)
        .put("tokyoSceneLandmark", config.tokyoSceneLandmark.name)
        .put("uiWidthScale", config.uiWidthScale.coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX))
        .put("uiHeightScale", config.uiHeightScale.coerceIn(REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX))
        .put("uiOffsetX", config.uiOffsetX.coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT))
        .put("uiOffsetY", config.uiOffsetY.coerceIn(-REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT))
        .put("showBattery", config.showBattery)
        .put("batteryOffsetVersion", 1)
        .put(
            "batteryOffsetX",
            config.batteryOffsetX.coerceIn(-REAR_BATTERY_OFFSET_LIMIT, REAR_BATTERY_OFFSET_LIMIT),
        )
        .put(
            "batteryOffsetY",
            config.batteryOffsetY.coerceIn(-REAR_BATTERY_OFFSET_LIMIT, REAR_BATTERY_OFFSET_LIMIT),
        )
        .put("aodCoverOffsetX", config.aodCoverOffsetX.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT))
        .put("aodCoverOffsetY", config.aodCoverOffsetY.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT))
        .put("aodCoverScale", config.aodCoverScale.coerceIn(REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX))
        .put("aodInfoOffsetX", config.aodInfoOffsetX.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT))
        .put("aodInfoOffsetY", config.aodInfoOffsetY.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT))
        .put("aodInfoScale", config.aodInfoScale.coerceIn(REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX))
        .put("aodBatteryOffsetX", config.aodBatteryOffsetX.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT))
        .put("aodBatteryOffsetY", config.aodBatteryOffsetY.coerceIn(-REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT))
        .put("aodBatteryScale", config.aodBatteryScale.coerceIn(REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX))
        .toString()

    fun decode(raw: String?): RearScreenConfig {
        if (raw.isNullOrBlank()) return RearScreenConfig()
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return RearScreenConfig()
        val defaults = RearScreenConfig()
        fun floatValue(key: String, fallback: Float, min: Float, max: Float): Float =
            json.optDouble(key, fallback.toDouble()).toFloat()
                .takeIf { it.isFinite() }
                ?.coerceIn(min, max)
                ?: fallback
        // Migration path for the earlier test builds: uniform uiScale, then uiScaleX/uiScaleY.
        val legacyUniform = floatValue("uiScale", defaults.uiWidthScale, REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
        val legacyWidth = floatValue("uiScaleX", legacyUniform, REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
        val legacyHeight = floatValue("uiScaleY", legacyUniform, REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
        val widthScale = floatValue("uiWidthScale", legacyWidth, REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
        val heightScale = floatValue("uiHeightScale", legacyHeight, REAR_UI_SCALE_MIN, REAR_UI_SCALE_MAX)
        val offsetX = floatValue("uiOffsetX", defaults.uiOffsetX, -REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)
        val offsetY = floatValue("uiOffsetY", defaults.uiOffsetY, -REAR_UI_OFFSET_LIMIT, REAR_UI_OFFSET_LIMIT)
        val batteryOffsetX = floatValue(
            "batteryOffsetX",
            defaults.batteryOffsetX,
            -REAR_BATTERY_OFFSET_LIMIT,
            REAR_BATTERY_OFFSET_LIMIT,
        )
        val batteryOffsetY = floatValue(
            "batteryOffsetY",
            defaults.batteryOffsetY,
            -REAR_BATTERY_OFFSET_LIMIT,
            REAR_BATTERY_OFFSET_LIMIT,
        )
        val batteryOffsetVersion = json.optInt("batteryOffsetVersion", 0)
        val migratedBatteryOffsetX = if (batteryOffsetVersion < 1) {
            (batteryOffsetX + 0.037f).coerceIn(
                -REAR_BATTERY_OFFSET_LIMIT,
                REAR_BATTERY_OFFSET_LIMIT,
            )
        } else {
            batteryOffsetX
        }
        val migratedBatteryOffsetY = if (batteryOffsetVersion < 1) {
            (batteryOffsetY - 0.045f).coerceIn(
                -REAR_BATTERY_OFFSET_LIMIT,
                REAR_BATTERY_OFFSET_LIMIT,
            )
        } else {
            batteryOffsetY
        }
        return RearScreenConfig(
            theme = json.optString("theme").let { name ->
                PlayerTheme.entries.firstOrNull { it.name == name } ?: defaults.theme
            },
            colorMode = json.optString("colorMode").let { name ->
                RearColorMode.entries.firstOrNull { it.name == name } ?: defaults.colorMode
            },
            amoledBlack = json.optBoolean("amoledBlack", defaults.amoledBlack),
            screenOffPage = if (json.has("screenOffPage")) {
                json.optString("screenOffPage").let { name ->
                    RearScreenOffPage.entries.firstOrNull { it.name == name } ?: defaults.screenOffPage
                }
            } else if (json.has("useAod") && !json.optBoolean("useAod", true)) {
                RearScreenOffPage.KEEP
            } else {
                defaults.screenOffPage
            },
            restorePageOnWake = json.optBoolean("restorePageOnWake", defaults.restorePageOnWake),
            aodFrameRateCap = json.optInt("aodFrameRateCap", defaults.aodFrameRateCap),
            screenOnFrameRateCap = json.optInt("screenOnFrameRateCap", defaults.screenOnFrameRateCap),
            showFps = json.optBoolean("showFps", defaults.showFps),
            lyricFontName = json.optString("lyricFontName", defaults.lyricFontName),
            lyricFontRevision = json.optLong("lyricFontRevision", defaults.lyricFontRevision),
            showVolume = json.optBoolean("showVolume", defaults.showVolume),
            swipeTracks = json.optBoolean("swipeTracks", defaults.swipeTracks),
            swipeTracksHaptic = json.optBoolean("swipeTracksHaptic", defaults.swipeTracksHaptic),
            hapticFeedbackEnabled = json.optBoolean(
                "hapticFeedbackEnabled",
                defaults.hapticFeedbackEnabled,
            ),
            showPlayerLogo = json.optBoolean("showPlayerLogo", defaults.showPlayerLogo),
            showArtistLyrics = json.optBoolean("showArtistLyrics", defaults.showArtistLyrics),
            lyricSize = json.optString("lyricSize").let { name ->
                LyricSize.entries.firstOrNull { it.name == name } ?: defaults.lyricSize
            },
            lyricSpacing = json.optString("lyricSpacing").let { name ->
                RearLyricSpacing.entries.firstOrNull { it.name == name } ?: defaults.lyricSpacing
            },
            lyricOffsetMs = json.optInt("lyricOffsetMs", defaults.lyricOffsetMs)
                .coerceIn(-REAR_LYRIC_OFFSET_LIMIT_MS, REAR_LYRIC_OFFSET_LIMIT_MS),
            showTranslation = json.optBoolean("showTranslation", defaults.showTranslation),
            showPronunciation = json.optBoolean("showPronunciation", defaults.showPronunciation),
            weather = json.optString("weather").let { name ->
                PlayerWeather.entries.firstOrNull { it.name == name } ?: defaults.weather
            },
            lyricTheme = json.optString("lyricTheme").let { name ->
                LyricTheme.entries.firstOrNull { it.name == name } ?: defaults.lyricTheme
            },
            lyricBlurEnabled = json.optBoolean("lyricBlurEnabled", defaults.lyricBlurEnabled),
            lyricBlurStrength = floatValue(
                "lyricBlurStrength",
                defaults.lyricBlurStrength,
                0f,
                REAR_LYRIC_BLUR_MAX,
            ),
            controlBlurStrength = floatValue(
                "controlBlurStrength",
                defaults.controlBlurStrength,
                0f,
                3f,
            ),
            tokyoSceneTime = json.optString("tokyoSceneTime").let { name ->
                TokyoSceneTime.entries.firstOrNull { it.name == name } ?: defaults.tokyoSceneTime
            },
            tokyoSceneLandmark = json.optString("tokyoSceneLandmark").let { name ->
                TokyoSceneLandmark.entries.firstOrNull { it.name == name } ?: defaults.tokyoSceneLandmark
            },
            uiWidthScale = widthScale,
            uiHeightScale = heightScale,
            uiOffsetX = offsetX,
            uiOffsetY = offsetY,
            showBattery = json.optBoolean("showBattery", defaults.showBattery),
            batteryOffsetX = migratedBatteryOffsetX,
            batteryOffsetY = migratedBatteryOffsetY,
            aodCoverOffsetX = floatValue("aodCoverOffsetX", defaults.aodCoverOffsetX, -REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT),
            aodCoverOffsetY = floatValue("aodCoverOffsetY", defaults.aodCoverOffsetY, -REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT),
            aodCoverScale = floatValue("aodCoverScale", defaults.aodCoverScale, REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX),
            aodInfoOffsetX = floatValue("aodInfoOffsetX", defaults.aodInfoOffsetX, -REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT),
            aodInfoOffsetY = floatValue("aodInfoOffsetY", defaults.aodInfoOffsetY, -REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT),
            aodInfoScale = floatValue("aodInfoScale", defaults.aodInfoScale, REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX),
            aodBatteryOffsetX = floatValue("aodBatteryOffsetX", defaults.aodBatteryOffsetX, -REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT),
            aodBatteryOffsetY = floatValue("aodBatteryOffsetY", defaults.aodBatteryOffsetY, -REAR_AOD_OFFSET_LIMIT, REAR_AOD_OFFSET_LIMIT),
            aodBatteryScale = floatValue("aodBatteryScale", defaults.aodBatteryScale, REAR_AOD_SCALE_MIN, REAR_AOD_SCALE_MAX),
        )
    }
}

class RearScreenSettings(context: Context) {
    private val prefs = context.getSharedPreferences("rear_screen", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(RearScreenCodec.decode(prefs.getString("config", null)))
    val state: StateFlow<RearScreenConfig> = mutable.asStateFlow()

    /** Snapshot access for the module's helper process without exposing Flow to its classpath. */
    fun current(): RearScreenConfig = mutable.value

    fun update(transform: (RearScreenConfig) -> RearScreenConfig) {
        val next = transform(mutable.value)
        mutable.value = next
        prefs.edit().putString("config", RearScreenCodec.encode(next)).apply()
    }
}
