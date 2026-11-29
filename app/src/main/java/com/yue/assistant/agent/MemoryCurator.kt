package com.yue.assistant.agent

import com.yue.assistant.core.Constants
import com.yue.assistant.data.repository.MemoryRepository
import com.yue.assistant.util.AppLogger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 记忆整理 / 后台自省：复盘过往对话，剔除无效冗余记忆，压缩数据库占用空间。
 * 可设置开关，用户可关闭自动自省避免占用设备资源。
 */
@Singleton
class MemoryCurator @Inject constructor(
    private val memoryRepo: MemoryRepository,
    private val logger: AppLogger
) {
    /** 对单个智能体执行自省整理 */
    suspend fun introspect(agentId: String): Report {
        val all = memoryRepo.recent(agentId, Int.MAX_VALUE)
        var archived = 0
        var deleted = 0

        // 1. 清理已过期短期记忆
        for (m in all) {
            if (m.expiresAt != null && m.expiresAt!! < System.currentTimeMillis()) {
                memoryRepo.delete(m.id); deleted++
            }
        }
        // 2. 归档低重要性且长期未访问的短期记忆
        val now = System.currentTimeMillis()
        for (m in all) {
            if (m.type == Constants.MEM_SHORT && m.importance < 0.25f && !m.isArchived &&
                now - m.lastAccessedAt > 7 * 24 * 3600 * 1000L) {
                memoryRepo.archive(m.id); archived++
            }
        }
        // 3. 同内容去重（保留访问次数最高的一条）
        val groups = all.filter { !it.isArchived }.groupBy { it.content.trim() }
        for ((_, list) in groups) {
            if (list.size > 1) {
                val sorted = list.sortedByDescending { it.accessCount }
                for (dup in sorted.drop(1)) { memoryRepo.delete(dup.id); deleted++ }
            }
        }
        logger.i(AppLogger.CAT_AGENT, "自省完成 [$agentId]：归档 $archived 条，删除 $deleted 条冗余记忆", agentId = agentId)
        return Report(archived, deleted, all.size)
    }

    data class Report(val archived: Int, val deleted: Int, val totalScanned: Int)
}
