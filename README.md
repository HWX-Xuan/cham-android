# Cham · 查无

[English](#english) · [简体中文](#简体中文)

Cham（中文名「查无」）用一个开关切换整台设备的**时区**和**系统语言**。Android 版与
[Windows 版](../cham-windows) 共用同一套国家 / 时区 / 语言数据。

> **状态：0.2.0（M4）** — 数据层、IP 共识、Shizuku / root 切换、Material 3 主界面、
> 常驻通知与快捷设置磁贴都已落地，并在 vivo V2547A（Android 17）上逐项跑通。
> 待办：签名发布包、应用内引导页打磨、README 截图更新。

## 截图 · Screenshots

| 首页 · Home | 国家详情 · Country | 设置 · Settings |
| --- | --- | --- |
| ![首页](docs/screenshots/home.png) | ![国家详情](docs/screenshots/country-sheet.png) | ![设置](docs/screenshots/settings.png) |

| 常驻通知 · Notification | 快捷设置磁贴 · Tile |
| --- | --- |
| ![通知](docs/screenshots/notification.png) | ![磁贴](docs/screenshots/tile.png) |


## 简体中文

### 现在能做什么

- **247 个国家/地区、139 个时区、1021 条语言记录**：中文名、母语名、拼音（全拼 + 首字母）、ISO 代码、UTC 偏移。
- **自动识别 IP**：同时问 6 个公开接口（ipwho.is、geo.js、freeipapi、country.is、ipapi.co、ipinfo.io），
  5 秒单请求、8 秒总超时；只有国家一致时才自动采用，冲突时列出候选让你选，绝不瞎猜。
  也可以手动输入 IP。
- **切换时区 + 语言**：通过 Shizuku 或 root 执行 `cmd alarm set-timezone` /
  `cmd locale set-device-locale`，随后**回读校验**；时区回读失败会退回 `setprop`。
  语言接口不可用（Android 13 以下）时提示并给出「打开系统语言设置」按钮。
- **收藏与常用**：星标收藏国家，首页可只看常用；右键（长按）列表项即可收藏/取消。
- **常驻通知**：通知栏显示 `当前时区 · 当前语言`，带「识别并切换」按钮，点击进入应用。
- **快捷设置磁贴**：下拉快捷面板一键识别并切换，磁贴副标题显示当前时区。
- **外观**：Material 3，深/浅色/跟随系统，使用变色龙品牌色（不是动态取色），中英双语随系统。

### 安装

需要 Android 8.0 及以上（切换功能需要 Android 13+ 的 `cmd locale`）。

```pwsh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

国产 ROM（vivo / OPPO / 小米）首次通过 adb 安装会弹「外部来源应用」提示，点 **继续安装**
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
```

APK：`app/build/outputs/apk/debug/app-debug.apk`

单元测试：`./gradlew :app:testDebugUnitTest`（42 个用例，覆盖 IP 共识、接口解析、设置仓储）。

### 隐私

所有数据只存在本机（DataStore）。IP 查询是直接连第三方接口，除这些接口本身外不经过任何服务器；
不采集、不上报、不埋点。

### 许可

MIT，见 [LICENSE](LICENSE)。第三方组件与数据来源见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

签名发布包的步骤见 [docs/SIGNING.md](docs/SIGNING.md)；`dist/` 里的预览包由调试密钥签名，仅供试用。

## English

### What it does

- **247 countries, 139 time zones, 1021 language records** with Chinese and native
  names, pinyin (full and initials), ISO codes and UTC offsets.
- **IP detection** asks six public providers in parallel (5 s each, 8 s total) and
  only auto-applies when they agree on the country; conflicts are shown as
  candidates. Manual IP entry is supported too.
- **Switching** runs `cmd alarm set-timezone` and `cmd locale set-device-locale`
  through Shizuku or root, then **reads the value back**; the time zone falls back
  to `setprop` if the readback disagrees. When `cmd locale` is unavailable
  (Android < 13) the UI offers a button to open the system language settings.
- **Favourites**, a favourites-only filter, and long-press to star a country.
- **Ongoing notification** with the current `zone · language` and a
  “Detect and switch” action.
- **Quick Settings tile** that detects and switches in one tap, with the current
  time zone as its subtitle.
- **Material 3** with the chameleon brand palette (no dynamic colour), light,
  dark or system, English and Chinese following the system locale.

### Install

Android 8.0+ (switching needs the `cmd locale` interface of Android 13+).

```pwsh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Permissions

Cham is not a system app, so it needs a shell identity:

1. **Shizuku (recommended)** — install [Shizuku](https://shizuku.rikka.app/),
   start it once via wireless debugging, then in Cham open Settings → Switching
   permission → *Grant in Shizuku* → *Refresh*.
2. **root** — `su -c` is used directly; Settings shows “root”.

Without either, Cham only opens the system settings instead of pretending to switch.

### Build and test

JDK 17 and Android SDK 35 (build-tools 35.0.0).

```pwsh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

### License

MIT, see [LICENSE](LICENSE). Third-party components and data sources are listed in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
