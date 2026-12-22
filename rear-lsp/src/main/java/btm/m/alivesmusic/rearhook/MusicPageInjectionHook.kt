// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.util.WeakHashMap

/** Mounts the AliveSmusic-style Compose UI over the system music MamlView. */
internal object MusicPageInjectionHook {
    private const val TAG = "[AliveSmusicRear]"
    private const val MUSIC_ELEMENT = "com.miui.maml.elements.MusicControlScreenElement"
    private const val MAML_ROOT = "mRoot"

    private val main = Handler(Looper.getMainLooper())
    private val hosts = WeakHashMap<ViewGroup, HostEntry>()
    private val retries = WeakHashMap<ViewGroup, Int>()

    private class HostEntry(val host: View) {
        val hidden = HashMap<View, Int>()
    }

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cls = XposedHelpers.findClassIfExists(MUSIC_ELEMENT, lpparam.classLoader)
        if (cls == null) {
            log("未找到 $MUSIC_ELEMENT")
            return
        }
        XposedBridge.hookAllMethods(cls, "init", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val element = param.thisObject ?: return
                val root = runCatching { XposedHelpers.getObjectField(element, MAML_ROOT) }.getOrNull() ?: return
                val manager = runCatching { XposedHelpers.callMethod(root, "getViewManager") }.getOrNull()
                    as? ViewGroup
                if (manager == null) {
                    log("MusicControl 的 getViewManager 为空")
                    return
                }
                manager.post { mount(manager) }
            }
        })
    }

    private fun mount(manager: ViewGroup) {
        runCatching { mountInternal(manager) }.onFailure {
            log("挂接系统音乐页失败: ${it.stackTraceToString()}")
        }
    }

    private fun mountInternal(manager: ViewGroup) {
        val existing = hosts[manager]
        if (existing != null && existing.host.parent === manager) return
        if (existing != null) {
            runCatching { manager.removeView(existing.host) }
            restoreHidden(manager, existing)
            hosts.remove(manager)
        }
        val display = manager.display
        if (display == null) {
            val count = retries[manager] ?: 0
            if (count < 25) {
                retries[manager] = count + 1
                main.postDelayed({ mount(manager) }, 100L)
            }
            return
        }
        retries.remove(manager)
        val displayId = display.displayId
        if (displayId == 0) {
            log("跳过主屏上的音乐页")
            return
        }
        val host = runCatching { RearUiRuntime.hostView(manager.context) }.getOrElse {
            log("创建背屏界面失败: ${it.message}")
            return
        }
        try {
            manager.addView(host, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        } catch (t: Throwable) {
            runCatching { manager.removeView(host) }
            throw t
        }
        val entry = HostEntry(host)
        hosts[manager] = entry
        for (index in 0 until manager.childCount) {
            val child = manager.getChildAt(index)
            if (child !== host) {
                entry.hidden.putIfAbsent(child, child.visibility)
                child.visibility = View.INVISIBLE
            }
        }
        manager.setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View, child: View) {
                val group = parent as? ViewGroup ?: return
                val current = hosts[group]
                if (current == null || current.host.parent !== group) {
                    group.setOnHierarchyChangeListener(null)
                    if (current != null) {
                        hosts.remove(group)
                        restoreHidden(group, current)
                    }
                    return
                }
                if (child !== current.host) {
                    current.hidden.putIfAbsent(child, child.visibility)
                    child.visibility = View.INVISIBLE
                    current.host.bringToFront()
                }
            }

            override fun onChildViewRemoved(parent: View, child: View) {
                val group = parent as? ViewGroup ?: return
                val current = hosts[group] ?: return
                if (child === current.host) {
                    group.setOnHierarchyChangeListener(null)
                    hosts.remove(group)
                    restoreHidden(group, current)
                    log("系统音乐页 overlay 已释放")
                } else {
                    current.hidden.remove(child)
                }
            }
        })
        log("已挂接系统音乐页 display=$displayId")
    }

    /** Show the original MAML children again when our host is removed by a page reload. */
    private fun restoreHidden(manager: ViewGroup, entry: HostEntry) {
        for ((view, visibility) in entry.hidden) {
            if (view.parent === manager) view.visibility = visibility
        }
        entry.hidden.clear()
    }

    private fun log(message: String) {
        XposedBridge.log("$TAG $message")
    }

    private const val MATCH_PARENT = ViewGroup.LayoutParams.MATCH_PARENT
}
