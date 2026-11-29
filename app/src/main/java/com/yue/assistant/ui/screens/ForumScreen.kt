package com.yue.assistant.ui.screens
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.google.gson.Gson
import com.yue.assistant.data.db.entity.ForumPostEntity
import com.yue.assistant.data.files.LocalFileManager
import com.yue.assistant.data.repository.AgentRepository
import com.yue.assistant.data.repository.ForumRepository
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.components.NeoTextField
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

class ForumViewModel @Inject constructor(
    val forum: ForumRepository,
    val agents: AgentRepository,
    val fileManager: LocalFileManager
) : ViewModel() {
    fun publish(title: String, content: String, imagePath: String?) = viewModelScope.launch {
        if (content.isBlank()) return@launch
        val paths = imagePath?.let { Gson().toJson(listOf(it)) }
        forum.addPost(ForumPostEntity(authorId = "user", authorType = "human", title = title, content = content, imagePaths = paths))
    }
    fun like(postId: Long) = viewModelScope.launch { forum.toggleLike("post", postId, "user") }
    fun share(postId: Long) = viewModelScope.launch { forum.sharePost(postId, 1) }
    fun importImage(uri: Uri): String? = fileManager.importFromUri(uri, fileManager.imagesDir, "post.png")?.absolutePath
}

/** 论坛页：发帖、图片、评论、点赞、转发，全部本地数据库 */
@Composable
fun ForumScreen(navController: NavController, embedded: Boolean = false, vm: ForumViewModel = hiltViewModel()) {
    val posts by vm.forum.observePosts().collectAsState(emptyList())
    var showPublish by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var imagePath by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { imagePath = vm.importImage(it) }
    }

    Box(Modifier.fillMaxSize()) {
        if (!embedded) {
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Row(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text("本地论坛", style = MaterialTheme.typography.headlineMedium, color = NeoColors.TextPrimary, modifier = Modifier.weight(1f).padding(8.dp))
                }
                ForumList(posts, navController, vm, onPublish = { showPublish = true })
            }
        } else {
            ForumList(posts, navController, vm, onPublish = { showPublish = true })
        }
        androidx.compose.material3.FloatingActionButton(onClick = { showPublish = true },
            Modifier.align(Alignment.BottomEnd).padding(16.dp), containerColor = NeoColors.Primary) {
            androidx.compose.material3.Icon(Icons.Default.Add, "发帖", tint = androidx.compose.ui.graphics.Color.White)
        }
    }

    if (showPublish) AlertDialog(onDismissRequest = { showPublish = false },
        title = { Text("发布帖子") },
        text = {
            Column {
                NeoTextField(title, { title = it }, placeholder = "标题（可选）")
                Spacer(Modifier.height(10.dp))
                NeoTextField(content, { content = it }, placeholder = "写点什么…", singleLine = false)
                Spacer(Modifier.height(10.dp))
                Button(onClick = { picker.launch("image/*") }) { Text(if (imagePath == null) "添加图片" else "重新选择图片") }
            }
        },
        confirmButton = { TextButton(onClick = {
            vm.publish(title, content, imagePath)
            title = ""; content = ""; imagePath = null; showPublish = false
        }) { Text("发布") } },
        dismissButton = { TextButton(onClick = { showPublish = false }) { Text("取消") } })
}

@Composable
fun ForumList(posts: List<ForumPostEntity>, navController: NavController, vm: ForumViewModel, onPublish: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        items(posts, key = { it.id }) { post ->
            NeoCard(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                onClick = { navController.navigate("forum_post/${post.id}") }) {
                Text(if (post.title.isBlank()) "来自 ${post.authorId}" else post.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(post.content, style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary, maxLines = 3)
                val imgs = try { Gson().fromJson(post.imagePaths, Array<String>::class.java) } catch (e: Exception) { null }
                if (imgs != null && imgs.isNotEmpty() && File(imgs[0]).exists()) {
                    Spacer(Modifier.height(8.dp))
                    Image(rememberAsyncImagePainter(File(imgs[0])), null, Modifier.fillMaxWidth().height(160.dp), contentScale = ContentScale.Crop)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TextButton(onClick = { vm.like(post.id) }) { Icon(Icons.Default.Favorite, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("${post.likeCount}") }
                    TextButton(onClick = { navController.navigate("forum_post/${post.id}") }) { Icon(Icons.Default.Comment, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("${post.commentCount}") }
                    TextButton(onClick = { vm.share(post.id) }) { Icon(Icons.Default.Share, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("${post.shareCount}") }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}
