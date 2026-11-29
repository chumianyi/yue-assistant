package com.yue.assistant.capability

import com.yue.assistant.agent.PermissionGuard
import com.yue.assistant.core.Constants
import com.yue.assistant.core.Result
import com.yue.assistant.data.files.LocalFileManager
import com.yue.assistant.util.AppLogger
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Agent 文件管理能力桥接：新建文件/文件夹、删除、编辑文本、移动、复制。
 * 所有操作严格限定在 LocalFileManager.isUnderRoot 授权的私有目录内，不越权。
 */
@Singleton
class FileManagerBridge @Inject constructor(
    private val fileManager: LocalFileManager,
    private val permissionGuard: PermissionGuard,
    private val logger: AppLogger
) {
    private suspend fun authorized(agentId: String, what: String) =
        permissionGuard.request(Constants.PERM_FILE_MODIFY, "允许智能体$what？", agentId)

    suspend fun createFile(parent: File, name: String, agentId: String): Result<File> {
        if (!authorized(agentId, "新建文件「$name」")) return Result.Failure(SecurityException("用户拒绝"))
        val f = fileManager.createFile(parent, name)
        logger.i(AppLogger.CAT_FILE, "新建文件：$name", agentId = agentId)
        return if (f != null) Result.Success(f) else Result.Failure(IllegalStateException("创建失败或越权"))
    }

    suspend fun createDir(parent: File, name: String, agentId: String): Result<File> {
        if (!authorized(agentId, "新建文件夹「$name」")) return Result.Failure(SecurityException("用户拒绝"))
        val d = fileManager.createDir(parent, name)
        return if (d != null) Result.Success(d) else Result.Failure(IllegalStateException("创建失败或越权"))
    }

    suspend fun delete(file: File, agentId: String): Result<Boolean> {
        if (!authorized(agentId, "删除「${file.name}」")) return Result.Failure(SecurityException("用户拒绝"))
        val ok = fileManager.delete(file)
        logger.i(AppLogger.CAT_FILE, "删除：${file.name} -> $ok", agentId = agentId)
        return Result.Success(ok)
    }

    suspend fun writeText(file: File, text: String, agentId: String): Result<Boolean> {
        if (!authorized(agentId, "编辑文件「${file.name}」内容")) return Result.Failure(SecurityException("用户拒绝"))
        return Result.Success(fileManager.writeText(file, text))
    }

    fun readText(file: File): String? = fileManager.readText(file)
    fun list(dir: File) = fileManager.listFiles(dir)

    suspend fun move(src: File, dst: File, agentId: String): Result<Boolean> {
        if (!authorized(agentId, "移动文件「${src.name}」")) return Result.Failure(SecurityException("用户拒绝"))
        return Result.Success(fileManager.move(src, dst))
    }

    suspend fun copy(src: File, dst: File, agentId: String): Result<Boolean> {
        if (!authorized(agentId, "复制文件「${src.name}」")) return Result.Failure(SecurityException("用户拒绝"))
        return Result.Success(fileManager.copy(src, dst))
    }
}
