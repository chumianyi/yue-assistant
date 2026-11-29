package com.yue.assistant.ui.screens

import androidx.lifecycle.ViewModel
import com.yue.assistant.agent.PermissionGuard
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** 为全局导航提供权限守卫的 ViewModel */
@HiltViewModel
class NavGuardViewModel @Inject constructor(val guard: PermissionGuard) : ViewModel()
