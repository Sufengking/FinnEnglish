package com.finnenglish.app.domain

import com.finnenglish.app.data.model.AiChatReplyDto

/**
 * 离线对话模拟器：无网或未配置 API Key 时，仍可进行基本的互动跟练并提示地道表达。
 */
object OfflineChatResponder {
    fun reply(userText: String, scenarioTopic: String): AiChatReplyDto {
        val text = userText.trim()
        val lower = text.lowercase()
        val wordCount = text.split(Regex("\\s+")).count { it.isNotBlank() }

        val correction = when {
            lower == "i very like it" || lower.contains("very like") ->
                "表达提示：英文里一般不说 very like，可以说 I really like it。"
            lower.contains("no understand") || lower.contains("don't understand you") ->
                "表达提示：更自然的说法是 Sorry, I didn't quite catch that."
            lower.contains("how money") || lower.contains("how much money") ->
                "表达提示：问价格直接说 How much is it? 即可。"
            wordCount in 1..2 ->
                "小建议：试着用完整的一句话表达（主语 + 动词 + 细节），口语进步会快很多！"
            else -> ""
        }

        val (replyEn, replyZh, better) = when {
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ->
                Triple(
                    "Hey there! Nice to chat with you about $scenarioTopic. How is your day going so far?",
                    "嗨！很高兴和你聊「$scenarioTopic」。你今天到目前为止过得怎么样？",
                    "How's your day going so far?"
                )
            lower.contains("order") || lower.contains("coffee") || lower.contains("latte") || lower.contains("menu") ->
                Triple(
                    "Sure thing! Would you like that hot or iced, and for here or to go?",
                    "好的！您想要热的还是冰的？堂食还是外带？",
                    "Could I get a medium iced latte with oat milk, less sweet?"
                )
            lower.contains("where") || lower.contains("how do i get") || lower.contains("direction") || lower.contains("subway") ->
                Triple(
                    "Go straight for two blocks, then turn left at the traffic light. It's about a ten-minute walk.",
                    "直走两个街区，然后在红绿灯处左转，走路大概十分钟。",
                    "Is it within walking distance, or should I take the subway?"
                )
            lower.contains("doctor") || lower.contains("sick") || lower.contains("fever") || lower.contains("throat") || lower.contains("pain") ->
                Triple(
                    "I'm sorry you're not feeling well. How long have you had these symptoms, and do you have any allergies?",
                    "听到你不舒服很遗憾。这些症状持续多久了？有任何过敏史吗？",
                    "I've had a sore throat and a mild fever since yesterday."
                )
            lower.contains("job") || lower.contains("interview") || lower.contains("work") || lower.contains("meeting") || lower.contains("deadline") ->
                Triple(
                    "That sounds like a solid point. Could you share a specific example or next step?",
                    "听起来很有道理。能分享一个具体例子或下一步计划吗？",
                    "We're right on track, and I'll send a follow-up summary after the call."
                )
            lower.contains("thank") || lower.contains("bye") || lower.contains("see you") ->
                Triple(
                    "You're very welcome! Keep practicing a little every day — you're doing great.",
                    "不客气！每天坚持练一点，你做得特别棒。",
                    "Thanks for taking the time! It was great talking to you."
                )
            lower.contains("sorry") || lower.contains("slow") || lower.contains("repeat") ->
                Triple(
                    "No problem at all! Let me put it more simply: what would you like to practice next?",
                    "完全没关系！我换个更简单的说法：你接下来想练什么？",
                    "Could you say that again a bit more slowly, please?"
                )
            lower.contains("weekend") || lower.contains("hobby") || lower.contains("travel") || lower.contains("trip") ->
                Triple(
                    "Oh, that sounds fun! What do you enjoy most about it, and when did you start?",
                    "哦，听起来很有趣！你最喜欢它的哪一点？什么时候开始的？",
                    "I've really been into hiking lately — it helps me clear my head."
                )
            else ->
                Triple(
                    "Got it! That makes sense. Can you tell me a little more about that in one or two sentences?",
                    "明白了，很有道理！能再用一两句话多告诉我一点细节吗？",
                    "Just to add a bit more detail, what I mean is..."
                )
        }

        return AiChatReplyDto(
            replyEn = replyEn,
            replyZh = replyZh,
            correction = correction,
            betterExpression = better,
            newVocab = emptyList()
        )
    }
}
