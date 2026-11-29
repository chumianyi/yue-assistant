package com.yue.assistant.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yue.assistant.data.db.entity.*
import com.yue.assistant.data.repository.AgentRepository
import com.yue.assistant.data.repository.GroupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

class GroupViewModel @Inject constructor(val groups: GroupRepository, val agents: AgentRepository) : ViewModel() {
    fun createGroup(name: String, agentIds: List<String>) = viewModelScope.launch {
        if (name.isBlank()) return@launch
        val id = "group_${UUID.randomUUID().toString().take(10)}"
        groups.saveGroup(ChatGroupEntity(id = id, name = name, ownerId = "user"))
        val members = mutableListOf(GroupMemberEntity(id, "user", "human", "owner"))
        agentIds.forEach { members.add(GroupMemberEntity(id, it, "agent", "member")) }
        groups.addMembers(members)
    }
    fun sendMessage(groupId: String, content: String, atAll: Boolean, atTargets: List<String>) = viewModelScope.launch {
        if (content.isBlank()) return@launch
        groups.addMessage(GroupMessageEntity(
            groupId = groupId, senderId = "user", senderType = "human", content = content,
            atAll = atAll, atTargets = if (atTargets.isEmpty()) null else com.google.gson.Gson().toJson(atTargets)
        ))
        groups.touchAutoChat(groupId)
    }
    fun setAnnouncement(groupId: String, content: String) = viewModelScope.launch { groups.setAnnouncement(groupId, content, "user") }
    fun setRole(groupId: String, memberId: String, role: String) = viewModelScope.launch { groups.setRole(groupId, memberId, role) }
    fun likeMessage(id: Long) = viewModelScope.launch { groups.likeMessage(id, 1) }
    fun setAutoChat(groupId: String, enabled: Boolean) = viewModelScope.launch {
        groups.getGroup(groupId)?.let { groups.updateGroup(it.copy(autoChatEnabled = enabled)) }
    }
}
