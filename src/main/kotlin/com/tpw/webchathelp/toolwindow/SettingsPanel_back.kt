//package com.tpw.webchathelp.toolwindow
//
//import com.intellij.icons.AllIcons
//import com.intellij.openapi.project.Project
//import com.intellij.ui.components.*
//import com.intellij.util.ui.JBUI
//import com.intellij.util.ui.UIUtil
//import com.tpw.webchathelp.services.SettingsState
//import java.awt.*
//import javax.swing.*
//
//class SettingsPanel(val project: Project) : CardPanel("设置区") {
//
//    private var expanded = false
//    private val toggleButton = JButton("展开", AllIcons.General.ArrowDown).apply {
//        putClientProperty("JButton.buttonType", "toolbar")
//        isOpaque = false
//        horizontalAlignment = SwingConstants.LEFT
//        font = font.deriveFont(Font.BOLD, 13f)
//    }
//    private val contentPanel = JBPanel<JBPanel<*>>(GridBagLayout()).apply {
//        isOpaque = false
//        border = JBUI.Borders.empty(8, 0, 0, 0)
//    }
//
//    override fun initContent(contentPanelParent: JBPanel<JBPanel<*>>) {
//        contentPanelParent.removeAll()
//        contentPanelParent.layout = BorderLayout()
//
//        val headerPanel = JBPanel<JBPanel<*>>(BorderLayout())
//        headerPanel.isOpaque = false
//        headerPanel.add(toggleButton, BorderLayout.WEST)
//        contentPanelParent.add(headerPanel, BorderLayout.NORTH)
//
//        buildSettingsContent()
//        contentPanelParent.add(contentPanel, BorderLayout.CENTER)
//
//        contentPanel.isVisible = false
//        toggleButton.text = "展开"
//        toggleButton.icon = AllIcons.General.ArrowRight
//
//        toggleButton.addActionListener {
//            expanded = !expanded
//            contentPanel.isVisible = expanded
//            toggleButton.text = if (expanded) "收起" else "展开"
//            toggleButton.icon = if (expanded) AllIcons.General.ArrowDown else AllIcons.General.ArrowRight
//        }
//
//        val settingsState = SettingsState.getInstance(project)
//        //todo
//
//    }
//
//    private fun buildSettingsContent() {
//        val c = GridBagConstraints().apply {
//            fill = GridBagConstraints.HORIZONTAL
//            insets = JBUI.insets(4, 8)
//            weightx = 0.0
//        }
//
//        var row = 0
//        c.gridx = 0; c.gridy = row; c.weightx = 0.0; c.gridwidth = 1
//        contentPanel.add(JBLabel("生成路径:"), c)
//        c.gridx = 1; c.weightx = 1.0; c.gridwidth = 2
//        contentPanel.add(JBTextField().apply { columns = 20 }, c)
//        c.gridx = 3; c.weightx = 0.0; c.gridwidth = 1
//        contentPanel.add(JButton("...").apply {
//            putClientProperty("JButton.buttonType", "toolbar")
//        }, c)
//        row++
//
//        c.gridx = 0; c.gridy = row; c.weightx = 0.0; c.gridwidth = 1
//        contentPanel.add(JBLabel("执行前二次确认:"), c)
//        c.gridx = 1; c.weightx = 1.0; c.gridwidth = 3
//        contentPanel.add(JBCheckBox().apply { isOpaque = false }, c)
//        row++
//
//
//        c.gridx = 0; c.gridy = row; c.weightx = 0.0; c.gridwidth = 1
//        c.anchor = GridBagConstraints.NORTH
//        contentPanel.add(JBLabel("提示词覆盖:"), c)
//        c.gridx = 1; c.weightx = 1.0; c.gridwidth = 3; c.weighty = 0.5
//        val promptTextArea = JBTextArea(4, 30).apply {
//            lineWrap = true
//            wrapStyleWord = true
//            emptyText.text = "使用内置默认提示词"
//            font = font.deriveFont(12f)
//        }
//        val scrollPane = JScrollPane(promptTextArea).apply {
//            border = BorderFactory.createCompoundBorder(
//                JBUI.Borders.customLine(UIUtil.getPanelBackground().darker(), 1),
//                JBUI.Borders.empty(2)
//            )
//        }
//        contentPanel.add(scrollPane, c)
//        c.anchor = GridBagConstraints.CENTER
//    }
//}
