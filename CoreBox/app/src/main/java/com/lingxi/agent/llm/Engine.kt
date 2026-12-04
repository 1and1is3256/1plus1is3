package com.lingxi.agent.llm

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import com.google.mediapipe.tasks.genai.llminference.PromptTemplates
import com.google.mediapipe.tasks.genai.llminference.ProgressListener
import com.google.mediapipe.framework.image.BitmapImageBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 本地推理引擎：MediaPipe LLM Inference，模型完全跑在手机 CPU 上，不联网推理。
 *
 * 结束判定做了三重保险：
 * 1) ProgressListener 的 done 回调
 * 2) generateResponseAsync 返回的 Future 完成
 * 3) 看门狗：超过数秒没有新 token 就认为已经结束
 * 只有一次会真正收尾（AtomicBoolean 保护）。
 */
object Engine {
    private const val TAG = "CoreBoxEngine"
    private val directExecutor = Executor { it.run() }

    private var inference: LlmInference? = null
    private var session: LlmInferenceSession? = null

    private val finished = AtomicBoolean(true)
    private val buffer = StringBuilder()
    private val stopFlag = AtomicBoolean(false)

    @Volatile
    private var lastTokenAt = 0L

    private var onDoneCb: ((String) -> Unit)? = null

    var modelPath: String? = null
        private set

    val isReady: Boolean
        get() = inference != null

    val isGenerating: Boolean
        get() = !finished.get()

    suspend fun load(context: Context, path: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (!File(path).exists()) return@withContext Result.failure(IllegalArgumentException("模型文件不存在"))
        close()
        return@withContext try {
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(path)
                .setMaxTokens(420)
                .setMaxTopK(64)
                .setMaxNumImages(1)
                .setPreferredBackend(LlmInference.Backend.CPU)
                .build()
            val llm = LlmInference.createFromOptions(context, options)
            inference = llm
            modelPath = path
            Result.success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "load failed", t)
            inference = null
            modelPath = null
            Result.failure(t)
        }
    }

    /**
     * 流式生成。onToken / onDone 在后台线程回调，调用方自行切主线程。
     */
    fun generate(
        prompt: String,
        temperature: Float,
        topP: Float,
        imagePath: String? = null,
        onToken: (String) -> Unit,
        onDone: (String) -> Unit,
        onError: (Throwable) -> Unit
    ): Boolean {
        val llm = inference ?: return false
        stopFlag.set(false)
        finished.set(false)
        buffer.setLength(0)
        lastTokenAt = System.currentTimeMillis()
        onDoneCb = onDone

        // Qwen 的 ChatML 结构；即使模型内置模板生效，结构也一致
        val templates = PromptTemplates.builder()
            .setSystemPrefix("<|im_start|>system\n")
            .setSystemSuffix("<|im_end|>\n")
            .setUserPrefix("<|im_start|>user\n")
            .setUserSuffix("<|im_end|>\n")
            .setModelPrefix("<|im_start|>assistant\n")
            .setModelSuffix("<|im_end|>\n")
            .build()

        return try {
            val s = LlmInferenceSession.createFromOptions(
                llm,
                LlmInferenceSession.LlmInferenceSessionOptions.builder()
                    .setTopK(40)
                    .setTopP(topP)
                    .setTemperature(temperature)
                    .setRandomSeed(0)
                    .setPromptTemplates(templates)
                    .build()
            )
            session = s
            if (imagePath != null) {
                try {
                    val bmp = BitmapFactory.decodeFile(imagePath)
                    if (bmp != null) {
                        s.addImage(BitmapImageBuilder(bmp).build())
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "addImage failed: ${t.message}")
                }
            }
            s.addQueryChunk(prompt)
            val listener = ProgressListener<String> { partial, done ->
                lastTokenAt = System.currentTimeMillis()
                if (done) {
                    finishOnce()
                } else if (!stopFlag.get() && partial.isNotEmpty()) {
                    val current = buffer.toString()
                    // 兼容“增量型”与“累计型”两种回调实现
                    if (partial.length > current.length && partial.startsWith(current)) {
                        buffer.setLength(0)
                        buffer.append(partial)
                    } else {
                        buffer.append(partial)
                    }
                    onToken(buffer.toString())
                }
            }
            val future = s.generateResponseAsync(listener)
            // 第二重保险：Future 完成也视为结束
            future?.addListener({ finishOnce() }, directExecutor)
            true
        } catch (t: Throwable) {
            Log.e(TAG, "generate failed", t)
            onDoneCb = null
            finished.set(true)
            try { session?.close() } catch (_: Exception) {}
            session = null
            onError(t)
            false
        }
    }

    /** 是否长时间没有新 token（看门狗用） */
    fun isStalled(timeoutMs: Long): Boolean =
        !finished.get() && System.currentTimeMillis() - lastTokenAt > timeoutMs

    /** 看门狗收尾 */
    fun stalledFinish() {
        if (finished.get()) return
        Log.w(TAG, "watchdog: no new token for a while, finishing")
        try { session?.cancelGenerateResponseAsync() } catch (_: Exception) {}
        finishOnce()
    }

    fun stop() {
        stopFlag.set(true)
        try { session?.cancelGenerateResponseAsync() } catch (_: Exception) {}
        finishOnce()
    }

    private fun finishOnce() {
        if (!finished.compareAndSet(false, true)) return
        val text = buffer.toString()
        val cb = onDoneCb
        onDoneCb = null
        try { session?.close() } catch (_: Exception) {}
        session = null
        cb?.invoke(text)
    }

    fun close() {
        stopFlag.set(true)
        try { session?.cancelGenerateResponseAsync() } catch (_: Exception) {}
        try { session?.close() } catch (_: Exception) {}
        session = null
        finished.set(true)
        onDoneCb = null
        try { inference?.close() } catch (_: Exception) {}
        inference = null
    }
}
