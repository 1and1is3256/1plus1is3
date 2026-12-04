# 芯匣 CoreBox · 本地 AI 智能体（Android）

完全跑在手机上的 AI 聊天 App：多会话、看图、写绘图提示词、按需联网，**对话内容不出手机**。

## 功能

- **多会话**：新建 / 重命名 / 删除 / 清空 / 分享，记录只落本机。
- **流式对话**：边生成边显示，随时可停；长按复制。
- **看图模式**：装 Gemma 3 1B 模型后可发照片，让它描述、认物、读简单文字。
- **画图模式**：不生成图片，直接把你的描述改写成一段可直接用的绘图提示词。
- **按需联网**：聊天页右上角地球开关；需要查资料时才抓 Bing 结果，气泡下列出来源。
- **模型库**：应用内下载（HuggingFace / hf-mirror 双源、断点续传），也能从手机导入 `.task`。
- **内存保护**：开始前可用内存低于 500MB 就拦下；生成中低于 250MB 自动暂停并提示。
- **关于页**：显示版本、GitHub 地址，可从仓库 `version.json` 检查更新。

## 模型

| 模型 | 能力 | 体积 | 说明 |
| --- | --- | --- | --- |
| Qwen2.5 0.5B | 文本 | 547 MB | 最快最省，日常问答首选 |
| Gemma 3 1B | 文本 + 识图 | 555 MB | 能看图，中文略弱于 Qwen |
| Qwen2.5 1.5B | 文本 | 1.6 GB | 更强，需 4GB 可用内存 |
| DeepSeek R1 1.5B | 推理 | 1.9 GB | 数学/逻辑更稳，速度慢 |
| Phi-4 mini | 文本 | 3.9 GB | 能力最强，建议 8GB 机型 |

模型来自 `litert-community`，格式 `.task`，由 MediaPipe LLM Inference 在手机 CPU 上推理。

## 构建

```bash
export JAVA_HOME=/path/to/jdk-17
./gradlew :app:assembleDebug
```

需要 Android SDK platform 35 + build-tools 35。产物 `app/build/outputs/apk/debug/app-debug.apk`。

## 技术栈

Kotlin、Jetpack Compose (Material 3)、MediaPipe `tasks-genai 0.10.24` + `tasks-core 0.10.20`、Jsoup。

## 隐私

对话、图片、模型只存在 App 私有目录。仅开启联网搜索时，把搜索关键词发给搜索引擎，对话正文不发送。
