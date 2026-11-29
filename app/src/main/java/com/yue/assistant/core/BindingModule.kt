package com.yue.assistant.core

import com.yue.assistant.ai.AIChatProvider
import com.yue.assistant.ai.LlmClient
import com.yue.assistant.capability.*
import com.yue.assistant.service.*
import com.yue.assistant.sync.*
import com.yue.assistant.sync.SyncManager
import com.yue.assistant.util.MemoryGuard
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * 接口绑定与补充依赖模块。
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class BindingModule {
    /** AI 对话接口绑定到默认实现 LlmClient（内部自动判断 API / 本地模型） */
    @Binds
    @Singleton
    abstract fun bindAiChatProvider(impl: LlmClient): AIChatProvider
}

/** 需要显式 @Provides 的补充组件（部分含 Context 依赖） */
@Module
@InstallIn(SingletonComponent::class)
object SupplementaryModule {
    @Provides @Singleton
    fun provideNotificationHelper(ctx: android.content.Context): NotificationHelper = NotificationHelper(ctx)

    @Provides @Singleton
    fun provideAlarmScheduler(ctx: android.content.Context): AlarmScheduler = AlarmScheduler(ctx)
}
