package com.yue.assistant

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.yue.assistant.core.AppEvent
import com.yue.assistant.data.repository.MiscRepository
import com.yue.assistant.service.BootReceiver
import com.yue.assistant.util.AppLogger
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Inject

/**
 * YUE助理 Application。全部初始化均在本地完成，无任何自建后端服务连接。
 */
@HiltAndroidApp
class YueApplication : Application(), Configuration.Provider {
    @Inject lateinit var logger: AppLogger
    @Inject lateinit var miscRepository: MiscRepository
    @Inject lateinit var workerFactory: HiltWorkerFactory

    val appScope = CoroutineScope(SupervisorJob())

    companion object {
        private var instance: YueApplication? = null
        fun getInstance(): YueApplication = instance
            ?: throw IllegalStateException("YueApplication 尚未初始化")
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        logger.bindRepository { miscRepository }
        logger.i(AppLogger.CAT_SYSTEM, "YUE助理启动，全部数据本地存储，无自建服务器")
        ensureBootReceiver()
    }

    private fun ensureBootReceiver() {
        val cn = ComponentName(this, BootReceiver::class.java)
        packageManager.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
}
