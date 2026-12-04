# 仓库内容说明

本目录下是 CoreBox v1.2 的部分源码，**不是完整可编译工程**。

## 已上传

- `README.md` 功能与模型说明
- `version.json` 更新清单（App 内「检查更新」读这里）
- `settings.gradle.kts` / `build.gradle.kts` / `gradle.properties` / `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `MainActivity.kt`
- `data/Models.kt`、`data/ChatStore.kt`
- `llm/Engine.kt`、`llm/ModelManager.kt`、`llm/PromptBuilder.kt`

## 尚未上传

- UI 层：`ui/AppViewModel.kt`、`ui/ChatScreen.kt`、`ui/ChatListScreen.kt`、`ui/SettingsScreen.kt`、`ui/AboutScreen.kt`、`ui/Theme.kt`、`ui/UpdateChecker.kt`
- `search/WebSearch.kt`、`data/Prefs.kt`
- 资源文件：`res/values/strings.xml`、`res/values/themes.xml`、`res/drawable/*.png`（图标）、`res/mipmap-*/ic_launcher.png`、`res/xml/*`

上述文件体量较大，逐文件提交会占用大量传输；完整工程以 zip 包形式随附在发布渠道，解压后即可 `gradle :app:assembleDebug`。

## 本地环境

JDK 17 + Android SDK platform 35 / build-tools 35.0.0，`local.properties` 中 `sdk.dir=/path/to/android-sdk`。
