# AliveSrear v0.1.4

AliveSrear 是独立的 LSPosed 模块，包名 `btm.m.alivesmusic.rearhook`，不修改 AliveSmusic 主程序。本版是 **0.1.x 公开测试版**，完整功能与安装说明见 [README.md](../README.md)。

## 更新内容

- **初始引导**：首次启动显示 OOBE，检查 LSPosed 注入、应用列表与 Root 权限，并展示预览与基础操作提示。
- **设置页分类**：设置项整理为二级菜单。
- **播放控制页**：移除底部歌词、收藏、循环按钮，点按封面切换歌词界面。
- **预览修复**：修复预览无法操作的问题（预览控制依然按设计对系统进行操作）。
- **滑动切歌**：增加动画反馈。
- **封面切换**：新增模糊渐变过渡动画。
- **其它**：新增播放时间与电量显示；进度/音量改为相对拖动，音量按钮可点击加减；AOD 帧率限制延迟生效。

## 安装

1. 适用于 Android 13（API 33）及以上的小米妙享背屏设备。
2. 在 LSPosed 中启用模块，作用域**只勾选** `com.xiaomi.subscreencenter`。
3. 可从 v0.1.0 / v0.1.1 / v0.1.2 / v0.1.3 正式版直接覆盖安装（同一发布签名）；若装过 debug 签名旧版，请先卸载再安装本 release 版。
4. 更新后如果背屏界面没有立即变化，重新打开一次系统背屏音乐页或重启背屏服务。

## 校验

- 文件：`AliveSrear-v0.1.4.apk`
- 大小：6,442,697 字节
- SHA-256：`09bd36f3d181bf9b2f315cc25b8e4fa79db7613119244e9608c4e3edaef20cbf`
- 签名证书：`CN=AliveS RearScreen, OU=Android, O=AliveS`（发布签名，非 debug 签名）
- 版本：versionName `0.1.4`，versionCode `21`，targetSdk `36`

许可证：AGPL-3.0-or-later。上游 AliveSmusic / Aura Player 等完整致谢与许可信息见根目录 [README.md](../README.md) 与 [NOTICE.md](../NOTICE.md)。
