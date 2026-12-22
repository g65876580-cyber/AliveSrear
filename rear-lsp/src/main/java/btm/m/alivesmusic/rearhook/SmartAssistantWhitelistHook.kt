// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.alivesmusic.rearhook

import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.annotations.DexKitExperimentalApi
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * 让妙享背屏的系统音乐播放卡片接受 AliveSmusic。
 *
 * 背屏中心对音乐应用的白名单分几层：
 * 1. 应用注册表快照（package -> "music" 业务类型）
 * 2. 音乐白名单类的检查方法和集合方法
 * 3. MAML MusicController 自己的包名列表
 *
 * 这里三处都注入 AliveSmusic。类名/方法名优先由 DexKit 按 dex 内容动态定位，
 * 避免依赖混淆后的固定名称。
 */
internal object SmartAssistantWhitelistHook {
    const val TAG = "[AliveSmusicRear]"
    const val TARGET_PACKAGE = "com.xiaomi.subscreencenter"

    private const val TARGET_MEDIA_PACKAGE = "btm.m.alivesmusic"
    private const val MUSIC_BUSINESS = "music"

    /** 背屏中心应用注册表快照方法里唯一稳定的日志文案。 */
    private const val SNAPSHOT_MARKER =
        "registry loaded: %d apps, %d groups, %d app card intents"

    private const val MUSIC_CONTROLLER_CLASS = "com.miui.maml.elements.MusicController"
    private const val MUSIC_CONTROLLER_ADD_METHOD = "addMusicPackageList"

    @Volatile
    private var loggedRegistryInjection = false

    @Volatile
    private var loggedWhitelistCheck = false

    @Volatile
    private var loggedWhitelistSet = false

    @Volatile
    private var loggedMusicController = false

    private class ResolvedRegistry(
        val method: Method,
        val primaryMapFieldName: String,
    )

    private class ResolvedWhitelist(
        val className: String,
        val checkMethods: List<Method>,
        val getMethods: List<Method>,
    )

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val appInfo = lpparam.appInfo
        if (appInfo == null) {
            log("appInfo 为空，跳过")
            return
        }

        // MAML 的 MusicController 不依赖 DexKit，先装上；即使后面 DexKit 解析失败，
        // 这一层也还能生效。
        runCatching { installMusicControllerHook(lpparam) }
            .onFailure { log("安装 MusicController hook 失败: ${it.message}") }

        // DexKit 不会自动加载自己的 native 库，必须先显式加载。
        System.loadLibrary("dexkit")

        val bridge = DexKitBridge.create(appInfo.sourceDir)
        val registry: ResolvedRegistry?
        val whitelist: ResolvedWhitelist?
        try {
            registry = runCatching { resolveRegistry(bridge, lpparam) }
                .onFailure { log("解析应用注册表失败: ${it.message}") }
                .getOrNull()
            whitelist = runCatching { resolveWhitelist(bridge, lpparam) }
                .onFailure { log("解析音乐白名单类失败: ${it.message}") }
                .getOrNull()
        } finally {
            bridge.close()
        }

