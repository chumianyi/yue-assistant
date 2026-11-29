package com.yue.assistant.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.yue.assistant.ui.screens.*
import com.yue.assistant.agent.PermissionGuard
import com.yue.assistant.ui.components.PermissionDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize

/** 应用导航图：全部页面在客户端本地渲染，无服务器下发资源 */
@Composable
fun YueNavHost(startDestination: String = "splash", guard: PermissionGuard = hiltViewModel<com.yue.assistant.ui.screens.NavGuardViewModel>().guard) {
    val navController = rememberNavController()
    Box(Modifier.fillMaxSize()) {
    NavHost(navController, startDestination = startDestination,
        enterTransition = { slideInHorizontally(tween(320)) { it / 8 } + fadeIn(tween(320)) },
        exitTransition = { slideOutHorizontally(tween(320)) { -it / 8 } + fadeOut(tween(320)) },
        popEnterTransition = { slideInHorizontally(tween(320)) { -it / 8 } + fadeIn(tween(320)) },
        popExitTransition = { slideOutHorizontally(tween(320)) { it / 8 } + fadeOut(tween(320)) }
    ) {
        composable("splash") { SplashScreen(navController) }
        composable("disclaimer") { DisclaimerScreen(navController) }
        composable("onboarding") { OnboardingScreen(navController) }
        composable("main") { MainScreen(navController) }
        composable("chat/{agentId}") { backStackEntry ->
            val agentId = backStackEntry.arguments?.getString("agentId") ?: ""
            ChatScreen(navController, agentId)
        }
        composable("agent_profile/{agentId}") { backStackEntry ->
            val agentId = backStackEntry.arguments?.getString("agentId") ?: ""
            AgentProfileScreen(navController, agentId)
        }
        composable("agent_create") { AgentCreateScreen(navController) }
        composable("memory/{agentId}") { backStackEntry ->
            val agentId = backStackEntry.arguments?.getString("agentId") ?: ""
            MemoryScreen(navController, agentId)
        }
        composable("forum") { ForumScreen(navController) }
        composable("forum_post/{postId}") { backStackEntry ->
            val postId = backStackEntry.arguments?.getString("postId")?.toLongOrNull() ?: 0L
            ForumPostDetailScreen(navController, postId)
        }
        composable("groups") { GroupListScreen(navController) }
        composable("group/{groupId}") { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            GroupChatScreen(navController, groupId)
        }
        composable("api_config/{agentId}") { backStackEntry ->
            val agentId = backStackEntry.arguments?.getString("agentId") ?: ""
            ApiConfigScreen(navController, agentId)
        }
        composable("skills") { SkillScreen(navController) }
        composable("sync") { SyncScreen(navController) }
        composable("tickets") { TicketScreen(navController) }
        composable("alarms") { AlarmScreen(navController) }
        composable("backup") { BackupScreen(navController) }
        composable("logs") { LogScreen(navController) }
        composable("settings") { SettingsScreen(navController) }
        composable("permissions") { PermissionScreen(navController) }
    }
    PermissionDialog(guard)
    }
}
