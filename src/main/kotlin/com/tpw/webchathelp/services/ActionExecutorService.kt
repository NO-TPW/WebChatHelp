package com.tpw.webchathelp.services

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.CapturingProcessHandler
import com.intellij.execution.process.ProcessOutput
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.tpw.webchathelp.models.Action
import com.tpw.webchathelp.models.ActionResult
import com.tpw.webchathelp.utils.readDocumentContent
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import java.util.*
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.io.path.absolutePathString
import kotlin.io.path.exists
import kotlin.io.path.writeText

@Service(Service.Level.PROJECT)
class ActionExecutorService(private val project: Project) {

    private val logger = Logger.getInstance(ActionExecutorService::class.java)
    private val cancelled = AtomicBoolean(false)

    // 当前正在运行的进程（用于中止）
    private var currentProcess: Process? = null

    /**
     * 执行一组动作（顺序执行）
     * @param actions 动作列表
     * @param onProgress 进度回调（每完成一个动作调用）
     * @param onComplete 全部完成回调（传入结果列表）
     */
    fun executeActions(
        actions: List<Action>,
        onProgress: (ActionResult) -> Unit,
        onComplete: (List<ActionResult>) -> Unit
    ) {
        cancelled.set(false)
        val results = mutableListOf<ActionResult>()

        // 使用后台任务运行，支持进度条和取消
        ProgressManager.getInstance().run(object : Task.Backgroundable(project, "执行 WebChatHelp 命令", true) {
            override fun run(indicator: ProgressIndicator) {
                // 总进度按动作数量分配
                val total = actions.size
                var completed = 0

                for (action in actions) {
                    // 检查取消标志
                    if (cancelled.get() || indicator.isCanceled) {
                        // 终止当前进程（如果有）
                        currentProcess?.destroyForcibly()
                        break
                    }

                    indicator.text = "执行: ${action.summary}"
                    indicator.fraction = completed.toDouble() / total

                    try {
                        val result = executeSingleAction(action)
                        results.add(result)
                        ApplicationManager.getApplication().invokeLater {
                            onProgress(result)
                        }
                    } catch (e: Exception) {
                        logger.error("执行动作失败: ${action.summary}", e)
                        results.add(
                            ActionResult(
                                action.action,
                                action.summary,
                                success = false,
                                message = "执行异常: ${e.message ?: "未知错误"}"
                            )
                        )
                    }

                    completed++
                    // 检查是否被取消
                    if (cancelled.get() || indicator.isCanceled) break
                }

                // 全部完成
                ApplicationManager.getApplication().invokeLater {
                    onComplete(results)
                }
            }

            override fun onCancel() {
                // 用户取消
                cancelled.set(true)
                currentProcess?.destroyForcibly()
            }
        })
    }

    /**
     * 中止当前执行
     */
    fun cancel() {
        cancelled.set(true)
        currentProcess?.destroyForcibly()
    }

    // ---------- 单个动作执行 ----------
    private fun executeSingleAction(action: Action): ActionResult {
        return when (action.action.name.lowercase(Locale.getDefault())) {
            "find" -> executeFind(action)
            "read" -> executeRead(action)
            "create" -> executeCreate(action)
            "update" -> executeUpdate(action)
            "del" -> executeDelete(action)
            "cmd" -> executeCommand(action)
            else -> ActionResult(action.action, action.summary, false, "未知 action 类型: ${action.action}")
        }
    }

    // ---------- 各动作实现 ----------

    // 1. find：查找文件
    private fun executeFind(action: Action): ActionResult {
        val basePath = action.path ?: return errorResult(action, "缺少 path")
        val pattern = action.pattern ?: return errorResult(action, "缺少 pattern")

        val rootDir = Paths.get(basePath)
        if (!rootDir.exists()) {
            return errorResult(action, "路径不存在: $basePath")
        }

        val fileList = mutableListOf<String>()
        try {
            // 使用 Files.walk，限制深度
            val stream = Files.walk(rootDir)
            stream.use { paths ->
                paths.filter { path ->
                    Files.isRegularFile(path) && path.fileName.toString().matches(Regex(pattern.replace("*", ".*")))
                }.forEach { path ->
                    if (path.parent == rootDir) {
                        fileList.add(path.absolutePathString())
                    }
                }
            }
        } catch (e: Exception) {
            return errorResult(action, "查找失败: ${e.message}")
        }

        return ActionResult(
            action = action.action,
            summary = action.summary,
            success = true,
            message = "找到 ${fileList.size} 个文件",
            data = fileList
        )
    }

    // 2. read：读取文件内容
    private fun executeRead(action: Action): ActionResult {
        val path = action.path ?: return errorResult(action, "缺少 path")
        val filePath = Paths.get(path)
        if (!filePath.exists()) {
            return errorResult(action, "文件不存在: $path")
        }
        val content = try {
            val virtualFile = LocalFileSystem.getInstance().refreshAndFindFileByIoFile(filePath.toFile())
            if (virtualFile != null) {
                readDocumentContent(virtualFile)
            } else {
                errorResult(action, "文件不存在: $path")
            }
        } catch (e: Exception) {
            errorResult(action, "读取失败: ${e.message}")
        }

        return ActionResult(
            action = action.action,
            summary = action.summary,
            success = true,
            message = "读取成功",
            data = content
        )
    }

    // 3. create：创建新文件
    private fun executeCreate(action: Action): ActionResult {
        val path = action.path ?: return errorResult(action, "缺少 path")
        val content = action.content ?: return errorResult(action, "缺少 content")
        val filePath = Paths.get(path)

        try {
            // 创建父目录
            filePath.parent?.let { Files.createDirectories(it) }
            // 写入内容
            filePath.writeText(content)
            // 刷新 VFS
            LocalFileSystem.getInstance().refreshAndFindFileByNioFile(filePath)?.refresh(false, false)
        } catch (e: Exception) {
            return errorResult(action, "创建失败: ${e.message}")
        }

        return ActionResult(
            action = action.action,
            summary = action.summary,
            success = true,
            message = "创建成功: $path"
        )
    }

