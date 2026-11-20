package com.tpw.webchathelp.toolwindow

import com.intellij.icons.AllIcons
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFileFilter
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import com.intellij.ui.components.*
import com.intellij.util.messages.MessageBusConnection
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.tpw.webchathelp.services.DocumentGeneratorService
import com.tpw.webchathelp.services.SettingsState
import com.tpw.webchathelp.utils.GitignoreMatcher
import com.tpw.webchathelp.utils.getRelativePath
import java.awt.*
import java.io.File
import javax.swing.*

class SettingsPanel(val project: Project) : CardPanel("设置区") {

    private var expanded = false
    private val toggleButton = JButton("展开", AllIcons.General.ArrowDown).apply {
        putClientProperty("JButton.buttonType", "toolbar")
        isOpaque = false
        horizontalAlignment = SwingConstants.LEFT
        font = font.deriveFont(Font.BOLD, 13f)
    }
    private val contentPanel = JBPanel<JBPanel<*>>(GridBagLayout()).apply {
        isOpaque = false
        border = JBUI.Borders.empty(8, 0, 0, 0)
    }

    // UI 组件
    private lateinit var generatePathField: JBTextField
    private lateinit var browseGenPathButton: JButton
    private lateinit var confirmCheckBox: JBCheckBox
    private lateinit var promptPathField: JBTextField
    private lateinit var browsePromptButton: JButton
    private lateinit var resetPromptButton: JButton
    private lateinit var limitPathField: JBTextField
    private lateinit var browseLimitPathButton: JButton
    private lateinit var resetLimitPathButton: JButton
    private lateinit var excludedPathsList: JList<String>
    private lateinit var excludedPathsModel: DefaultListModel<String>
    private lateinit var addExcludeButton: JButton
    private lateinit var removeExcludeButton: JButton
    private lateinit var gitignoreCheckBox: JBCheckBox

    private var vfsConnection: MessageBusConnection? = null
    private var autoScanInProgress = false
    private var currentExcludes = setOf<String>()  // 当前显示的所有条目

    override fun initContent(contentPanelParent: JBPanel<JBPanel<*>>) {
        contentPanelParent.removeAll()
        contentPanelParent.layout = BorderLayout()

        val headerPanel = JBPanel<JBPanel<*>>(BorderLayout())
        headerPanel.isOpaque = false
        headerPanel.add(toggleButton, BorderLayout.WEST)
        contentPanelParent.add(headerPanel, BorderLayout.NORTH)

        buildSettingsContent()
        contentPanelParent.add(contentPanel, BorderLayout.CENTER)

        contentPanel.isVisible = false
        toggleButton.text = "展开"
        toggleButton.icon = AllIcons.General.ArrowRight
        toggleButton.addActionListener {
            expanded = !expanded
            contentPanel.isVisible = expanded
            toggleButton.text = if (expanded) "收起" else "展开"
            toggleButton.icon = if (expanded) AllIcons.General.ArrowDown else AllIcons.General.ArrowRight
        }

        loadSettings()
        bindEvents()

        // 初始化 .gitignore 监听
        if (SettingsState.getInstance(project).addGitignoreToExcludedPath) {
            startGitignoreWatcher()
            // 首次自动扫描
            refreshExcludedPaths(mergeWithGitignore = true)
        } else {
            refreshExcludedPaths(mergeWithGitignore = false)
        }
    }

