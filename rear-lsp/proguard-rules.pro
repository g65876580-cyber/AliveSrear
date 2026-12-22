# xposed_init 按类名加载入口，不能被混淆或裁掉。
-keep class btm.m.alivesmusic.rearhook.RearHookEntry { *; }
-keep class btm.m.alivesmusic.rearhook.SmartAssistantWhitelistHook { *; }

# DexKit 需要按名字访问查询结果类型。
-dontwarn org.luckypray.dexkit.**
-keep class org.luckypray.dexkit.** { *; }
