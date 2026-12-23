# AliveSrear v0.1.2

AliveSrear 是独立的 LSPosed 模块，包名 `btm.m.alivesmusic.rearhook`，不修改 AliveSmusic 主程序。本版是 **0.1.x 公开测试版**，完整功能与安装说明见 [README.md](../README.md)。

## 修复

- 关闭「简化息屏显示」后，模块不再强制背屏保持点亮；息屏与 AOD 行为交还系统。
- 修正「简化息屏显示」设置项说明，不再提示关闭后会保持常亮。
- 歌词页歌名现在会为右上角时间预留安全间距；歌名过长时会在缩短后的范围内滚动，不再被时间遮住。

## 安装

1. 适用于 Android 13（API 33）及以上的小米妙享背屏设备。
2. 在 LSPosed 中启用模块，作用域**只勾选** `com.xiaomi.subscreencenter`。
3. 可从 v0.1.0 / v0.1.1 正式版直接覆盖安装（同一发布签名）；若装过 debug 签名旧版，请先卸载再安装本 release 版。
4. 更新后如果背屏界面没有立即变化，重新打开一次系统背屏音乐页或重启背屏服务。

## 校验

- 文件：`AliveSrear-v0.1.2.apk`
- 大小：6,111,842 字节
- SHA-256：`dedec29b5fffd305ac9fd70c2e6841730929b14549c0158e8db8fce8984ea38e`
- 签名证书：`CN=AliveS RearScreen, OU=Android, O=AliveS`（发布签名，非 debug 签名）
- 版本：versionName `0.1.2`，versionCode `19`，targetSdk `36`

许可证：AGPL-3.0-or-later。上游 AliveSmusic / Aura Player 等完整致谢与许可信息见根目录 [README.md](../README.md) 与 [NOTICE.md](../NOTICE.md)。