    private fun buildSettingsContent() {
        val c = GridBagConstraints().apply {
            fill = GridBagConstraints.HORIZONTAL
            insets = JBUI.insets(4, 8)
            weightx = 0.0
        }
        var row = 0

        // 生成路径
        c.gridx = 0; c.gridy = row; c.weightx = 0.0; c.gridwidth = 1
        contentPanel.add(JBLabel("生成路径:"), c)
        c.gridx = 1; c.weightx = 1.0; c.gridwidth = 2
        generatePathField = JBTextField().apply {
            isEditable = false
            columns = 20
            emptyText.text = "项目根路径"
        }
        contentPanel.add(generatePathField, c)
        c.gridx = 3; c.weightx = 0.0; c.gridwidth = 1
        browseGenPathButton = JButton("...").apply { putClientProperty("JButton.buttonType", "toolbar") }
        contentPanel.add(browseGenPathButton, c)
        row++

        // 二次确认
        c.gridx = 0; c.gridy = row; c.weightx = 0.0; c.gridwidth = 1
        contentPanel.add(JBLabel("执行前二次确认:"), c)
        c.gridx = 1; c.weightx = 1.0; c.gridwidth = 3
        confirmCheckBox = JBCheckBox().apply { isOpaque = false }
        contentPanel.add(confirmCheckBox, c)
        row++

        // 提示词覆盖
        c.gridx = 0; c.gridy = row; c.weightx = 0.0; c.gridwidth = 1
        contentPanel.add(JBLabel("提示词覆盖:"), c)
        c.gridx = 1; c.weightx = 1.0; c.gridwidth = 2
        promptPathField = JBTextField().apply {
            isEditable = false
            columns = 20
            emptyText.text = "使用内置提示词"
        }
        contentPanel.add(promptPathField, c)
        c.gridx = 3; c.weightx = 0.0; c.gridwidth = 1
        val promptButtonPanel = JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply { isOpaque = false }
        browsePromptButton = JButton("...").apply { putClientProperty("JButton.buttonType", "toolbar") }
        resetPromptButton = JButton("重置").apply { putClientProperty("JButton.buttonType", "toolbar") }
        promptButtonPanel.add(browsePromptButton)
        promptButtonPanel.add(resetPromptButton)
        contentPanel.add(promptButtonPanel, c)
        row++

        // 限定路径
        c.gridx = 0; c.gridy = row; c.weightx = 0.0; c.gridwidth = 1
        contentPanel.add(JBLabel("限定路径:"), c)
        c.gridx = 1; c.weightx = 1.0; c.gridwidth = 2
        limitPathField = JBTextField().apply {
            isEditable = false
            columns = 20
            emptyText.text = "不限定（扫描整个项目）"
        }
        contentPanel.add(limitPathField, c)
        c.gridx = 3; c.weightx = 0.0; c.gridwidth = 1
        val limitPathButtonPanel = JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply { isOpaque = false }
        browseLimitPathButton = JButton("...").apply { putClientProperty("JButton.buttonType", "toolbar") }
        resetLimitPathButton = JButton("重置").apply { putClientProperty("JButton.buttonType", "toolbar") }
        limitPathButtonPanel.add(browseLimitPathButton)
        limitPathButtonPanel.add(resetLimitPathButton)
        contentPanel.add(limitPathButtonPanel, c)
        row++

        // 排除路径列表
        c.gridx = 0; c.gridy = row; c.weightx = 0.0; c.gridwidth = 1
        c.anchor = GridBagConstraints.NORTH
        contentPanel.add(JBLabel("排除路径:"), c)
        c.gridx = 1; c.weightx = 1.0; c.gridwidth = 3; c.weighty = 0.8
        excludedPathsModel = DefaultListModel()
        excludedPathsList = JBList(excludedPathsModel).apply {
            visibleRowCount = 4
            selectionMode = ListSelectionModel.SINGLE_SELECTION
        }
        val listScrollPane = JScrollPane(excludedPathsList).apply {
            border = JBUI.Borders.customLine(UIUtil.getPanelBackground().darker(), 1)
        }
        contentPanel.add(listScrollPane, c)
        c.anchor = GridBagConstraints.CENTER
        row++

        // 排除路径操作按钮
        c.gridx = 1; c.gridy = row; c.gridwidth = 2; c.weightx = 0.0
        val excludeButtonPanel = JPanel(FlowLayout(FlowLayout.LEFT, 4, 0)).apply { isOpaque = false }
        addExcludeButton = JButton("添加").apply { putClientProperty("JButton.buttonType", "toolbar") }
        removeExcludeButton = JButton("删除").apply { putClientProperty("JButton.buttonType", "toolbar") }
        excludeButtonPanel.add(addExcludeButton)
        excludeButtonPanel.add(removeExcludeButton)
        contentPanel.add(excludeButtonPanel, c)
        row++

        // .gitignore 自动排除
        c.gridx = 0; c.gridy = row; c.weightx = 0.0; c.gridwidth = 1
        c.anchor = GridBagConstraints.WEST
        contentPanel.add(JBLabel("自动读取 .gitignore:"), c)
        c.gridx = 1; c.weightx = 1.0; c.gridwidth = 3
        gitignoreCheckBox = JBCheckBox().apply { isOpaque = false }
        contentPanel.add(gitignoreCheckBox, c)
    }

