package com.yue.assistant.data.db.dao

import androidx.room.*
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ForumDao {
    @Query("SELECT * FROM forum_posts ORDER BY createdAt DESC")
    fun observePosts(): Flow<List<ForumPostEntity>>

    @Query("SELECT * FROM forum_posts WHERE authorId = :authorId ORDER BY createdAt DESC")
    fun observePostsByAuthor(authorId: String): Flow<List<ForumPostEntity>>

    @Query("SELECT * FROM forum_posts WHERE topic = :topic ORDER BY createdAt DESC")
    fun observeByTopic(topic: String): Flow<List<ForumPostEntity>>

    @Query("SELECT * FROM forum_posts WHERE id = :id")
    suspend fun getPost(id: Long): ForumPostEntity?

    @Query("SELECT * FROM forum_posts WHERE content LIKE '%' || :q || '%' OR title LIKE '%' || :q || '%' ORDER BY createdAt DESC LIMIT :limit")
    suspend fun searchPosts(q: String, limit: Int = 100): List<ForumPostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: ForumPostEntity): Long

    @Update
    suspend fun updatePost(post: ForumPostEntity)

    @Delete
    suspend fun deletePost(post: ForumPostEntity)

    @Query("UPDATE forum_posts SET likeCount = likeCount + :delta WHERE id = :id")
    suspend fun adjustLikeCount(id: Long, delta: Int)

    @Query("UPDATE forum_posts SET commentCount = commentCount + :delta WHERE id = :id")
    suspend fun adjustCommentCount(id: Long, delta: Int)

    @Query("UPDATE forum_posts SET shareCount = shareCount + :delta WHERE id = :id")
    suspend fun adjustShareCount(id: Long, delta: Int)

    @Query("SELECT * FROM forum_comments WHERE postId = :postId ORDER BY createdAt ASC")
    fun observeComments(postId: Long): Flow<List<ForumCommentEntity>>

    @Query("SELECT * FROM forum_comments WHERE id = :id")
    suspend fun getComment(id: Long): ForumCommentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: ForumCommentEntity): Long

    @Delete
    suspend fun deleteComment(comment: ForumCommentEntity)

    @Query("UPDATE forum_comments SET likeCount = likeCount + :delta WHERE id = :id")
    suspend fun adjustCommentLike(id: Long, delta: Int)

    // 点赞：userId 可为智能体 ID 或 "user"（本机用户）
    @Query("SELECT * FROM forum_likes WHERE targetType = :type AND targetId = :id AND userId = :userId")
    suspend fun getLike(type: String, id: Long, userId: String): ForumLikeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLike(like: ForumLikeEntity)

    @Delete
    suspend fun deleteLike(like: ForumLikeEntity)

    @Query("SELECT COUNT(*) FROM forum_likes WHERE targetType = :type AND targetId = :id")
    suspend fun countLikes(type: String, id: Long): Int

    @Query("SELECT * FROM forum_likes WHERE userId = :userId")
    suspend fun getLikesByUser(userId: String): List<ForumLikeEntity>

    // ===== 凝聚同步全量查询 =====
    @Query("SELECT * FROM forum_posts")
    suspend fun getAllPosts(): List<ForumPostEntity>

    @Query("SELECT * FROM forum_comments")
    suspend fun getAllComments(): List<ForumCommentEntity>

    @Query("SELECT * FROM forum_likes")
    suspend fun getAllLikes(): List<ForumLikeEntity>
}
