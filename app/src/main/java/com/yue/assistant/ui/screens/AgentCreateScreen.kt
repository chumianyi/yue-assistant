package com.yue.assistant.ui.screens
import coil.request.ImageRequest
import com.yue.assistant.ui.components.NeoIconButton

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yue.assistant.data.files.LocalFileManager
import com.yue.assistant.data.repository.AgentRepository
import com.yue.assistant.util.ImageProcessor
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.components.NeoTextField
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

class AgentCreateViewModel @Inject constructor(
    val agents: AgentRepository,
    val fileManager: LocalFileManager,
    val imageProcessor: ImageProcessor
) : ViewModel() {
    fun save(name: String, persona: String, desc: String, inst: String, age: String, birthday: String, avatarPath: String?, onDone: () -> Unit) =
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            val id = "agent_${UUID.randomUUID().toString().take(12)}"
            agents.save(com.yue.assistant.data.db.entity.AgentEntity(
                id = id, name = name.trim(), persona = persona, description = desc,
                institution = inst, age = age.toIntOrNull(), birthday = birthday, avatarPath = avatarPath
            ))
            onDone()
        }
}

/** 智能体创建页：支持绿幕抠图导入头像/背景素材 */
@Composable
fun AgentCreateScreen(navController: NavController, vm: AgentCreateViewModel = hiltViewModel()) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf("") }
    var persona by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var inst by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var birthday by remember { mutableStateOf("") }
    var avatarPath by remember { mutableStateOf<String?>(null) }
    var cutoutResult by remember { mutableStateOf<Bitmap?>(null) }
    var greenScreen by remember { mutableStateOf(true) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val file = vm.fileManager.importFromUri(uri, vm.fileManager.avatarsDir, "avatar.png")
            file?.let { f ->
                if (greenScreen) {
                    val bmp = vm.imageProcessor.removeGreenScreen(f)
                    cutoutResult = bmp
                    val out = File(vm.fileManager.avatarsDir, "cutout_${System.currentTimeMillis()}.png")
                    vm.imageProcessor.saveBitmap(bmp, out)
                    avatarPath = out.absolutePath
                } else avatarPath = f.absolutePath
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = NeoColors.TextPrimary)
            Spacer(Modifier.width(8.dp))
            Text("创建智能体", style = MaterialTheme.typography.titleLarge)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(12.dp))
            // 头像预览与选择
            Box(Modifier.align(Alignment.CenterHorizontally).size(100.dp).clip(CircleShape)
                .background(NeoColors.Primary.copy(alpha = 0.15f)), Alignment.Center) {
                if (cutoutResult != null) Image(cutoutResult!!.asImageBitmap(), null, Modifier.fillMaxSize().clip(CircleShape))
                else if (avatarPath != null && File(avatarPath!!).exists())
                    coil.compose.AsyncImage(coil.request.ImageRequest.Builder(context).data(File(avatarPath!!)).build(),
                        null, Modifier.fillMaxSize().clip(CircleShape))
                else Icon(Icons.Default.AddAPhoto, null, tint = NeoColors.Primary, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = { picker.launch("image/*") }, Modifier.align(Alignment.CenterHorizontally)) {
                Text("选择头像素材")
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = greenScreen, onCheckedChange = { greenScreen = it })
                Text("绿幕抠图（自动去除绿色背景）")
            }
            Spacer(Modifier.height(16.dp))
            NeoTextField(name, { name = it }, placeholder = "智能体名字，例如：小C")
            Spacer(Modifier.height(12.dp))
            NeoTextField(desc, { desc = it }, placeholder = "一句话简介")
            Spacer(Modifier.height(12.dp))
            NeoTextField(inst, { inst = it }, placeholder = "所属机构（可选）")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) { NeoTextField(age, { age = it }, placeholder = "设定年龄") }
                Box(Modifier.weight(1f)) { NeoTextField(birthday, { birthday = it }, placeholder = "出生日期") }
            }
            Spacer(Modifier.height(12.dp))
            NeoTextField(persona, { persona = it }, placeholder = "人设设定：性格、说话风格、背景故事…", singleLine = false)
            Spacer(Modifier.height(20.dp))
        }
        NeoButton("创建", {
            vm.save(name, persona, desc, inst, age, birthday, avatarPath) { navController.popBackStack() }
        }, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
}
