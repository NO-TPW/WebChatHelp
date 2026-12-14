package com.tpw.webchathelp.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.wm.ToolWindowManager
import com.tpw.webchathelp.toolwindow.ReferenceChip
//import com.tpw.webchathelp.utils.findInputPanel
import com.tpw.webchathelp.utils.getRelativePath

/**
 * 将当前所有打开的编辑器选项卡文件一次性添加到 WebChatHelp 输入区。
 */
class AddAllTabsToWebChatAction : AnAction() {

    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return

        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("WebChatHelp") ?: run {
            Messages.showErrorDialog(project, "找不到 WebChatHelp 工具窗口，请先打开它", "错误")
            return
        }
        val inputPanel = AddToWebChatHelpAction.findInputPanel(toolWindow) ?: run {
            Messages.showErrorDialog(project, "无法获取输入面板，请尝试重新打开工具窗口", "错误")
            return
        }

        val openFiles = FileEditorManager.getInstance(project).openFiles
            .filter { it.isValid && !it.isDirectory }
        if (openFiles.isEmpty()) {
            Messages.showInfoMessage(project, "当前没有打开的编辑器选项卡", "提示")
            return
        }

        for (virtualFile in openFiles) {
            val relativePath = getRelativePath(project, virtualFile)
            val navigate = { ReferenceChip.navigateToFile(project, virtualFile) }
            inputPanel.addReference(ReferenceChip("file", virtualFile.name, relativePath, navigate))
        }
    }

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabled = e.project != null
    }
}
