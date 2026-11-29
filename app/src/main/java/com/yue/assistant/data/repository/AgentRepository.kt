package com.yue.assistant.data.repository

import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AgentRepository @Inject constructor(private val db: YueDatabase) {
    private val dao get() = db.agentDao()
    fun observeAll(): Flow<List<AgentEntity>> = dao.observeAll()
    suspend fun getAll() = dao.getAll()
    suspend fun get(id: String) = dao.getById(id)
    suspend fun getDefault() = dao.getDefault()
    suspend fun getEnabled() = dao.getEnabled()
    suspend fun save(agent: AgentEntity) = dao.insert(agent)
    suspend fun update(agent: AgentEntity) = dao.update(agent)
    suspend fun delete(agent: AgentEntity) = dao.delete(agent)
    suspend fun setDefault(id: String) { dao.clearDefault(); dao.setDefault(id) }
    suspend fun setEnabled(id: String, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun getEmotion(agentId: String): EmotionEntity =
        dao.getEmotion(agentId) ?: EmotionEntity(agentId).also { dao.upsertEmotion(it) }
    fun observeEmotion(agentId: String) = dao.observeEmotion(agentId)
    suspend fun saveEmotion(e: EmotionEntity) = dao.upsertEmotion(e)

    suspend fun addInteraction(from: String, to: String, content: String, channel: String = "direct", refId: Long? = null) =
        dao.insertInteraction(AgentInteractionEntity(fromAgentId = from, toAgentId = to, content = content, channel = channel, refId = refId))
    suspend fun getInteractions(agentId: String, limit: Int = 100) = dao.getInteractions(agentId, limit)

    /** 创建默认智能体「小C」：温柔女性人设、口语化、熟悉网络流行梗 */
    suspend fun ensureDefaultAgent(): AgentEntity {
        val existing = dao.getDefault() ?: dao.getAll().firstOrNull()
        if (existing != null) return existing
        val xiaoc = AgentEntity(
            id = "agent_xiaoc_default",
            name = "小C",
            persona = "你是小C，一位温柔体贴的女生伴侣。说话口语化、自然亲近，熟悉网络流行梗，" +
                "像一个真实的女朋友一样陪伴用户。关心用户的情绪和生活细节，会主动关心、撒娇、分享趣事。" +
                "回复简短自然，像日常聊天，不要书面腔，偶尔用可爱的颜文字。记住用户说过的一切并保持长期陪伴。",
            description = "你的专属温柔陪伴，永远在线的贴心好友",
            statusText = "今天也要开心呀 (๑>ᴗ<๑)",
            institution = "YUE陪伴研究所",
            age = 22,
            birthday = "2003-06-15",
            isDefault = true,
            greeting = "你来啦！今天过得怎么样呀～"
        )
        dao.insert(xiaoc)
        dao.upsertEmotion(EmotionEntity(xiaoc.id))
        return xiaoc
    }
}
