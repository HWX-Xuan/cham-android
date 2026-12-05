# Cham · 查无

[简体中文](#简体中文) · [English](#english)

一个开关，把整台设备的**时区**和**系统语言**一起换掉。Android 版与
[Windows 版](../cham-windows) 共用同一套国家 / 时区 / 语言数据（247 个国家、139 个时区、
1021 条语言记录）。

> **状态：0.2.0（M4）** — 数据层、IP 共识、Shizuku / root 切换、Material 3 界面、
> 常驻通知与快捷设置磁贴都已落地，并在 vivo V2547A（Android 17）上逐项跑通。
> 待办：签名发布包、发布 tag。

## 截图 · Screenshots

| 首页 · Home | 国家详情 · Country | 设置 · Settings |
| --- | --- | --- |
| ![首页](docs/screenshots/home.png) | ![国家详情](docs/screenshots/country-sheet.png) | ![设置](docs/screenshots/settings.png) |

| 常驻通知 · Notification | 快捷设置磁贴 · Tile |
| --- | --- |
| ![通知](docs/screenshots/notification.png) | ![磁贴](docs/screenshots/tile.png) |

## 简体中文

### 现在能做什么

- **247 个国家 / 地区、139 个时区、1021 条语言记录**：中文名、母语名、拼音（全拼 + 首字母）、
  ISO 代码、UTC 偏移、国家旗帜。
- **自动识别 IP**：同时问 6 个公开接口（ipwho.is、geo.js、freeipapi、country.is、ipapi.co、
  ipinfo.io），单请求 5 秒、总超时 8 秒；只有国家一致时才自动采用，冲突时列出候选让你选，
  绝不瞎猜。也可以手动输入 IP。
- **切换时区 + 语言**：通过 Shizuku 或 root 执行 `cmd alarm set-timezone` /
  `cmd locale set-device-locale`，随后**回读校验**；时区回读失败会退回 `setprop`；语言接口
  不可用（Android 13 以下）时给出「打开系统语言设置」按钮。
- **收藏与常用**：星标收藏国家，首页默认进入「常用」，长按列表项即可收藏 / 取消；
  常用列表可用行内箭头上下排序。
- **每个国家一份配置**：详情页可分别关闭「切换时区」或「切换语言」，设置随国家保存，
  默认两项都开——只想换时区、不改系统语言的国家这样处理。
- **界面语言**：跟随系统 / 固定中文 / 固定 English；首页右上角的「文 A」直达系统语言设置。
- **常驻通知**：通知栏显示 `当前时区 · 当前语言`，带「识别并切换」按钮。
- **快捷设置磁贴**：点一下按常用顺序轮换切换（可设定参与轮换的国家数 1–5，像桌面版一样），
  磁贴图标是变色龙简笔画。
- **外观**：Material 3，深 / 浅 / 跟随系统，使用变色龙品牌色（不是动态取色），中英双语随系统。

### 实机验证（vivo V2547A / Android 17 / OriginOS）

| 项目 | 结果 |
| --- | --- |
| 时区切换 | `Asia/Shanghai` → `Asia/Tokyo`，状态栏时间同步变化，回读一致 ✅ |
| 语言切换 | `zh-Hans-CN` → `ja-JP` → 再切回 `zh-Hans-CN`，往返都成功 ✅ |
| 无权限降级 | 未授权时给出「切换系统设置需要 Shizuku 或 root」并附「设置」入口 ✅ |
| 常驻通知 | 可见、不可划掉，点击回到应用 ✅ |
| 快捷设置磁贴 | 按常用顺序轮换：中国 → 美国（en-US）→ 日本（ja-JP）→ 中国（zh-Hans-CN）✅ |
| 单国配置 | 关掉「切换语言」后切到中国，时区变、语言保持 `en-US` 不变 ✅ |
| release 构建 | R8 + resource shrink 后安装启动正常 ✅ |

### 安装

需要 Android 8.0 及以上（切换功能需要 Android 13+ 的 `cmd locale`）。

从 [Releases](https://github.com/HWX_Xuan/cham-android/releases) 下载 `Cham-0.3.1.apk`：

```pwsh
adb install -r Cham-0.3.1.apk
```

签名证书 SHA-256：`4F:2B:DE:43:E1:B5:12:DE:4A:A4:CC:33:CC:E3:56:6B:DF:14:4D:15:97:3D:2D:95:9F:56:F4:3A:86:B5:5B:4C`。
签名材料不在仓库中，构建与签名步骤见 [docs/SIGNING.md](docs/SIGNING.md)。

国产 ROM（vivo / OPPO / 小米）首次通过 adb 安装会弹「外部来源应用」提示，点**继续安装**
并完成身份验证即可。若出现 `INSTALL_FAILED_ABORTED: User rejected permissions`，
说明手机上的弹窗被取消或超时，重新执行安装并在手机上点确认。

### 授予切换权限

Cham 不在系统分区，必须借助以下任一方式获得 shell 身份：

1. **Shizuku（推荐，无需 root）**
   - 安装 [Shizuku](https://shizuku.rikka.app/)；
   - 按 Shizuku 的指引用「无线调试」启动一次服务；
   - 回到 Cham → 设置 → 切换权限 → **在 Shizuku 中授权** → **刷新**，状态变为「Shizuku」。
2. **root**：已 root 的设备直接可用 `su -c`，设置页会显示「root」。

两者都没有时，Cham 只能帮你打开系统设置，不会假装切换成功。

### 构建

需要 JDK 17 与 Android SDK 35（build-tools 35.0.0）。

```pwsh
$env:JAVA_HOME  = "C:\path\to\jdk17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

APK：`app/build/outputs/apk/debug/app-debug.apk`。单元测试 42 个，覆盖 IP 共识、接口解析、
设置仓储与权限后端。

### 隐私

所有数据只存在本机（DataStore）。IP 查询是直接连第三方接口，除这些接口本身外不经过任何
服务器；不采集、不上报、不埋点。

### 许可

MIT，见 [LICENSE](LICENSE)。第三方组件与数据来源见
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。签名发布包的步骤见
[docs/SIGNING.md](docs/SIGNING.md)；`dist/` 里的预览包由调试密钥签名，仅供试用。

## English

Cham flips the **system time zone** and **system language** with a single switch. It ships the
same country / zone / language data as the Windows build: 247 countries, 139 zones and 1021
language records.

- **IP detection**: six public endpoints in parallel (5 s each, 8 s overall). Only a unanimous
  country is applied; disagreements are shown as candidates. Manual IP entry is supported.
- **Switching**: `cmd alarm set-timezone` and `cmd locale set-device-locale` through Shizuku or
  root, always read back and verified, with a `setprop` fallback for the zone.
- **UI**: Material 3, light / dark / system, chameleon brand colour, Chinese and English.
- **Always-on notification** and a **quick settings tile**: each tap on the tile moves to the next
  favourite country, with a configurable cycle size (1–5).
- **Per-country profile**: turn time-zone and language switching on or off for each country.
- **App language**: follow the system, or pin Cham to Chinese or English.

Runtime notes: Android 8.0+ to install, Android 13+ to switch language. Grant Shizuku from
Settings → Switching permission, or run as root. Without either, Cham opens the system settings
instead of pretending.

Build with JDK 17 and Android SDK 35: `./gradlew :app:assembleDebug` and
`./gradlew :app:testDebugUnitTest`. MIT licensed; see
[docs/SIGNING.md](docs/SIGNING.md) for release signing.
