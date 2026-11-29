package com.yue.assistant.data.db.dao

import androidx.room.*
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MiscDao {
    // 票证
    @Query("SELECT * FROM tickets ORDER BY travelDate DESC")
    fun observeTickets(): Flow<List<TicketEntity>>

    @Query("SELECT * FROM tickets WHERE id = :id")
    suspend fun getTicket(id: Long): TicketEntity?

    @Query("SELECT * FROM tickets WHERE nfcPayload = :payload LIMIT 1")
    suspend fun getTicketByNfcPayload(payload: String): TicketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: TicketEntity): Long

    @Delete
    suspend fun deleteTicket(ticket: TicketEntity)

    // 日志
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: LogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<LogEntity>)

    @Query("SELECT * FROM logs ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLogs(limit: Int = 500): List<LogEntity>

    @Query("SELECT * FROM logs WHERE category = :category ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getLogsByCategory(category: String, limit: Int = 500): List<LogEntity>

    @Query("DELETE FROM logs")
    suspend fun clearLogs()

    @Query("DELETE FROM logs WHERE timestamp < :before")
    suspend fun cleanOldLogs(before: Long)

    @Query("SELECT COUNT(*) FROM logs")
    suspend fun countLogs(): Int

    // 同步记录
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncRecord(record: SyncRecordEntity): Long

    @Query("SELECT * FROM sync_records ORDER BY startedAt DESC LIMIT :limit")
    suspend fun getSyncRecords(limit: Int = 50): List<SyncRecordEntity>

    @Query("UPDATE sync_records SET status = :status, finishedAt = :finished, successCount = :success, failCount = :fail, detailJson = :detail WHERE id = :id")
    suspend fun finishSyncRecord(id: Long, status: String, finished: Long, success: Int, fail: Int, detail: String?)

    // 断点续传
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckpoint(cp: SyncCheckpointEntity)

    @Query("SELECT * FROM sync_checkpoints WHERE transferId = :transferId AND itemKey = :itemKey")
    suspend fun getCheckpoint(transferId: String, itemKey: String): SyncCheckpointEntity?

    @Query("DELETE FROM sync_checkpoints WHERE transferId = :transferId")
    suspend fun clearCheckpoints(transferId: String)

    // 搜索缓存
    @Query("SELECT * FROM search_cache WHERE queryHash = :hash")
    suspend fun getSearchCache(hash: String): SearchCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchCache(cache: SearchCacheEntity)

    @Query("UPDATE search_cache SET hitCount = hitCount + 1 WHERE queryHash = :hash")
    suspend fun hitSearchCache(hash: String)

    @Query("DELETE FROM search_cache WHERE createdAt < :before")
    suspend fun cleanOldSearchCache(before: Long)

    // 图片缓存
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImageCache(cache: ImageCacheEntity)

    @Query("SELECT * FROM image_cache WHERE path = :path")
    suspend fun getImageCache(path: String): ImageCacheEntity?

    @Query("SELECT * FROM image_cache ORDER BY lastAccessAt ASC")
    suspend fun getAllImageCache(): List<ImageCacheEntity>

    @Query("UPDATE image_cache SET lastAccessAt = :now WHERE path = :path")
    suspend fun touchImageCache(path: String, now: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteImageCache(cache: ImageCacheEntity)

    @Query("DELETE FROM image_cache WHERE createdAt < :before")
    suspend fun cleanOldImageCache(before: Long)

    // ===== 凝聚同步全量查询 =====
    @Query("SELECT * FROM tickets")
    suspend fun getAllTickets(): List<TicketEntity>
}
