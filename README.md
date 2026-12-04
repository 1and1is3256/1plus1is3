# 芯匣 CoreBox

一个完全跑在手机上的本地 AI 聊天应用。模型一次性下载到本机，之后断网也能聊；聊天记录和输入内容都不离开设备。

前身叫「灵犀」，v1.2 起改名「芯匣 CoreBox」。包名一直是 `com.lingxi.agent` —— 改名不改包名，是为了覆盖安装时不丢聊天记录。

## 能做什么

- **本地推理**：基于 MediaPipe LLM Inference，加载 HuggingFace `litert-community` 的 `.task` 模型
- **多会话**：会话列表、重命名、删除，记录存在本地
- **流式输出**：逐字上屏，Markdown 渲染
- **五个模型**：按能力自动给按钮，视觉模型才有拍照入口
- **联网搜索**：DuckDuckGo / Bing 抓取 + 来源卡片，只在手动开启时联网
- **定位**：输入框左侧准心按钮，点了才读位置并反查地名，不点不取
- **自动检查更新**：每次启动在后台静默查 `version.json`，有更新才弹提示，没更新不打扰；取数据走 jsDelivr → gh-proxy → ghfast → raw，绕开 GitHub raw 在国内被 reset

## 模型

| 模型 | 体积 | 能力 | 建议内存 |
|---|---|---|---|
| Qwen2.5 0.5B | 547 MB | 文本 | 2 GB |
| Gemma3 1B | 555 MB | 文本 + 识图 | 3 GB |
| Qwen2.5 1.5B | 1.6 GB | 文本 | 4 GB |
| DeepSeek R1 1.5B | 1.9 GB | 推理 | 4 GB |
| Phi-4 mini | 3.9 GB | 文本 | 8 GB |

模型从 HuggingFace 直接下到 App 私有目录，下完即离线可用。加载前会估算可用内存，不够就提示，不会把手机撑爆。

## 下载

去 [Releases](https://github.com/1and1is3256/1plus1is3/releases) 页，v1.0 到 v1.7 每个版本一条，附件里是该版本的 APK（以及有存档的源码包）。

## 安装

1. 在 Releases 页对应版本里下 APK
2. 允许「安装未知来源应用」
3. 首次启动进设置下载模型，建议先用 0.5B 试水
4. 包是 debug 签名，和别的签名版本不通用，换签名要卸载重装

## 隐私

不采集、不上传数据。联网只发生在三处：下载模型、手动开启的联网搜索、检查更新。

## 已知限制

- 0.5B 模型能力有限，会答非所问；1.5B 以上才好一些
- 画图模式已移除：本地推理库没有图像生成 API，之前只能输出一段绘图提示词，属于误导
- `litert-community` 的 LFM3-VL-2B、Qwen3.5-0.8B、iris-3b 只有 `.litertlm` 格式，当前库不支持
- `tasks-core 0.10.24` 的 Maven 坐标不存在（404），只能用 0.10.20
- 所有版本都在无 KVM 的构建机上产出，没有真机/模拟器自动化验证，问题靠实测反馈排查

## 构建

Kotlin + Jetpack Compose (Material 3)，最低 Android 8.0。

```
gradle :app:assembleDebug
```

需要 JDK 17、Android SDK platform-35 与 build-tools 35.0.0。
