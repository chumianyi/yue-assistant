package com.yue.assistant.data.db

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import com.yue.assistant.data.db.dao.*
import com.yue.assistant.data.db.entity.*

/**
 * YUE助理 唯一本地数据库。所有智能体、记忆、论坛、群聊、配置、日志数据全部存于此，
 * 无云端同步、无自建后端。
 */
@Database(
    entities = [
        AgentEntity::class, EmotionEntity::class, AgentInteractionEntity::class,
        MemoryEntity::class, VariableMemoryEntity::class, ChatMessageEntity::class, ChatSessionEntity::class,
        TaskEntity::class, TaskStepEntity::class,
        ForumPostEntity::class, ForumCommentEntity::class, ForumLikeEntity::class,
        ChatGroupEntity::class, GroupMemberEntity::class, GroupMessageEntity::class, GroupAnnouncementEntity::class,
        ApiConfigEntity::class, SkillEntity::class,
        TicketEntity::class, LogEntity::class, SyncRecordEntity::class, SyncCheckpointEntity::class,
        SearchCacheEntity::class, ImageCacheEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class YueDatabase : RoomDatabase() {
    abstract fun agentDao(): AgentDao
    abstract fun memoryDao(): MemoryDao
    abstract fun chatDao(): ChatDao
    abstract fun taskDao(): TaskDao
    abstract fun forumDao(): ForumDao
    abstract fun groupDao(): GroupDao
    abstract fun configDao(): ConfigDao
    abstract fun miscDao(): MiscDao

    companion object {
        @Volatile
        private var INSTANCE: YueDatabase? = null

        fun get(context: Context): YueDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    YueDatabase::class.java,
                    "yue_assistant.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {}
        }
    }
}
