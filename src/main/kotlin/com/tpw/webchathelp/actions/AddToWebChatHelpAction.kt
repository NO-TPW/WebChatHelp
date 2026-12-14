package com.tpw.webchathelp.actions

import com.intellij.openapi.actionSystem.*
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.psi.PsiDocumentManager
import com.tpw.webchathelp.toolwindow.InputPanel
import com.tpw.webchathelp.toolwindow.ReferenceChip
import com.tpw.webchathelp.utils.getRelativePath

class AddToWebChatHelpAction : AnAction() {

    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val dataContext = e.dataContext

        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("WebChatHelp") ?: run {
            Messages.showErrorDialog(project, "找不到 WebChatHelp 工具窗口，请先打开它", "错误")
            return
        }
        val inputPanel = findInputPanel(toolWindow) ?: run {
            Messages.showErrorDialog(project, "无法获取输入面板，请尝试重新打开工具窗口", "错误")
            return
        }

        val chip = createChipFromContext(project, dataContext) ?: return
        inputPanel.addReference(chip)
    }

    override fun update(e: AnActionEvent) {
        val context = e.dataContext
        val hasEditor = CommonDataKeys.EDITOR.getData(context) != null
        val hasFile = CommonDataKeys.VIRTUAL_FILE.getData(context) != null
        e.presentation.isEnabled = e.project != null && (hasEditor || hasFile)
    }

    //对其它actions提供，复用下
    companion object {
        fun findInputPanel(toolWindow: ToolWindow): InputPanel? {
            return findInputPanelRecursive(toolWindow.component)
        }

        private fun findInputPanelRecursive(component: java.awt.Component): InputPanel? {
            if (component is InputPanel) return component
            if (component is java.awt.Container) {
                for (child in component.components) {
                    val found = findInputPanelRecursive(child)
                    if (found != null) return found
                }
            }
            return null
        }
    }

    private fun createChipFromContext(project: Project, dataContext: DataContext): ReferenceChip? {
        val editor = CommonDataKeys.EDITOR.getData(dataContext)
        if (editor != null) {
            val psiFile = PsiDocumentManager.getInstance(project).getPsiFile(editor.document)
            if (psiFile != null) {
                val selectionModel = editor.selectionModel
                val startLine: Int
                val endLine: Int
                if (selectionModel.hasSelection()) {
                    startLine = editor.document.getLineNumber(selectionModel.selectionStart) + 1
                    endLine = editor.document.getLineNumber(selectionModel.selectionEnd) + 1
                } else {
                    val caretLine = editor.document.getLineNumber(editor.caretModel.offset) + 1
                    startLine = caretLine
                    endLine = caretLine
                }
                val fileName = psiFile.name
                val display = if (startLine == endLine) "$fileName L$startLine" else "$fileName L$startLine-L$endLine"
                val relativePath = getRelativePath(project, psiFile.virtualFile)
                val data = "$relativePath#$startLine#$endLine"
                val navigate = {
                    ReferenceChip.navigateToFile(project, psiFile.virtualFile, startLine, endLine)
                }
                return ReferenceChip("fileSelection", display, data, navigate)
            }
        }

        val virtualFile = CommonDataKeys.VIRTUAL_FILE.getData(dataContext)
        if (virtualFile != null) {
            if (virtualFile.isDirectory) {
                val relativePath = getRelativePath(project, virtualFile)
                val navigate = { ReferenceChip.navigateToDirectory(project, virtualFile) }
                return ReferenceChip("directory", virtualFile.name, relativePath, navigate)
            } else {
                val relativePath = getRelativePath(project, virtualFile)

                val navigate = { ReferenceChip.navigateToFile(project, virtualFile) }
                return ReferenceChip("file", virtualFile.name, relativePath, navigate)
            }
        }

        Messages.showInfoMessage(project, "无法识别当前上下文，请选择文件、目录或代码位置", "提示")
        return null
    }


}
