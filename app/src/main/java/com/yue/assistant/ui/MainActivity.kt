package com.yue.assistant.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.yue.assistant.agent.AgentEngine
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.service.BackgroundWorker
import com.yue.assistant.service.BootReceiver
import com.yue.assistant.ui.navigation.YueNavHost
import com.yue.assistant.ui.theme.YueTheme
import com.yue.assistant.util.MemoryGuard
import com.yue.assistant.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var prefs: SettingsDataStore
    @Inject lateinit var agentEngine: AgentEngine
    @Inject lateinit var memoryGuard: MemoryGuard
    @Inject lateinit var logger: AppLogger

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 启动目标只读一次本地配置，立刻决定首屏；该读取已修复为 first() 不会挂起。
        val start = runBlocking {
            val accepted = prefs.getOnce(SettingsDataStore.Keys.DISCLAIMER_ACCEPTED, false)
            val onboarded = prefs.getOnce(SettingsDataStore.Keys.ONBOARDING_DONE, false)
            when {
                !accepted -> "disclaimer"
                !onboarded -> "onboarding"
                else -> "main"
            }
        }

        // 优先渲染 UI，保证任何后台初始化异常都不会导致白屏。
        setContent { YueTheme { YueNavHost(startDestination = start) } }

        requestBasicPermissions()

        // 后台初始化全部移到主线程之外，并逐个兜底，避免崩溃影响界面。
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { agentEngine.initialize() }
            runCatching { memoryGuard.checkOnStartup() }
            withContext(Dispatchers.Main) {
                runCatching { BackgroundWorker.schedule(this@MainActivity) }
                runCatching {
                    startService(android.content.Intent(this@MainActivity, com.yue.assistant.service.AgentForegroundService::class.java))
                }
            }
        }
    }

    private fun requestBasicPermissions() {
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= 31) perms.add(Manifest.permission.BLUETOOTH_CONNECT)
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.READ_MEDIA_IMAGES)
        val toRequest = perms.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (toRequest.isNotEmpty()) permissionLauncher.launch(toRequest.toTypedArray())
    }
}
