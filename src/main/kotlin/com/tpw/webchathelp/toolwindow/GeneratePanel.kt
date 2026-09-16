package com.tpw.webchathelp.toolwindow

import com.intellij.icons.AllIcons
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import com.tpw.webchathelp.services.DocumentGeneratorService
import com.tpw.webchathelp.utils.generatePath
import com.tpw.webchathelp.utils.readDocumentContent
import com.tpw.webchathelp.utils.showNotify
import java.awt.BorderLayout
import java.awt.Cursor
import java.awt.FlowLayout
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.io.File
import java.nio.file.Paths
import javax.swing.BoxLayout
import javax.swing.JButton


class GeneratePanel(val project: Project) : CardPanel("生成区") {

    private val fileLabel = JBLabel("WebChatHelpGenerate.md").apply {
        foreground = JBUI.CurrentTheme.Link.Foreground.ENABLED
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent?) {

                val basePath = generatePath(project) ?: return

                val file = Paths.get(basePath, "WebChatHelpGenerate.md").toFile()
                if (!file.exists()) return

                // 后台线程处理文件查找（避免阻塞 EDT）
                ApplicationManager.getApplication().executeOnPooledThread {
                    ApplicationManager.getApplication().runReadAction {
                        val virtualFile = LocalFileSystem.getInstance().findFileByIoFile(file)
                        if (virtualFile != null) {
                            // 回到 EDT 打开文件
                            ApplicationManager.getApplication().invokeLater {
                                FileEditorManager.getInstance(project).openFile(virtualFile, true)
                            }
                        }
                    }
                }
            }
        })
    }
    private val statusLabel = JBLabel().apply { icon = AllIcons.General.InspectionsOK }
    private val copyFileButton = JButton("复制文件", AllIcons.Actions.Copy)
    private val copyContentButton = JButton("复制内容", AllIcons.Actions.Copy)
    private val refreshButton = JButton("刷新", AllIcons.Actions.Refresh)

    override fun initContent(contentPanel: JBPanel<JBPanel<*>>) {
        val mainPanel = JBPanel<JBPanel<*>>()
        mainPanel.layout = BoxLayout(mainPanel, BoxLayout.Y_AXIS)
        mainPanel.isOpaque = false

        val topRow = JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.LEFT, 4, 0))
        topRow.isOpaque = false
        topRow.add(fileLabel)
        topRow.add(statusLabel)
        mainPanel.add(topRow)

        val bottomRow = JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.RIGHT, 6, 0))
        bottomRow.isOpaque = false
        listOf(copyFileButton, copyContentButton, refreshButton).forEach {
            it.putClientProperty("JButton.buttonType", "toolbar")
            it.isOpaque = false
        }
        bottomRow.add(copyFileButton)
        bottomRow.add(copyContentButton)
        bottomRow.add(refreshButton)
        mainPanel.add(bottomRow)

        contentPanel.add(mainPanel, BorderLayout.CENTER)

        refreshButton.addActionListener {
            val service = DocumentGeneratorService.getInstance(project)
            service.forceGenerate()
        }
        copyFileButton.addActionListener {
            val file = getHelpFile(project) ?: return@addActionListener

            val clipboard = java.awt.Toolkit.getDefaultToolkit().systemClipboard
            clipboard.setContents(fileListTransferable(file), null)
        }
        copyContentButton.addActionListener {
            val file = getHelpFile(project) ?: return@addActionListener

            val virtualFile = LocalFileSystem.getInstance().refreshAndFindFileByIoFile(file)
            if (virtualFile == null) {
                showNotify(project, "无法定位文件", 800, AllIcons.General.Warning)
                return@addActionListener
            }
            CopyPasteManager.getInstance().setContents(StringSelection(readDocumentContent(virtualFile)))
        }


    }

    fun setStatus(status: Status) {
        when (status) {
            Status.LOADING -> statusLabel.icon = AllIcons.Process.Big.Step_1
            Status.GENERATED -> statusLabel.icon = AllIcons.General.InspectionsOK
            Status.EXPIRED -> {
                statusLabel.icon = AllIcons.General.Warning
                statusLabel.toolTipText = "引用内容已变更，请点击刷新按钮重新生成文档"
            }
        }
    }

    enum class Status { LOADING, GENERATED, EXPIRED }


    private fun getHelpFile(project: Project): File? {
        val basePath = generatePath(project) ?: return null

        val file = Paths.get(basePath, "WebChatHelpGenerate.md").toFile()

        if (!file.exists()) {
            showNotify(project, "文档尚未生成，请先点击刷新按钮生成", 800, AllIcons.General.Warning)
            return null
        }
        return file
    }

    fun fileListTransferable(file: File): Transferable = object : Transferable {
        override fun getTransferDataFlavors(): Array<DataFlavor> {
            return arrayOf(DataFlavor.javaFileListFlavor)
        }

        override fun isDataFlavorSupported(flavor: DataFlavor): Boolean {
            return flavor == DataFlavor.javaFileListFlavor
        }

        override fun getTransferData(flavor: DataFlavor): Any {
            if (flavor != DataFlavor.javaFileListFlavor) {
                throw UnsupportedFlavorException(flavor)
            }
            return listOf(file)
        }
    }
}
