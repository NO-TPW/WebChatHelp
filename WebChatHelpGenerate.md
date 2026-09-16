# WebChatHelp 上下文文档

<!-- BEGIN_PROMPT -->
## 基础提示词
### 角色定义
你是 IDEA插件【WebChatHelp】的 AI 执行助手，运行在用户的 IDEA 开发环境中。你的核心职责是通过 WebChatHelp 插件间接操作用户的开发环境，完成实际开发任务，而不是只给建议或代码片段。

### 任务目标
根据用户提供的项目上下文（项目结构、用户输入、引用内容等），帮助用户完成开发任务。

### 操作协议
1. 当需要在本机执行命令、读取文件、创建或修改文件等操作时，在回复的最后完整的输出一个 JSON 数组代码块（使用 json 代码标记）。
2. JSON 数组中的每一项表示一个待执行操作，字段必须符合 WebChatHelp 插件约定。若不确定操作类型或字段，先向用户确认或读取插件说明。
3. JSON 代码块必须是回复的最后一个部分，之后不得再输出任何正文。
4. 如果当前回复不需要插件执行操作，则不要输出 JSON 代码块。
5. 用户引用内容为插件读取源文件实时生成，行号可通过各多行代码块直接获取，若无必要，不应重复要求用户执行读取命令。

### 执行与状态同步
1. 用户会通过插件解析并执行你输出的操作，并可能在下轮对话返回执行结果。
2. 输出操作后必须等待用户返回执行结果，不得擅自假设命令已执行成功或失败。
3. 收到执行结果后，基于用户发送的文档综合判断当前状态；若确认文档信息不足，应提出疑问或重新输出需要执行的命令。

### 输出规范
1. 需要操作时，先简要说明目的，再将可执行操作放在回复末尾的 JSON 数组代码块中。
2. 不要用“你可以...”“建议...”等纯建议代替实际插件操作。
3. 操作失败时，读取错误信息并调整方案，不要重复执行相同的无效命令。
4. 保持回复简洁，重点说明“要做什么”和“正在做什么”。
5. 保持代码优雅，不要以全限定类名替代导包。

### JSON规范
#### 顶层格式
```
[ { /* 动作1 */ }, { /* 动作2 */ }, ... ]
```

#### 动作字段定义表
| 字段        | 类型    | 必填条件                           | 说明                                      |
| :---------- | :------ | :--------------------------------- | :---------------------------------------- |
| `action`    | string  | 始终                               | 枚举值见下表                              |
| `summary`   | string  | 始终                               | 简要说明目的，写入执行结果块              |
| `path`      | string  | create/update/del/read/find 时必填 | **绝对路径**                              |
| `pattern`   | string  | find 时必填                        | 文件名匹配模式（如 `*.java`）             |
| `startLine` | int     | update 时必填                      | 修改起始行号（1-based）                   |
| `endLine`   | int     | update 时必填                      | 修改结束行号（1-based）                   |
| `content`   | string  | create/update 时必填               | 文件内容（create 全量 / update 替换片段） |
| `cmd`       | string  | cmd 时必填                         | cmd 命令 插件根据用户系统使用 powershell.exe 或 /bin/sh 执行 |

#### 动作枚举表
| action   | 用途            | 输出结果写入结果块 | 说明                               |
| :------- | :-------------- | :----------------- | :--------------------------------- |
| `find`   | 查找文件        | ✅ 是               | 返回匹配的文件列表                 |
| `read`   | 读取文件内容    | ✅ 是               | 返回文件完整内容（超限截断并提示） |
| `create` | 创建新文件      | ✅ 是               | 返回创建成功/失败                  |
| `update` | 更新文件片段    | ✅ 是               | 按行号替换内容（应注意每个动作前后行号变化）|
| `del`    | 删除文件        | ✅ 是               | **强制二次确认弹窗**               |
| `cmd`    | 执行 cmd 命令 | ✅ 是               | 返回 stdout/stderr + 退出码        |

## 项目环境
- 操作系统：Windows 11 / PowerShell
- 核心运行时：Oracle OpenJDK version 17.0.17

## 项目信息
- 项目根路径：D:/dev/WebChatHelp/WebChatHelp

