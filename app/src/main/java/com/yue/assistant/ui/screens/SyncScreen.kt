package com.yue.assistant.ui.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.yue.assistant.ui.components.NeoButton

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yue.assistant.sync.NfcSyncChannel
import com.yue.assistant.core.Constants
import com.yue.assistant.data.repository.MiscRepository
import com.yue.assistant.sync.BluetoothSyncChannel
import com.yue.assistant.sync.SyncManager
import com.yue.assistant.sync.WifiDirectSync
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

class SyncViewModel @Inject constructor(
    val sync: SyncManager,
    val nfc: NfcSyncChannel,
    val bluetooth: BluetoothSyncChannel,
    val wifi: WifiDirectSync,
    val misc: MiscRepository
) : ViewModel() {
    fun startBluetoothServer() = bluetooth.startServer()
    fun startWifiServer() = wifi.startServer()
    fun nfcAvailable() = nfc.available()
    fun deviceId() = sync.deviceId()
    fun history() = viewModelScope.launch { misc.syncRecords(20) }
}

/** 凝聚同步页：NFC / 蓝牙 / WiFi 三种点对点同步，断点续传，结果报告 */
@Composable
fun SyncScreen(navController: NavController, vm: SyncViewModel = hiltViewModel()) {
    val progress by vm.sync.progress.collectAsState()
    var report by remember { mutableStateOf<SyncManager.SyncReport?>(null) }

    LaunchedEffect(progress) {
        if (progress is SyncManager.SyncProgress.Done) report = (progress as SyncManager.SyncProgress.Done).report
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Default.ArrowBack, null) }
            Text("凝聚同步", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("本机设备 ID：${vm.deviceId()}", style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
            Spacer(Modifier.height(6.dp))
            Text("全部数据仅通过点对点直传，不经过任何服务器中转", style = MaterialTheme.typography.bodyMedium, color = NeoColors.Primary)
            Spacer(Modifier.height(16.dp))

            NeoCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text("NFC 触碰同步", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("两台手机靠近触发 NFC，交换同步握手信息，大数据由蓝牙/WiFi 承接。${if (vm.nfcAvailable()) "（NFC 可用）" else "（NFC 不可用）"}",
                    style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
            }
            NeoCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text("蓝牙配对同步", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("通过蓝牙配对双向传输整套数据，支持断点续传。", style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
                Spacer(Modifier.height(8.dp))
                NeoButton("开启接收服务", { vm.startBluetoothServer() }, containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = NeoColors.TextPrimary)
            }
            NeoCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text("WiFi 局域网同步", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("两台设备接入同一局域网，建立点对点连接批量同步。", style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
                Spacer(Modifier.height(8.dp))
                NeoButton("开启接收服务", { vm.startWifiServer() }, containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = NeoColors.TextPrimary)
            }

            when (val p = progress) {
                is SyncManager.SyncProgress.Running -> {
                    Spacer(Modifier.height(16.dp))
                    Text("同步进度：${(p.percent * 100).toInt()}% · ${p.item}", style = MaterialTheme.typography.bodyMedium, color = NeoColors.Primary)
                    LinearProgressIndicator(progress = p.percent, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
                else -> {}
            }
            report?.let { r ->
                Spacer(Modifier.height(16.dp))
                Text("同步结果报告", style = MaterialTheme.typography.titleMedium, color = NeoColors.Success)
                Text("成功：${r.successItems.joinToString("、")}", style = MaterialTheme.typography.bodyMedium)
                Text("失败：${if (r.failedItems.isEmpty()) "无" else r.failedItems.joinToString("、")}", style = MaterialTheme.typography.bodyMedium, color = NeoColors.Error)
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
