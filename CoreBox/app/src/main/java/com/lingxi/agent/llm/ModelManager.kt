package com.lingxi.agent.llm

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL

/**
 * 模型文件管理：下载 / 本地导入 / 删除。
 * 模型本体只存在手机存储，不经过任何服务器。
 */
object ModelManager {

    enum class Capability(val label: String) {
        TEXT("文本"),
        VISION("识图"),
        REASON("推理")
    }

    data class ModelFile(val name: String, val file: File, val size: Long) {
        val capability: Capability get() = capabilityOf(name)
    }

    data class RemoteModel(
        val id: String,
        val label: String,
        val sizeMb: Int,
        val desc: String,
        val fileName: String,
        val urls: List<String>,
        val capability: Capability,
        val minRamMb: Int
    )

    private fun hf(repo: String, file: String) = listOf(
        "https://huggingface.co/$repo/resolve/main/$file",
        "https://hf-mirror.com/$repo/resolve/main/$file"
    )

    val remoteModels = listOf(
        RemoteModel(
            id = "qwen2.5-0.5b",
            label = "Qwen2.5 0.5B · 轻量推荐",
            sizeMb = 547,
            desc = "3.5 亿参数，速度最快、最省内存，适合日常问答和翻译。中低端手机首选。",
            fileName = "Qwen2.5-0.5B-Instruct_q8_ekv1280.task",
            urls = hf("litert-community/Qwen2.5-0.5B-Instruct", "Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task"),
            capability = Capability.TEXT,
            minRamMb = 2048
        ),
        RemoteModel(
            id = "gemma3-1b-vision",
            label = "Gemma 3 1B · 能看图",
            sizeMb = 555,
            desc = "谷歌 Gemma 3，支持图片输入：可以发照片让它描述、认物、读简单文字。中文稍弱于 Qwen。",
            fileName = "Gemma3-1B-IT_int4.task",
            urls = hf("litert-community/Gemma3-1B-IT", "gemma3-1b-it-int4.task"),
            capability = Capability.VISION,
            minRamMb = 3072
        ),
        RemoteModel(
            id = "qwen2.5-1.5b",
            label = "Qwen2.5 1.5B · 更强",
            sizeMb = 1598,
            desc = "15 亿参数，理解和表达明显更好，写作、多轮对话更稳。需要 4GB 以上可用内存。",
            fileName = "Qwen2.5-1.5B-Instruct_q8_ekv1280.task",
            urls = hf("litert-community/Qwen2.5-1.5B-Instruct", "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task"),
            capability = Capability.TEXT,
            minRamMb = 4096
        ),
        RemoteModel(
            id = "deepseek-r1-1.5b",
            label = "DeepSeek R1 1.5B · 会推理",
            sizeMb = 1861,
            desc = "蒸馏版推理模型，做数学题、逻辑题更拿手，但回答前会先「想」一段，速度偏慢。",
            fileName = "DeepSeek-R1-Distill-Qwen-1.5B_q8.task",
            urls = hf("litert-community/DeepSeek-R1-Distill-Qwen-1.5B", "deepseek_q8_ekv1280.task"),
            capability = Capability.REASON,
            minRamMb = 4096
        ),
        RemoteModel(
            id = "phi4-mini",
            label = "Phi-4 mini · 大块头",
            sizeMb = 3944,
            desc = "3.8B 参数，能力最强，但文件近 4GB、内存要求高，只建议 8GB 以上机型尝试。",
            fileName = "Phi-4-mini-instruct_q8.task",
            urls = hf("litert-community/Phi-4-mini-instruct", "phi4_q8_ekv1280.task"),
            capability = Capability.TEXT,
            minRamMb = 8192
        )
    )

    /** 从文件名推断能力，未知一律按文本处理 */
    fun capabilityOf(fileName: String): Capability {
        val n = fileName.lowercase()
        return when {
            n.contains("gemma3") || n.contains("vision") || n.contains("vl") -> Capability.VISION
            n.contains("deepseek") || n.contains("r1") -> Capability.REASON
            else -> Capability.TEXT
        }
    }

    fun modelsDir(context: Context): File {
        val dir = File(context.filesDir, "models")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun list(context: Context): List<ModelFile> {
        val dir = modelsDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && it.length() > 50L * 1024 * 1024 }
            ?.map { ModelFile(it.name, it, it.length()) }
            ?.sortedByDescending { it.file.lastModified() }
            ?: emptyList()
    }

    /**
     * 断点续传下载。onProgress(已下载, 总大小)，total 可能为 0（未知）。
     */
    suspend fun download(
        context: Context,
        remote: RemoteModel,
        onProgress: (Long, Long) -> Unit,
        onLog: (String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val target = File(modelsDir(context), remote.fileName)
        if (target.exists() && target.length() > 50L * 1024 * 1024) {
            return@withContext Result.success(target)
        }
        var lastError = "未知错误"
        for ((index, urlStr) in remote.urls.withIndex()) {
            onLog("正在从第 ${index + 1} 个源下载…")
            try {
                val part = File(modelsDir(context), remote.fileName + ".part")
                val existing = if (part.exists()) part.length() else 0L
                val conn = URL(urlStr).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", "okhttp/4.12.0")
                if (existing > 0) conn.setRequestProperty("Range", "bytes=$existing-")
                val code = conn.responseCode
                if (code !in 200..299) {
                    lastError = "HTTP $code"
                    continue
                }
                val total = if (code == 200) conn.contentLength.toLong() else existing + conn.contentLength.toLong()
                val append = code == 206
                var downloaded = if (append) existing else 0L
                conn.inputStream.use { input ->
                    RandomAccessFile(part, "rw").use { raf ->
                        if (!append) raf.setLength(0) else raf.seek(existing)
                        val buf = ByteArray(8192)
                        var lastTick = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            raf.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastTick > 300) {
                                lastTick = now
                                onProgress(downloaded, total)
                            }
                        }
                    }
                }
                onProgress(downloaded, total)
                if (part.length() > 50L * 1024 * 1024) {
                    if (target.exists()) target.delete()
                    if (part.renameTo(target)) return@withContext Result.success(target)
                    lastError = "重命名失败"
                } else {
                    lastError = "文件过小，可能下载被中断"
                }
            } catch (t: Throwable) {
                lastError = t.message ?: t.javaClass.simpleName
            }
        }
        Result.failure(IllegalStateException("下载失败：$lastError"))
    }

    suspend fun importFromUri(context: Context, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        try {
            val name = queryName(context, uri) ?: "imported_model.task"
            val safe = name.replace(Regex("[^A-Za-z0-9._\\-\\u4e00-\\u9fa5]"), "_")
            val target = File(modelsDir(context), safe)
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { out -> input.copyTo(out, 8192) }
            } ?: return@withContext Result.failure(IllegalStateException("无法读取该文件"))
            if (target.length() < 10L * 1024 * 1024) {
                target.delete()
                return@withContext Result.failure(IllegalStateException("导入的文件太小，不是有效模型"))
            }
            Result.success(target)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun queryName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) return c.getString(idx)
        }
        return uri.lastPathSegment
    }

    fun delete(file: File): Boolean = runCatching {
        file.exists() && file.delete()
    }.getOrDefault(false)

    fun formatSize(bytes: Long): String = when {
        bytes >= 1024L * 1024 * 1024 -> String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024))
        bytes >= 1024L * 1024 -> String.format("%.0f MB", bytes / (1024.0 * 1024))
        else -> String.format("%.0f KB", bytes / 1024.0)
    }
}
