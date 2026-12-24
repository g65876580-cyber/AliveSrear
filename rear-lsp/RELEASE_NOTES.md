# AliveSrear v0.2.0

AliveSrear 是独立的 LSPosed 模块，包名 `btm.m.alivesmusic.rearhook`，不修改 AliveSmusic 主程序。本版是 **0.2.x 公开测试版**，完整功能与安装说明见 [README.md](../README.md)。

## 更新内容

- **熄屏后页面**：新增熄屏后页面设置，可选择控制、歌词或简化息屏，并可设置点亮后是否恢复熄屏前界面。
- **音量调节**：优化音量加减与拖动体验。
- **手势交互**：优化背屏左右/上下滑动手势，减少误触发系统相机和卡片切换，同时保留边缘侧滑返回与底部上滑退出卡片。
- **滑动切歌**：优化跟手位移、模糊提示和回弹反馈，并新增「滑动切歌震动」开关。

## 安装

1. 适用于 Android 13（API 33）及以上的小米妙享背屏设备。
2. 在 LSPosed 中启用模块，作用域**只勾选** `com.xiaomi.subscreencenter`。
3. 可从 v0.1.0 / v0.1.1 / v0.1.2 / v0.1.3 / v0.1.4 正式版直接覆盖安装（同一发布签名）；若装过 debug 签名旧版，请先卸载再安装本 release 版。
4. 更新后如果背屏界面没有立即变化，重新打开一次系统背屏音乐页或重启背屏服务。

## 校验

- 文件：`AliveSrear-v0.2.0.apk`
- 大小：6,459,085 字节
- SHA-256：`e89ee9debfbe11b3b58be7c25625837be280baab6cd86e0971d7db6535e85d40`
- 签名证书：`CN=AliveS RearScreen, OU=Android, O=AliveS`（发布签名，非 debug 签名）
- 版本：versionName `0.2.0`，versionCode `22`，targetSdk `36`

许可证：AGPL-3.0-or-later。上游 AliveSmusic / Aura Player 等完整致谢与许可信息见根目录 [README.md](../README.md) 与 [NOTICE.md](../NOTICE.md)。
