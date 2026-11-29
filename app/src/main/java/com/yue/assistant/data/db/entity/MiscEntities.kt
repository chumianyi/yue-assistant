package com.yue.assistant.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 电子票证：火车票、飞机票等，仅保存在本机。
 */
@Entity(tableName = "tickets", indices = [Index("type"), Index("travelDate")])
data class TicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String = "train",
    val title: String,
    val code: String? = null,
    val passenger: String? = null,
    val departure: String? = null,
    val arrival: String? = null,
    val travelDate: Long = 0L,
    val seat: String? = null,
    val nfcPayload: String? = null,
    val extraJson: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 本地日志：Agent 动作、API 调用、文件操作记录，仅存本机。
 */
@Entity(tableName = "logs", indices = [Index("category"), Index("timestamp"), Index("level")])
data class LogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String = "system",
    val level: String = "I",
    val message: String,
    val detail: String? = null,
    val agentId: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 凝聚同步记录与结果报告。
 */
@Entity(tableName = "sync_records", indices = [Index("method"), Index("startedAt")])
data class SyncRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val method: String = "nfc",
    val peerId: String,
    val direction: String = "bidirectional",
    val itemsJson: String = "[]",
    val successCount: Int = 0,
    val failCount: Int = 0,
    val detailJson: String? = null,
    val status: String = "running",
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null
)

/**
 * 断点续传检查点。
 */
@Entity(tableName = "sync_checkpoints", primaryKeys = ["transferId", "itemKey"])
data class SyncCheckpointEntity(
    val transferId: String,
    val itemKey: String,
    val lastOffset: Long = 0L,
    val totalBytes: Long = 0L,
    val payloadHash: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 搜索结果本地缓存（Bing 搜索 API）。
 */
@Entity(tableName = "search_cache", primaryKeys = ["queryHash"])
data class SearchCacheEntity(
    val queryHash: String,
    val query: String,
    val resultJson: String,
    val hitCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 图片缓存索引（论坛图片、AI 生成图片、头像素材）。
 */
@Entity(tableName = "image_cache", indices = [Index("hash")])
data class ImageCacheEntity(
    @PrimaryKey val path: String,
    val hash: String,
    val width: Int = 0,
    val height: Int = 0,
    val mime: String = "image/png",
    val sizeBytes: Long = 0L,
    val source: String = "local",
    val createdAt: Long = System.currentTimeMillis(),
    val lastAccessAt: Long = System.currentTimeMillis()
)
