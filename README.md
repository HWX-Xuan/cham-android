# Cham

只需点击一个开关，换掉整台 Android 设备的**时区**和**系统语言**。

![License: MIT](https://img.shields.io/badge/license-MIT-19A7B8.svg)

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84.svg)

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF.svg)

![Material 3 Expressive](https://img.shields.io/badge/Material%203-Expressive-0F9D74.svg)

[简体中文](#简体中文) · [English](#english)

<sub>本软件依旧使用deepseek v4.1 flash 1017大肥鱼制造，能工智人提供初期审核与环境，Claude Sonnet 5.5提供总框架。燃烧约100M Token 鲸元。并由安卓极其猫🐱基米氖提供Material Design 3 Expressive界面重构😻！</sub>


## 截图 · Screenshots

| 首页 · Home | 国家详情 · Country | 设置 · Settings |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.png" width="240" alt="Home" /> | <img src="docs/screenshots/country-sheet.png" width="240" alt="Country" /> | <img src="docs/screenshots/settings.png" width="240" alt="Settings" /> |

| 设置 · 行为与开关 | 常驻通知 · Notification | 快捷设置磁贴 · Tile |
| :---: | :---: | :---: |
| <img src="docs/screenshots/settings-behavior.png" width="240" alt="Settings Behavior" /> | <img src="docs/screenshots/notification.png" width="240" alt="Notification" /> | <img src="docs/screenshots/tile.png" width="240" alt="Tile" /> |

## 简体中文

### 现在能做什么

- **247 个国家 / 地区、416 个 IANA 时区、438 条语言记录**：中文名、母语名、拼音（全拼 +  
  首字母）、ISO 3166 代码、Windows 时区映射、UTC 偏移与圆形国旗，全部离线内置。
- **自动识别 IP（默认关闭自动探测）**：同时询问 6 个公开接口（ipwho.is、ipapi.co、ipinfo.io、geojs.io、
  freeipapi.com、country.is），单请求 5 秒、总超时 8 秒。只有国家一致时才采用；出现分歧时列出
  候选。支持手动点击识别或手动输入 IP；启动自动识别、网络变化检测与自动切换均默认关闭，开启
  自动切换后带 10 分钟同国冷却，也可设为「先询问仅通知」。
- **切换时区与语言**：通过 Shizuku 或 root 执行 `cmd alarm set-timezone` 与
  `cmd locale set-device-locale`，执行前对时区 ID 与 BCP-47 语言标签做严格白名单校验，每条命令
  都**回读校验**；时区回读失败会退回 `setprop persist.sys.timezone`；系统没有 `cmd locale`
  时改为打开系统语言设置页（支持国产 ROM 多级 Intent 回退）。
- **独立国家配置文件（`country_profiles.json`）**：每个国家的时区、语言选择与开关配置都保存在
  应用私有配置文件中。详情页可分别开关「切换时区」或「切换语言」，并记住该国上次选择的时区与
  语言；选择「**保持当前语言**」后，后续切换默认沿用保持当前语言，不会强行改回国家默认语言。
  详情页支持单国重置，设置页支持查看统计并一键清空自定义配置。
- **常用与排序**：长按国家即可收藏，首页默认进入「常用」，行内箭头可上下调整顺序。
- **图标快捷方式**：长按桌面上的 Cham 图标，直接列出常用国家（数量 1–5 可调），点一下就切换。
- **快捷设置磁贴**：在常用第 1、2 个国家之间来回切换，副标题显示已保存的目标时区城市，图标是变色龙简笔画。
- **常驻通知**：显示当前时区 · 语言，带「识别并切换」动作，不可划掉。
- **界面语言**：跟随系统，或固定中文 / English（首页、磁贴与快捷方式同步生效）；首页「文 A」直达系统语言设置。
- **外观**：由安卓猫亲自操笔完成的Material 3 Expressive 设计语言，5 级 tonal surface 容器层次、12 瓣花瓣品牌标、弹簧形变交互、
  等宽数字实时时钟与暗色冷启动防闪屏；深浅色支持跟随系统或手动固定，使用变色龙品牌色（非动态取色）。
- **无自动更新**：应用不内置自动更新或静默联网检查，所有更新均由用户自行在 Releases 下载安装。

### 与 Windows 版的关系

Windows 版与本项目共用同一套国家 / 时区 / 语言数据源，但是独立仓库、独立实现；本仓库只包含  
Android 应用。

### 实机验证

在 vivo X300 Ultra（Android 17 / OriginOS）上逐项验证：

| 项目     | 结果                                              |
| ------ | ----------------------------------------------- |
| 时区切换   | `Asia/Shanghai` → `Asia/Tokyo`，状态栏时间同步变化，回读一致   |
| 语言切换   | `zh-Hans-CN` → `ja-JP` → 再切回 `zh-Hans-CN`，往返均成功 |
| 独立国家配置 | 选择「保持当前语言」或指定时区后写入 `country_profiles.json`，下次切换自动记忆 |
| 快捷设置磁贴 | 常用前两个国家来回切换（中国 ↔ 美国），时区与语言同步，副标题显示已保存时区城市 |
| 无权限降级  | 未授权时提示需要 Shizuku 或 root，并提供「设置」入口               |
| 常驻通知   | 可见、不可划掉，点击回到应用                                  |
| 正式签名包  | R8 + resource shrink + release 签名，覆盖升级（0.3.1 → 0.4.0）保留权限与配置，运行无异常 |

### 安装

系统要求 Android 8.0（API 26）及以上；语言切换依赖 Android 13+ 的 `cmd locale`，更老的系统会  
退回系统语言设置页。

从 [Releases](https://github.com/HWX-Xuan/cham-android/releases) 下载最新的 `Cham-<version>.apk`：

```pwsh
adb install -r Cham-0.4.0.apk
```

正式包的签名证书 SHA-256 为  
`4F:2B:DE:43:E1:B5:12:DE:4A:A4:CC:33:CC:E3:56:6B:DF:14:4D:15:97:3D:2D:95:9F:56:F4:3A:86:B5:5B:4C`  
（`CN=HWX, O=Cham, C=CN`）。签名材料不在仓库中，步骤见 [docs/SIGNING.md](docs/SIGNING.md)。

国产 ROM（vivo / OPPO / 小米）通过 adb 首次安装会弹「外部来源应用」，点**继续安装**并完成  
身份验证。

### 授予切换权限

Cham 不在系统分区，必须借助以下任一方式拿到 shell 身份：

1. **Shizuku（推荐，无需 root）**
   - 安装 [Shizuku](https://shizuku.rikka.app/)；
   - 按 Shizuku 的指引用「无线调试」启动一次服务；
   - 回到 Cham → 设置 → 切换权限 → **在 Shizuku 中授权** → **刷新**，状态会变成  
     「Shizuku 已连接并已授权」。
2. **root**：已有 root 的设备直接走 `su -c`，设置页会显示「root」。

两者均没有时，Cham 只会帮你打开系统设置。

### 构建与测试

需要 JDK 17、Android SDK 35（build-tools 35.0.0）。

```pwsh
$env:JAVA_HOME = "C:\path\to\jdk17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"

./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

- 调试包：`app/build/outputs/apk/debug/app-debug.apk`
- 47 个 JVM 单元测试，覆盖 IP 共识、接口解析、设置仓储与 `country_profiles.json` 持久化、
  白名单校验及切换后端
- 签名发布：设置 `CHAM_KEYSTORE_PROPERTIES` 后执行 `:app:assembleRelease`，详见  
  [docs/SIGNING.md](docs/SIGNING.md)
- CI：[.github/workflows/android.yml](.github/workflows/android.yml) 在每次 push 与 PR 上跑测试和  
  调试构建

### 数据来源

国家、时区与语言数据由构建期脚本从 IANA tzdata、CLDR 与 circle-flags 生成，产物  
`app/src/main/assets/data/countries.json` 随仓库提交，运行时不联网拉取。第三方组件与数据许可  
见 [THIRD\_PARTY\_NOTICES.md](THIRD_PARTY_NOTICES.md)。

### 隐私

所有设置与单国配置只保存在本机私有目录（DataStore 与 `files/country_profiles.json`）中。应用
不内置自动更新，启动自动探测与后台网络监听默认关闭；仅在你主动触发或手动开启自动检测时，才由手机
直接请求上述公开 IP 接口，不经过任何自建服务器；不采集、不上报、不埋点。

### 许可

MIT，见 [LICENSE](LICENSE)。

## English

Cham flips the **system time zone** and **system language** of an Android device with one switch.

- **Bundled data**: 247 countries/regions, 416 IANA zones and 438 language records, with Chinese  
  and native names, pinyin, ISO codes, Windows zone mapping, UTC offsets and circular flags.
- **IP detection (manual by default)**: six public endpoints queried in parallel (5 s each, 8 s
  overall). A country is only applied when the answers agree; disagreements are offered as
  candidates. Startup detection, network-change detection and auto-switching are all OFF by
  default; optional auto-switch includes a 10-minute cooldown and an ask-before-switching mode.
- **Switching**: `cmd alarm set-timezone` and `cmd locale set-device-locale` through Shizuku or
  root, with strict allowlist validation and read-back verification, a `setprop` fallback for the
  zone and a multi-level fallback to system language settings when unavailable.
- **Per-country config file (`country_profiles.json`)**: stores each country's time zone,
  language preference and toggles independently. Remembers your last choice — selecting
  **Keep current language** makes future switches keep the current system language by default.
  Includes per-country reset and one-tap clear in Settings.
- **Favourites**: long-press to favourite, the home screen opens on favourites, and rows can be
  reordered in place.
- **Launcher shortcuts**: long-press the app icon to switch straight to a favourite (1–5 of them).
- **Quick settings tile**: toggles between the first two favourites and displays the saved target
  time-zone city in the subtitle.
- **Always-on notification** showing the current zone and language, with a detect-and-switch action.
- **App language**: follow the system, or pin Cham to Chinese or English consistently across the
  app, tile and shortcuts.
- **UI**: Material 3 Expressive (5-level tonal surface containers, 12-petal brand mark, spring
  segmented controls, tabular-numeral live clock, dark cold-start theme), chameleon brand colour,
  no dynamic colour.
- **No auto-updater**: Cham never checks for app updates in the background.

Requires Android 8.0 (API 26) or newer to install; language switching needs the `cmd locale`
command (Android 13+). Grant Shizuku from Settings → Switching permission, or run as root;
without either, Cham opens the system settings instead of pretending.

Build with JDK 17 and Android SDK 35:

```pwsh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

47 JVM unit tests cover IP consensus, endpoint parsing, settings & `country_profiles.json`
persistence, shell allowlist validation and the switch backends. Release signing is documented in
[docs/SIGNING.md](docs/SIGNING.md). MIT licensed.
