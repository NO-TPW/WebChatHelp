package com.tpw.webchathelp.toolwindow

import com.google.gson.Gson
import com.intellij.icons.AllIcons
import com.intellij.ide.projectView.ProjectView
import com.intellij.openapi.editor.ScrollType
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.UIUtil
import java.awt.*
import java.awt.datatransfer.StringSelection
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.JMenuItem
import javax.swing.JPopupMenu
import javax.swing.SwingConstants

// ==================== 引用小块组件 ====================
class ReferenceChip(
    val type: String,
    val displayName: String,
    val data: String,
    val navigateAction: () -> Unit
) : JBPanel<JBPanel<*>>(null) {

    private val label: JBLabel
    private var selected = false
    private var chipHeight = 16

    init {
        isOpaque = false
        val icon = when (type) {
            "directory" -> AllIcons.Nodes.Folder
            "file" -> AllIcons.FileTypes.Text
            "fileSelection" -> AllIcons.FileTypes.Text
            else -> AllIcons.Nodes.Unknown
        }
        label = JBLabel(displayName, icon, SwingConstants.LEFT).apply {
            foreground = UIUtil.getLabelForeground()
            isOpaque = false
        }
        add(label)

        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent?) {
                if (e?.clickCount == 1) navigateAction()
                maybeShowPopup(e)
            }

            override fun mousePressed(e: MouseEvent?) {
                maybeShowPopup(e)
            }

            override fun mouseReleased(e: MouseEvent?) {
                maybeShowPopup(e)
            }

            override fun mouseEntered(e: MouseEvent?) {
                isOpaque = true
                background = UIUtil.getPanelBackground().darker()
            }

            override fun mouseExited(e: MouseEvent?) {
                isOpaque = false
                background = null
            }

            private fun maybeShowPopup(e: MouseEvent?) {
                if (e?.isPopupTrigger == true) {
                    val menu = JPopupMenu()
                    val copyItem = JMenuItem("复制引用").apply {
                        addActionListener {
                            val clipboard = Toolkit.getDefaultToolkit().systemClipboard
                            clipboard.setContents(StringSelection(toPlaceholder()), null)
                        }
                    }
                    menu.add(copyItem)
                    menu.show(this@ReferenceChip, e.x, e.y)
                }
            }
        })
        toolTipText = "点击跳转到引用位置"
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        alignmentY = 0.75f
    }

    fun toPlaceholder(): String {
        val chipData = ReferenceChipData(type, displayName, data)
        val json = Gson().toJson(chipData)
        return "[webchat-ref:$json]"
    }

    fun setChipHeight(height: Int, topPadding: Int, bottomPadding: Int) {
        chipHeight = height
        val labelPref = label.preferredSize
        val leftPadding = 4
        val rightPadding = 4
        val width = labelPref.width + leftPadding + rightPadding
        setSize(width, chipHeight)
        preferredSize = Dimension(width, chipHeight)
        minimumSize = preferredSize
        maximumSize = preferredSize

        val labelWidth = labelPref.width
        val labelHeight = labelPref.height
        label.setBounds(leftPadding, topPadding, labelWidth, labelHeight)

        revalidate()
        repaint()
    }

    fun setSelected(selected: Boolean) {
        if (this.selected != selected) {
            this.selected = selected
            repaint()
        }
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val w = width
        val h = height
        val arc = 4
        if (selected) {
            g2.color = UIUtil.getListSelectionBackground(true)
            g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc)
        }
        g2.color = UIUtil.getPanelBackground().darker().brighter()
        g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc)
        g2.dispose()
    }

    data class ReferenceChipData(
        val type: String,
        val displayName: String,
        val data: String
    )

    companion object {

        fun fromPlaceholder(project: Project, placeholder: String): ReferenceChip? {
            val json = placeholder.removePrefix("[webchat-ref:").removeSuffix("]")
            val chipData = try {
                Gson().fromJson(json, ReferenceChipData::class.java)
            } catch (e: Exception) {
                return null
            }
            return fromData(project, chipData)
        }

        fun fromData(project: Project, data: ReferenceChipData): ReferenceChip? {
            val navigateAction: () -> Unit = when (data.type) {
                "file" -> {
                    val file = project.baseDir.findFileByRelativePath(data.data) ?: return null
                    { navigateToFile(project, file) }
                }
                "directory" -> {
                    val dir = project.baseDir.findFileByRelativePath(data.data) ?: return null
                    { navigateToDirectory(project, dir) }
                }
                "fileSelection" -> {
                    val parts = data.data.split("#")
                    if (parts.size != 3) return null
                    val file = project.baseDir.findFileByRelativePath(parts[0]) ?: return null
                    val startLine = parts[1].toIntOrNull() ?: return null
                    val endLine = parts[2].toIntOrNull() ?: return null
                    { navigateToFile(project, file, startLine, endLine) }
                }
                else -> return null
            }
            return ReferenceChip(data.type, data.displayName, data.data, navigateAction)
        }

        fun navigateToFile(project: Project, file: VirtualFile, startLine: Int = -1, endLine: Int = -1) {
            val fileEditorManager = FileEditorManager.getInstance(project)
            val editors = fileEditorManager.openFile(file, true)
            val textEditor = editors.firstOrNull() as? TextEditor ?: return
            if (startLine > 0) {
                val document = textEditor.editor.document
                val startOffset = document.getLineStartOffset(startLine - 1)
                textEditor.editor.caretModel.moveToOffset(startOffset)
                textEditor.editor.scrollingModel.scrollToCaret(ScrollType.CENTER)
                if (endLine > 0 && endLine > startLine) {
                    val endOffset = document.getLineEndOffset(endLine - 1)
                    textEditor.editor.selectionModel.setSelection(startOffset, endOffset)
                }
            }
        }

        fun navigateToDirectory(project: Project, directory: VirtualFile) {
            val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Project")
            toolWindow?.activate(null)
            ProjectView.getInstance(project).select(null, directory, true)
        }
    }
}
