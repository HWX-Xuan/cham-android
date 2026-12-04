# 签名发布包 · Signing a release build

Cham 的 release 构建默认不签名，`app/build/outputs/apk/release/app-release-unsigned.apk`
不能直接安装。这里说明如何自建签名并产出可分发的 APK。

## 1. 生成密钥（只做一次，务必备份）

```pwsh
keytool -genkeypair -v `
  -keystore cham-release.jks `
  -alias cham `
  -keyalg RSA -keysize 4096 -validity 10000
```

把 `cham-release.jks` 放到仓库外（例如 `%USERPROFILE%\.keys\`），**不要提交到 Git**。

## 2. 让 Gradle 使用该密钥

在仓库根目录建 `keystore.properties`（已在 `.gitignore` 中忽略）：

```properties
storeFile=C:\\Users\\you\\.keys\\cham-release.jks
storePassword=***
keyAlias=cham
keyPassword=***
```

`app/build.gradle.kts` 的 `android { }` 中按需加入：

```kotlin
val keystoreProperties = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
signingConfigs {
    create("release") {
        if (keystoreProperties.isNotEmpty()) {
            storeFile = file(keystoreProperties.getProperty("storeFile"))
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
        }
    }
}
buildTypes {
    release {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        if (keystoreProperties.isNotEmpty()) signingConfig = signingConfigs.getByName("release")
    }
}
```

## 3. 构建并校验

```pwsh
./gradlew :app:assembleRelease
& $env:ANDROID_HOME\build-tools\35.0.0\apksigner.bat verify `
  --print-certs app\build\outputs\apk\release\app-release.apk
```

## 4. 安装到设备

```pwsh
adb install -r app\build\outputs\apk\release\app-release.apk
```

签名与已安装的 debug 版本不同，需要先卸载旧版本（会清空本机设置）。

## 版本号

在 `app/build.gradle.kts` 中同时提升：

- `versionCode`：每次发布 +1，不可回退；
- `versionName`：语义化版本，例如 `0.3.0`。

## 预览包

`dist/` 中的 `Cham-<version>-preview.apk` 是用**调试密钥**签名的预览包，仅供试用，
不能用于商店或长期分发。