    // 4. update：更新文件片段（按行号替换）
    private fun executeUpdate(action: Action): ActionResult {
        val path = action.path ?: return errorResult(action, "缺少 path")
        val startLine = action.startLine ?: return errorResult(action, "缺少 startLine")
        val endLine = action.endLine ?: return errorResult(action, "缺少 endLine")
        val newContent = action.content ?: return errorResult(action, "缺少 content")

        // 1. 获取 Document（包含未保存的修改）
        val virtualFile = LocalFileSystem.getInstance().findFileByIoFile(Paths.get(path).toFile()) ?: return errorResult(action, "找不到文件: $path")
        val document = FileDocumentManager.getInstance().getDocument(virtualFile)
            ?: return errorResult(action, "无法获取文件文档，可能为二进制文件")

        // 3. 检查行号范围
        val lineCount = document.lineCount
        if (startLine < 1 || startLine > lineCount + 1) {
            return errorResult(action, "startLine 超出范围 (1-$lineCount)")
        }
        if (endLine < startLine || endLine > lineCount) {
            return errorResult(action, "endLine 超出范围 ($startLine-$lineCount)")
        }

        // 4. 在 WriteCommandAction 中执行替换
        return try {
            WriteCommandAction.runWriteCommandAction(project) {
                val startOffset = document.getLineStartOffset(startLine - 1)
                val endOffset = document.getLineEndOffset(endLine - 1)

                val newText = newContent.split("\n").joinToString("\n")

                document.replaceString(startOffset, endOffset, newText)
                // 更新后，文档已修改但未保存，根据业务可能需要保存
                // 如果希望自动保存，可以调用 FileDocumentManager.getInstance().saveDocument(document)
                // 但通常插件只修改文档，让用户决定是否保存
            }
            // 执行完毕后，返回成功结果
            ActionResult(
                action = action.action,
                summary = action.summary,
                success = true,
                message = "更新成功: $path (行 $startLine-$endLine)"
            )
        } catch (e: Exception) {
            errorResult(action, "更新失败: ${e.message}")
        }
    }

    // 5. del：删除文件（已二次确认，直接执行）
    private fun executeDelete(action: Action): ActionResult {
        val path = action.path ?: return errorResult(action, "缺少 path")
        val filePath = Paths.get(path)
        if (!filePath.exists()) {
            return errorResult(action, "文件不存在: $path")
        }

        try {
            Files.deleteIfExists(filePath)
            // 刷新 VFS
            val virtualFile = LocalFileSystem.getInstance().findFileByNioFile(filePath)
            virtualFile?.refresh(false, true) // 删除后刷新父目录
        } catch (e: Exception) {
            return errorResult(action, "删除失败: ${e.message}")
        }

        return ActionResult(
            action = action.action,
            summary = action.summary,
            success = true,
            message = "删除成功: $path"
        )
    }

    // 6. cmd：执行 Shell 命令（支持超时和中止）
    private fun executeCommand(action: Action): ActionResult {
        val cmd = action.cmd ?: return errorResult(action, "缺少 cmd")
        val timeoutSec = getCommandTimeout() // 从设置读取，默认600秒

        val shell = if (System.getProperty("os.name").contains("Windows")) {
            listOf("powershell.exe", "-Command", "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8;")
        } else {
            listOf("/bin/sh", "-c")
        }
        val generalCommandLine = GeneralCommandLine()
            .withExePath(shell[0])
            .withParameters(shell.drop(1) + cmd)
            .withWorkDirectory(project.basePath?.let { File(it) } ?: File("."))

        val processHandler = CapturingProcessHandler(generalCommandLine)
        currentProcess = processHandler.process

        return try {
            val output: ProcessOutput = if (timeoutSec > 0) {
                processHandler.runProcess(timeoutSec * 1000)
            } else {
                processHandler.runProcess()
            }
            currentProcess = null

            // 检查中止标志（如果用户取消，processHandler 可能被中断）
            if (cancelled.get()) {
                return ActionResult(
                    action = action.action,
                    summary = action.summary,
                    success = false,
                    message = "命令被用户中止"
                )
            }

            val exitCode = output.exitCode
            val stdout = output.stdout
            val stderr = output.stderr
            val msg = if (exitCode == 0) "执行成功 (退出码 0)" else "执行失败 (退出码 $exitCode)"
            ActionResult(
                action = action.action,
                summary = action.summary,
                success = exitCode == 0,
                message = msg,
                data = mapOf("stdout" to stdout, "stderr" to stderr, "exitCode" to exitCode)
            )
        } catch (e: Exception) {
            currentProcess = null
            if (cancelled.get()) {
                ActionResult(action.action, action.summary, false, "命令被用户中止")
            } else {
                ActionResult(action.action, action.summary, false, "命令执行异常: ${e.message}")
            }
        }
    }

    // ---------- 辅助方法 ----------

    private fun errorResult(action: Action, message: String): ActionResult {
        return ActionResult(action.action, action.summary, false, message)
    }

    // 从设置读取（暂时硬编码，后续对接 SettingsState）
    private fun getMaxFileSizeKB(): Int {
        // TODO: 从 PropertiesComponent 读取
        return 512
    }

    private fun getCommandTimeout(): Int {
        // TODO: 从 PropertiesComponent 读取
        return 600
    }

    companion object {
        fun getInstance(project: Project): ActionExecutorService {
            return project.service()
        }
    }
}
