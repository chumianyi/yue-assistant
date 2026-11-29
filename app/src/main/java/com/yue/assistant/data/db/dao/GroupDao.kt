package com.yue.assistant.data.db.dao

import androidx.room.*
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupDao {
    @Query("SELECT * FROM chat_groups ORDER BY createdAt DESC")
    fun observeGroups(): Flow<List<ChatGroupEntity>>

    @Query("SELECT * FROM chat_groups WHERE id = :id")
    suspend fun getGroup(id: String): ChatGroupEntity?

    @Query("SELECT * FROM chat_groups WHERE autoChatEnabled = 1")
    suspend fun getAutoChatGroups(): List<ChatGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: ChatGroupEntity)

    @Update
    suspend fun updateGroup(group: ChatGroupEntity)

    @Delete
    suspend fun deleteGroup(group: ChatGroupEntity)

    @Query("UPDATE chat_groups SET announcement = :content, announcementEditor = :editor WHERE id = :id")
    suspend fun updateAnnouncement(id: String, content: String, editor: String)

    @Query("UPDATE chat_groups SET lastAutoChatAt = :now WHERE id = :id")
    suspend fun touchAutoChat(id: String, now: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<GroupMemberEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: GroupMemberEntity)

    @Query("SELECT * FROM group_members WHERE groupId = :groupId")
    fun observeMembers(groupId: String): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM group_members WHERE groupId = :groupId")
    suspend fun getMembers(groupId: String): List<GroupMemberEntity>

    @Query("SELECT * FROM group_members WHERE groupId = :groupId AND memberId = :memberId")
    suspend fun getMember(groupId: String, memberId: String): GroupMemberEntity?

    @Query("UPDATE group_members SET role = :role WHERE groupId = :groupId AND memberId = :memberId")
    suspend fun setRole(groupId: String, memberId: String, role: String)

    @Query("DELETE FROM group_members WHERE groupId = :groupId AND memberId = :memberId")
    suspend fun removeMember(groupId: String, memberId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: GroupMessageEntity): Long

    @Query("SELECT * FROM group_messages WHERE groupId = :groupId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(groupId: String): Flow<List<GroupMessageEntity>>

    @Query("SELECT * FROM group_messages WHERE groupId = :groupId ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentMessages(groupId: String, limit: Int = 50): List<GroupMessageEntity>

    @Query("SELECT * FROM group_messages WHERE id = :id")
    suspend fun getMessage(id: Long): GroupMessageEntity?

    @Query("UPDATE group_messages SET likeCount = likeCount + :delta WHERE id = :id")
    suspend fun adjustMessageLike(id: Long, delta: Int)

    @Query("DELETE FROM group_messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: GroupAnnouncementEntity)

    @Query("SELECT * FROM group_announcements WHERE groupId = :groupId ORDER BY createdAt DESC")
    fun observeAnnouncements(groupId: String): Flow<List<GroupAnnouncementEntity>>

    // ===== 凝聚同步全量查询 =====
    @Query("SELECT * FROM chat_groups")
    suspend fun getAllGroups(): List<ChatGroupEntity>

    @Query("SELECT * FROM group_members")
    suspend fun getAllMembers(): List<GroupMemberEntity>

    @Query("SELECT * FROM group_messages")
    suspend fun getAllMessages(): List<GroupMessageEntity>

    @Query("SELECT * FROM group_announcements")
    suspend fun getAllAnnouncements(): List<GroupAnnouncementEntity>
}
