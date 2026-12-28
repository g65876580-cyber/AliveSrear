# AliveSrear

**Aura Player 背屏界面（经 AliveSmusic）· 非官方 LSPosed 模块**

独立、非官方的 LSPosed 模块，**不修改 AliveSmusic 主程序**，与 AliveSmusic、Aura Player
官方没有隶属关系。背屏界面与视觉样式来自 [Aura Player](https://github.com/ColdP/AuraPlayer)，
本模块通过 [AliveSmusic](https://github.com/1989930042-pixel/AliveSmusic) 提取这份
Compose 界面，并在 `com.xiaomi.subscreencenter` 的系统音乐页 `MamlView` 上注入，用当前
活动 `MediaSession` 驱动它。

背屏实拍见 [根目录 README 的截图](../README.md#背屏截图)。

当前为 **1.0.2**（正式版）。安装后桌面应用名、模块名、设置页顶部大标题与标签均为 **AliveSrear**，
启动图标使用专为背屏设计的 AliveSrear 渐变标（自适应图标 + 传统密度图标）。

## 功能

- 覆写系统音乐页：在 `MusicControlScreenElement` 初始化后把 UI 作为 `MamlView`
  的覆盖层挂入；验证宿主运行在背屏 `display=1`，不会挂到主屏。
- MediaSession 桥：读取活动会话的标题、歌手、封面、时长、播放状态和进度，
  支持播放/暂停、上一首/下一首、拖动进度；任意有 MediaSession 的应用都可作为数据源。
- 音乐白名单：保留 AliveSmusic 的系统音乐页白名单 hook，目前固定加入
  `btm.m.alivesmusic`。
- 封面：支持 MediaMetadata 的 bitmap、标准 artwork URI 以及 AliveSmusic 的
  `"artwork"` 自定义字段；HTTP/自定义封面由模块自带的 helper ContentProvider
  取回并缩放到本地文件后交给 UI。
- 歌词：自动搜索，模块进程联网，先通过 QQ 音乐取逐字 QRC（每个字带毫秒起止时间），
  搜不到或取词失败时再依次回退网易云与 LRCLIB；宿主通过 `RearDataProvider`
  获取歌词并使用 AliveSmusic 的 `LyricParse` 解析后显示。支持翻译、罗马音、
  歌词字体导入（TTF/OTF）和恢复默认字体。
- 歌词缓存与换源：成功歌词会写入最多 100 首的持久缓存，全部在线源失败时回退缓存；
  设置页可选「自动 / QQ / 网易云 / LRCLIB」并显示上次歌词来源、逐字行数和缓存状态；
  「重新搜索当前歌词」按当前来源强制重试。手动重搜会跳过缓存。每个来源先用
  「歌名 + 完整作者」搜索，没有可用结果时再用只含歌名的关键词尝试匹配；请求失败或超时会自动退避重试，避免单次失败后该首歌一直没歌词。
- 逐字与逐句诚实区分：有 QRC 时间轴时逐字扫光；源只有句级 LRC 时不再按字数
  平分时长伪造逐字进度，整句在准确的行首时间点亮。日志会输出逐字行数与字数标记，
  可据此核对实际使用的数据源。
- 歌词时机调整：设置页「歌词」里的滑杆可在 **-2000 ~ +2000 ms** 间以 **50 ms** 步进微调。
  正值让高亮**延后**（歌词比人声早时调大），负值让高亮**提前**（歌词比人声晚时调小）；
  只平移歌词时钟，播放进度条仍显示真实位置，点按歌词跳转也会自动换算回真实曲目时间。
- 主题与播放页设置：界面主题、歌词主题、AMOLED 纯黑、颜色模式、歌词大小、
  行距、翻译/发音、音量控件、左右滑动切歌、特殊效果等均由本设置页独立配置并实时同步；
  不再提供“主题跟随主屏幕”开关，不会反向覆盖你在这里选的外观。
- 背屏预览与「界面边界」：设置页可用真实播放内容实时预览控制 / 歌词 / AOD 画面——有当前媒体会话（包括暂停）时同步歌名、歌手、封面、歌词、进度和播放状态，没有活动歌曲时显示示例歌曲；预览只展示、不控制真实播放。往下滚动设置时，预览画面与模式切换固定在屏幕顶部；边界编辑仍在预览画面内拖动，宽度/高度/位置滑杆收在下方「界面位置与宽高」区域。置顶时卡片下方带渐变模糊过渡。内容会自适应重排，歌词特效的位移和缩放会收束在边界内；界面允许延伸到摄像头遮挡区，但边界框和 UI 不会超出屏幕，支持重置。
- 模块生效状态：hook 注入 `com.xiaomi.subscreencenter` 后、宿主 `Application` 就绪时立即通过 Provider 向设置页上报版本和时间，不需要先打开音乐页；设置页顶部显示已加载 / 旧版本 / 尚未检测到加载。
- 歌词页滚动：仅歌词模式的歌名与作者行依次滚动，静止时偏移强制归零；左侧羽化从封面右边缘开始，右侧时间区额外留安全距离；长作者串可完整滚到结尾，结束后平滑回位。控制页与 AOD 保持原布局。
- 更新检查与设置备份：设置页可检查 GitHub Release（最多每 24 小时自动检查一次，手动可立即检查），发现新版只提供跳转 Release 页面的入口；支持导出/导入 JSON 设置（不含字体文件与歌词缓存）和恢复默认设置。
- 歌词时机、水平位置和垂直位置滑杆在 0 处显示中心横杠，拖到 0 时会短震一次。
- 歌词模糊：可单独开启/关闭，并调节 0%–200% 的模糊强度；开启后所有歌词主题统一使用该强度。
- 「息屏显示」：开启「简化息屏显示」时，背屏进入 AOD 显示封面和歌名；
  关闭时息屏后保持正常界面。模块不会强制背屏常亮。
- 「帧率限制」：AOD 和亮屏分开设置，可选跟随系统 / 30 / 45 / 60 / 90 / 120 帧。
  只由背屏自身是否处于 AOD 决定，主屏状态不参与；由宿主进程的
  `Choreographer` 软件跳帧实现，不修改系统显示刷新率。
- 「显示帧率信息」：在背屏右下角显示实际绘制 FPS 和当前上限，便于验证。
- 「重启背屏应用」：通过 root 执行 `am force-stop` 后重新启动系统背屏 launcher。
- 设置由模块的 `RearDataProvider` 同步给背屏进程；设置变化通过
  ContentObserver 实时应用，页面重新挂载时也会重新读取。

## 构建

Debug：

```bash
./gradlew :rear-lsp:assembleDebug
```

Release：

```bash
./gradlew :rear-lsp:assembleRelease
```

APK 位于：

```text
~/.aura-build/AliveSrear/rear-lsp/outputs/apk/debug/rear-lsp-debug.apk
~/.aura-build/AliveSrear/rear-lsp/outputs/apk/release/rear-lsp-release.apk
```

本地如需输出到项目内的 `build/` 目录，可加 `-Palive.useProjectBuildDir=true`。

### Release 签名

Release 签名按 Gradle 属性 → 环境变量 → `local.properties` 的顺序读取：

| Gradle 属性 | 环境变量 | local.properties | 说明 |
| --- | --- | --- | --- |
| `releaseStoreFile` | `KEYSTORE_FILE` | `releaseStoreFile` | keystore 路径（相对项目根目录） |
| `releaseStorePassword` | `KEYSTORE_PASSWORD` | `releaseStorePassword` | keystore 密码 |
| `releaseKeyAlias` | `KEY_ALIAS` | `releaseKeyAlias` | 密钥别名 |
| `releaseKeyPassword` | `KEY_PASSWORD` | `releaseKeyPassword` | 密钥密码 |

本机已生成专用发布密钥 `signing/alives-rear-release.jks`，凭据保存在被 git 忽略的
`local.properties` 中；请务必备份 keystore 与密码，丢失后无法覆盖升级已安装版本。
未配置签名时，Release 会回落到 debug 签名，仅适合本地直接安装验证，不要当正式发布包。

## 在设备上启用

1. 安装 APK。
2. 在 LSPosed 中启用模块，作用域只勾选 `com.xiaomi.subscreencenter`。
3. 确认背屏设置里的「音乐服务」开关打开。
4. 禁用其它会注入背屏音乐页的模块，避免抢占同一页面。
5. 桌面会出现「AliveSrear」应用，打开设置页底部显示版本 1.0.2。
   点击「重启背屏应用」会请求 root 权限并强制重启系统背屏服务；如果失败，手动重启。
6. 使用 AliveSmusic 或其它音乐 App 播放，打开背屏系统音乐页。
7. 在「AliveSrear」应用里可修改背屏界面、歌词、歌词时机偏移、息屏显示和帧率设置。
8. 在「帧率限制」中设置 AOD / 亮屏帧率；打开「显示帧率信息」可在背屏右下角确认实际 FPS。
9. 「息屏显示」中关闭「简化息屏显示」后，息屏时保持正常界面；开启后在背屏 AOD 时显示简化界面。模块不会强制背屏常亮。

## 排查

LSPosed 日志过滤 `[AliveSmusicRear]`：

- `已挂接系统音乐页 display=1`：UI 覆盖层已挂载。
- `hook 已加载，上报生效状态`：模块 hook 已注入当前背屏进程，设置页顶部状态会更新。
- `selected session <package>`：MediaSession 桥选中了当前播放应用。
- `lyrics loaded (<行数> lines, <逐字行数> word-timed, qq-qrc)`：已取得逐字时间轴；
  若显示 `qq-lrc`、`netease` 或 `lrclib` 且 `word-timed` 为 0，则该曲只有句级时间。
- `qq <id> ...: <行数> lines, <字数标记> word marks`：QQ QRC 解密解析统计。
- `MusicControl 的 getViewManager 为空`：找到音乐元素但没拿到 MamlView。
- `跳过主屏上的音乐页`：找到的是 display 0 的页面。
- `创建背屏界面失败: ...`：UI 库或资源加载失败，需要完整异常。
- `帧率目标=...` / `FPS divisor=...`：软件帧率限制收到目标并应用。
- `root restart exit=... output=...`：模块设置页 root 重启命令的结果。
- 完全没有 `已挂接`：确认作用域、宿主版本以及其他注入背屏音乐页的模块。

## 许可与致谢

- 背屏 UI 与视觉样式来自 [Aura Player](https://github.com/ColdP/AuraPlayer)（ColdP 及贡献者，
  AGPL-3.0-or-later）；本模块通过 [AliveSmusic](https://github.com/1989930042-pixel/AliveSmusic)
  （Aura Player 的二次修改版本，AGPL-3.0-or-later）提取。
- 音乐白名单的定位方式参考了 [REAREye](https://github.com/killerprojecte/REAREye)（GPL-3.0）。
- 界面组件使用 [Miuix](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）。
- 模块 APK 已随包附带 `assets/NOTICE.md` 和 `assets/licenses/` 下的许可证文本；完整来源与修改记录见仓库根目录 [NOTICE.md](../NOTICE.md)。发布时请同时提供对应版本的源码链接。

## 使用 GitHub Actions 打包发布

仓库已配置 `.github/workflows/release.yml`，推 tag 后由 GitHub 服务器构建、签名并创建 **draft release**（草稿），确认后手动发布。

发布前在 GitHub 仓库的 `Settings → Secrets and variables → Actions` 添加：

- `RELEASE_KEYSTORE_BASE64`：release keystore 文件的 Base64 文本
- `RELEASE_STORE_PASSWORD`：keystore 密码
- `RELEASE_KEY_ALIAS`：签名 key 的 alias
- `RELEASE_KEY_PASSWORD`：签名 key 的密码

生成 Base64（任选其一）：

```bash
base64 -w 0 your-release.jks
```

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("your-release.jks"))
```

发布步骤：

```bash
git tag v1.0.2
git push origin v1.0.2
```

workflow 会校验 tag 与 `versionName` 一致，构建 release APK，校验 `AndroidManifest` 和签名，生成 SHA-256，并创建带 APK、校验文件、`LICENSE` 和 `NOTICE.md` 的草稿 release。确认无误后再在 GitHub 上点击发布。

也可以在 Actions 页面手动运行 `Release` workflow，输入已存在的 tag。workflow 不会把 keystore 提交进仓库。
