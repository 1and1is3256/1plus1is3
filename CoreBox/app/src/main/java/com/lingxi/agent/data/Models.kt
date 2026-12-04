package com.lingxi.agent.data

import org.json.JSONArray
import org.json.JSONObject

data class Source(
    val title: String,
    val url: String,
    val snippet: String
)

data class Message(
    val id: Long,
    val role: String,
    val content: String,
    val time: Long,
    val sources: List<Source> = emptyList(),
    val searching: Boolean = false,
    val pending: Boolean = false,
    val imagePath: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("role", role)
        put("content", content)
        put("time", time)
        if (imagePath != null) put("imagePath", imagePath)
        if (sources.isNotEmpty()) {
            put("sources", JSONArray().apply {
                sources.forEach { s ->
                    put(JSONObject().apply {
                        put("title", s.title)
                        put("url", s.url)
                        put("snippet", s.snippet)
                    })
                }
            })
        }
    }

    companion object {
        fun fromJson(o: JSONObject): Message = Message(
            id = o.optLong("id"),
            role = o.optString("role", "user"),
            content = o.optString("content"),
            time = o.optLong("time"),
            imagePath = o.optString("imagePath").ifBlank { null },
            sources = o.optJSONArray("sources")?.let { arr ->
                (0 until arr.length()).map { i ->
                    val so = arr.getJSONObject(i)
                    Source(so.optString("title"), so.optString("url"), so.optString("snippet"))
                }
            } ?: emptyList()
        )
    }
}

data class Chat(
    val id: Long,
    var title: String,
    val createdAt: Long,
    var updatedAt: Long,
    val messages: MutableList<Message> = mutableListOf()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
        put("messages", JSONArray().apply { messages.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(o: JSONObject): Chat = Chat(
            id = o.optLong("id"),
            title = o.optString("title", "新对话"),
            createdAt = o.optLong("createdAt"),
            updatedAt = o.optLong("updatedAt"),
            messages = o.optJSONArray("messages")?.let { arr ->
                (0 until arr.length()).map { Message.fromJson(arr.getJSONObject(it)) }.toMutableList()
            } ?: mutableListOf()
        )
    }
}
