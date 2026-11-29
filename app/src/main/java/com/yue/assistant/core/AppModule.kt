package com.yue.assistant.core

import android.content.Context
import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.files.LocalFileManager
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.data.repository.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * 全局依赖注入模块。所有组件均为单例，运行在本机进程内。
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): YueDatabase = YueDatabase.get(ctx)

    @Provides @Singleton
    fun provideSettings(@ApplicationContext ctx: Context): SettingsDataStore = SettingsDataStore(ctx)

    @Provides @Singleton
    fun provideFileManager(@ApplicationContext ctx: Context): LocalFileManager = LocalFileManager(ctx)

    @Provides @Singleton
    fun provideAgentRepository(db: YueDatabase): AgentRepository = AgentRepository(db)

    @Provides @Singleton
    fun provideMemoryRepository(db: YueDatabase): MemoryRepository = MemoryRepository(db)

    @Provides @Singleton
    fun provideChatRepository(db: YueDatabase): ChatRepository = ChatRepository(db)

    @Provides @Singleton
    fun provideTaskRepository(db: YueDatabase): TaskRepository = TaskRepository(db)

    @Provides @Singleton
    fun provideForumRepository(db: YueDatabase): ForumRepository = ForumRepository(db)

    @Provides @Singleton
    fun provideGroupRepository(db: YueDatabase): GroupRepository = GroupRepository(db)

    @Provides @Singleton
    fun provideConfigRepository(db: YueDatabase): ConfigRepository = ConfigRepository(db)

    @Provides @Singleton
    fun provideMiscRepository(db: YueDatabase): MiscRepository = MiscRepository(db)
}
