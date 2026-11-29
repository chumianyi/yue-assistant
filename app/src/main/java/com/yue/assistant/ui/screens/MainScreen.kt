package com.yue.assistant.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.yue.assistant.ui.components.NeoIconButton
import com.yue.assistant.ui.theme.NeoColors

/** 主页面：底部导航 + 五个核心板块 */
@Composable
fun MainScreen(navController: NavController) {
    var selected by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        TabItem("对话", Icons.Default.Chat, "chat"),
        TabItem("智能体", Icons.Default.Face, "agents"),
        TabItem("论坛", Icons.Default.Forum, "forum"),
        TabItem("聊群", Icons.Default.Groups, "groups"),
        TabItem("我的", Icons.Default.Person, "settings")
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
                tabs.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = selected == idx,
                        onClick = { selected = idx },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = NeoColors.Primary, indicatorColor = NeoColors.Primary.copy(alpha = 0.14f))
                    )
                }
            }
        },
        topBar = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.End) {
                NeoIconButton(Icons.Default.Sync, { navController.navigate("sync") }, description = "凝聚同步")
                Spacer(Modifier.width(8.dp))
                NeoIconButton(Icons.Default.Notifications, { navController.navigate("alarms") }, description = "闹钟提醒")
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selected) {
                0 -> ChatListTab(navController)
                1 -> AgentListTab(navController)
                2 -> ForumScreen(navController, embedded = true)
                3 -> GroupListScreen(navController, embedded = true)
                4 -> ProfileTab(navController)
            }
        }
    }
}

data class TabItem(val label: String, val icon: ImageVector, val route: String)
