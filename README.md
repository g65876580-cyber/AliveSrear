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
  <a href="rear-lsp/RELEASE_NOTES.md">更新说明</a> ·
  <a href="TODO.md">待办</a>
</p>

<p align="center">
  <a href="https://github.com/g65876580-cyber/AliveSrear/releases"><img src="https://img.shields.io/github/v/release/g65876580-cyber/AliveSrear?style=flat-square" alt="GitHub Release"></a>
  <img src="https://img.shields.io/badge/Platform-Android_13%2B-green?style=flat-square&logo=android" alt="Android 13+">
  <img src="https://img.shields.io/badge/License-AGPL--3.0--or--later-blue?style=flat-square" alt="License">
  <img src="https://img.shields.io/badge/Status-0.x_preview-orange?style=flat-square" alt="0.x preview">
</p>

> **0.3.0 公开测试版**：功能和界面仍在完善，欢迎试用和反馈问题；暂不接受把它当成稳定版。
>
> **非官方模块**：AliveSrear 与 AliveSmusic、Aura Player 官方没有隶属关系。

## v0.3.0 更新亮点

- **简化息屏布局**：简化息屏支持自定义封面、歌名/歌手和电量的位置与大小，并可在预览中直接拖动调整。
- **歌词与词源**：预览示例歌曲改用真实歌词，自动模式按当前播放器优先匹配对应歌词源。
- **播放器 Logo**：封面右下角可显示当前播放器的应用图标，支持单独开关。
- **3D 东京**：调整歌词字号和歌词框布局，减少裁切。
- **双击熄屏与手势**：双击背屏任意位置可只熄灭背屏；优化控制页、歌词页的手势识别和过渡模糊。
- **总开关与黑名单**：新增「启用 AliveSrear」总开关和播放器黑名单，切换后实时恢复系统音乐页，无需重启背屏服务。
- **帧率与电量**：帧率限制最低支持 1 帧；电量显示实时刷新并显示充电状态。
- **控制页模糊**：控制页「模糊」界面主题可单独调节背景模糊强度。
- **体验与修复**：优化音量与滑动切歌反馈；修复切歌时因封面网络加载导致的背屏服务崩溃。

