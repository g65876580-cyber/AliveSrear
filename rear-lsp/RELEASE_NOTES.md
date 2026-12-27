# AliveSrear v1.0.1

AliveSrear 是独立的 LSPosed 模块，包名 `btm.m.alivesmusic.rearhook`，不修改 AliveSmusic 主程序。本版是 **1.0.1 正式版**，功能和界面与 1.0.0 一致，主要是补齐模块 APK 内的许可证与第三方来源声明。

## 更新内容

- **许可证随包附带**：模块 APK 内置 `assets/NOTICE.md`，以及 `assets/licenses/` 下的 AGPL-3.0、Apache-2.0、LGPL-3.0、GPL-3.0、MPL-2.0、MIT 等许可证文本。
- **补齐第三方来源声明**：补充 DexKit 2.3.0、Xposed API 82、REAREye 等第三方说明，并更新 COUI-Kit 17.0.0 的来源记录。
- **文档说明**：模块 README 补充许可证随包分发的说明。
- **版本显示修复**：修复设置页仍把模块版本显示为 1.0.0、导致 hook 版本状态误判的问题。
- **其余无功能性改动**：不涉及界面、手势、歌词、动画、震动、性能或稳定性逻辑变化。

## 升级说明

1. 可从 v1.0.0 及更早正式版直接覆盖安装（需使用同一发布签名）。
2. LSPosed 作用域只需要勾选 `com.xiaomi.subscreencenter`。
3. 更新后如果没有立即看到变化，重新打开一次系统背屏音乐页，或在设置里点「重启背屏应用」。
4. 本版仅补充许可证与声明，设置和功能与 1.0.0 相同。

## 安装

1. 适用于 Android 13（API 33）及以上的小米妙享背屏设备。
2. 在 LSPosed 中启用模块，作用域只勾选 `com.xiaomi.subscreencenter`。
3. 确认系统背屏设置里的「音乐服务」已打开；其它注入背屏音乐页的模块请先停用。
4. 打开桌面上的 **AliveSrear**，确认 hook 已加载，再按需设置外观、歌词、震动和帧率。
5. 用 AliveSmusic 或其它音乐 App 播放，打开系统背屏音乐页。

## 校验

- 文件：`AliveSrear-v1.0.1.apk`
- 大小：打包后填写
- SHA-256：打包后填写
- 签名证书：发布签名（非 debug 签名）
- 版本：versionName `1.0.1`，versionCode `25`，targetSdk `36`

许可证：AGPL-3.0-or-later。上游 AliveSmusic / Aura Player 等完整致谢与许可信息见根目录 [README.md](../README.md) 与 [NOTICE.md](../NOTICE.md)。
