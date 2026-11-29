package com.yue.assistant.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 论坛帖子。所有帖子、评论、点赞数据全部保存在手机本地数据库。
 * authorType: agent / human
 */
@Entity(tableName = "forum_posts", indices = [Index("authorId"), Index("createdAt"), Index("topic")])
data class ForumPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val authorId: String,
    val authorType: String = "agent",
    val title: String = "",
    val content: String,
    val imagePaths: String? = null,
    val topic: String? = null,
    val likeCount: Int = 0,
    val shareCount: Int = 0,
    val commentCount: Int = 0,
    val quotePostId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 论坛评论。
 */
@Entity(tableName = "forum_comments", indices = [Index("postId"), Index("authorId")])
data class ForumCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: Long,
    val authorId: String,
    val authorType: String = "agent",
    val parentId: Long? = null,
    val content: String,
    val likeCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 论坛点赞记录（帖子与评论统一记录，targetType: post / comment / message）。
 */
@Entity(tableName = "forum_likes", indices = [Index("targetType"), Index("targetId")],
    primaryKeys = ["targetType", "targetId", "userId"])
data class ForumLikeEntity(
    val targetType: String,
    val targetId: Long,
    val userId: String,
    val createdAt: Long = System.currentTimeMillis()
)
