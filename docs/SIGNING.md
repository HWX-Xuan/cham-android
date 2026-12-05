# 签名发布包 · Signing a release build

Cham 的 release 构建通过环境变量 `CHAM_KEYSTORE_PROPERTIES` 读取签名材料：
变量指向一个 properties 文件时，`assembleRelease` 产出已签名的 `app-release.apk`；
未设置时退回未签名包（CI 与贡献者无需拥有密钥）。

**密钥不放在仓库里。** 本机放在 `D:\XUAN\Keystore\Cham\`：

```
D:\XUAN\Keystore\Cham\
├─ release.jks           ← PKCS12，别名 release
├─ signing.env           ← 供 shell source 的环境变量
├─ keystore.properties   ← Gradle / 手动签名用（含明文口令）
└─ 口令.txt              ← 口令与证书指纹（与密钥一起加密备份）
```

## 1. 生成密钥（只做一次，务必备份）

```pwsh
keytool -genkeypair -v `
  -keystore D:\XUAN\Keystore\Cham\release.jks `
  -storetype PKCS12 -alias release `
  -keyalg RSA -keysize 2048 -validity 10000 `
  -dname "CN=HWX, O=Cham, C=CN"
```

生成后立刻备份整个目录（密钥 + 口令）到两处不同介质。密钥一旦丢失，已安装用户只能卸载重装，
且无法再通过应用内更新推送新版本。

## 2. 让 Gradle 使用该密钥

`keystore.properties`（`storeFile` 用绝对路径或相对 `app/` 的路径）：

```properties
storeFile=D:/XUAN/Keystore/Cham/release.jks
storePassword=***
keyAlias=release
keyPassword=***
```

构建时：

```pwsh
$env:CHAM_KEYSTORE_PROPERTIES = "D:\XUAN\Keystore\Cham\keystore.properties"
.\gradlew :app:assembleRelease
```

## 3. 校验签名

```pwsh
& $env:ANDROID_HOME\build-tools\35.0.0\apksigner.bat verify --print-certs `
  app\build\outputs\apk\release\app-release.apk
```

应显示 `CN=HWX, O=Cham, C=CN`，证书 SHA-256 与本仓库 README 记录的一致。

## 4. 手动签名（不经过 Gradle 时）

```pwsh
& $env:ANDROID_HOME\build-tools\35.0.0\zipalign.exe -p -f 4 `
  app-release-unsigned.apk Cham.apk
& $env:ANDROID_HOME\build-tools\35.0.0\apksigner.bat sign `
  --ks D:\XUAN\Keystore\Cham\release.jks --ks-key-alias release `
  --out Cham.apk Cham.apk
```

## 5. 安装到设备

```pwsh
adb install -r app\build\outputs\apk\release\app-release.apk
```

签名与已安装的 debug 版本不同，需要先 `adb uninstall io.github.hwx_xuan.cham`
（会清空本机设置与 Shizuku 授权）。

## 版本号

在 `app/build.gradle.kts` 中同时提升：

- `versionCode`：每次发布 +1，不可回退；
- `versionName`：语义化版本，例如 `0.3.1`。

## 发布到 GitHub

```pwsh
git tag -a v0.3.1 -m "Cham 0.3.1"
git push origin main --tags
gh release create v0.3.1 dist/Cham-0.3.1.apk --title "Cham 0.3.1" --notes-file CHANGELOG.md
```

本项目的签名证书 SHA-256：

```
4F:2B:DE:43:E1:B5:12:DE:4A:A4:CC:33:CC:E3:56:6B:DF:14:4D:15:97:3D:2D:95:9F:56:F4:3A:86:B5:5B:4C
```