    private fun loadSettings() {
        val settings = SettingsState.getInstance(project)
        generatePathField.text = settings.generatePath
        confirmCheckBox.isSelected = settings.confirmBeforeExec
        promptPathField.text = settings.promptOverridePath
        gitignoreCheckBox.isSelected = settings.addGitignoreToExcludedPath
        limitPathField.text = settings.limitPath
    }

    private fun triggerRegenerate() {
        DocumentGeneratorService.getInstance(project).scheduleGenerate()
    }

    private fun saveSettings() {
        val settings = SettingsState.getInstance(project)
        settings.generatePath = generatePathField.text
        settings.confirmBeforeExec = confirmCheckBox.isSelected
        settings.promptOverridePath = promptPathField.text
        settings.limitPath = limitPathField.text
        // manualExcludedPaths 在增删操作中单独保存
    }

    private fun bindEvents() {
        browseGenPathButton.addActionListener {
            val descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor()
            val selected = FileChooser.chooseFile(descriptor, project, null)
            if (selected != null) {
                generatePathField.text = selected.path
                saveSettings()
            }
        }

        confirmCheckBox.addActionListener { saveSettings() }

        browsePromptButton.addActionListener {
            val descriptor = FileChooserDescriptorFactory.createSingleFileDescriptor()
            val selected = FileChooser.chooseFile(descriptor, project, null)
            if (selected != null) {
                val path = if (project.basePath != null && selected.path.startsWith(project.basePath!!)) {
                    getRelativePath(project, selected)
                } else {
                    selected.path
                }
                promptPathField.text = path
                saveSettings()
            }
        }
        resetPromptButton.addActionListener {
            promptPathField.text = ""
            saveSettings()
        }

        browseLimitPathButton.addActionListener {
            val descriptor = FileChooserDescriptorFactory.createSingleFileOrFolderDescriptor()
            descriptor.isHideIgnored = false
            val selected = FileChooser.chooseFile(descriptor, project, null) ?: return@addActionListener
            val basePath = project.basePath
            if (basePath == null || !selected.path.startsWith(basePath)) {
                Messages.showErrorDialog(project, "只能选择项目根路径下的路径", "错误")
                return@addActionListener
            }
            limitPathField.text = getRelativePath(project, selected)
            saveSettings()
            triggerRegenerate()
        }
        resetLimitPathButton.addActionListener {
            limitPathField.text = ""
            saveSettings()
            triggerRegenerate()
        }

        addExcludeButton.addActionListener {
            val descriptor = FileChooserDescriptorFactory.createSingleFileOrFolderDescriptor()
            descriptor.isHideIgnored = false
            val selected = FileChooser.chooseFile(descriptor, project, null)
            if (selected != null) {
                val relPath = getRelativePath(project, selected)
                val settings = SettingsState.getInstance(project)
                if (settings.manualExcludedPaths.add(relPath)) {
                    // 手动模式刷新列表
                    refreshExcludedPaths(mergeWithGitignore = false)
                    triggerRegenerate()
                }
            }
        }

        removeExcludeButton.addActionListener {
            val selectedIndex = excludedPathsList.selectedIndex
            if (selectedIndex >= 0) {
                val item = excludedPathsModel.getElementAt(selectedIndex)
                val settings = SettingsState.getInstance(project)
                if (settings.manualExcludedPaths.remove(item)) {
                    refreshExcludedPaths(mergeWithGitignore = false)
                    triggerRegenerate()
                }
            }
        }

        gitignoreCheckBox.addActionListener {
            val settings = SettingsState.getInstance(project)
            settings.addGitignoreToExcludedPath = gitignoreCheckBox.isSelected
            saveSettings()
            if (gitignoreCheckBox.isSelected) {
                startGitignoreWatcher()
                refreshExcludedPaths(mergeWithGitignore = true)
            } else {
                stopGitignoreWatcher()
                refreshExcludedPaths(mergeWithGitignore = false)
            }
            updateExcludeButtonsState()
        }

        excludedPathsList.addListSelectionListener {
            updateExcludeButtonsState()
        }
    }

    private fun refreshExcludedPaths(mergeWithGitignore: Boolean) {
        if (mergeWithGitignore && gitignoreCheckBox.isSelected) {
            // 自动模式：触发扫描
            if (!autoScanInProgress) {
                scanAndUpdateAutoExcludes()
            }
        } else {
            // 手动模式：manual
            val settings = SettingsState.getInstance(project)
            val displayed = settings.manualExcludedPaths.sorted()
            refreshExcludedList(displayed)
            currentExcludes = displayed.toSet()
            updateExcludeButtonsState()
        }
    }