        if (registry != null) {
            runCatching { installRegistryHook(registry) }
                .onFailure { log("安装应用注册表 hook 失败: ${it.message}") }
        }
        if (whitelist != null) {
            runCatching { installWhitelistHooks(whitelist) }
                .onFailure { log("安装音乐白名单 hook 失败: ${it.message}") }
        }
    }

    private fun installRegistryHook(resolved: ResolvedRegistry) {
        val snapshotType = resolved.method.returnType
        val mapField = snapshotType.getDeclaredField(resolved.primaryMapFieldName).apply {
            isAccessible = true
        }

        XposedBridge.hookMethod(resolved.method, object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                try {
                    val snapshot = param.result ?: return
                    val rawMap = mapField.get(snapshot) ?: return
                    val map = writableMap(rawMap)
                    if (map == null) {
                        log("注册表 map 不可写: ${rawMap.javaClass.name}")
                        return
                    }
                    map[TARGET_MEDIA_PACKAGE] = MUSIC_BUSINESS
                    if (!loggedRegistryInjection) {
                        loggedRegistryInjection = true
                        log("已把 $TARGET_MEDIA_PACKAGE 写入应用注册表")
                    }
                } catch (t: Throwable) {
                    log("写入应用注册表白名单失败: ${t.message}")
                    XposedBridge.log(t)
                }
            }
        })

        log(
            "已 hook 应用注册表 ${resolved.method.declaringClass.name}#${resolved.method.name}，" +
                "白名单字段=${resolved.primaryMapFieldName}",
        )
    }

    private fun installWhitelistHooks(resolved: ResolvedWhitelist) {
        for (method in resolved.checkMethods) {
            XposedBridge.hookMethod(method, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val pkg = param.args.firstOrNull() as? String ?: return
                    if (pkg != TARGET_MEDIA_PACKAGE) return
                    param.result = true
                    if (!loggedWhitelistCheck) {
                        loggedWhitelistCheck = true
                        log("音乐白名单检查命中 $TARGET_MEDIA_PACKAGE")
                    }
                }
            })
            log("已 hook 音乐白名单检查 ${resolved.className}#${method.name}")
        }

        for (method in resolved.getMethods) {
            XposedBridge.hookMethod(method, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val result = param.result ?: return
                        val collection = result as? Collection<*> ?: return
                        if (collection.contains(TARGET_MEDIA_PACKAGE)) return

                        val mutable = result as? MutableCollection<Any?>
                        val addedInPlace = mutable != null &&
                            runCatching { mutable.add(TARGET_MEDIA_PACKAGE) }.getOrDefault(false)
                        if (!addedInPlace) {
                            val merged = LinkedHashSet<Any?>(collection.size + 1)
                            merged.addAll(collection)
                            merged.add(TARGET_MEDIA_PACKAGE)
                            param.result = merged
                        }
                        if (!loggedWhitelistSet) {
                            loggedWhitelistSet = true
                            log("音乐白名单集合已合并 $TARGET_MEDIA_PACKAGE")
                        }
                    } catch (t: Throwable) {
                        log("合并音乐白名单集合失败: ${t.message}")
                        XposedBridge.log(t)
                    }
                }
            })
            log("已 hook 音乐白名单集合 ${resolved.className}#${method.name}")
        }
    }

    private fun installMusicControllerHook(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cls = XposedHelpers.findClassIfExists(MUSIC_CONTROLLER_CLASS, lpparam.classLoader)
        if (cls == null) {
            log("未找到 $MUSIC_CONTROLLER_CLASS")
            return
        }

        val hooks = XposedBridge.hookAllMethods(
            cls,
            MUSIC_CONTROLLER_ADD_METHOD,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    try {
                        var injected = false
                        for (index in param.args.indices) {
                            val list = param.args[index] as? List<*> ?: continue
                            if (list.contains(TARGET_MEDIA_PACKAGE)) continue

                            val mutable = list as? MutableList<Any?>
                            val added = mutable != null &&
                                runCatching { mutable.add(TARGET_MEDIA_PACKAGE) }.getOrDefault(false)
                            if (!added) {
                                val copy = ArrayList<Any?>(list.size + 1)
                                copy.addAll(list)
                                copy.add(TARGET_MEDIA_PACKAGE)
                                param.args[index] = copy
                            }
                            injected = true
                        }
                        if (injected && !loggedMusicController) {
                            loggedMusicController = true
                            log("MusicController 已注入 $TARGET_MEDIA_PACKAGE")
                        }
                    } catch (t: Throwable) {
                        log("向 MusicController 注入包名失败: ${t.message}")
                        XposedBridge.log(t)
                    }
                }
            },
        )
        if (hooks.isEmpty()) {
            log("$MUSIC_CONTROLLER_CLASS 里没有 $MUSIC_CONTROLLER_ADD_METHOD")
        } else {
            log("已 hook $MUSIC_CONTROLLER_CLASS#$MUSIC_CONTROLLER_ADD_METHOD（${hooks.size} 个重载）")
        }
    }

    @OptIn(DexKitExperimentalApi::class)
    private fun resolveRegistry(
        bridge: DexKitBridge,
        lpparam: XC_LoadPackage.LoadPackageParam,
    ): ResolvedRegistry? {
        val snapshotMethods = bridge.findMethod {
            matcher {
                paramCount(0)
                usingStrings(SNAPSHOT_MARKER)
            }
        }
        val snapshotCandidate = snapshotMethods.singleOrNull()
        if (snapshotCandidate == null) {
            log("未找到应用注册表快照方法（匹配 ${snapshotMethods.size} 个），系统版本可能已变化")
            return null
        }

        val declaringClass = Class.forName(
            snapshotCandidate.className,
            false,
            lpparam.classLoader,
        )
        val snapshotMethod = declaringClass.declaredMethods.singleOrNull {
            it.name == snapshotCandidate.name && it.parameterTypes.isEmpty()
        }
        if (snapshotMethod == null) {
            log("类 ${snapshotCandidate.className} 中找不到无参方法 ${snapshotCandidate.name}")
            return null
        }

        val snapshotType = snapshotMethod.returnType.name
        val primaryMapFields = bridge.findField {
            matcher {
                declaredClass = snapshotType
                type = "java.lang.Object"
                readMethods {
                    add {
                        paramTypes(String::class.java)
                        returnType = "boolean"
                        usingStrings("unified.music", "music")
                    }
                }
            }
        }
        val primaryMapField = primaryMapFields.singleOrNull()
        if (primaryMapField == null) {
            log("未找到应用注册表的主 map 字段（匹配 ${primaryMapFields.size} 个）")
            return null
        }

        return ResolvedRegistry(snapshotMethod, primaryMapField.name)
    }

    @OptIn(DexKitExperimentalApi::class)
    private fun resolveWhitelist(
        bridge: DexKitBridge,
        lpparam: XC_LoadPackage.LoadPackageParam,
    ): ResolvedWhitelist? {
        val className = resolveWhitelistClassName(bridge)
        if (className == null) {
            log("未找到背屏音乐白名单类，系统版本可能已变化")
            return null
        }
        val cls = Class.forName(className, false, lpparam.classLoader)

        val checkNames = bridge.findMethod {
            matcher {
                declaredClass = className
                paramTypes(String::class.java)
                returnType = "boolean"
                usingStrings("unified.music", "music")
            }
        }.map { it.name }.distinct()

        val checkMethods = if (checkNames.isNotEmpty()) {
            cls.declaredMethods.filter { method ->
                method.name in checkNames &&
                    method.parameterCount == 1 &&
                    method.parameterTypes[0] == String::class.java &&
                    method.returnType == java.lang.Boolean.TYPE
            }
        } else {
            // 有些版本这里不再使用音乐字符串，只能退回该类的单 String boolean 方法。
            cls.declaredMethods.filter { method ->
                method.parameterCount == 1 &&
                    method.parameterTypes[0] == String::class.java &&
                    method.returnType == java.lang.Boolean.TYPE
            }
        }

        val getNames = bridge.findMethod {
            matcher {
                declaredClass = className
                paramCount(0)
                returnType = "java.util.Set"
            }
        }.map { it.name }.distinct()

        val getMethods = if (getNames.isNotEmpty()) {
            cls.declaredMethods.filter { method ->
                method.name in getNames &&
                    method.parameterCount == 0 &&
                    Set::class.java.isAssignableFrom(method.returnType)
            }
        } else {
            cls.declaredMethods.filter { method ->
                method.parameterCount == 0 &&
                    Set::class.java.isAssignableFrom(method.returnType)
            }
        }

        if (checkMethods.isEmpty() && getMethods.isEmpty()) {
            log("白名单类 $className 里没有可 hook 的检查/集合方法")
            return null
        }
        log(
            "白名单类=$className，" +
                "检查方法=${checkMethods.joinToString { it.name }}，" +
                "集合方法=${getMethods.joinToString { it.name }}",
        )
        return ResolvedWhitelist(className, checkMethods, getMethods)
    }

    @OptIn(DexKitExperimentalApi::class)
    private fun resolveWhitelistClassName(bridge: DexKitBridge): String? {
        // 1. 与 REAREye 相同：找带双 String boolean 内置业务检查、
        //    且类内还有单 String boolean 音乐检查的类。
        val methodCandidates = bridge.findMethod {
            matcher {
                declaredClass {
                    usingStrings("unified.music", "music", "foodDelivery", "carHailing")
                    methods {
                        add {
                            paramTypes(String::class.java)
                            returnType = "boolean"
                            usingStrings("unified.music", "music")
                        }
                    }
                }
                paramTypes(String::class.java, String::class.java)
                returnType = "boolean"
            }
        }
        methodCandidates.singleOrNull()?.let { return it.className }

        // 2. 退一步：同时拥有无参 Set 方法和单 String boolean 方法的类。
        val classCandidates = bridge.findClass {
            matcher {
                usingStrings("unified.music", "music")
                methods {
                    add {
                        paramCount(0)
                        returnType = "java.util.Set"
                    }
                    add {
                        paramTypes(String::class.java)
                        returnType = "boolean"
                        usingStrings("unified.music", "music")
                    }
                }
            }
        }
        classCandidates.singleOrNull()?.let { return it.name }

        // 3. Janus 当前规则里的混淆名，仍要求类里命中音乐字符串。
        return bridge.findClass {
            matcher {
                className = "p2.a"
                usingStrings("unified.music", "music")
            }
        }.firstOrNull()?.name
    }

    /**
     * 注册表 map 可能被 Collections.unmodifiableMap 之类的包装类包了一层，
     * 先尝试直接写入；写不进去就逐层找到内部真正可写的 Map。
     */
    private fun writableMap(raw: Any): MutableMap<Any?, Any?>? {
        var current: Any = raw
        repeat(32) {
            val map = current as? MutableMap<Any?, Any?>
            if (map != null && runCatching { map.putAll(emptyMap()) }.isSuccess) {
                return map
            }
            current = findMapBackingField(current) ?: return null
        }
        return null
    }

    private fun findMapBackingField(instance: Any): Any? {
        var type: Class<*>? = instance.javaClass
        while (type != null) {
            for (field in type.declaredFields) {
                if (Modifier.isStatic(field.modifiers)) continue
                if (!Map::class.java.isAssignableFrom(field.type)) continue
                val value = runCatching {
                    field.isAccessible = true
                    field.get(instance)
                }.getOrNull() ?: continue
                if (value !== instance) return value
            }
            type = type.superclass
        }
        return null
    }

    private fun log(message: String) {
        XposedBridge.log("$TAG $message")
    }
}
