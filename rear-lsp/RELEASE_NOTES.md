# AliveSrear v0.1.3

AliveSrear 是独立的 LSPosed 模块，包名 `btm.m.alivesmusic.rearhook`，不修改 AliveSmusic 主程序。本版是 **0.1.x 公开测试版**，完整功能与安装说明见 [README.md](../README.md)。

## 更新内容

- **模块生效状态**：设置页顶部显示模块 hook 是否已注入、加载版本和时间，不再需要先播放音乐才检测。
- **歌词缓存与换源**：成功歌词持久缓存（最多 100 首），在线源失败时回退缓存；支持自动 / QQ / 网易云 / LRCLIB 换源、手动重搜和超时自动重试。
- **歌词搜索与滚动**：自动搜索失败时再单独按歌名匹配；歌词页歌名/作者依次滚动，长作者串可完整滚完并平滑回位。
- **预览置顶**：预览显示真实歌曲内容；向下滚动时固定在屏幕顶部并替换标题栏，卡片下方带渐变模糊过渡；设置页移除返回按钮。
- **播放控制页精简**：移除底部歌词/收藏/循环按钮，点按封面切换歌词界面、点按标题区域返回；进度条与播放按钮重新排版。
- **设置增强**：支持检查更新、导出/导入设置和恢复默认设置，以及歌词时机滑杆、零位震动等调整。

## 安装

1. 适用于 Android 13（API 33）及以上的小米妙享背屏设备。
2. 在 LSPosed 中启用模块，作用域**只勾选** `com.xiaomi.subscreencenter`。
3. 可从 v0.1.0 / v0.1.1 / v0.1.2 正式版直接覆盖安装（同一发布签名）；若装过 debug 签名旧版，请先卸载再安装本 release 版。
4. 更新后如果背屏界面没有立即变化，重新打开一次系统背屏音乐页或重启背屏服务。

## 校验

- 文件：`AliveSrear-v0.1.3.apk`
- 大小：6,177,378 字节
- SHA-256：`c8656d7ad9ba020bded08a0af37d477823a35244a437d99f0bcb442d57631d36`
- 签名证书：`CN=AliveS RearScreen, OU=Android, O=AliveS`（发布签名，非 debug 签名）
- 版本：versionName `0.1.3`，versionCode `20`，targetSdk `36`

许可证：AGPL-3.0-or-later。上游 AliveSmusic / Aura Player 等完整致谢与许可信息见根目录 [README.md](../README.md) 与 [NOTICE.md](../NOTICE.md)。
