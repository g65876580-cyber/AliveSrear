// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.content.Context
import android.database.ContentObserver
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import de.robv.android.xposed.XposedBridge
import btm.m.auraplayer.AuraApplication
import btm.m.auraplayer.rear.RearScreenCodec
import btm.m.auraplayer.rearui.RearModuleConfig
import btm.m.auraplayer.rearui.RearModuleConfigCodec
import btm.m.auraplayer.rearui.RearSyncContract
import java.io.File
import java.util.concurrent.Executors

/** Keeps the injected page in sync with the module app's RearScreen settings. */
internal class RearSettingsBridge(
    private val context: Context,
    private val app: AuraApplication,
    private val onModuleConfig: (RearModuleConfig) -> Unit = {},
) {
    private val main = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "AliveSmusicRear-settings").apply { isDaemon = true }
    }
    private var started = false
    private var lastLyricFontRevision = Long.MIN_VALUE

    private val observer = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) {
            reload()
        }
    }

    fun start() {
        if (started) return
        started = true
        runCatching {
            context.contentResolver.registerContentObserver(
                Uri.parse(RearSyncContract.SETTINGS_URI),
                true,
                observer,
            )
        }.onFailure { Log.i(TAG, "settings observer failed: ${it.stackTraceToString()}") }
        reload()
    }

    fun reload() {
        executor.execute {
            val result = runCatching {
                context.contentResolver.call(
                    Uri.parse("content://${RearSyncContract.AUTHORITY}/settings"),
                    "settings",
                    null,
                    null,
                )
            }.onFailure {
                Log.i(TAG, "settings call failed: ${it.stackTraceToString()}")
            }.getOrNull() ?: return@execute
            val rearJson = result.getString("rearScreen") ?: return@execute
            val moduleJson = result.getString("moduleConfig")
            val decoded = RearScreenCodec.decode(rearJson)
            val moduleDecoded = moduleJson?.let(RearModuleConfigCodec::decode)
            main.post {
                applySettings(decoded, moduleDecoded)
                applyLyricFont(decoded.lyricFontRevision)
            }
        }
    }

    private fun applyLyricFont(revision: Long) {
        if (revision == lastLyricFontRevision) return
        lastLyricFontRevision = revision
        if (revision <= 0L) {
            app.applyLyricFont(null)
            XposedBridge.log("$TAG custom lyric font cleared")
            return
        }
        executor.execute {
            val typeface = runCatching {
                val file = File(context.cacheDir, "lyric_font_custom")
                val input = context.contentResolver.openInputStream(
                    Uri.parse("content://${RearSyncContract.AUTHORITY}/lyricFont"),
                ) ?: error("font stream unavailable")
                input.use { source ->
                    file.outputStream().use { target -> source.copyTo(target) }
                }
                Typeface.createFromFile(file)
            }.onFailure {
                XposedBridge.log("$TAG lyric font load failed: ${it.message}")
            }.getOrNull()
            main.post {
                if (lastLyricFontRevision == revision) app.applyLyricFont(typeface)
            }
        }
    }

    private fun applySettings(
        decoded: btm.m.auraplayer.rear.RearScreenConfig,
        moduleDecoded: RearModuleConfig?,
    ) {
        app.applyRearScreenConfig(decoded)
        if (moduleDecoded != null) {
            app.applyModuleConfig(moduleDecoded)
            onModuleConfig(moduleDecoded)
        }
        XposedBridge.log(
            "$TAG settings applied theme=${decoded.theme} color=${decoded.colorMode} " +
                "lyricOffsetMs=${decoded.lyricOffsetMs} autoApps=${moduleDecoded?.autoSearchApps?.size}",
        )
    }

    companion object {
        private const val TAG = "[AliveSmusicRear]"
    }
}
