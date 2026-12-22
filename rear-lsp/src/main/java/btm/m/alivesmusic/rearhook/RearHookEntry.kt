// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage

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
    }
}
