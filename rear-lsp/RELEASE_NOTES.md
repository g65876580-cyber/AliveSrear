# AliveSrear v0.1.1

AliveSrear 是独立的 LSPosed 模块，包名 `btm.m.alivesmusic.rearhook`，不修改 AliveSmusic 主程序。本版是 **0.1.x 公开测试版**，完整功能与安装说明见 [README.md](../README.md)。

## 新增功能

- **背屏预览**：在设置页顶部实时显示当前背屏效果，可切换「控制」「歌词」「息屏」三种画面，并用示例歌曲展示，不会打断正在播放的音乐。
- **自由调整界面边界**：预览中会显示 UI 边界框；拖动框内可移动界面，拖动边框或四角可调整宽高，也可以用宽度、高度、水平、垂直四个滑杆微调。界面内容会按新尺寸自适应重排，且不会超出屏幕。
- **歌词模糊**：设置 → 歌词中新增独立开关和 0%–200% 强度滑杆；开启后，所有歌词主题统一使用该强度。

## 安装

1. 适用于 Android 13（API 33）及以上的小米妙享背屏设备。
2. 在 LSPosed 中启用模块，作用域**只勾选** `com.xiaomi.subscreencenter`。
3. 可从 v0.1.0 正式版直接覆盖安装（同一发布签名）；若装过 debug 签名旧版，请先卸载再安装本 release 版。
4. 更新后如果背屏界面没有立即变化，重新打开一次系统背屏音乐页或重启背屏服务。

## 校验

- 文件：`AliveSrear-v0.1.1.apk`
- 大小：6,111,838 字节
- SHA-256：`6f742aabf9aa74790d992d3695835abff1a6261b00fdfd7b12ddf0a338e2fa01`
- 签名证书：`CN=AliveS RearScreen, OU=Android, O=AliveS`（发布签名，非 debug 签名）
- 版本：versionName `0.1.1`，versionCode `18`，targetSdk `36`

许可证：AGPL-3.0-or-later。上游 AliveSmusic / Aura Player 等完整致谢与许可信息见根目录 [README.md](../README.md) 与 [NOTICE.md](../NOTICE.md)。
