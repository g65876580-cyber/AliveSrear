// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.app.Application
import android.content.Context
import android.os.PowerManager
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.util.concurrent.atomic.AtomicBoolean

class RearHookEntry : IXposedHookLoadPackage {
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != SmartAssistantWhitelistHook.TARGET_PACKAGE) return
        try {
            MusicPageInjectionHook.install(lpparam)
        } catch (t: Throwable) {
            XposedBridge.log("${SmartAssistantWhitelistHook.TAG} 界面挂接失败: ${t.message}")
            XposedBridge.log(t)
        }
        try {
            SmartAssistantWhitelistHook.install(lpparam)
        } catch (t: Throwable) {
            XposedBridge.log("${SmartAssistantWhitelistHook.TAG} 白名单安装失败: ${t.message}")
            XposedBridge.log(t)
        }
        try {
            FrameRateLimitHook.install(lpparam)
        } catch (t: Throwable) {
            XposedBridge.log("${SmartAssistantWhitelistHook.TAG} 帧率限制 hook 安装失败: ${t.message}")
            XposedBridge.log(t)
        }
        try {
            SubScreenGestureHook.install(lpparam)
        } catch (t: Throwable) {
            XposedBridge.log("${SmartAssistantWhitelistHook.TAG} 手势优先 hook 安装失败: ${t.message}")
            XposedBridge.log(t)
        }
        reportHookLoadedWhenAttached(lpparam)
    }

    /**
     * The hook is active as soon as this process loaded our module. Report that fact right after
     * the host Application gets its Context, without waiting for a music page to be mounted or
     * for playback to start. A missing report therefore really means the module is not loaded
     * in the back-screen process (LSPosed disabled, wrong scope, or the host needs a restart).
     */
    private fun reportHookLoadedWhenAttached(lpparam: XC_LoadPackage.LoadPackageParam) {
        val currentApp = runCatching {
            XposedHelpers.callStaticMethod(
                XposedHelpers.findClass("android.app.ActivityThread", lpparam.classLoader),
                "currentApplication",
            ) as? Context
        }.getOrNull()
        if (currentApp != null) {
            reportHostLoadedOnce(currentApp)
            return
        }
        try {
            XposedHelpers.findAndHookMethod(
                Application::class.java,
                "attach",
                Context::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val appContext = param.thisObject as? Context ?: return
                        reportHostLoadedOnce(appContext)
                    }
                },
            )
        } catch (t: Throwable) {
            XposedBridge.log("${SmartAssistantWhitelistHook.TAG} hook 加载状态上报安装失败: ${t.message}")
            XposedBridge.log(t)
        }
    }

    private fun reportHostLoadedOnce(context: Context) {
        if (!hostLoadedReported.compareAndSet(false, true)) return
        XposedBridge.log("${SmartAssistantWhitelistHook.TAG} hook 已加载，上报生效状态")
        val doubleTapSleepAvailable = runCatching {
            PowerManager::class.java.getDeclaredMethod(
                "goToSleep",
                Int::class.javaPrimitiveType,
                Long::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
            )
        }.isSuccess
        RearDataClient.reportHostLoaded(
            context = context,
            gestureHookInstalled = SubScreenGestureHook.gestureManagerInstalled,
            homeOverlayHookInstalled = SubScreenGestureHook.homeOverlayGuardInstalled,
            doubleTapSleepAvailable = doubleTapSleepAvailable,
        )
    }

    companion object {
        private val hostLoadedReported = AtomicBoolean(false)
    }
}
