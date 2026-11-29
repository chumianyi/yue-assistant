package com.yue.assistant.ui.screens
import androidx.compose.foundation.background
import com.yue.assistant.ui.components.NeoIconButton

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
import com.yue.assistant.data.db.entity.ForumCommentEntity
import com.yue.assistant.data.repository.ForumRepository
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.components.NeoTextField
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

class ForumPostViewModel @Inject constructor(val forum: ForumRepository) : ViewModel() {
    fun addComment(postId: Long, text: String) = viewModelScope.launch {
        if (text.isNotBlank()) forum.addComment(ForumCommentEntity(postId = postId, authorId = "user", authorType = "human", content = text))
    }
    fun likeComment(id: Long) = viewModelScope.launch { forum.toggleLike("comment", id, "user") }
}

/** 帖子详情：正文、评论列表、撰写评论、点赞评论、转发 */
@Composable
fun ForumPostDetailScreen(navController: NavController, postId: Long, vm: ForumPostViewModel = hiltViewModel()) {
    val post by vm.forum.observePosts().collectAsState(emptyList())
    val p = post.find { it.id == postId }
    val comments by vm.forum.observeComments(postId).collectAsState(emptyList())
    var input by remember { mutableStateOf("") }

    if (p == null) { Box(Modifier.fillMaxSize(), androidx.compose.ui.Alignment.Center) { Text("帖子不存在") }; return }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = NeoColors.TextPrimary)
            Text("帖子详情", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            item {
                NeoCard(Modifier.fillMaxWidth()) {
                    Text(p.title.ifBlank { "来自 ${p.authorId}" }, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(p.content, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(16.dp))
                Text("评论 (${comments.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
            }
            items(comments, key = { it.id }) { c ->
                NeoCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Text(c.authorId, style = MaterialTheme.typography.labelSmall, color = NeoColors.Primary)
                    Spacer(Modifier.height(4.dp))
                    Text(c.content, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { vm.likeComment(c.id) }) { Text("赞 ${c.likeCount}") }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
            Box(Modifier.weight(1f)) { NeoTextField(input, { input = it }, placeholder = "写评论…") }
            Spacer(Modifier.width(8.dp))
            NeoButton("发送", { vm.addComment(postId, input); input = "" })
        }
    }
}