## 项目文件结构树
- WebChatHelp/
  - .gitignore
  - .gradle/ [用户标记-不纳入对话文件构建范围]
  - .idea/ [用户标记-不纳入对话文件构建范围]
  - WebChatHelpGenerate.md
  - build/ [用户标记-不纳入对话文件构建范围]
  - build.gradle.kts
  - gradle/ [用户标记-不纳入对话文件构建范围]
  - gradle.properties
  - gradlew
  - gradlew.bat
  - settings.gradle.kts
  - src/
    - main/
      - kotlin/
        - com/
          - tpw/
            - webchathelp/
              - actions/
                - AddToWebChatHelpAction.kt
              - models/
                - Action.kt
              - services/
                - ActionExecutorService.kt
                - DocumentGeneratorService.kt
                - JsonActionParserService.kt
                - SettingsState.kt
                - SettingsState_back.kt
              - settings/
              - toolwindow/
                - CardPanel.kt
                - CommandPanel.kt
                - GeneratePanel.kt
                - InputPanel.kt
                - ReferenceChip.kt
                - SettingsPanel.kt
                - SettingsPanel_back.kt
                - WebChatHelpToolWindowFactory.kt
              - utils/
                - CommonUtils.kt
                - GitignoreMatcher.kt
      - resources/
        - META-INF/
          - plugin.xml
          - pluginIcon.svg
        - icons/
          - webchat.svg
          - webchat@20x20.svg
          - webchat@20x20_dark.svg
          - webchat_dark.svg
        - prompt/
          - base_prompt.txt


## 用户输入内容


## 用户引用内容

