package com.tpw.webchathelp.toolwindow

import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBPanel
import com.intellij.ui.content.ContentFactory
import com.intellij.util.ui.JBUI
import com.tpw.webchathelp.services.DocumentGeneratorService
import javax.swing.Box
import javax.swing.BoxLayout


class WebChatHelpToolWindowFactory : ToolWindowFactory {

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val toolWindowContent = ToolWindowContent(project)
        val content = ContentFactory.getInstance().createContent(toolWindowContent, "", false)
        toolWindow.contentManager.addContent(content)

        // 注入面板到服务
        val service = DocumentGeneratorService.getInstance(project)
        service.setPanels(toolWindowContent.inputPanel, toolWindowContent.generatePanel)

    }

    private class ToolWindowContent(project: Project) : JBPanel<JBPanel<*>>() {

        val inputPanel: InputPanel
        val generatePanel: GeneratePanel
        val commandPanel: CommandPanel
        val settingsPanel: SettingsPanel

        init {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = JBUI.Borders.empty(12, 10, 12, 10)

            inputPanel = InputPanel(project).also { it.initialize() }
            add(inputPanel)
            add(Box.createVerticalStrut(12))

            generatePanel = GeneratePanel(project).also { it.initialize() }
            add(generatePanel)
            add(Box.createVerticalStrut(12))

            commandPanel = CommandPanel(project).also { it.initialize() }
            add(commandPanel)
            add(Box.createVerticalStrut(12))

            settingsPanel = SettingsPanel(project).also { it.initialize() }
            add(settingsPanel)
        }
    }

}
