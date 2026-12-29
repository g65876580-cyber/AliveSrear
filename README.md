<p align="center">
  <img src="rear-lsp/src/main/res/mipmap-xxxhdpi/ic_alivesrear.png" alt="AliveSrear 图标" width="128">
</p>

<h1 align="center"><strong>AliveSrear</strong></h1>

<p align="center"><strong>因为 Aura Player 的背屏太好看了，所以我把它从 AliveSmusic 里单独抠了出来。</strong></p>

<p align="center">非官方 LSPosed 模块 · 不修改 AliveSmusic · 支持 MediaSession 的音乐 App 都能用</p>

<p align="center">
  <a href="https://github.com/g65876580-cyber/AliveSrear/releases">下载</a> ·
  <a href="https://github.com/g65876580-cyber/AliveSrear/issues">问题反馈</a> ·
  <a href="rear-lsp/README.md">模块文档</a> ·
  <a href="rear-lsp/RELEASE_NOTES.md">更新说明</a>
</p>

<p align="center">
  <a href="https://github.com/g65876580-cyber/AliveSrear/releases"><img src="https://img.shields.io/github/v/release/g65876580-cyber/AliveSrear?style=flat-square" alt="GitHub Release"></a>
  <img src="https://img.shields.io/badge/Platform-Android_13%2B-green?style=flat-square&logo=android" alt="Android 13+">
  <img src="https://img.shields.io/badge/License-AGPL--3.0--or--later-blue?style=flat-square" alt="License">
  <img src="https://img.shields.io/badge/Status-1.0.4-green?style=flat-square" alt="1.0.4">
</p>

> **非官方模块**：AliveSrear 与 AliveSmusic、Aura Player 官方没有隶属关系。

## 背屏截图

<p align="center">
  <img src="rear-lsp/screenshots/back.png" width="100%" alt="AliveSrear 背屏控制页">
</p>

## 设置页

![AliveSrear 设置页](rear-lsp/screenshots/settings.png)

## 功能

- **背屏音乐界面**：封面、歌名/歌手、播放进度、上一首/播放暂停/下一首、音量条与时长显示。
- **界面主题**：流光、流光模糊、模糊、颜色、全屏、Material、One；支持 AMOLED 纯黑、明暗模式、背景模糊和多种歌词主题。
- **手势操作**：歌名上滑进入歌词页、下滑返回控制页、左右滑切歌；单击专辑图切换控制/歌词页；双击背屏熄屏；点击歌词跳转；拖动进度条和音量条。
- **歌词**：QQ 音乐逐字 QRC、网易云音乐、LRCLIB 自动回退；支持歌词时机偏移、字号、行距、翻译、罗马音、模糊强度、自定义字体和歌词滚动；控制页歌手行可切换显示逐字歌词。
- **触觉反馈**：播放/暂停、上一首/下一首、滑动切歌、音量按钮和阈值/切歌提交均有震动；支持总开关和滑动切歌震动子开关。
- **设置与预览**：毛玻璃设置页、真实背屏悬浮预览、控制/歌词/息屏预览切换、界面位置与宽高调整、OOBE 引导、预测返回手势。
- **外观细节**：充电时电池绿色填充、闪电黄色；封面异步加载模糊渐变；播放器 Logo 开关。
- **息屏与 AOD**：保持当前页面、控制页、歌词页或简化息屏；简化息屏封面/歌词/电量可拖动缩放；可选点亮后恢复息屏前页面。
- **性能与帧率**：AOD/亮屏独立帧率限制、实际 FPS 显示、背屏宿主空闲时停止媒体轮询。
- **兼容与扩展**：播放器黑名单、模块总开关、多播放器 `MediaSession` 支持、歌词源选择与缓存、设置导入/导出、恢复默认设置、GitHub Release 更新检查。
- **可选 Root**：在设置中一键重启背屏服务；没有 Root 时可手动重新打开背屏音乐页。

## 安装

1. 安装 APK，在 LSPosed 中启用 **AliveSrear**，作用域**只勾选** `com.xiaomi.subscreencenter`。
2. 确认系统背屏设置中的「音乐服务」已打开，并停用其它会注入背屏音乐页的模块。
3. 打开桌面上的 **AliveSrear**，确认模块 hook 已加载，再按需配置。
4. 播放音乐并打开系统背屏音乐页。

> 如装过旧 debug 签名版本，请先卸载再安装正式版。

## 说明

- 支持 Android 13（API 33）及以上的小米妙享背屏设备。
- **本模块的代码纯 AI 编写，0 人工；引用的代码不包含在内。** 作者负责产品方向、交互设计、真机测试与维护。
- 许可证：AGPL-3.0-or-later；上游与第三方致谢见 [NOTICE.md](NOTICE.md)。
