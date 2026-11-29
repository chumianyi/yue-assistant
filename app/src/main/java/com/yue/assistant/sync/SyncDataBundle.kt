package com.yue.assistant.sync

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.db.entity.*

/**
 * 凝聚同步数据打包 / 解包：把智能体、记忆、配置、技能、论坛、群聊、票证等全部数据
 * 序列化为本地数据包（JSON），用于点对点直传与单个体导入导出。
 * 全程不经外部服务器中转。
 */
class SyncDataBundle @javax.inject.Inject constructor() {
    private val gson = Gson()

    data class BundleData(
        val version: String = "1.0",
        val deviceId: String,
        val exportedAt: Long = System.currentTimeMillis(),
        val agents: List<AgentEntity> = emptyList(),
        val emotions: List<EmotionEntity> = emptyList(),
        val interactions: List<AgentInteractionEntity> = emptyList(),
        val memories: List<MemoryEntity> = emptyList(),
        val variables: List<VariableMemoryEntity> = emptyList(),
        val apiConfigs: List<ApiConfigEntity> = emptyList(),
        val skills: List<SkillEntity> = emptyList(),
        val forumPosts: List<ForumPostEntity> = emptyList(),
        val forumComments: List<ForumCommentEntity> = emptyList(),
        val forumLikes: List<ForumLikeEntity> = emptyList(),
        val chatGroups: List<ChatGroupEntity> = emptyList(),
        val groupMembers: List<GroupMemberEntity> = emptyList(),
        val groupMessages: List<GroupMessageEntity> = emptyList(),
        val tickets: List<TicketEntity> = emptyList()
    )

    /** 全量导出本机数据（供 NFC/蓝牙/WiFi 同步或备份） */
    suspend fun export(db: YueDatabase, deviceId: String): String {
        val bundle = BundleData(
            deviceId = deviceId,
            agents = db.agentDao().getAll(),
            emotions = db.agentDao().getAllEmotions(),
            interactions = db.agentDao().getAllInteractions(),
            memories = db.memoryDao().getAllMemories(),
            variables = db.memoryDao().getAllVariables(),
            apiConfigs = db.configDao().getAllConfigs(),
            skills = db.configDao().getAllSkills(),
            forumPosts = db.forumDao().getAllPosts(),
            forumComments = db.forumDao().getAllComments(),
            forumLikes = db.forumDao().getAllLikes(),
            chatGroups = db.groupDao().getAllGroups(),
            groupMembers = db.groupDao().getAllMembers(),
            groupMessages = db.groupDao().getAllMessages(),
            tickets = db.miscDao().getAllTickets()
        )
        return gson.toJson(bundle)
    }

    /** 导出单个智能体数据包（人设、记忆、头像、主页素材、技能列表） */
    suspend fun exportSingleAgent(db: YueDatabase, agentId: String): String {
        val agent = db.agentDao().getById(agentId) ?: return "{}"
        val obj = JsonObject().apply {
            addProperty("type", "agent_package")
            add("agent", gson.toJsonTree(agent))
            add("emotion", gson.toJsonTree(db.agentDao().getEmotion(agentId)))
            add("memories", gson.toJsonTree(db.memoryDao().getRecent(agentId, Int.MAX_VALUE)))
            add("variables", gson.toJsonTree(db.memoryDao().getVariables(agentId)))
            add("apiConfigs", gson.toJsonTree(
                db.configDao().getByType(agentId, "llm").plus(db.configDao().getByType(agentId, "vision"))
            ))
        }
        return gson.toJson(obj)
    }

    /** 导入数据包到本地（双向同步的接收端） */
    suspend fun import(db: YueDatabase, json: String): ImportReport {
        return try {
            val obj = gson.fromJson(json, JsonObject::class.java)
                ?: return ImportReport(0, 1, "数据包格式错误")

            // 单智能体数据包
            if (obj.get("type")?.asString == "agent_package") {
                val agent = gson.fromJson(obj.get("agent"), AgentEntity::class.java)
                db.agentDao().insert(agent)
                val emotion = gson.fromJson(obj.get("emotion"), EmotionEntity::class.java)
                emotion?.let { db.agentDao().upsertEmotion(it) }
                val mems = gson.fromJson(obj.get("memories"), Array<MemoryEntity>::class.java) ?: emptyArray()
                mems.forEach { db.memoryDao().insert(it) }
                val vars = gson.fromJson(obj.get("variables"), Array<VariableMemoryEntity>::class.java) ?: emptyArray()
                vars.forEach { db.memoryDao().upsertVariable(it) }
                val cfgs = gson.fromJson(obj.get("apiConfigs"), Array<ApiConfigEntity>::class.java) ?: emptyArray()
                cfgs.forEach { db.configDao().insert(it) }
                return ImportReport(1 + mems.size + vars.size + cfgs.size, 0, "单智能体数据包导入完成")
            }

            // 全量数据包
            val bundle = gson.fromJson(json, BundleData::class.java) ?: return ImportReport(0, 1, "解析失败")
            var success = 0
            var fail = 0
            suspend fun <T> applyImport(items: List<T>, insert: suspend (T) -> Unit) {
                items.forEach { runCatching { insert(it); success++ }.onFailure { fail++ } }
            }
            applyImport(bundle.agents) { db.agentDao().insert(it) }
            applyImport(bundle.emotions) { db.agentDao().upsertEmotion(it) }
            applyImport(bundle.interactions) { db.agentDao().insertInteraction(it) }
            applyImport(bundle.memories) { db.memoryDao().insert(it) }
            applyImport(bundle.variables) { db.memoryDao().upsertVariable(it) }
            applyImport(bundle.apiConfigs) { db.configDao().insert(it) }
            applyImport(bundle.skills) { db.configDao().insertSkill(it) }
            applyImport(bundle.forumPosts) { db.forumDao().insertPost(it) }
            applyImport(bundle.forumComments) { db.forumDao().insertComment(it) }
            applyImport(bundle.forumLikes) { db.forumDao().insertLike(it) }
            applyImport(bundle.chatGroups) { db.groupDao().insertGroup(it) }
            applyImport(bundle.groupMembers) { db.groupDao().insertMember(it) }
            applyImport(bundle.groupMessages) { db.groupDao().insertMessage(it) }
            applyImport(bundle.tickets) { db.miscDao().insertTicket(it) }
            ImportReport(success, fail, "全量同步导入完成")
        } catch (e: Exception) { ImportReport(0, 1, e.message ?: "导入失败") }
    }

    data class ImportReport(val success: Int, val fail: Int, val message: String)
}
