package com.yue.assistant.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 任务队列：任务规划子系统拆解出的任务与提醒/闹钟，持久化保存，
 * 应用被后台清除后到达触发时间仍可继续执行。
 */
@Entity(tableName = "tasks", indices = [Index("agentId"), Index("status"), Index("triggerAt")])
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val agentId: String,
    val title: String,
    val description: String = "",
    val type: String = "plan",
    val status: String = "pending",
    val triggerAt: Long? = null,
    val repeatRule: String? = null,
    val priority: Int = 0,
    val payload: String? = null,
    val alarmId: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

/**
 * 任务拆解后的多步子任务。
 */
@Entity(tableName = "task_steps", indices = [Index("taskId")])
data class TaskStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val stepIndex: Int,
    val description: String,
    val status: String = "pending",
    val result: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
