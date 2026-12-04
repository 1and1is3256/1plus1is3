package com.lingxi.agent.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ChatStorage(context: Context) {

    private val file = File(context.filesDir, "chats.json")

    fun load(): MutableList<Chat> {
        if (!file.exists()) return mutableListOf()
        return try {
            val root = JSONObject(file.readText())
            val arr = root.optJSONArray("chats") ?: JSONArray()
            val list = mutableListOf<Chat>()
            for (i in 0 until arr.length()) list.add(Chat.fromJson(arr.getJSONObject(i)))
            list
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun save(chats: List<Chat>) {
        try {
            val root = JSONObject().apply {
                put("chats", JSONArray().apply { chats.forEach { put(it.toJson()) } })
            }
            val tmp = File(file.parentFile, "chats.json.tmp")
            tmp.writeText(root.toString())
            tmp.renameTo(file)
        } catch (_: Exception) {
        }
    }
}
