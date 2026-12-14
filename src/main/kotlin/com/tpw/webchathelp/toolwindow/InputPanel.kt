package com.tpw.webchathelp.toolwindow

import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.tpw.webchathelp.services.DocumentGeneratorService
import java.awt.*
import java.awt.datatransfer.StringSelection
import java.awt.event.FocusAdapter
import java.awt.event.FocusEvent
import java.awt.event.KeyEvent
import javax.swing.BorderFactory
import javax.swing.JScrollPane
import javax.swing.JTextPane
import javax.swing.SwingUtilities
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.text.*

class InputPanel(project: Project) : CardPanel("输入区") {

    private val projectRef = project

    private val inputTextPane = object : JTextPane() {
        var placeholderText: String = "输入你的需求…"
            set(value) {
                field = value
                repaint()
            }

        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            if (text.isEmpty() && !isFocusOwner) {
                val g2 = g.create() as Graphics2D
                try {
                    g2.color = JBColor.GRAY
                    g2.font = font
                    val fm = g2.fontMetrics
                    val x = insets.left + 4
                    val y = fm.ascent + insets.top + 4
                    g2.drawString(placeholderText, x, y)
                } finally {
                    g2.dispose()
                }
            }
        }
    }.apply {
        font = font.deriveFont(13f)
        editorKit = StyledEditorKit()

        background = UIUtil.getTextFieldBackground()
        isOpaque = true
        margin = JBUI.insets(4)

        val paragraphAttributes = SimpleAttributeSet()
        StyleConstants.setLineSpacing(paragraphAttributes, 0.2f)
        setParagraphAttributes(paragraphAttributes, false)

        addFocusListener(object : FocusAdapter() {
            override fun focusGained(e: FocusEvent?) = repaint()
            override fun focusLost(e: FocusEvent?) = repaint()
        })
    }

    private val chipList = mutableListOf<ReferenceChip>()
    private val chipPositions = mutableMapOf<ReferenceChip, Int>()
    private var isUpdating = false
    private var chipStyleSeq = 0

    fun getReferenceChips(): List<ReferenceChip> = chipList.toList()
    fun getUserInput(): String {
        val doc = inputTextPane.styledDocument
        val sb = StringBuilder()
        var pos = 0
        while (pos < doc.length) {
            val element = doc.getCharacterElement(pos)
            val comp = StyleConstants.getComponent(element.attributes)
            if (comp is ReferenceChip) {
                sb.append(comp.toPlaceholder())
                pos = element.endOffset
            } else {
                sb.append(doc.getText(pos, 1))
                pos++
            }
        }
        return sb.toString()
    }

    override fun initContent(contentPanel: JBPanel<JBPanel<*>>) {

        val scrollPane = JScrollPane(inputTextPane).apply {
            border = BorderFactory.createCompoundBorder(
                JBUI.Borders.customLine(UIUtil.getPanelBackground().darker(), 1),
                JBUI.Borders.empty(2)
            )
            viewport.isOpaque = false
        }
        contentPanel.add(scrollPane, BorderLayout.CENTER)

        inputTextPane.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent) {
                if (!isUpdating) {
                    SwingUtilities.invokeLater { handleDocumentChanged(e) }
                }
            }

            override fun removeUpdate(e: DocumentEvent) {
                if (!isUpdating) {
                    SwingUtilities.invokeLater { handleDocumentChanged(e) }
                }
            }

            override fun changedUpdate(e: DocumentEvent) = updateChipSelection()
        })

        inputTextPane.addCaretListener { updateChipSelection() }

        // KeyboardFocusManager 全局键盘事件管理 添加 copy 和 cut 动作
        installCustomClipboardActions()
        // 上面的全局事件顺序问题，进入里面时 系统自带的cv已经执行了 所以 需要这个文本拦截器 以json格式记录上次删除的数据
        (inputTextPane.document as? AbstractDocument)?.documentFilter = documentFilter
    }

    fun addReference(chip: ReferenceChip) {
        val doc = inputTextPane.styledDocument
        val caretPos = inputTextPane.caretPosition
        isUpdating = true
        try {
            insertChip(doc, caretPos, chip)
            inputTextPane.caretPosition = caretPos + 1
        } finally {
            isUpdating = false
        }
        rebuildChipPositions()
        updateChipSelection()
        inputTextPane.requestFocusInWindow()
        DocumentGeneratorService.getInstance(projectRef).scheduleGenerate()
    }

    private fun updateChipSelection() {
        val start = inputTextPane.selectionStart
        val end = inputTextPane.selectionEnd
        chipPositions.forEach { (chip, pos) ->
            val isSelected = pos in start until end
            chip.setSelected(isSelected)
        }
    }

    /**
     * KeyboardFocusManager 全局键盘事件管理  添加 copy 和 cut 动作监听，使其支持 chip 占位符。
     * TransferHandler替换、InputMap/ActionMap拦截、 KeyListener监听 都无法触发调用，只能用全局拦截
     */
    private fun installCustomClipboardActions() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(object : KeyEventDispatcher {
            override fun dispatchKeyEvent(e: KeyEvent): Boolean {
                // 只处理按下事件，避免重复触发
                if (e.id == KeyEvent.KEY_PRESSED) {
                    // 检测 Ctrl+C 或 Cmd+C ||  Ctrl+X 或 Cmd+X
                    if ((e.isControlDown || e.isMetaDown) && (e.keyCode == KeyEvent.VK_C || e.keyCode == KeyEvent.VK_X)) {

                        // 获取当前焦点组件，判断是否是我们要监听的 JTextPane 或其子组件
                        val focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner

                        if (focusOwner != null && focusOwner == inputTextPane) {
                            if (e.keyCode == KeyEvent.VK_C) {
                                println(">>> 输入区 Ctrl/Cmd+C <<<")
                                copyChipsToClipboard()
                                return true
                            }
                            if (e.keyCode == KeyEvent.VK_X) {

                                // 默认剪切其实已经完成了
                                SwingUtilities.invokeLater {
                                    if (pendingClipboardContent != null) {
                                        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
                                        clipboard.setContents(StringSelection(pendingClipboardContent), null)
                                    }
                                }
                                //但还是不阻止
                                return false
                            }
                            return false
                        }
                    }
                }
                return false // 其他事件正常分发
            }
        })
    }

    private var pendingClipboardContent: String? = null

    private val documentFilter = object : DocumentFilter() {
        override fun remove(filterBypass: FilterBypass, offset: Int, length: Int) {
            // 在文档删除前构建剪切内容
            val content = buildClipboardStringFromRange(offset, length)
            super.remove(filterBypass, offset, length)   // 让默认删除继续
            SwingUtilities.invokeLater {
                if (content != null) {
                    val clipboard = Toolkit.getDefaultToolkit().systemClipboard
                    clipboard.setContents(StringSelection(content), null)
                }
                pendingClipboardContent = null
            }
        }
    }

    private fun buildClipboardStringFromRange(start: Int, length: Int): String? {
        val doc = inputTextPane.styledDocument
        val end = start + length
        var hasChip = false
        var pos = start
        while (pos < end) {
            val element = doc.getCharacterElement(pos)
            if (StyleConstants.getComponent(element.attributes) is ReferenceChip) {
                hasChip = true
                break
            }
            pos = element.endOffset
        }
        if (!hasChip) return null   // 纯文本剪切，使用默认行为

        val sb = StringBuilder()
        pos = start
        while (pos < end) {
            val element = doc.getCharacterElement(pos)
            val comp = StyleConstants.getComponent(element.attributes)
            if (comp is ReferenceChip) {
                sb.append(comp.toPlaceholder())
                pos = element.endOffset
            } else {
                sb.append(doc.getText(pos, 1))
                pos++
            }
        }
        return sb.toString()
    }

    /**
     * 将选中的 chip 转换为占位符并复制到剪贴板。
     * @return true 表示已处理（包含 chip），false 表示未处理（纯文本）。
     */
    private fun copyChipsToClipboard(): Boolean {
        val pane = inputTextPane
        val doc = pane.styledDocument
        val start = pane.selectionStart
        val end = pane.selectionEnd

        // 无选区：检查光标是否位于 chip 上
        if (start == end) {
            val element = doc.getCharacterElement(start)
            val comp = StyleConstants.getComponent(element.attributes)
            if (comp is ReferenceChip) {
                val clipboard = Toolkit.getDefaultToolkit().systemClipboard
                clipboard.setContents(StringSelection(comp.toPlaceholder()), null)
                return true
            }
            return false
        }

        // 检查选区是否包含 chip
        var hasChip = false
        for (pos in start until end) {
            val element = doc.getCharacterElement(pos)
            if (StyleConstants.getComponent(element.attributes) != null) {
                hasChip = true
                break
            }
        }

        if (!hasChip) return false

        val sb = StringBuilder()
        var pos = start
        while (pos < end) {
            val element = doc.getCharacterElement(pos)
            val comp = StyleConstants.getComponent(element.attributes)
            if (comp is ReferenceChip) {
                sb.append(comp.toPlaceholder())
                pos = element.endOffset
            } else {
                sb.append(doc.getText(pos, 1))
                pos++
            }
        }
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        clipboard.setContents(StringSelection(sb.toString()), null)
        return true
    }


    private fun handleDocumentChanged(e: DocumentEvent) {

        val insertedText = if (e.type == DocumentEvent.EventType.INSERT) {
            try {
                inputTextPane.styledDocument.getText(e.offset, e.length)
            } catch (ex: Exception) {
                ""
            }
        } else ""

        if (insertedText.contains("[webchat-ref:")) {
            replacePlaceholdersInRange(e.offset, e.length)
        }

        rebuildChipPositions()
        updateChipSelection()

        // 触发防抖生成
        val service = DocumentGeneratorService.getInstance(projectRef)
        service.scheduleGenerate()
    }

    private fun replacePlaceholdersInRange(startOffset: Int, length: Int) {
        val doc = inputTextPane.styledDocument
        val text = try {
            doc.getText(startOffset, length)
        } catch (e: Exception) {
            return
        }

        val pattern = Regex("""\[webchat-ref:\{.*?}]""")
        val matches = pattern.findAll(text).toList()
        if (matches.isEmpty()) return

        isUpdating = true
        try {
            for (match in matches.reversed()) {
                val relativeStart = match.range.first
                val relativeEnd = match.range.last + 1
                val absStart = startOffset + relativeStart
                val absEnd = startOffset + relativeEnd
                val placeholderText = match.value
                val chip = ReferenceChip.fromPlaceholder(projectRef, placeholderText)
                if (chip != null) {
                    replaceWithChip(doc, absStart, absEnd, chip)
                }
            }
        } finally {
            isUpdating = false
        }
    }

    private fun replaceWithChip(doc: StyledDocument, start: Int, end: Int, chip: ReferenceChip) {
        doc.remove(start, end - start)
        insertChip(doc, start, chip)
    }

    private fun insertChip(doc: StyledDocument, offset: Int, chip: ReferenceChip) {
        val style = inputTextPane.addStyle("chip-${chipStyleSeq++}", null)
        StyleConstants.setComponent(style, chip)
        doc.insertString(offset, " ", style)
        applyChipHeight(chip)
    }

    private fun applyChipHeight(chip: ReferenceChip) {
        val fm = inputTextPane.getFontMetrics(inputTextPane.font)
        val topPadding = 4
        val bottomPadding = 2
        val chipHeight = fm.ascent + fm.descent + topPadding + bottomPadding
        chip.setChipHeight(chipHeight, topPadding, bottomPadding)
    }

    private fun rebuildChipPositions() {
        val doc = inputTextPane.styledDocument
        val newChipList = mutableListOf<ReferenceChip>()
        val newChipPositions = mutableMapOf<ReferenceChip, Int>()

        var pos = 0
        while (pos < doc.length) {
            val element = doc.getCharacterElement(pos)
            val comp = StyleConstants.getComponent(element.attributes)
            if (comp is ReferenceChip) {
                newChipList.add(comp)
                newChipPositions[comp] = pos
            }
            pos = element.endOffset
        }

        chipList.clear()
        chipList.addAll(newChipList)
        chipPositions.clear()
        chipPositions.putAll(newChipPositions)
    }
}


