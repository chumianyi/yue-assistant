package com.yue.assistant.capability

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.yue.assistant.core.AppEvent
import com.yue.assistant.core.Constants
import com.yue.assistant.agent.PermissionGuard
import com.yue.assistant.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 屏幕读取与触控服务（无障碍）。仅在用户授权后执行：
 * 读取当前屏幕显示内容，模拟点击、长按、滑动、双指缩放。
 * 所有处理在本机完成，屏幕内容不上传。
 */
@AndroidEntryPoint
class YueAccessibilityService : AccessibilityService() {
    @Inject lateinit var permissionGuard: PermissionGuard
    @Inject lateinit var logger: AppLogger
    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        @Volatile var instance: YueAccessibilityService? = null
        fun isConnected() = instance != null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        logger.i(AppLogger.CAT_SYSTEM, "屏幕读取服务已连接")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 屏幕内容读取由 Agent 主动触发（readScreen），此处不自动上报任何内容
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    /** 读取当前屏幕可见文本，返回结构化内容 */
    fun readScreen(): String {
        val root = rootInActiveWindow ?: return ""
        return buildString { collectText(root, this, 0) }
    }

    private fun collectText(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 20) return
        val text = node.text?.toString().orEmpty()
        val desc = node.contentDescription?.toString().orEmpty()
        val label = text.ifBlank { desc }
        if (label.isNotBlank()) sb.appendLine(label)
        for (i in 0 until node.childCount) collectText(node.getChild(i), sb, depth + 1)
    }

    /** 模拟点击（带权限校验） */
    suspend fun click(x: Float, y: Float, agentId: String): Boolean {
        if (!permissionGuard.request(Constants.PERM_SCREEN_CLICK, "允许智能体点击屏幕坐标 ($x, $y)？", agentId)) return false
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, 80)).build()
        val ok = dispatchGesture(gesture, null, null)
        logger.i(AppLogger.CAT_AGENT, "模拟点击 ($x,$y)：$ok", agentId = agentId)
        return ok
    }

    /** 模拟长按 */
    suspend fun longClick(x: Float, y: Float, agentId: String): Boolean {
        if (!permissionGuard.request(Constants.PERM_SCREEN_CLICK, "允许智能体长按屏幕坐标 ($x, $y)？", agentId)) return false
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, 800)).build()
        return dispatchGesture(gesture, null, null)
    }

    /** 模拟滑动 */
    suspend fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, agentId: String): Boolean {
        if (!permissionGuard.request(Constants.PERM_SCREEN_SWIPE, "允许智能体滑动屏幕？", agentId)) return false
        val path = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, 300)).build()
        return dispatchGesture(gesture, null, null)
    }

    /** 模拟双指缩放 */
    suspend fun pinch(centerX: Float, centerY: Float, spread: Boolean, agentId: String): Boolean {
        if (!permissionGuard.request(Constants.PERM_SCREEN_SWIPE, "允许智能体执行双指缩放？", agentId)) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        val distance = 150f
        val path1 = Path().apply {
            if (spread) { moveTo(centerX - 20, centerY); lineTo(centerX - distance, centerY) }
            else { moveTo(centerX - distance, centerY); lineTo(centerX - 20, centerY) }
        }
        val path2 = Path().apply {
            if (spread) { moveTo(centerX + 20, centerY); lineTo(centerX + distance, centerY) }
            else { moveTo(centerX + distance, centerY); lineTo(centerX + 20, centerY) }
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path1, 0, 300))
            .addStroke(GestureDescription.StrokeDescription(path2, 0, 300))
            .build()
        return dispatchGesture(gesture, null, null)
    }
}
