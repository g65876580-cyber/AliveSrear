// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.os.Looper
import btm.m.auraplayer.rearui.AppFrameRateCap
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Software frame limiter for the host process.
 *
 * View.setRequestedFrameRate is only a hint for display refresh and is ignored by
 * this back-screen stack even when requested. For caps that are exact integer
 * divisors of the current vsync rate we use Choreographer's built-in FPS divider.
 * Other rates are enforced by skipping Choreographer frames on the host main
 * thread; skipped frames keep their callbacks queued for the next accepted frame.
 *
 * This never calls a display-mode / refresh-rate API.
 */
internal object FrameRateLimitHook {
    private const val TAG = SmartAssistantWhitelistHook.TAG
    private const val CHOREOGRAPHER_CLASS = "android.view.Choreographer"
    private const val EXACT_DIVISOR_TOLERANCE_FPS = 0.75
    private const val FRAME_TIME_TOLERANCE_NANOS = 1_000_000L

    @Volatile
    private var lastAppliedDivisor = 1

    @Volatile
    private var lastAllowedFrameNanos = 0L

    @Volatile
    private var loggedDivisorFailure = false

    @Volatile
    private var loggedSkipFailure = false

    @Volatile
    private var lastLoggedTarget = -1

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cls = XposedHelpers.findClassIfExists(CHOREOGRAPHER_CLASS, lpparam.classLoader)
        if (cls == null) {
            log("未找到 $CHOREOGRAPHER_CLASS")
            return
        }
        val hooks = XposedBridge.hookAllMethods(cls, "doFrame", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                try {
                    if (Looper.myLooper() != Looper.getMainLooper()) return
                    val target = AppFrameRateCap.targetFps
                    val choreographer = param.thisObject ?: return
                    if (target != lastLoggedTarget) {
                        lastLoggedTarget = target
                        log("帧率目标=$target")
                    }

                    if (target <= 0) {
                        if (lastAppliedDivisor != 1) applyDivisor(choreographer, 1)
                        lastAllowedFrameNanos = 0L
                        return
                    }
                    if (!XposedHelpers.getBooleanField(choreographer, "mFrameScheduled")) return

                    val frameTimeNanos = (param.args.getOrNull(0) as? Number)?.toLong() ?: return
                    val intervalNanos = readFrameInterval(choreographer)
                    if (intervalNanos <= 0L) return
                    val refreshHz = 1_000_000_000.0 / intervalNanos
                    val divisor = (refreshHz / target).roundToInt().coerceAtLeast(1)
                    val achieved = refreshHz / divisor
                    if (abs(achieved - target) <= EXACT_DIVISOR_TOLERANCE_FPS &&
                        applyDivisor(choreographer, divisor)
                    ) {
                        // Choreographer handles the skip and re-schedules the next vsync.
                        lastAllowedFrameNanos = 0L
                        return
                    }

                    // Non-integer ratio (or the built-in divider could not be applied):
                    // skip frames ourselves using the requested interval.
                    applyDivisor(choreographer, 1)
                    val last = lastAllowedFrameNanos
                    val targetIntervalNanos = 1_000_000_000L / target
                    if (last == 0L ||
                        frameTimeNanos < last ||
                        frameTimeNanos - last >= targetIntervalNanos - FRAME_TIME_TOLERANCE_NANOS
                    ) {
                        lastAllowedFrameNanos = frameTimeNanos
                        return
                    }

                    val lock = XposedHelpers.getObjectField(choreographer, "mLock")
                    synchronized(lock) {
                        XposedHelpers.callMethod(choreographer, "scheduleVsyncLocked")
                    }
                    // Skip this frame; its callbacks remain queued for the next allowed frame.
                    param.setResult(null)
                } catch (t: Throwable) {
                    if (!loggedSkipFailure) {
                        loggedSkipFailure = true
                        log("软件帧率限制失败: ${t.message}")
                        XposedBridge.log(t)
                    }
                }
            }
        })
        if (hooks.isEmpty()) {
            log("$CHOREOGRAPHER_CLASS 里没有 doFrame")
        } else {
            log("已 hook $CHOREOGRAPHER_CLASS#doFrame（${hooks.size} 个重载）")
        }
    }

    private fun readFrameInterval(choreographer: Any): Long {
        val last = runCatching {
            XposedHelpers.getLongField(choreographer, "mLastFrameIntervalNanos")
        }.getOrDefault(0L)
        if (last > 0L) return last
        return runCatching {
            XposedHelpers.getLongField(choreographer, "mFrameIntervalNanos")
        }.getOrDefault(0L)
    }

    private fun applyDivisor(choreographer: Any, divisor: Int): Boolean {
        val safeDivisor = divisor.coerceAtLeast(1)
        if (lastAppliedDivisor == safeDivisor) return true
        val applied = runCatching {
            XposedHelpers.callMethod(choreographer, "setFPSDivisor", safeDivisor)
            true
        }.getOrElse {
            runCatching {
                XposedHelpers.setIntField(choreographer, "mFPSDivisor", safeDivisor)
                true
            }.getOrDefault(false)
        }
        if (applied) {
            lastAppliedDivisor = safeDivisor
            log("FPS divisor=$safeDivisor")
        } else if (!loggedDivisorFailure) {
            loggedDivisorFailure = true
            log("无法设置 Choreographer FPS divisor=$safeDivisor")
        }
        return applied
    }

    private fun log(message: String) {
        XposedBridge.log("$TAG $message")
    }
}
