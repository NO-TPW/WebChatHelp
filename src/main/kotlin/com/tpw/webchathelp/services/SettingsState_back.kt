//package com.tpw.webchathelp.services
//
//import com.intellij.openapi.components.PersistentStateComponent
//import com.intellij.openapi.components.State
//import com.intellij.openapi.components.Storage
//import com.intellij.openapi.components.Service
//import com.intellij.openapi.components.service
//import com.intellij.openapi.project.Project
//import com.intellij.openapi.vfs.VirtualFile
//import com.intellij.util.xmlb.XmlSerializerUtil
//
//@State(
//    name = "WebChatHelpSettings",
//    storages = [Storage("webChatHelpSettings.xml")]
//)
//@Service(Service.Level.PROJECT)
//class SettingsState : PersistentStateComponent<SettingsState> {
//
//    //对话文件生成路径 默认项目根路径
//    var generatePath: String = ""
//
//    //指定排除路径 不参与对话文件生成
//    var excludedPath: Set<String> = mutableSetOf(".gradle", ".idea", "build")
//
//    //自动按.gitignore扫描匹配路径 并添加到 指定排除路径
//    var addGitignoreToExcludedPath: Boolean = true
//
//    //命令执行前需二次确认
//    var confirmBeforeExec: Boolean = true
//
//    //默认提示词路径
//    var promptTemplatePath: String = "prompt/base_prompt.txt"
//
//    // 用户指定的提示词覆盖文件路径（相对或绝对）
//    var promptOverridePath: String = ""
//
//
//    override fun getState(): SettingsState_back = this
//    override fun loadState(state: SettingsState_back) {
//        XmlSerializerUtil.copyBean(state, this)
//    }
//
//    companion object {
//        fun getInstance(project: Project): SettingsState_back {
//            return project.service()
//        }
//    }
//}
