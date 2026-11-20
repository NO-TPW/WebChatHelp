package com.tpw.webchathelp.utils

import com.intellij.icons.AllIcons
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Document
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VfsUtilCore.VFS_SEPARATOR_CHAR
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.readText
import com.tpw.webchathelp.services.SettingsState
import java.io.File
import java.nio.file.Paths
import javax.swing.Icon
import javax.swing.Timer


fun getRelativePath(project: Project, file: VirtualFile): String {
    return project.basePath?.let {
        Paths.get(it).relativize(Paths.get(file.path)).toString().replace(File.separatorChar, VFS_SEPARATOR_CHAR)
    } ?: file.path
}


fun getDocumentForRead(file: VirtualFile): Document? {
    //IntelliJ 平台要求所有对项目模型（如文档、PSI）的访问都必须在特定的线程安全上下文（ReadAction 或 EDT）内进行，以确保数据一致性
    return ApplicationManager.getApplication().runReadAction<Document?> {
        FileDocumentManager.getInstance().getDocument(file)
    }
}

fun readDocumentContent(file: VirtualFile): String {
    // 从文档读取（包含未保存的修改） 获取不到则回退：从磁盘读取
    val document = getDocumentForRead(file)
    return document?.text ?: try {
        file.readText()
    } catch (e: Exception) {
        "[无法读取文件内容]"
    }
}

fun showNotify(
    project: Project,
    message: String,
    durationMillis: Int = 3000,
    icon: Icon = AllIcons.General.Information
) {
    val notification = NotificationGroupManager.getInstance()
        .getNotificationGroup("WebChatHelp.Notifications")
        .createNotification(message, NotificationType.INFORMATION)
        .setIcon(icon)

    notification.notify(project)

    val timer = Timer(durationMillis) { notification.expire() }
    timer.isRepeats = false
    timer.start()
}

// 从设置获取生成路径
fun generatePath(project: Project): String? {
    val settings = SettingsState.getInstance(project)
    val path = settings.generatePath
    return path.ifBlank { project.basePath }
}


fun loadFile(project: Project, path: String): String? {
    // 判断是绝对路径还是相对项目根
    val file = if (File(path).isAbsolute) {
        File(path)
    } else {
        project.basePath?.let { File(it, path) } ?: return null
    }
    if (!file.exists()) return null
    // 使用 VFS 或直接文件读取，推荐直接 IO（因为提示词文件不涉及 IDE 内部状态）
    return file.readText(Charsets.UTF_8)
}

// 为文件内容添加行号前缀（1-based）
fun addLineNumbers(content: String): String {
    if (content.isEmpty()) return content
    val lines = content.split("\n")
    val effectiveLines = if (lines.lastOrNull() == "") lines.dropLast(1) else lines
    return effectiveLines.mapIndexed { index, line -> "${index + 1}|$line" }.joinToString("\n")
}