    private fun refreshExcludedList(paths: List<String>) {
        excludedPathsModel.clear()
        paths.forEach { excludedPathsModel.addElement(it) }
    }

    private fun updateExcludeButtonsState() {
        val editable = !gitignoreCheckBox.isSelected
        addExcludeButton.isEnabled = editable
        val selectedItem = excludedPathsList.selectedValue
        removeExcludeButton.isEnabled = editable && selectedItem != null
        excludedPathsList.background = if (editable) UIUtil.getListBackground() else UIUtil.getPanelBackground()
    }

    // ---------- .gitignore 自动扫描 ----------
    private fun scanAndUpdateAutoExcludes() {
        if (autoScanInProgress) return
        autoScanInProgress = true
        // 显示加载状态（可选）
        ProgressManager.getInstance().run(object : Task.Backgroundable(project, "扫描 .gitignore 排除路径", true) {
            override fun run(indicator: ProgressIndicator) {
                val result = scanGitignoreExcludes()
                ApplicationManager.getApplication().invokeLater {
                    val displayed = result.sorted()
                    refreshExcludedList(displayed)
                    currentExcludes = displayed.toSet()
                    autoScanInProgress = false
                    updateExcludeButtonsState()
                }
            }
        })
    }

    // 使用.gitignore 扫描匹配路径
    private fun scanGitignoreExcludes(): Set<String> {
        val baseDir = project.basePath ?: return emptySet()
        val rootFile = File(baseDir)
        val matcher = GitignoreMatcher(rootFile)
        if (!File(rootFile, ".gitignore").exists()) return emptySet()

        val excluded = mutableSetOf<String>()
        val baseVirtualFile = project.baseDir ?: return emptySet()

        // 使用过滤器阻止进入 .git 和被忽略的目录
        val filter = VirtualFileFilter { file ->
            // 如果文件名是 .git，过滤掉（不进入）
            if (file.name == ".git") return@VirtualFileFilter false

            // 检查当前文件是否被忽略（仅对目录做过滤，避免对文件产生副作用）
            // 注意：这里用 isDirectory 判断，阻止进入被忽略的目录内部
            if (file.isDirectory) {
                val relPath = getRelativePath(project, file)
                // 如果目录被忽略，过滤掉（不进入），但后续仍会处理其同级文件
                if (matcher.isIgnored(relPath)) {
                    excluded.add(relPath)
                    return@VirtualFileFilter false
                }
            }
            return@VirtualFileFilter true
        }

        VfsUtilCore.iterateChildrenRecursively(baseVirtualFile, filter) { file ->
            // 这里处理所有未被过滤掉的文件和目录
            // 注意：因为过滤掉了被忽略的目录，这里不会再收到它们及其子项
            val relPath = getRelativePath(project, file)
            // 这里只需要处理文件（或者未被过滤的目录本身）
            // 但因为我们上面只过滤了目录，文件如果被忽略，我们还是要加到 excluded 里的
            if (matcher.isIgnored(relPath)) {
                excluded.add(relPath)
            }
            true // 永远返回 true，绝不中断遍历
        }
        return excluded
    }

    // ---------- VFS 监听 ----------
    private fun startGitignoreWatcher() {
        if (vfsConnection != null) return
        val projectRoot = project.basePath ?: return
        vfsConnection = project.messageBus.connect()
        vfsConnection?.subscribe(VirtualFileManager.VFS_CHANGES, object : BulkFileListener {
            override fun after(events: MutableList<out VFileEvent>) {
                for (event in events) {
                    val file = event.file ?: continue
                    if (file.name == ".gitignore" && file.path.startsWith(projectRoot)) {
                        if (SettingsState.getInstance(project).addGitignoreToExcludedPath) {
                            // 重新扫描
                            ApplicationManager.getApplication().invokeLater {
                                refreshExcludedPaths(mergeWithGitignore = true)
                            }
                        }
                        break
                    }
                }
            }
        })
    }

    private fun stopGitignoreWatcher() {
        vfsConnection?.disconnect()
        vfsConnection = null
    }

    fun dispose() {
        stopGitignoreWatcher()
    }
}
