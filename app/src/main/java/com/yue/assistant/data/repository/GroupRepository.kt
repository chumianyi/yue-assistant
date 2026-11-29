package com.yue.assistant.data.repository

import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GroupRepository @Inject constructor(private val db: YueDatabase) {
    private val dao get() = db.groupDao()
    fun observeGroups(): Flow<List<ChatGroupEntity>> = dao.observeGroups()
    suspend fun getGroup(id: String) = dao.getGroup(id)
    fun getGroupFlow(id: String): Flow<ChatGroupEntity?> = dao.observeGroups().map { list -> list.find { it.id == id } }
    suspend fun autoChatGroups() = dao.getAutoChatGroups()
    suspend fun saveGroup(g: ChatGroupEntity) = dao.insertGroup(g)
    suspend fun updateGroup(g: ChatGroupEntity) = dao.updateGroup(g)
    suspend fun deleteGroup(g: ChatGroupEntity) = dao.deleteGroup(g)
    suspend fun setAnnouncement(id: String, content: String, editor: String) {
        dao.updateAnnouncement(id, content, editor)
        dao.insertAnnouncement(GroupAnnouncementEntity(groupId = id, content = content, editorId = editor))
    }
    suspend fun touchAutoChat(id: String) = dao.touchAutoChat(id)

    suspend fun addMembers(members: List<GroupMemberEntity>) = dao.insertMembers(members)
    suspend fun addMember(m: GroupMemberEntity) = dao.insertMember(m)
    fun observeMembers(groupId: String): Flow<List<GroupMemberEntity>> = dao.observeMembers(groupId)
    suspend fun members(groupId: String) = dao.getMembers(groupId)
    suspend fun member(groupId: String, memberId: String) = dao.getMember(groupId, memberId)
    suspend fun setRole(groupId: String, memberId: String, role: String) = dao.setRole(groupId, memberId, role)
    suspend fun removeMember(groupId: String, memberId: String) = dao.removeMember(groupId, memberId)

    suspend fun addMessage(m: GroupMessageEntity): Long = dao.insertMessage(m)
    fun observeMessages(groupId: String): Flow<List<GroupMessageEntity>> = dao.observeMessages(groupId)
    suspend fun recentMessages(groupId: String, limit: Int = 50) = dao.getRecentMessages(groupId, limit)
    suspend fun getMessage(id: Long) = dao.getMessage(id)
    suspend fun likeMessage(id: Long, delta: Int) = dao.adjustMessageLike(id, delta)
    suspend fun deleteMessage(id: Long) = dao.deleteMessage(id)
    fun observeAnnouncements(groupId: String) = dao.observeAnnouncements(groupId)
}
