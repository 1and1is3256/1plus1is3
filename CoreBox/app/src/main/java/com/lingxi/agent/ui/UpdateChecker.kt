package com.lingxi.agent.ui

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data class Result(
        val hasUpdate: Boolean,
        val latestName: String,
        val latestCode: Int,
        val note: String,
        val url: String,
        val error: String? = null
    ) : UpdateState()
}

/**
 * 读取仓库里的 version.json 判断是否有新版本。
 * 国内直连 raw.githubusercontent.com 经常被 reset，所以按顺序试 CDN 镜像。
 */
object UpdateChecker {

    private const val RAW =
        "https://raw.githubusercontent.com/1and1is3256/1plus1is3/main/CoreBox/version.json"

    private val SOURCES = listOf(
        "https://cdn.jsdelivr.net/gh/1and1is3256/1plus1is3@main/CoreBox/version.json",
        "https://gh-proxy.com/$RAW",
        "https://ghfast.top/$RAW",
        RAW
    )

    suspend fun check(context: Context): UpdateState = withContext(Dispatchers.IO) {
        var lastError = "网络不通"
        for (src in SOURCES) {
            try {
                val conn = URL(src).openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 10000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", "CoreBox-Android")
                val code = conn.responseCode
                if (code !in 200..299) { lastError = "HTTP $code"; continue }
                val text = conn.inputStream.bufferedReader().readText()
                val o = JSONObject(text)
                return@withContext UpdateState.Result(
                    hasUpdate = o.optInt("versionCode", 0) > AppViewModel.VERSION_CODE,
                    latestName = o.optString("versionName", ""),
                    latestCode = o.optInt("versionCode", 0),
                    note = o.optString("note", ""),
                    url = o.optString("downloadUrl", AppViewModel.REPO_URL)
                )
            } catch (t: Throwable) {
                lastError = t.message ?: t.javaClass.simpleName
            }
        }
        UpdateState.Result(false, "", 0, "", AppViewModel.REPO_URL, "检查失败：$lastError（可换网络或用 GitHub 镜像再试）")
    }
}
