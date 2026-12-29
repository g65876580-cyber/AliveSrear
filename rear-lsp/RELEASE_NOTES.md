# AliveSrear v1.0.3

AliveSrear 是独立的 LSPosed 模块，包名 `btm.m.alivesmusic.rearhook`，不修改 AliveSmusic 主程序。本版是 **1.0.3 正式版**。

## 更新内容

- 修复了一个难绷的文案错误：滑动切歌提示里的「上一首 / 下一首」文字放反了。

## 升级说明

1. 可从 v1.0.0 / v1.0.1 / v1.0.2 正式版直接覆盖安装（需使用同一发布签名）。
2. LSPosed 作用域只需要勾选 `com.xiaomi.subscreencenter`。
3. 更新后如果没有立即看到变化，重新打开一次系统背屏音乐页，或在设置里点「重启背屏应用」。

## 安装

1. 适用于 Android 13（API 33）及以上的小米妙享背屏设备。
2. 在 LSPosed 中启用模块，作用域只勾选 `com.xiaomi.subscreencenter`。
3. 确认系统背屏设置里的「音乐服务」已打开；其它注入背屏音乐页的模块请先停用。
4. 打开桌面上的 **AliveSrear**，确认 hook 已加载，再按需设置外观、歌词、震动和帧率。
5. 用 AliveSmusic 或其它音乐 App 播放，打开系统背屏音乐页。

## 校验

- 文件：`AliveSrear-v1.0.3.apk`
- 大小：打包后填写
- SHA-256：打包后填写
- 签名证书：发布签名（非 debug 签名）
- 版本：versionName `1.0.3`，versionCode `27`，targetSdk `36`

许可证：AGPL-3.0-or-later。上游 AliveSmusic / Aura Player 等完整致谢与许可信息见根目录 [README.md](../README.md) 与 [NOTICE.md](../NOTICE.md)。
