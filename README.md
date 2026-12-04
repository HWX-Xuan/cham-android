# Cham · 查无

[English](#english) · [简体中文](#简体中文)

One switch for the device time zone and language. The Android counterpart of
[Cham for Windows](../cham-windows).

> **Status: M0 scaffold.** The country/time-zone/language dataset, the search
> logic and the build pipeline are in place and the app runs on a real device.
> The Material 3 interface, Shizuku integration, the persistent notification and
> the Quick Settings tile land in the next milestones.

## 简体中文

### 现在能做什么

- 内置 247 个国家/地区、139 个时区、1021 条语言记录（含中文名、母语名、拼音全拼与首字母）。
- 搜索同时匹配中文名、英文名、母语名、拼音、ISO 代码、时区与语言。
- 深浅色跟随系统（Material 3 baseline），首次安装即可打开。

### 构建

需要 JDK 17 与 Android SDK 35（build-tools 35.0.0）。

```pwsh
$env:JAVA_HOME = "C:\path\to\jdk17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"
./gradlew :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

### 安装

```pwsh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

国产系统（vivo/OPPO/小米）首次通过 adb 安装会弹「外部来源应用」提示，点
**继续安装** 并完成身份验证即可；之后可在设置里关闭「安装验证」。
安装时若提示 `INSTALL_FAILED_ABORTED: User rejected permissions`，说明手机上的
弹窗被取消或超时，重新执行安装并在手机上点确认。

## English

### What works

- 247 countries and regions, 139 time zones, 1021 language records (Chinese name,
  native name, pinyin with initials).
- Search matches Chinese/English/native names, pinyin, ISO codes, time zones and
  languages.
- Material 3 theming that follows the system light/dark setting.

### Build

JDK 17 and Android SDK 35 (build-tools 35.0.0) are required.

```pwsh
$env:JAVA_HOME = "C:\path\to\jdk17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"
./gradlew :app:assembleDebug
```

### Install

```pwsh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Some Chinese OEM ROMs show an "external source" confirmation on the phone for
adb installs; tap **Continue** and finish the identity check. If adb reports
`INSTALL_FAILED_ABORTED: User rejected permissions`, the dialog was dismissed or
timed out — run the command again and confirm on the device.

## Layout

```
app/src/main/java/io/github/hwx_xuan/cham/
  data/            dataset models, catalog and search
  MainActivity.kt  M0 placeholder screen
app/src/main/assets/
  data/countries.json
  flags/circle|rect/*.png
```

## Licence

MIT — see [LICENSE](LICENSE). Third-party assets are listed in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