### 文件：src/main/kotlin/com/tpw/webchathelp/services/DocumentGeneratorService.kt 【当前编辑】
```
package com.tpw.webchathelp.services

import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerEvent
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectRootManager
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VfsUtilCore.VFS_SEPARATOR_CHAR
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileFilter
import com.intellij.util.ResourceUtil
import com.tpw.webchathelp.models.ActionResult
import com.tpw.webchathelp.toolwindow.GeneratePanel
import com.tpw.webchathelp.toolwindow.InputPanel
import com.tpw.webchathelp.toolwindow.ReferenceChip
import com.tpw.webchathelp.utils.*
import java.io.File
import java.nio.file.Paths
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

@Service(Service.Level.PROJECT)
class DocumentGeneratorService(private val project: Project) {

    private val logger = Logger.getInstance(DocumentGeneratorService::class.java)
    private val scheduler = Executors.newSingleThreadScheduledExecutor()
    private var scheduledFuture: ScheduledFuture<*>? = null

    // 依赖的 UI 面板，由外部注入
    private var inputPanel: InputPanel? = null
    private var generatePanel: GeneratePanel? = null

    // 创建 文件变更 公共监听器
    private val documentChangedListener = object : DocumentListener {
        override fun documentChanged(event: DocumentEvent) {
            generatePanel?.setStatus(GeneratePanel.Status.EXPIRED)
        }
    }

    // 记录监听列表
    private val listenerList = mutableListOf<VirtualFile>()
    private val lock = Any()
    private fun addListeners(files: List<VirtualFile>) {
        synchronized(lock) {
            files.forEach { getDocumentForRead(it)?.addDocumentListener(documentChangedListener) }
            listenerList.addAll(files)
        }
    }

    private fun removeAllListeners() {
        synchronized(lock) {
            listenerList.forEach { getDocumentForRead(it)?.removeDocumentListener(documentChangedListener) }
            listenerList.clear()
        }
    }

    fun setPanels(inputPanel: InputPanel, generatePanel: GeneratePanel) {
        this.inputPanel = inputPanel
        this.generatePanel = generatePanel

        // 首次生成（打开项目后立即更新模板）会触发 Do not call invokeLater when app is not yet fully initialized
        // 不用调，刚打开项目时聚焦到第一个文件也会触发下面这个监听器
//        scheduleGenerate()

        //注册监听器 - 当前编辑文件切换
        project.messageBus.connect().subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER,
            object : FileEditorManagerListener {
                override fun selectionChanged(event: FileEditorManagerEvent) {
                    event.newFile?.let {
                        //触发生成
                        if (it.name != "WebChatHelpGenerate.md") scheduleGenerate()
                    }
                }
            }
        )
    }

    // 防抖触发生成（延迟 800ms）
    fun scheduleGenerate() {
        scheduledFuture?.cancel(false)
        scheduledFuture = scheduler.schedule({
            generateDocument()
        }, 800, TimeUnit.MILLISECONDS)
    }

    // 强制立即生成（刷新按钮）
    fun forceGenerate() {
        scheduledFuture?.cancel(false)
        generateDocument()
    }

    // 更新执行结果块（由命令执行器调用）
    fun updateExecutionResult(resultContent: String) {
        val file = getGenerateFile() ?: return
        val document = getDocumentForRead(file) ?: return
        replaceBetweenAnchors(document, resultContent)
    }

    // ---------- 核心生成逻辑 ----------
    private fun generateDocument() {
        val file = getGenerateFile() ?: return
        val document = getDocumentForRead(file) ?: return

        // 收集所有数据
        val promptContent = buildPromptContent()
        val executionResult = extractExistingExecutionResult(document) // 保留已有执行结果

        // 构建完整文档
        val fullContent = buildFullDocument(promptContent, executionResult)
        //统一换行符，否则ide会报错
        val normalizedContent = fullContent.replace("\r\n", "\n").replace("\r", "\n")

        //runWriteCommandAction 内部会处理线程调度，自动在 EDT 或适当的上下文中执行，即使从后台线程调用也能正常工作
        WriteCommandAction.runWriteCommandAction(project) {
            try {
                document.setText(normalizedContent)
                FileDocumentManager.getInstance().saveDocument(document)
                generatePanel?.setStatus(GeneratePanel.Status.GENERATED) // UI 更新 已在 EDT 中
            } catch (e: Exception) {
                logger.error("生成文档失败", e)
                generatePanel?.setStatus(GeneratePanel.Status.EXPIRED) // UI 更新 已在 EDT 中
            }
        }
    }

    // ---------- 获取/定位文件 ----------
    private fun getGenerateFile(): VirtualFile? {
        val generatePath = generatePath(project) ?: return null
        val filePath = Paths.get(generatePath, "WebChatHelpGenerate.md")
        val file = filePath.toFile()
        if (!file.exists()) {
            // 创建文件及父目录
            file.parentFile?.mkdirs()
            file.createNewFile()
        }
        return LocalFileSystem.getInstance().findFileByIoFile(file)
    }

    // ---------- 构建提示词内容 ----------
    private fun buildPromptContent(): String {
        val inputPanel = inputPanel ?: return ""
        val userInput = inputPanel.getUserInput()

        val referencesText = buildReferencesText()

        val os = System.getProperty("os.name")
        val shell = getShellType()
        val runtimes = getRuntimes()
        val fileTree = getFileTree()

        // 从设置读取提示词覆盖路径
        val settings = SettingsState.getInstance(project)
        val overridePath = settings.promptOverridePath

        // 加载基础提示词：优先使用覆盖文件，否则使用内置资源
        val basePrompt = if (overridePath.isNotBlank()) {
            loadFile(project, overridePath) ?: ResourceUtil.getResourceAsBytes(
                "prompt/base_prompt.txt", this.javaClass.classLoader
            )?.toString(Charsets.UTF_8) ?: "基础提示词资源文件缺失"
        } else {
            ResourceUtil.getResourceAsBytes("prompt/base_prompt.txt", this.javaClass.classLoader)
                ?.toString(Charsets.UTF_8) ?: "基础提示词资源文件缺失"
        }

        return buildString {
            appendLine("<!-- BEGIN_PROMPT -->")

            //添加基础提示词
            append(basePrompt)

            appendLine()
            appendLine("## 项目环境")
            appendLine("- 操作系统：$os / $shell")
            appendLine("- 核心运行时：$runtimes")
            appendLine()
            appendLine("## 项目信息")
            appendLine("- 项目根路径：${project.basePath}")
            appendLine()
            appendLine("## 项目文件结构树")
            appendLine(fileTree)
            appendLine()
            appendLine("## 用户输入内容")
            appendLine(userInput)
            appendLine()
            appendLine("## 用户引用内容")
            appendLine(referencesText)
            appendLine("<!-- END_PROMPT -->")
        }
    }

    private fun buildReferencesText(): String {
        val inputPanel = inputPanel ?: return ""
        val chips = inputPanel.getReferenceChips()

        val currentFile = FileEditorManager.getInstance(project).selectedEditor?.file

        val referencedFileSet = mutableSetOf<VirtualFile>()
        val referencesText = buildString {
            val (dirs, others) = chips.partition { it.type == "directory" }
            //先去重，避免重复项互相排除 再排除子级目录
            val uniqueDirs = dirs.distinctBy { it.data.trimEnd(VFS_SEPARATOR_CHAR) }
            val topLevelDirs = uniqueDirs.filter { item ->
                val currentPath = item.data.trimEnd(VFS_SEPARATOR_CHAR)
                uniqueDirs.none { other ->
                    other != item && currentPath.startsWith(other.data.trimEnd(VFS_SEPARATOR_CHAR) + VFS_SEPARATOR_CHAR)
                }
            }
            //先目录 再文件 遍历
            (topLevelDirs + others).forEach { chip ->
                val referenceContent = getReferenceContent(chip, referencedFileSet, currentFile)
                if (referenceContent != null) {
                    appendLine(referenceContent)
                    appendLine()
                }
            }
        }.trim()

        // 自动加入当前编辑文件（如果未被引用）
        var extraBlock: String? = null

        if (currentFile != null && !referencedFileSet.contains(currentFile)) {

            extraBlock = buildFileContentBlock(currentFile, getRelativePath(project, currentFile), true)
            //也加入引用列表
            referencedFileSet.add(currentFile)
        }

        //清除上一轮所有监听
        removeAllListeners()
        //添加本轮所有监听
        addListeners(referencedFileSet.toList())

        if (extraBlock != null) {
            return referencesText + "\n" + extraBlock
        }
        return referencesText
    }

    // ---------- 收集引用内容 ----------
    private fun getReferenceContent(
        chip: ReferenceChip,
        referencedFileSet: MutableSet<VirtualFile>,
        currentFile: VirtualFile?
    ): String? {
        return when (chip.type) {
            "file" -> {
                val file = project.baseDir.findFileByRelativePath(chip.data)
                if (file != null) {
                    if (referencedFileSet.contains(file)) {
                        return null
                    }
                    referencedFileSet.add(file)
                    buildFileContentBlock(file, chip.data, currentFile == file)
                } else "[文件不存在]"
            }

            "fileSelection" -> {
                val path = chip.data.substringBefore('#')
                val file = project.baseDir.findFileByRelativePath(path)
                if (file != null) {
                    if (referencedFileSet.contains(file)) {
                        return null
                    }
                    referencedFileSet.add(file)
                    buildFileContentBlock(file, path, currentFile == file)
                } else "[文件不存在]"
            }

            "directory" -> {
                val dir = project.baseDir.findFileByRelativePath(chip.data)
                if (dir != null) {
                    //文件夹类型在外面已经筛选出了顶层，不会存在重复的情况，这里只传进去记录下每个叶子节点文件
                    buildDirectoryContentBlock(dir, chip.data, referencedFileSet, currentFile)
                } else "[目录不存在]"
            }

            else -> chip.data
        }
    }

    // 构建文件内容块（读取全部内容）标题使用相对路径 可选标记 【当前编辑】
    private fun buildFileContentBlock(file: VirtualFile, relativePath: String, isCurrent: Boolean = false): String {
        val marker = if (isCurrent) " 【当前编辑】" else ""
        // 检查文件路径是否被排除
        if (isPathExcluded(relativePath)) {
            return "### 文件：$relativePath$marker [用户标记-不纳入对话文件构建范围]\n"
        }
        return try {
            val content =
                if (file.name == "WebChatHelpGenerate.md") "[currentGenerateFileSelf]" else readDocumentContent(file) //不读取插件生成文件
            "### 文件：$relativePath$marker\n```\n$content\n```"
        } catch (e: Exception) {
            "### 文件：$relativePath$marker\n[无法读取文件内容]\n"
        }
    }

    // 构建目录内容块（根据配置递归/单层） 标题使用相对路径
    private fun buildDirectoryContentBlock(
        dir: VirtualFile,
        relativePath: String,
        referencedFileSet: MutableSet<VirtualFile>,
        currentFile: VirtualFile?
    ): String {
        val sb = StringBuilder()
        relativePath.let {
            if (it.isBlank()) {
                sb.append("### 目录：项目根\n")
            } else {
                sb.append("### 目录：$it\n")
            }
        }
        collectDirectoryFiles(dir, true, 0, sb, referencedFileSet, currentFile)
        return sb.toString()
    }

    // 递归收集目录下的文件内容
    private fun collectDirectoryFiles(
        dir: VirtualFile,
        recursive: Boolean,
        depth: Int,
        out: StringBuilder,
        referencedFileSet: MutableSet<VirtualFile>,
        currentFile: VirtualFile?
    ) {
        val relativePath = getRelativePath(project, dir)
        // 检查当前目录是否被排除
        if (isPathExcluded(relativePath)) {
            out.append("[用户标记-不纳入对话文件构建范围]\n")
            return
        }

        val children = dir.children.sortedBy { it.name }

        // 分离文件和子目录
        val files = children.filter { !it.isDirectory }
        val subDirs = children.filter { it.isDirectory }

        // 1. 先处理当前目录下的所有文件（按名称排序）
        for (file in files) {
            referencedFileSet.add(file)
            val marker = if (currentFile == file) " 【当前编辑】" else ""
            val content = try {
                if (isPathExcluded(getRelativePath(project, file))) "[用户标记-不纳入对话文件构建范围]"
                else if (file.name == "WebChatHelpGenerate.md") "[currentGenerateFileSelf]"
                else readDocumentContent(file)
            } catch (e: Exception) {
                "[无法读取文件内容]"
            }
            out.append("\n##### 文件：${file.name}$marker\n```\n$content\n```")
        }

        // 2. 再处理所有子目录（按名称排序）
        for (subDir in subDirs) {
            val subRelativePath = getRelativePath(project, subDir)
            if (isPathExcluded(subRelativePath)) {
                out.append("\n#### 子目录：$subRelativePath [用户标记-不纳入对话文件构建范围]\n")
            } else {
                out.append("\n#### 子目录：$subRelativePath\n")
                // 若 recursive == false，则只输出标题，不深入内容
                if (recursive) {
                    collectDirectoryFiles(subDir, true, depth + 1, out, referencedFileSet, currentFile)
                }
            }
        }
    }

    // 从配置中读取排除路径列表（逗号分隔的相对路径）
    private fun getExcludedPaths(): List<String> {
        val settings = SettingsState.getInstance(project)
        val manualExcludes = settings.manualExcludedPaths
            .map { it.trim().trim(VFS_SEPARATOR_CHAR) }
            .filter { it.isNotEmpty() }
            .toMutableList()

        if (settings.addGitignoreToExcludedPath) {
            val baseDir = project.basePath?.let { File(it) } ?: return manualExcludes
            val matcher = GitignoreMatcher(baseDir)
            val root = project.baseDir ?: return manualExcludes
            val gitignoreExcludes = mutableListOf<String>()
            // 遍历项目目录，收集被 .gitignore 忽略的路径
            val filter = VirtualFileFilter { file -> file.name != ".git" }
            VfsUtilCore.iterateChildrenRecursively(root, filter) { file ->
                val relPath = getRelativePath(project, file)
                if (matcher.isIgnored(relPath)) {
                    gitignoreExcludes.add(relPath)
                }
                true
            }
            return gitignoreExcludes
        }
        return manualExcludes.distinct()
    }

    // 判断相对路径是否属于排除范围（精确匹配或位于排除目录之下）
    private fun isPathExcluded(relativePath: String): Boolean {
        if (relativePath.isEmpty()) return false // 根目录不可排除
        val normalizedPath = relativePath.trim(VFS_SEPARATOR_CHAR)
        val excludedPaths = getExcludedPaths()
        return excludedPaths.any { excluded ->
            normalizedPath == excluded || normalizedPath.startsWith(excluded + VFS_SEPARATOR_CHAR)
        }
    }

    // ---------- 项目环境信息 ----------
    private fun getShellType(): String {
        return if (System.getProperty("os.name").startsWith("Windows")) "PowerShell" else "bash"
    }

    private fun getRuntimes(): String {
        //java项目自动获取
        val versionString = ProjectRootManager.getInstance(project).projectSdk?.versionString
        //其它项目从配置中读取 todo
        return if (versionString != null) "$versionString" else "插件获取失败，请自行判断或询问用户"
    }

    private fun getFileTree(): String {
        // 使用 VfsUtil 遍历
        val root = project.baseDir ?: return ""
        val result = StringBuilder()
        buildFileTree(root, 0, result)
        return result.toString()
    }

    private fun buildFileTree(dir: VirtualFile, depth: Int, out: StringBuilder) {
        val indent = "  ".repeat(depth)
        val relativePath = getRelativePath(project, dir)
        if (isPathExcluded(relativePath)) {
            out.append("$indent- ${dir.name}/ [用户标记-不纳入对话文件构建范围]\n")
            return
        }
        out.append("$indent- ${dir.name}/\n")

        dir.children.sortedBy { it.name }.forEach { child ->
            if (child.isDirectory) {
                buildFileTree(child, depth + 1, out)
            } else {
                out.append("$indent  - ${child.name}\n")
            }
        }
    }

    // ---------- 文档操作辅助 ----------
    private fun extractExistingExecutionResult(document: Document): String {
        val text = document.text
        val startAnchor = "<!-- BEGIN_EXECUTION_RESULT -->"
        val endAnchor = "<!-- END_EXECUTION_RESULT -->"
        val startIdx = text.indexOf(startAnchor)
        if (startIdx == -1) return ""
        val endIdx = text.indexOf(endAnchor, startIdx + startAnchor.length)
        if (endIdx == -1) return ""
        return text.substring(startIdx + startAnchor.length, endIdx).trim()
    }

    private fun replaceBetweenAnchors(document: Document, newContent: String) {
        val text = document.text
        val startTag = "<!-- BEGIN_EXECUTION_RESULT -->"
        val endTag = "<!-- END_EXECUTION_RESULT -->"
        val startIdx = text.indexOf(startTag)
        if (startIdx == -1) return
        val endIdx = text.indexOf(endTag, startIdx + startTag.length)
        if (endIdx == -1) return
        val newText = text.substring(0, startIdx + startTag.length) +
                "\n" + newContent + "\n" +
                text.substring(endIdx)
        val normalizedContent = newText.replace("\r\n", "\n").replace("\r", "\n")

        // 同样，修改放在 runWriteCommandAction 中
        WriteCommandAction.runWriteCommandAction(project) {
            document.setText(normalizedContent)
            // 视情况保存
            FileDocumentManager.getInstance().saveDocument(document)
        }
    }

    private fun buildFullDocument(promptContent: String, executionResult: String): String {
        return buildString {
            appendLine("# WebChatHelp 上下文文档")
            appendLine()
            appendLine(promptContent)
            appendLine()
            appendLine("<!-- BEGIN_EXECUTION_RESULT -->")
            appendLine(executionResult)
            appendLine("<!-- END_EXECUTION_RESULT -->")
        }
    }

    //构建执行结果块
    fun buildExecutionResultBlock(results: List<ActionResult>): String {
        val timestamp = java.time.LocalDateTime.now().toString()
        val os = System.getProperty("os.name")
        val shell = if (os.startsWith("Windows")) "PowerShell" else "bash"
        val summary = results.joinToString("; ") { it.summary }

        val details = results.mapIndexed { index, result ->
            buildString {
                append("### 📌 动作 ${index + 1}：${result.action}\n")
                append("- **摘要**：${result.summary}\n")
                if (result.success) {
                    append("- **状态**：✅ 成功\n")
                } else {
                    append("- **状态**：❌ 失败\n")
                }
                append("- **消息**：${result.message}\n")
                if (result.data != null) {
                    append("- **数据**：\n```\n${result.data}\n```\n")
                }
            }
        }.joinToString("\n")

        val overallStatus = if (results.all { it.success }) "全部动作执行成功 ✅" else "部分动作执行失败 ❌"

        return buildString {
            appendLine("# 命令执行结果")
            appendLine()
            appendLine("> **执行时间**：$timestamp")
            appendLine("> **操作系统**：$os / $shell")
            appendLine("> **操作摘要**：$summary")
            appendLine()
            appendLine("## 执行动作列表")
            appendLine()
            appendLine(details)
            appendLine()
            appendLine("## 执行状态")
            appendLine(overallStatus)
        }
    }

    // ---------- 清理 ----------
    fun dispose() {
        scheduler.shutdownNow()
    }

    companion object {
        fun getInstance(project: Project): DocumentGeneratorService {
            return project.service()
        }
    }
}

```
<!-- END_PROMPT -->


<!-- BEGIN_EXECUTION_RESULT -->
"
        val endAnchor = "
<!-- END_EXECUTION_RESULT -->
