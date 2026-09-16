package com.tpw.webchathelp.toolwindow;

import com.intellij.icons.AllIcons
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.Font
import javax.swing.BorderFactory
import javax.swing.JSeparator

abstract class CardPanel(title: String) : JBPanel<JBPanel<*>>(BorderLayout()) {

    private lateinit var contentPanel: JBPanel<JBPanel<*>>

    init {
        background = UIUtil.getPanelBackground()
        isOpaque = true

        val lineBorder = JBUI.Borders.customLine(UIUtil.getPanelBackground().darker(), 1)
        val emptyBorder = JBUI.Borders.empty(8, 10)
        border = BorderFactory.createCompoundBorder(
            BorderFactory.createCompoundBorder(lineBorder, JBUI.Borders.empty(2)),
            emptyBorder
        )

        val titlePanel = JBPanel<JBPanel<*>>(BorderLayout())
        titlePanel.isOpaque = false

        val titleLeftPanel = JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.LEFT, 0, 0))
        titleLeftPanel.isOpaque = false
        titleLeftPanel.add(JBLabel(AllIcons.General.ContextHelp).apply {
            border = JBUI.Borders.emptyRight(6)
        })
        titleLeftPanel.add(JBLabel(title).apply {
            font = font.deriveFont(Font.BOLD, 14f)
            foreground = UIUtil.getLabelForeground()
        })
        titlePanel.add(titleLeftPanel, BorderLayout.WEST)

        val separator = JSeparator().apply {
            foreground = UIUtil.getPanelBackground().darker()
        }
        titlePanel.add(separator, BorderLayout.SOUTH)

        add(titlePanel, BorderLayout.NORTH)

        contentPanel = JBPanel<JBPanel<*>>(BorderLayout()).apply {
            isOpaque = false
            border = JBUI.Borders.emptyTop(6)
        }
        add(contentPanel, BorderLayout.CENTER)
    }

    fun initialize() {
        initContent(contentPanel)
    }

    protected abstract fun initContent(contentPanel: JBPanel<JBPanel<*>>)
}
