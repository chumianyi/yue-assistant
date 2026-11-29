package com.yue.assistant.core

object Constants {
    const val APP_NAME = "YUE助理"
    const val AUTHOR_EMAIL = "chu-mian@foxmail.com"
    const val DB_NAME = "yue_assistant.db"

    // 记忆类型
    const val MEM_SHORT = "short_term"
    const val MEM_LONG = "long_term"
    const val MEM_EVENT = "event"
    const val MEM_INTERACTION = "interaction"

    // API 类型
    const val API_LLM = "llm"
    const val API_VISION = "vision"
    const val API_SEARCH = "search"

    // 消息角色
    const val ROLE_USER = "user"
    const val ROLE_ASSISTANT = "assistant"
    const val ROLE_SYSTEM = "system"

    // 通知渠道
    const val CHANNEL_AGENT = "yue_agent"
    const val CHANNEL_REMINDER = "yue_reminder"
    const val CHANNEL_FORUM = "yue_forum"
    const val CHANNEL_GROUP = "yue_group"

    // 权限动作（高危操作）
    const val PERM_SCREEN_CLICK = "screen_click"
    const val PERM_SCREEN_SWIPE = "screen_swipe"
    const val PERM_FILE_MODIFY = "file_modify"
    const val PERM_BLUETOOTH_CONTROL = "bluetooth_control"
    const val PERM_NFC_WRITE = "nfc_write"
    const val PERM_SKILL_EXEC = "skill_exec"

    // 同步方式
    const val SYNC_NFC = "nfc"
    const val SYNC_BLUETOOTH = "bluetooth"
    const val SYNC_WIFI = "wifi"

    // 低内存阈值（MB），低于此值自动关闭高消耗子模块
    const val LOW_MEM_THRESHOLD_MB = 512L
    const val CRITICAL_MEM_THRESHOLD_MB = 256L
}
