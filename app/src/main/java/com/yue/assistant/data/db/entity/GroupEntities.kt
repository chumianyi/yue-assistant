package com.yue.assistant.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * AI 聊群。群数据全部本地持久化，后台 Agent 可自主发言。
 */
@Entity(tableName = "chat_groups", indices = [Index("autoChatEnabled")])
data class ChatGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val avatarPath: String? = null,
    val announcement: String = "",
    val announcementEditor: String? = null,
    val ownerId: String,
    val autoChatEnabled: Boolean = true,
    val autoChatIntervalMin: Int = 30,
    val lastAutoChatAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 群成员。role: owner / admin / member。
 */
@Entity(tableName = "group_members", indices = [Index("groupId"), Index("memberId")],
    primaryKeys = ["groupId", "memberId"])
data class GroupMemberEntity(
    val groupId: String,
    val memberId: String,
    val memberType: String = "agent",
    val role: String = "member",
    val nickname: String? = null,
    val joinedAt: Long = System.currentTimeMillis()
)

/**
 * 群消息，支持艾特、艾特全体、引用消息、点赞消息。
 */
@Entity(tableName = "group_messages", indices = [Index("groupId"), Index("createdAt")])
data class GroupMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: String,
    val senderId: String,
    val senderType: String = "agent",
    val content: String,
    val messageType: String = "text",
    val quoteMessageId: Long? = null,
    val atTargets: String? = null,
    val atAll: Boolean = false,
    val likeCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 群公告历史，群主与管理员可编辑、发布、修改。
 */
@Entity(tableName = "group_announcements", indices = [Index("groupId")])
data class GroupAnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: String,
    val content: String,
    val editorId: String,
    val createdAt: Long = System.currentTimeMillis()
)
