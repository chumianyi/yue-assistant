package com.yue.assistant.agent

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.yue.assistant.data.db.entity.EmotionEntity
import com.yue.assistant.data.repository.AgentRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

/**
 * 情绪模拟模块：根据对话上下文、历史交流动态调整语气与情绪倾向，
 * 情绪状态保存到智能体本地档案。
 */
@Singleton
class EmotionEngine @Inject constructor(private val agentRepo: AgentRepository) {
    private val gson = Gson()

    data class EmotionPoint(val mood: String, val valence: Float, val arousal: Float, val at: Long)

    /** 根据用户输入文本进行简单情感分析，更新情绪状态 */
    suspend fun perceiveAndUpdate(agentId: String, userText: String): EmotionEntity {
        val current = agentRepo.getEmotion(agentId)
        val positiveWords = listOf("开心", "高兴", "喜欢", "爱", "谢谢", "棒", "好耶", "哈哈", "嘿嘿", "爱你", "太好了", "nice", "绝了")
        val negativeWords = listOf("难过", "伤心", "生气", "烦", "讨厌", "累", "崩溃", "不想", "难受", "压力", "焦虑", "哭", "委屈")

        var delta = 0f
        var arousalBoost = 0f
        positiveWords.forEach { if (userText.contains(it)) { delta += 0.12f; arousalBoost += 0.05f } }
        negativeWords.forEach { if (userText.contains(it)) { delta -= 0.12f; arousalBoost += 0.08f } }
        if (userText.contains("?" ) || userText.contains("？")) arousalBoost += 0.03f

        val valence = clamp(current.valence + delta)
        val arousal = clamp(current.arousal * 0.95f + arousalBoost + 0.02f)
        val mood = moodFrom(valence, arousal)

        val history = parseHistory(current.historyJson).toMutableList()
        history.add(EmotionPoint(mood, valence, arousal, System.currentTimeMillis()))
        while (history.size > 60) history.removeAt(0)

        val updated = current.copy(
            mood = mood, valence = valence, arousal = arousal,
            historyJson = gson.toJson(history), lastUpdated = System.currentTimeMillis()
        )
        agentRepo.saveEmotion(updated)
        return updated
    }

    /** 依据当前情绪生成注入 Prompt 的情绪提示，让回复语气随情绪变化 */
    fun promptHint(emotion: EmotionEntity): String {
        val valenceWord = when {
            emotion.valence > 0.5f -> "心情很好、很兴奋"
            emotion.valence > 0.1f -> "心情不错、轻松"
            emotion.valence > -0.2f -> "情绪平静"
            emotion.valence > -0.5f -> "有点低落"
            else -> "心情不好、比较沮丧"
        }
        val style = when (emotion.mood) {
            "excited" -> "语气活泼，多用感叹号和可爱表情"
            "happy" -> "语气轻快温柔，带点小开心"
            "calm" -> "语气平和自然，像平常聊天"
            "sad" -> "语气温柔安慰，放慢节奏，多关心对方"
            "angry" -> "语气克制，尽量缓和，不主动挑衅"
            else -> "语气自然"
        }
        return "【当前情绪：$valenceWord，情绪标签：${emotion.mood}】请用$style 的方式说话。"
    }

    private fun moodFrom(valence: Float, arousal: Float): String = when {
        valence > 0.5f && arousal > 0.5f -> "excited"
        valence > 0.2f -> "happy"
        valence < -0.4f -> "sad"
        valence < -0.2f && arousal > 0.5f -> "angry"
        else -> "calm"
    }

    private fun clamp(v: Float) = max(-1f, min(1f, v))

    private fun parseHistory(json: String?): List<EmotionPoint> = try {
        if (json.isNullOrBlank()) emptyList()
        else gson.fromJson(json, object : TypeToken<List<EmotionPoint>>() {}.type) ?: emptyList()
    } catch (e: Exception) { emptyList() }
}
