# Cham

只需点击一个开关，换掉整台 Android 设备的**时区**和**系统语言**。

![License: MIT](https://img.shields.io/badge/license-MIT-19A7B8.svg)

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84.svg)

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF.svg)

![Material 3](https://img.shields.io/badge/Material-3-0F9D74.svg)

[简体中文](#简体中文) · [English](#english)

<sub>本软件依旧使用deepseek v4.1 flash 1017大肥鱼制造，能工智人提供初期审核与环境，Claude提供总框架。燃烧约100M Token</sub>

## 截图 · Screenshots

| 首页 · Home | 国家详情 · Country | 设置 · Settings |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.png" width="240" alt="Home" /> | <img src="docs/screenshots/country-sheet.png" width="240" alt="Country" /> | <img src="docs/screenshots/settings.png" width="240" alt="Settings" /> |

| 常驻通知 · Notification | 快捷设置磁贴 · Tile |
| :---: | :---: |
| <img src="docs/screenshots/notification.png" width="240" alt="Notification" /> | <img src="docs/screenshots/tile.png" width="240" alt="Tile" /> |

## 简体中文

### 现在能做什么

- **247 个国家 / 地区、416 个 IANA 时区、438 条语言记录**：中文名、母语名、拼音（全拼 +  
  首字母）、ISO 3166 代码、Windows 时区映射、UTC 偏移与圆形国旗，全部离线内置。
- **自动识别 IP**：同时询问 6 个公开接口（ipwho.is、ipapi.co、ipinfo.io、geojs.io、  
  freeipapi.com、country.is），单请求 5 秒、总超时 8 秒。只有国家一致时才采用；出现分歧时列出  
  候选。也可以关闭此功能手动输入 IP。
- **切换时区与语言**：通过 Shizuku 或 root 执行 `cmd alarm set-timezone` 与  
  `cmd locale set-device-locale`，每条命令都**回读校验**；时区回读失败会退回  
  `setprop persist.sys.timezone`；系统没有 `cmd locale` 时改为打开系统语言设置页。
- **每个国家一份配置**：详情页可以分别关掉「切换时区」或「切换语言」，配置按国家保存。  
  只想换时区、不想动系统语言的国家这样处理即可。
- **常用与排序**：长按国家即可收藏，首页默认进入「常用」，行内箭头可上下调整顺序。
- **图标快捷方式**：长按桌面上的 Cham 图标，直接列出常用国家（数量 1–5 可调），点一下就切换。
- **快捷设置磁贴**：在常用第 1、2 个国家之间来回切换，图标是变色龙简笔画。
- **常驻通知**：显示当前时区 · 语言，带「识别并切换」动作，不可划掉。
- **界面语言**：跟随系统，或固定中文 / English；首页「文 A」直达系统语言设置。
- **外观**：Material 3，深浅色跟随系统，使用变色龙品牌色（不是动态取色）。

### 与 Windows 版的关系

Windows 版与本项目共用同一套国家 / 时区 / 语言数据源，但是独立仓库、独立实现；本仓库只包含  
Android 应用。

### 实机验证

在 vivo V2547A（Android 17 / OriginOS）上逐项验证：

| 项目     | 结果                                              |
| ------ | ----------------------------------------------- |
| 时区切换   | `Asia/Shanghai` → `Asia/Tokyo`，状态栏时间同步变化，回读一致   |
| 语言切换   | `zh-Hans-CN` → `ja-JP` → 再切回 `zh-Hans-CN`，往返均成功 |
| 单国配置   | 关掉「切换语言」后切到中国：时区变化，系统语言保持 `en-US` 不变            |
| 快捷设置磁贴 | 常用前两个国家来回切换（中国 ↔ 美国），时区与语言同步                    |
| 无权限降级  | 未授权时提示需要 Shizuku 或 root，并提供「设置」入口               |
| 常驻通知   | 可见、不可划掉，点击回到应用                                  |
| 正式签名包  | R8 + resource shrink + release 签名，卸载重装后启动正常     |

### 安装

系统要求 Android 8.0（API 26）及以上；语言切换依赖 Android 13+ 的 `cmd locale`，更老的系统会  
退回系统语言设置页。

从 [Releases](https://github.com/HWX_Xuan/cham-android/releases) 下载最新的 `Cham-<version>.apk`：

```pwsh
adb install -r Cham-0.3.1.apk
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
- 42 个 JVM 单元测试，覆盖 IP 共识、接口解析、设置仓储与切换后端
- 签名发布：设置 `CHAM_KEYSTORE_PROPERTIES` 后执行 `:app:assembleRelease`，详见  
  [docs/SIGNING.md](docs/SIGNING.md)
- CI：[.github/workflows/android.yml](.github/workflows/android.yml) 在每次 push 与 PR 上跑测试和  
  调试构建

### 数据来源

国家、时区与语言数据由构建期脚本从 IANA tzdata、CLDR 与 circle-flags 生成，产物  
`app/src/main/assets/data/countries.json` 随仓库提交，运行时不联网拉取。第三方组件与数据许可  
见 [THIRD\_PARTY\_NOTICES.md](THIRD_PARTY_NOTICES.md)。

### 隐私

所有设置只保存在本机的 DataStore 中。IP 查询是手机直接请求上述公开接口，不经过任何自建  
服务器；不采集、不上报、不埋点。

### 许可

MIT，见 [LICENSE](LICENSE)。

## English

Cham flips the **system time zone** and **system language** of an Android device with one switch.

- **Bundled data**: 247 countries/regions, 416 IANA zones and 438 language records, with Chinese  
  and native names, pinyin, ISO codes, Windows zone mapping, UTC offsets and circular flags.
- **IP detection**: six public endpoints queried in parallel (5 s each, 8 s overall). A country is  
  only applied when the answers agree; disagreements are offered as candidates. Manual IP entry is  
  supported too.
- **Switching**: `cmd alarm set-timezone` and `cmd locale set-device-locale` through Shizuku or  
  root, always read back and verified, with a `setprop` fallback for the zone and a graceful  
  fallback to the system language screen when the command is unavailable.
- **Per-country profile**: disable time-zone or language switching for individual countries.
- **Favourites**: long-press to favourite, the home screen opens on favourites, and rows can be  
  reordered in place.
- **Launcher shortcuts**: long-press the app icon to switch straight to a favourite (1–5 of them).
- **Quick settings tile**: toggles between the first two favourites.
- **Always-on notification** showing the current zone and language, with a detect-and-switch action.
- **App language**: follow the system, or pin Cham to Chinese or English.
- **UI**: Material 3, light/dark/system, chameleon brand colour, no dynamic colour.

Requires Android 8.0 (API 26) or newer to install; language switching needs the `cmd locale`  
command (Android 13+). Grant Shizuku from Settings → Switching permission, or run as root;  
without either, Cham opens the system settings instead of pretending.

Build with JDK 17 and Android SDK 35:

```pwsh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

42 JVM unit tests cover IP consensus, endpoint parsing, the settings repository and the switch  
backends. Release signing is documented in [docs/SIGNING.md](docs/SIGNING.md). MIT licensed.