AliveSrear 是一个**独立、非官方的 LSPosed 模块**，不修改 AliveSmusic 主程序。背屏界面与视觉样式来自 [Aura Player](https://github.com/ColdP/AuraPlayer)（ColdP 及贡献者），本模块通过 [AliveSmusic](https://github.com/1989930042-pixel/AliveSmusic) 提取这份 Compose 界面，并把它挂进小米妙享背屏的系统音乐页 `MusicControlScreenElement`，由当前活动的 `MediaSession` 驱动；不另起独立的自绘背屏窗口，减少自绘背屏被系统页面覆盖的问题。AliveSrear 自己的改动主要是注入、MediaSession 桥接、歌词/封面 helper 与设置同步。除 AliveSmusic 外，QQ 音乐、网易云音乐等其它提供 `MediaSession` 的音乐 App 也能在背屏上显示和控歌。

## 背屏截图

<p align="center">同一块背屏，不同主题和歌词氛围。</p>

<p align="center">
  <img src="rear-lsp/screenshots/back/back-01-controls-teal.webp" width="48%" alt="背屏播放控制（青绿）">
  <img src="rear-lsp/screenshots/back/back-02-lyrics-teal.webp" width="48%" alt="背屏歌词（青绿）">
</p>

<p align="center">
  <img src="rear-lsp/screenshots/back/back-03-controls-sunset.webp" width="48%" alt="背屏播放控制（落日）">
  <img src="rear-lsp/screenshots/back/back-04-lyrics-sunset.webp" width="48%" alt="背屏歌词（落日）">
</p>

<p align="center">
  <img src="rear-lsp/screenshots/back/back-05-lyrics-neon.webp" width="48%" alt="背屏歌词（霓虹）">
  <img src="rear-lsp/screenshots/back/back-06-lyrics-sepia.webp" width="48%" alt="背屏歌词（木纹）">
</p>

<p align="center">
  <img src="rear-lsp/screenshots/back/back-07-lyrics-ocean.webp" width="48%" alt="背屏歌词（深海）">
  <img src="rear-lsp/screenshots/back/back-08-controls-dark.webp" width="48%" alt="背屏播放控制（深色）">
</p>

## 设置页

![AliveSrear 设置页](rear-lsp/screenshots/settings.png)

## 功能

- **模块生效状态**：打开设置页即可看到模块 hook 是否已注入 `com.xiaomi.subscreencenter`；未检测到或仍是旧版本时会提示检查 LSPosed 作用域 / 重启背屏服务。
- **初始引导**：首次启动显示 OOBE，检查 LSPosed 注入、应用列表和可选 Root 权限；可在「关于与更新 → 初始引导」重新打开。
- **逐字歌词**：优先使用 QQ 音乐 QRC，每个字都有独立的毫秒起止时间；失败时回退网易云音乐和 LRCLIB。有真实逐字时间轴时按字扫光；只有句级 LRC 时间时整句在行首准确点亮，不再按字数平均分配伪造逐字进度。
- **歌词来源与缓存**：可选自动（QQ → 网易云 → LRCLIB）或单源；每个来源先按「完整歌名 + 完整作者」搜索，没有可用结果时再单独用歌名尝试匹配（兼容 Apple Music 等作者字段写法不标准的来源）。成功的歌词会缓存最多 100 首，在线源全部失败时回退缓存；请求失败或超时会自动退避重试。设置里显示上次结果的来源、逐字行数/总行数及是否缓存，也可手动重新搜索当前歌词（绕过缓存）。
- **歌词时机调整**：设置 → 歌词里的滑杆，范围 **-2000 ~ +2000 ms**，**50 ms** 一档。正值「延后」适合歌词早于人声，负值「提前」适合歌词晚于人声；只调整歌词时钟，进度条仍显示真实播放位置，点按歌词跳转也会换算回真实曲目位置。滑杆回到 **0 ms** 时会短震一次，方便盲调回中。
- **背屏音乐界面**：封面、歌名/歌手、播放/暂停、上一首/下一首、进度拖动与当前/总时长显示、点按封面切换歌词界面、翻译与罗马音、歌词字体导入（TTF/OTF）、相对拖动音量条及点击喇叭±调节、歌名行左右滑动切歌（可关闭震动反馈）、封面右下角播放器 Logo 开关、控制页「模糊」主题背景模糊强度调节。
- **歌词模糊**：设置 → 歌词里单独开关，并可调节 **0%–200%** 的模糊强度；开启后所有歌词主题统一使用该强度，不再沿用各主题内置倍率。
- **主题与外观**：界面主题、歌词主题、AMOLED 纯黑、颜色模式、歌词大小/行距、特殊效果、3D 东京景色与时段。所有外观均由 AliveSrear 自己的设置页决定，不会和 AliveSmusic 主应用互相覆盖。
- **背屏预览**：设置页顶部渲染真实背屏界面，支持切换「控制 / 歌词 / 息屏」；关闭「在预览中编辑界面」后预览可与真实背屏一样点击操作。有当前媒体会话时同步真实歌名、歌手、封面、歌词、进度与播放/暂停状态；没有活动歌曲时显示预设示例。设置页采用分类二级菜单，界面相关页面预览置顶并显示「背屏预览 · 页面名」，置顶时卡片下方带渐变模糊过渡。
- **界面位置与宽高**：预览里显示 UI 边界框，可拖动框内移动、拖动边框或四角像截图裁剪一样调整宽高，也可以用滑杆精调；改尺寸时界面内容会自适应重排，而不是整体拉伸；歌词特效的位移和缩放会收束在界面边界内，避免首尾字被裁掉；界面可以继续延伸到摄像头遮挡区，但边界框和 UI 都不会超出屏幕，支持一键重置。
- **零位反馈**：歌词时机、水平位置和垂直位置滑杆的中间有一道小横杠表示 0，拖到 0 时会短震一次。
- **背屏与性能**：熄屏后页面可设为保持当前、控制界面、歌词界面或简化息屏，并支持点亮后恢复熄屏前界面；简化息屏可自定义封面、歌名/歌手和电量的位置与大小；AOD / 亮屏分别限制帧率（跟随系统 / 1 / 5 / 10 / 15 / 24 / 30 / 45 / 60 / 90 / 120 帧，AOD 限制延迟 1.5 秒生效）、显示实际绘制 FPS、通过 root 重启系统背屏服务。
- **电量显示**：独立开关与位置滑杆；歌词页模糊淡出，AOD 时移动到系统时间下方，位置默认 0%；充电时在电池图标内显示闪电并实时刷新。
- **歌词页滚动**：歌名与作者行在歌词模式按「歌名完整一遍 → 回位 → 作者完整一遍 → 回位」循环滚动；长作者串能滚到最后一个名字，结束后平滑回位。左侧羽化起点固定在封面右边缘，静止时两行偏移强制归零；右侧为时间留出额外安全距离。
- **更新检查与设置备份**：可手动检查 GitHub Release（自动检查最多每 24 小时一次），只提供跳转 Release 页面的入口，不自动下载安装；支持导出/导入 JSON 设置、恢复默认设置（会清除已导入歌词字体，不影响 LSPosed 作用域）。
- **总开关与黑名单**：设置主界面顶部有「启用 AliveSrear」总开关；可将播放器加入黑名单，命中时实时恢复系统原音乐页，切换到其他播放器自动恢复。
- **双击熄屏**：双击背屏任意位置只熄灭背屏，不影响正面显示。
- **独立模块**：模块自带歌词搜索与封面 helper（模块进程联网）；LSPosed 作用域**只勾选 `com.xiaomi.subscreencenter`**。

## 安装

1. 从 [GitHub Releases](https://github.com/g65876580-cyber/AliveSrear/releases) 下载 `AliveSrear-v0.3.0.apk`，适合 Android 13（API 33）及以上的小米妙享背屏设备。
2. 安装 APK，在 LSPosed 中启用 **AliveSrear** 模块，作用域**只勾选 `com.xiaomi.subscreencenter`**。
3. 确认系统背屏设置中的「音乐服务」已打开；其它会注入背屏音乐页的模块请先停用，避免冲突。
4. 打开桌面上的 **AliveSrear**，先在顶部确认模块 hook 已加载；随后可配置外观、歌词与帧率等选项。
5. 用 AliveSmusic 或其它音乐 App 播放，打开系统背屏音乐页即可看到界面。刚安装/更新模块后，重新打开一次背屏音乐页让新代码生效。

> 手机如装过旧 debug 签名版本，需先卸载再装正式版。

详细启用步骤和故障排查见 [rear-lsp/README.md](rear-lsp/README.md)。

## 从源码构建

环境要求：JDK 21、Android SDK `platforms;android-37.2` 与 `build-tools;37.0.0`（见 [设置与 Gradle Wrapper](gradle/wrapper/gradle-wrapper.properties)）。

```bash
./gradlew :rear-lsp:assembleRelease
```

本地默认将产物写到 `~/.aura-build/AliveSrear/rear-lsp/outputs/apk/release/rear-lsp-release.apk`（由根目录 [build.gradle.kts](build.gradle.kts) 重定向）；加 `-Palive.useProjectBuildDir=true` 或设置 `GITHUB_ACTIONS=true` 时输出到 `rear-lsp/build/outputs/apk/release/`。Release 默认使用专用签名（`signing/` 与 `local.properties` 不进仓库）。

## 仓库结构

```text
rear-lsp/     LSPosed 模块：应用壳、系统音乐页注入、歌词语料/歌词源、设置桥
rear-ui/      背屏 Compose UI：界面、歌词解析与渲染、设置页
app/          上游 AliveSmusic 源码快照（背屏界面源自 Aura Player；仅作参考与来源记录，发布的模块 APK 不使用）
.github/      Issue 表单与 Pull Request 模板
```

发布用 APK 位于 GitHub Releases；本地 `dist/` 是构建产物，不纳入 Git。`v0.3.0` 为主要模块，仓库根目录保留上游项目的源码、许可证与归属记录。

## 当前限制

- 仅适用于带小米妙享背屏、支持该注入方式的小米设备；其它机型未验证。
- **0.x 快速迭代中**，界面与行为可能变化，不保证向后兼容早期内部测试版。
- QQ 音乐与网易云音乐使用非官方公开接口，可能受网络、地区或接口变化影响；逐字时间以实际返回的 QRC/YRC 为准。
- 只有句级歌词时不会出现逐字扫光；需要精确逐字效果请使用带 QRC 时间轴的歌曲。
- 歌词时机调整只能补偿线性偏差，无法修正某一句单独错拍。

## Contributors

> **本模块的代码纯 AI 编写，0 人工；引用的代码不包含在内。** 引用的第三方 / 上游代码归原作者所有，遵循各自许可证。

- [g65876580-cyber](https://github.com/g65876580-cyber)：项目作者与维护者
- [DeepSeek](https://www.deepseek.com)：AI 编程助手，参与代码、文档与调试

## 开发与测试环境

- 开发机型：小米 17 Pro（25098PN5AC）
- 系统：HyperOS 4（Android 17 / API 37）
- 环境：LSPosed、Shizuku、KernelSU

## 上游与许可证

本项目遵循 **AGPL-3.0-or-later**；上游代码与素材的版权归各原作者所有，本仓库只对背屏模块相关的修改与新增部分主张权利。完整权利声明与第三方归属见 [LICENSE](LICENSE)、[NOTICE.md](NOTICE.md)。

- [Aura Player](https://github.com/ColdP/AuraPlayer)（ColdP 及贡献者，AGPL-3.0-or-later）：背屏界面与视觉样式的原始来源。
- [AliveSmusic](https://github.com/1989930042-pixel/AliveSmusic)（AGPL-3.0-or-later）：Aura Player 的二次修改版本；本模块的 `rear-ui` 界面从它的源码中提取。
- [HyperMusicCover](https://github.com/zyl6932/HyperMusicCover) / [HyperLyrics Enhanced](https://github.com/juren233/HyperLyrics-Enhanced)：逐字歌词、QRC 解密与时间轴思路（AGPL/GPL-3.0）。
- [Miuix](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）与 [Material Design Icons](https://github.com/google/material-design-icons)（Apache-2.0）：设置页组件及部分矢量图标样式。
- [REAREye](https://github.com/killerprojecte/REAREye)（GPL-3.0）：音乐白名单定位参考。

## 反馈

欢迎在 [Issues](https://github.com/g65876580-cyber/AliveSrear/issues) 反馈问题，附上手机型号 / HyperOS 版本、模块版本、LSPosed 日志（过滤 `[AliveSmusicRear]`）与复现步骤会更容易定位。
