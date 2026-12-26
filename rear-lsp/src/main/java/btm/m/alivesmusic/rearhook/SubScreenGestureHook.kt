// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.view.MotionEvent
import android.view.View
import btm.m.auraplayer.rearui.RearGestureGate
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.util.ArrayList

/**
 * The subscreen launcher feeds MotionEvents to a global gesture manager before the normal
 * View hierarchy, so card-switch gestures are recognized even when a child view requests
 * disallow-intercept. When our UI is showing the lyrics page, bypass that manager so Compose
 * and PlayerLyricView receive the whole vertical gesture.
 */
internal object SubScreenGestureHook {
    private const val TAG = "[AliveSmusicRear]"
    private var homeOverlayAllowGesture = false

    @Volatile
    var gestureManagerInstalled: Boolean = false
        private set

    @Volatile
    var homeOverlayGuardInstalled: Boolean = false
        private set

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        gestureManagerInstalled = false
        homeOverlayGuardInstalled = false
        val gestureClass = findGestureManagerClass(lpparam.classLoader) ?: run {
            log("未找到系统手势管理器，跳过歌词页手势 hook")
            return
        }
        val method = gestureClass.declaredMethods.firstOrNull { method ->
            method.name == "a" &&
                method.parameterTypes.size == 1 &&
                method.parameterTypes[0] == MotionEvent::class.java &&
                method.returnType == Boolean::class.javaPrimitiveType
        } ?: run {
            log("系统手势管理器缺少 a(MotionEvent) 方法: ${gestureClass.name}")
            return
        }
        runCatching {
            XposedBridge.hookMethod(method, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val event = param.args.getOrNull(0) as? MotionEvent ?: return
                        if (RearGestureGate.shouldSuppressSystemGesture(event)) {
                            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                                log("歌词页接管触摸")
                            }
                            param.result = false
                        }
                    }.onFailure { log("歌词页手势 hook 异常: ${it.message}") }
                }
            })
            gestureManagerInstalled = true
            log("已安装歌词页手势优先 hook: ${gestureClass.name}#${method.name}")
        }.onFailure { log("歌词页手势 hook 安装失败: ${it.message}") }
        runCatching { installHomeOverlayGuard(lpparam.classLoader) }
            .onFailure { log("歌词页底部手势保护安装失败: ${it.message}") }
    }

    private fun installHomeOverlayGuard(classLoader: ClassLoader) {
        val listenerClass = XposedHelpers.findClassIfExists("Y1.b", classLoader) ?: run {
            log("未找到系统底部手势监听器，跳过歌词页底部手势保护")
            return
        }
        val onTouch = listenerClass.declaredMethods.firstOrNull { method ->
            method.name == "onTouch" &&
                method.parameterTypes.size == 2 &&
                method.returnType == Boolean::class.javaPrimitiveType
        } ?: run {
            log("系统底部手势监听器缺少 onTouch 方法")
            return
        }
        runCatching {
            XposedBridge.hookMethod(onTouch, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    runCatching {
                        val listener = param.thisObject ?: return
                        val overlayId = runCatching {
                            XposedHelpers.getIntField(listener, "a")
                        }.getOrDefault(-1)
                        // Y1.b id 1 is the bottom SubScreenGestureHome overlay.
                        if (overlayId != 1) return
                        if (!RearGestureGate.isLyricsPageActiveForSystemOverlay()) {
                            homeOverlayAllowGesture = true
                            return
                        }
                        val view = param.args.getOrNull(0) as? View
                        val event = param.args.getOrNull(1) as? MotionEvent ?: return
                        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                            val density = view?.resources?.displayMetrics?.density ?: 1f
                            val rootHeight = view?.rootView?.height ?: 0
                            // Keep a small deliberate bottom-edge strip for dismissing the card, but ignore
                            // accidental upward swipes that start mid-way through the lyric area.
                            homeOverlayAllowGesture =
                                rootHeight > 0 && event.rawY >= rootHeight - 40f * density
                        }
                        if (event.actionMasked == MotionEvent.ACTION_UP ||
                            event.actionMasked == MotionEvent.ACTION_CANCEL
                        ) {
                            val allowed = homeOverlayAllowGesture
                            homeOverlayAllowGesture = false
                            if (!allowed) param.result = false
                            return
                        }
                        if (!homeOverlayAllowGesture) {
                            param.result = false
                        }
                    }.onFailure { log("歌词页底部手势 hook 异常: ${it.message}") }
                }
            })
            homeOverlayGuardInstalled = true
            log("已安装歌词页底部手势保护 hook: ${listenerClass.name}#${onTouch.name}")
        }.onFailure { log("歌词页底部手势保护 hook 安装失败: ${it.message}") }
    }

    private fun findGestureManagerClass(classLoader: ClassLoader): Class<*>? {
        runCatching {
            val launcher = XposedHelpers.findClassIfExists(
                "com.xiaomi.subscreencenter.SubScreenLauncher",
                classLoader,
            ) ?: return@runCatching
            val candidates = ArrayList<Class<*>>()
            var current: Class<*>? = launcher
            while (current != null) {
                current.declaredFields.forEach { candidates.add(it.type) }
                current = current.superclass
            }
            candidates.distinct().firstOrNull { type ->
                type.declaredMethods.any { method ->
                    method.name == "a" &&
                        method.parameterTypes.size == 1 &&
                        method.parameterTypes[0] == MotionEvent::class.java &&
                        method.returnType == Boolean::class.javaPrimitiveType
                } && type.declaredFields.count { it.type == ArrayList::class.java } >= 2
            }?.let { return it }
        }
        return runCatching {
            XposedHelpers.findClassIfExists("Y1.m", classLoader)
        }.getOrNull()
    }

    private fun log(message: String) {
        XposedBridge.log("$TAG $message")
    }
}
