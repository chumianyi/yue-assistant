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
import com.yue.assistant.agent.AgentEngine
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.service.BackgroundWorker
import com.yue.assistant.service.BootReceiver
import com.yue.assistant.ui.navigation.YueNavHost
import com.yue.assistant.ui.theme.YueTheme
import com.yue.assistant.util.MemoryGuard
import com.yue.assistant.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
        requestBasicPermissions()
        runBlocking {
            agentEngine.initialize()
            memoryGuard.checkOnStartup()
        }
        BackgroundWorker.schedule(this)
        startService(android.content.Intent(this, com.yue.assistant.service.AgentForegroundService::class.java))

        val start = runBlocking {
            val accepted = prefs.getOnce(SettingsDataStore.Keys.DISCLAIMER_ACCEPTED, false)
            val onboarded = prefs.getOnce(SettingsDataStore.Keys.ONBOARDING_DONE, false)
            when {
                !accepted -> "disclaimer"
                !onboarded -> "onboarding"
                else -> "main"
            }
        }

        setContent { YueTheme { YueNavHost(startDestination = start) } }
    }

    private fun requestBasicPermissions() {
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= 31) perms.add(Manifest.permission.BLUETOOTH_CONNECT)
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.READ_MEDIA_IMAGES)
        val toRequest = perms.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (toRequest.isNotEmpty()) permissionLauncher.launch(toRequest.toTypedArray())
    }
}
