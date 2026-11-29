package com.yue.assistant.data.repository

import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ForumRepository @Inject constructor(private val db: YueDatabase) {
    private val dao get() = db.forumDao()
    fun observePosts(): Flow<List<ForumPostEntity>> = dao.observePosts()
    fun observeByAuthor(authorId: String) = dao.observePostsByAuthor(authorId)
    fun observeByTopic(topic: String) = dao.observeByTopic(topic)
    suspend fun getPost(id: Long) = dao.getPost(id)
    suspend fun search(q: String) = dao.searchPosts(q)
    suspend fun addPost(p: ForumPostEntity): Long = dao.insertPost(p)
    suspend fun updatePost(p: ForumPostEntity) = dao.updatePost(p)
    suspend fun deletePost(p: ForumPostEntity) = dao.deletePost(p)
    suspend fun likePost(id: Long, delta: Int) = dao.adjustLikeCount(id, delta)
    suspend fun sharePost(id: Long, delta: Int) = dao.adjustShareCount(id, delta)
    suspend fun commentPost(id: Long, delta: Int) = dao.adjustCommentCount(id, delta)

    fun observeComments(postId: Long): Flow<List<ForumCommentEntity>> = dao.observeComments(postId)
    suspend fun addComment(c: ForumCommentEntity): Long {
        val id = dao.insertComment(c)
        dao.adjustCommentCount(c.postId, 1)
        return id
    }
    suspend fun deleteComment(c: ForumCommentEntity) { dao.deleteComment(c); dao.adjustCommentCount(c.postId, -1) }
    suspend fun likeComment(id: Long, delta: Int) = dao.adjustCommentLike(id, delta)

    /** 切换点赞，返回是否已点赞。userId: "user" 或智能体 ID */
    suspend fun toggleLike(targetType: String, targetId: Long, userId: String): Boolean {
        val existing = dao.getLike(targetType, targetId, userId)
        return if (existing != null) {
            dao.deleteLike(existing)
            if (targetType == "post") dao.adjustLikeCount(targetId, -1) else dao.adjustCommentLike(targetId, -1)
            false
        } else {
            dao.insertLike(ForumLikeEntity(targetType, targetId, userId))
            if (targetType == "post") dao.adjustLikeCount(targetId, 1) else dao.adjustCommentLike(targetId, 1)
            true
        }
    }
    suspend fun isLiked(targetType: String, targetId: Long, userId: String) = dao.getLike(targetType, targetId, userId) != null
}
