package com.tpw.webchathelp.toolwindow

import com.intellij.icons.AllIcons
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.tpw.webchathelp.models.Action
import com.tpw.webchathelp.services.ActionExecutorService
import com.tpw.webchathelp.services.DocumentGeneratorService
import com.tpw.webchathelp.services.JsonActionParserService
import com.tpw.webchathelp.services.SettingsState
import com.tpw.webchathelp.utils.showNotify
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.datatransfer.StringSelection
import javax.swing.BorderFactory
import javax.swing.JButton
import javax.swing.JScrollPane


class CommandPanel(val project: Project) : CardPanel("命令执行区") {

    private val commandTextArea = JBTextArea(6, 40).apply {
        lineWrap = true
        wrapStyleWord = true
        emptyText.text = "粘贴 AI 提供的 JSON 代码块"
        font = font.deriveFont(13f)
        margin = JBUI.insets(4)
    }

    private val executor = ActionExecutorService.getInstance(project)

    private val generator = DocumentGeneratorService.getInstance(project)

    private val executeButton = JButton("执行", AllIcons.Actions.Execute).apply {
        putClientProperty("JButton.buttonType", "action")
    }
    private val clearButton = JButton("清除", AllIcons.Actions.GC).apply {
        putClientProperty("JButton.buttonType", "toolbar")
    }
    private var isExecuting = false

    override fun initContent(contentPanel: JBPanel<JBPanel<*>>) {
        val wrapper = JBPanel<JBPanel<*>>(BorderLayout())
        wrapper.isOpaque = false

        val scrollPane = JScrollPane(commandTextArea).apply {
            border = BorderFactory.createCompoundBorder(
                JBUI.Borders.customLine(UIUtil.getPanelBackground().darker(), 1),
                JBUI.Borders.empty(2)
            )
            viewport.isOpaque = false
        }
        wrapper.add(scrollPane, BorderLayout.CENTER)

        val buttonPanel = JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.RIGHT, 6, 4))
        buttonPanel.isOpaque = false
        buttonPanel.add(clearButton)
        buttonPanel.add(executeButton)
        wrapper.add(buttonPanel, BorderLayout.SOUTH)

        contentPanel.add(wrapper, BorderLayout.CENTER)

        executeButton.addActionListener {
            if (isExecuting) {
                // 中止
                executor.cancel()
                setExecuting(false)
                return@addActionListener
            }
            val input = commandTextArea.text
            if (input.isBlank()) {
                showNotify(project, "请输入 AI 提供的 JSON 代码块", 3000, AllIcons.General.Warning)
                return@addActionListener
            }
            // 使用解析器解析
            val parserResult = JsonActionParserService.getInstance(project).parseAndValidate(input)
            val actions = mutableListOf<Action>()
            when (parserResult) {
                is JsonActionParserService.ParseResult.Success -> {
                    actions.addAll(parserResult.actions)
                }

                is JsonActionParserService.ParseResult.Error -> {
                    Messages.showErrorDialog(parserResult.message, "解析失败")
                    return@addActionListener
                }
            }

            // ---------- 二次确认 ----------

            val confirmMessage = buildString {
                appendLine("即将执行 ${actions.size} 个操作：")
                actions.take(5).forEachIndexed { index, action ->
                    appendLine("  ${index + 1}. ${action.summary}")
                }
                if (actions.size > 5) {
                    appendLine("  ... 共 ${actions.size} 个")
                }
                appendLine("\n确定要继续吗？")
            }
            if (SettingsState.getInstance(project).confirmBeforeExec) {
                val choice = Messages.showYesNoDialog(
                    project,
                    confirmMessage,
                    "确认执行",
                    Messages.getQuestionIcon()
                )
                if (choice != Messages.YES) {
                    return@addActionListener
                }
            }
            // 否则直接执行

            // ---------- 确认通过 ----------
            setExecuting(true)

            // 执行
            executor.executeActions(
                actions = actions,
                onProgress = {},
                onComplete = { results ->  //中止了也会调用，所以只要处理这里就行
                    setExecuting(false)
                    // 生成执行结果块，并更新到文档
                    val resultContent = generator.buildExecutionResultBlock(results)
                    generator.updateExecutionResult(resultContent)
                    // 执行成功后自动复制执行结果到剪贴板
                    CopyPasteManager.getInstance().setContents(StringSelection(resultContent))
                    showNotify(project, "执行完成，结果已复制到剪贴板", 2000, AllIcons.General.Information)
                }
            )
        }

        clearButton.addActionListener {
            commandTextArea.text = ""
            generator.updateExecutionResult("")
        }
    }

    private fun setExecuting(executing: Boolean) {
        isExecuting = executing
        executeButton.text = if (executing) "中止" else "执行"
        executeButton.icon = if (executing) AllIcons.Actions.Suspend else AllIcons.Actions.Execute
    }

    fun getCommandInput(): String = commandTextArea.text
}
