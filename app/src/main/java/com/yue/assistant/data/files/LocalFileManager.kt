package com.yue.assistant.data.files

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * 本地文件管理器：严格限定在应用私有目录与用户显式授权的目录内操作。
 */
class LocalFileManager(private val context: Context) {
    val root: File get() = File(context.filesDir, "yue")
    val avatarsDir: File get() = File(root, "avatars")
    val imagesDir: File get() = File(root, "images")
    val cacheImagesDir: File get() = File(root, "cache/images")
    val backgroundsDir: File get() = File(root, "backgrounds")
    val skillsDir: File get() = File(root, "skills")
    val modelsDir: File get() = File(root, "models")
    val backupsDir: File get() = File(root, "backups")
    val logsDir: File get() = File(root, "logs")
    val syncTempDir: File get() = File(root, "sync_tmp")
    val ticketsDir: File get() = File(root, "tickets")

    init {
        listOf(root, avatarsDir, imagesDir, cacheImagesDir, backgroundsDir, skillsDir,
            modelsDir, backupsDir, logsDir, syncTempDir, ticketsDir).forEach { it.mkdirs() }
    }

    fun ensureDir(file: File): Boolean = if (!file.exists()) file.mkdirs() else file.isDirectory

    fun createFile(parent: File, name: String): File? {
        if (!isUnderRoot(parent)) return null
        val f = File(parent, name)
        return try { if (f.createNewFile()) f else null } catch (e: Exception) { null }
    }

    fun createDir(parent: File, name: String): File? {
        if (!isUnderRoot(parent)) return null
        val d = File(parent, name)
        return if (d.mkdirs()) d else null
    }

    fun delete(file: File): Boolean {
        if (!isUnderRoot(file)) return false
        return if (file.isDirectory) file.deleteRecursively() else file.delete()
    }

    fun writeText(file: File, text: String): Boolean {
        if (!isUnderRoot(file)) return false
        return try { file.writeText(text); true } catch (e: Exception) { false }
    }

    fun readText(file: File): String? {
        if (!isUnderRoot(file)) return null
        return try { if (file.exists()) file.readText() else null } catch (e: Exception) { null }
    }

    fun copy(src: File, dst: File): Boolean {
        if (!isUnderRoot(src) || !isUnderRoot(dst)) return false
        return try { src.copyTo(dst, overwrite = true); true } catch (e: Exception) { false }
    }

    fun move(src: File, dst: File): Boolean {
        if (!isUnderRoot(src) || !isUnderRoot(dst)) return false
        return try { src.renameTo(dst) || try { src.copyTo(dst, overwrite = true); src.deleteRecursively() } catch (e: Exception) { false } } catch (e: Exception) { false }
    }

    fun listFiles(dir: File): List<File> {
        if (!isUnderRoot(dir) || !dir.isDirectory) return emptyList()
        return dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name })) ?: emptyList()
    }

    /** 安全校验：禁止越权访问应用私有目录之外的路径 */
    fun isUnderRoot(file: File): Boolean {
        val canonical = try { file.canonicalPath } catch (e: Exception) { return false }
        return canonical == root.canonicalPath || canonical.startsWith(root.canonicalPath + File.separator)
    }

    /** 从 Content Uri 复制文件到应用私有图片目录（图片仅在本地读取处理） */
    fun importFromUri(uri: Uri, targetDir: File, displayName: String): File? {
        if (!ensureDir(targetDir)) return null
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._\\-]"), "_")
        val out = File(targetDir, "${System.currentTimeMillis()}_$safeName")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { output -> input.copyTo(output) }
            }
            if (out.exists()) out else null
        } catch (e: Exception) { null }
    }

    fun dirSize(dir: File): Long {
        if (!dir.isDirectory) return if (dir.exists()) dir.length() else 0L
        return dir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
    }
}
