package com.lingxi.agent.llm

import com.lingxi.agent.data.Message

/**
 * 把系统设定、历史对话、搜索资料拼成一段纯文本。
 * 外层由 MediaPipe 的 PromptTemplates（Qwen ChatML）包装，因此这里只组织内容本身。
 *
 * 模型上下文（ekv1280）只有约 1280 token，中文约 1.5 token/字，
 * 所以整段 prompt 控制在 ~500 字以内，给生成留出空间。
 */
object PromptBuilder {

    private const val MAX_TOTAL = 500

    fun build(
        system: String,
        history: List<Message>,
        query: String,
        searchContext: String?
    ): String {
        val sb = StringBuilder()
        val sys = system.trim().take(150)
        sb.append("【设定】").append(sys).append('\n')

        if (!searchContext.isNullOrBlank()) {
            sb.append("【联网资料，优先依据它回答，末尾用【来源】列编号】\n")
            sb.append(searchContext.trim().take(200)).append('\n')
        }

        val q = query.trim().take(180)
        sb.append("【当前问题】\n").append(q).append('\n')

        // 剩余预算留给历史，从新到旧
        val remain = MAX_TOTAL - sb.length
        if (remain > 40) {
            var used = 0
            val picked = mutableListOf<Message>()
            for (m in history.asReversed()) {
                if (m.role != "user" && m.role != "assistant") continue
                if (m.content.isBlank()) continue
                val cost = m.content.length + 6
                if (used + cost > remain) break
                used += cost
                picked.add(m)
            }
            if (picked.isNotEmpty()) {
                val histSb = StringBuilder()
                picked.asReversed().forEach { m ->
                    histSb.append(if (m.role == "user") "用户：" else "助手：")
                    histSb.append(m.content.trim().replace('\n', ' ')).append('\n')
                }
                // 历史放在最前面，保证最新的当前问题不被挤掉
                sb.insert(0, "【对话历史】\n$histSb\n")
            }
        }
        return sb.toString()
    }
}
