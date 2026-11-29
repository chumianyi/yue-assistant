package com.yue.assistant.data.repository

import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MiscRepository @Inject constructor(private val db: YueDatabase) {
    private val dao get() = db.miscDao()

    fun observeTickets(): Flow<List<TicketEntity>> = dao.observeTickets()
    suspend fun ticket(id: Long) = dao.getTicket(id)
    suspend fun ticketByNfc(payload: String) = dao.getTicketByNfcPayload(payload)
    suspend fun addTicket(t: TicketEntity): Long = dao.insertTicket(t)
    suspend fun deleteTicket(t: TicketEntity) = dao.deleteTicket(t)

    suspend fun log(category: String, level: String, message: String, detail: String? = null, agentId: String? = null) =
        dao.insertLog(LogEntity(category = category, level = level, message = message, detail = detail, agentId = agentId))
    suspend fun logs(limit: Int = 500) = dao.getRecentLogs(limit)
    suspend fun logsByCategory(category: String, limit: Int = 500) = dao.getLogsByCategory(category, limit)
    suspend fun clearLogs() = dao.clearLogs()
    suspend fun cleanOldLogs(before: Long) = dao.cleanOldLogs(before)
    suspend fun countLogs() = dao.countLogs()

    suspend fun addSyncRecord(r: SyncRecordEntity): Long = dao.insertSyncRecord(r)
    suspend fun syncRecords(limit: Int = 50) = dao.getSyncRecords(limit)
    suspend fun finishSync(id: Long, status: String, success: Int, fail: Int, detail: String?) =
        dao.finishSyncRecord(id, status, System.currentTimeMillis(), success, fail, detail)

    suspend fun getCheckpoint(transferId: String, itemKey: String) = dao.getCheckpoint(transferId, itemKey)
    suspend fun saveCheckpoint(cp: SyncCheckpointEntity) = dao.upsertCheckpoint(cp)
    suspend fun clearCheckpoints(transferId: String) = dao.clearCheckpoints(transferId)

    suspend fun searchCache(hash: String) = dao.getSearchCache(hash)
    suspend fun saveSearchCache(c: SearchCacheEntity) = dao.insertSearchCache(c)
    suspend fun hitSearch(hash: String) = dao.hitSearchCache(hash)
    suspend fun cleanSearchCache(before: Long) = dao.cleanOldSearchCache(before)

    suspend fun saveImageCache(c: ImageCacheEntity) = dao.insertImageCache(c)
    suspend fun imageCache(path: String) = dao.getImageCache(path)
    suspend fun allImageCache() = dao.getAllImageCache()
    suspend fun touchImage(path: String) = dao.touchImageCache(path)
    suspend fun deleteImageCache(c: ImageCacheEntity) = dao.deleteImageCache(c)
    suspend fun cleanImageCache(before: Long) = dao.cleanOldImageCache(before)
}
