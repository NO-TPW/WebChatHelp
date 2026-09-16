package com.tpw.webchathelp.models

import com.google.gson.annotations.SerializedName

/**
 * 动作类型枚举
 */
enum class ActionType {
    @SerializedName("find") FIND,
    @SerializedName("read") READ,
    @SerializedName("create") CREATE,
    @SerializedName("update") UPDATE,
    @SerializedName("del") DEL,
    @SerializedName("cmd") CMD;

    companion object {
        fun fromString(value: String): ActionType? {
            return entries.find { it.name.equals(value, ignoreCase = true) }
        }
    }
}

/**
 * 动作数据类，完全匹配设计文档
 */
data class Action(
    val action: ActionType,
    val summary: String,
    val path: String? = null,          // find/read/create/update/del 必填
    val pattern: String? = null,       // find 时必填
    val startLine: Int? = null,        // update 时必填
    val endLine: Int? = null,          // update 时必填
    val content: String? = null,       // create/update 时必填
    val cmd: String? = null            // cmd 时必填
) {
    fun validate(): ValidationResult {
        return when (action) {
            ActionType.FIND -> {
                if (path.isNullOrBlank()) ValidationResult.error("find 动作缺少必填字段: path")
                else if (pattern.isNullOrBlank()) ValidationResult.error("find 动作缺少必填字段: pattern")
                else ValidationResult.success()
            }
            ActionType.READ -> {
                if (path.isNullOrBlank()) ValidationResult.error("read 动作缺少必填字段: path")
                else ValidationResult.success()
            }
            ActionType.CREATE -> {
                if (path.isNullOrBlank()) ValidationResult.error("create 动作缺少必填字段: path")
                else if (content == null) ValidationResult.error("create 动作缺少必填字段: content")
                else ValidationResult.success()
            }
            ActionType.UPDATE -> {
                if (path.isNullOrBlank()) ValidationResult.error("update 动作缺少必填字段: path")
                else if (startLine == null || startLine < 1) ValidationResult.error("update 动作缺少或无效字段: startLine (必须 >= 1)")
                else if (endLine == null || endLine < startLine) ValidationResult.error("update 动作缺少或无效字段: endLine (必须 >= startLine)")
                else if (content == null) ValidationResult.error("update 动作缺少必填字段: content")
                else ValidationResult.success()
            }
            ActionType.DEL -> {
                if (path.isNullOrBlank()) ValidationResult.error("del 动作缺少必填字段: path")
                else ValidationResult.success()
            }
            ActionType.CMD -> {
                if (cmd.isNullOrBlank()) ValidationResult.error("cmd 动作缺少必填字段: cmd")
                else ValidationResult.success()
            }
        }
    }
}

data class ActionResult(
    val action: ActionType,
    val summary: String,
    val success: Boolean,
    val message: String,
    val data: Any? = null         // 用于存储额外数据，如 find 返回文件列表
)

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String?
) {
    companion object {
        fun success() = ValidationResult(true, null)
        fun error(message: String) = ValidationResult(false, message)
    }
}
