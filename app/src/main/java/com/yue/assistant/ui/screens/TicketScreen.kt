package com.yue.assistant.ui.screens
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yue.assistant.data.db.entity.TicketEntity
import com.yue.assistant.data.repository.MiscRepository
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.components.NeoTextField
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

class TicketViewModel @Inject constructor(val misc: MiscRepository) : ViewModel() {
    fun add(title: String, type: String, code: String, passenger: String, payload: String, onDone: () -> Unit) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        misc.addTicket(TicketEntity(title = title, type = type, code = code, passenger = passenger,
            nfcPayload = payload.ifBlank { code }, travelDate = System.currentTimeMillis()))
        onDone()
    }
    fun delete(t: TicketEntity) = viewModelScope.launch { misc.deleteTicket(t) }
}

/** 电子票证：保存火车票/飞机票等，支持 NFC 核验，仅存本机 */
@Composable
fun TicketScreen(navController: NavController, vm: TicketViewModel = hiltViewModel()) {
    val tickets by vm.misc.observeTickets().collectAsState(emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("train") }
    var code by remember { mutableStateOf("") }
    var passenger by remember { mutableStateOf("") }
    var payload by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            item { Spacer(Modifier.height(16.dp)); Text("电子票证", style = MaterialTheme.typography.headlineMedium); Spacer(Modifier.height(12.dp)) }
            items(tickets, key = { it.id }) { t ->
                NeoCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Text(t.title, style = MaterialTheme.typography.titleMedium)
                    Text("${if (t.type == "train") "火车票" else if (t.type == "flight") "飞机票" else t.type} · ${t.passenger ?: ""}",
                        style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
                    Text("票证码：${t.code ?: "—"}", style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary)
                    Text("NFC 核验载荷：${t.nfcPayload?.take(30) ?: "未设置"}", style = MaterialTheme.typography.labelSmall, color = NeoColors.Primary)
                    TextButton(onClick = { vm.delete(t) }) { Text("删除", color = NeoColors.Error) }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
        FloatingActionButton(onClick = { showAdd = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp), containerColor = NeoColors.Primary) {
            Icon(Icons.Default.Add, "添加票证", tint = androidx.compose.ui.graphics.Color.White)
        }
    }

    if (showAdd) AlertDialog(onDismissRequest = { showAdd = false }, title = { Text("添加电子票证") },
        text = {
            Column {
                NeoTextField(title, { title = it }, placeholder = "票证名称")
                Spacer(Modifier.height(8.dp))
                Row { FilterChip(selected = type == "train", onClick = { type = "train" }, label = { Text("火车票") }); Spacer(Modifier.width(8.dp)); FilterChip(selected = type == "flight", onClick = { type = "flight" }, label = { Text("飞机票") }) }
                Spacer(Modifier.height(8.dp))
                NeoTextField(code, { code = it }, placeholder = "票证编号")
                Spacer(Modifier.height(8.dp))
                NeoTextField(passenger, { passenger = it }, placeholder = "乘客姓名")
                Spacer(Modifier.height(8.dp))
                NeoTextField(payload, { payload = it }, placeholder = "NFC 核验载荷（可选）")
            }
        },
        confirmButton = { TextButton(onClick = { vm.add(title, type, code, passenger, payload) { title = ""; code = ""; passenger = ""; payload = ""; showAdd = false } }) { Text("保存") } },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("取消") } })
}
