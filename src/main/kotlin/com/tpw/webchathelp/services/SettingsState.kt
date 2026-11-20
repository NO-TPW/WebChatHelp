package com.tpw.webchathelp.services

import com.intellij.openapi.components.*
import com.intellij.openapi.project.Project
import com.intellij.util.xmlb.XmlSerializerUtil

@State(name = "WebChatHelpSettings", storages = [Storage("webChatHelpSettings.xml")])
@Service(Service.Level.PROJECT)
class SettingsState : PersistentStateComponent<SettingsState> {

    var generatePath: String = ""                     // 相对路径，空=项目根
    var confirmBeforeExec: Boolean = true
    var promptOverridePath: String = ""               // 提示词覆盖文件路径
    var addGitignoreToExcludedPath: Boolean = true    // 是否启用自动 .gitignore
    var limitPath: String = ""                        // 限定路径（相对路径，空=不限定）
    var manualExcludedPaths: MutableSet<String> = mutableSetOf() // 用户手动添加的排除路径

    override fun getState(): SettingsState = this
    override fun loadState(state: SettingsState) {
        XmlSerializerUtil.copyBean(state, this)
    }

    companion object {
        fun getInstance(project: Project): SettingsState = project.service()
    }
}
