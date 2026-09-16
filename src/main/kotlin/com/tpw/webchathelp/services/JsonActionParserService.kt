package com.tpw.webchathelp.services

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.tpw.webchathelp.models.Action
import com.tpw.webchathelp.models.ActionType

@Service(Service.Level.PROJECT)
class JsonActionParserService(private val project: Project) {

    private val gson = Gson()

    /**
     * 解析 AI 回复的 JSON 动作数组并校验
     * @param rawText AI 回复的 JSON 动作数组
     * @return 解析结果：成功返回 Action 列表，失败返回错误信息
     */
    fun parseAndValidate(rawText: String): ParseResult {
        try {

            // 1. 解析 JSON 为数组
            val jsonArray = parseJsonArray(rawText) ?: return ParseResult.Error("JSON 格式错误，必须是数组 [] 格式")

            // 2. 逐条解析并校验
            val actions = mutableListOf<Action>()
            val errors = mutableListOf<String>()
            for ((index, element) in jsonArray.withIndex()) {
                if (!element.isJsonObject) {
                    errors.add("第 ${index + 1} 个元素不是 JSON 对象")
                    continue
                }
                val jsonObj = element.asJsonObject
                val action = parseActionFromJson(jsonObj)
                if (action == null) {
                    errors.add("第 ${index + 1} 个元素解析失败，可能存在未知 action 类型或缺少必填字段")
                    continue
                }
                val validation = action.validate()
                if (validation.isValid) {
                    actions.add(action)
                } else {
                    errors.add("第 ${index + 1} 个动作校验失败: ${validation.errorMessage}")
                }
            }

            return if (errors.isEmpty()) {
                ParseResult.Success(actions)
            } else {
                ParseResult.Error(errors.joinToString("\n"))
            }

        } catch (e: JsonParseException) {
            return ParseResult.Error("JSON 解析错误: ${e.message}")
        } catch (e: Exception) {
            return ParseResult.Error("解析失败: ${e.message}")
        }
    }


    /**
     * 解析 JSON 字符串为 JsonArray
     */
    private fun parseJsonArray(json: String): JsonArray? {
        return try {
            JsonParser.parseString(json)?.asJsonArray
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 从 JsonObject 解析为 Action 对象
     */
    private fun parseActionFromJson(jsonObj: JsonObject): Action? {
        // 提取 action 字段
        val actionStr = jsonObj.get("action")?.asString ?: return null
        val actionType = ActionType.fromString(actionStr) ?: return null

        // 提取通用字段
        val summary = jsonObj.get("summary")?.asString ?: ""

        // 根据 action 类型提取特定字段
        return when (actionType) {
            ActionType.FIND -> {
                Action(
                    action = actionType,
                    summary = summary,
                    path = jsonObj.get("path")?.asString,
                    pattern = jsonObj.get("pattern")?.asString
                )
            }
            ActionType.READ -> {
                Action(
                    action = actionType,
                    summary = summary,
                    path = jsonObj.get("path")?.asString
                )
            }
            ActionType.CREATE -> {
                Action(
                    action = actionType,
                    summary = summary,
                    path = jsonObj.get("path")?.asString,
                    content = jsonObj.get("content")?.asString
                )
            }
            ActionType.UPDATE -> {
                Action(
                    action = actionType,
                    summary = summary,
                    path = jsonObj.get("path")?.asString,
                    startLine = jsonObj.get("startLine")?.asInt,
                    endLine = jsonObj.get("endLine")?.asInt,
                    content = jsonObj.get("content")?.asString
                )
            }
            ActionType.DEL -> {
                Action(
                    action = actionType,
                    summary = summary,
                    path = jsonObj.get("path")?.asString
                )
            }
            ActionType.CMD -> {
                Action(
                    action = actionType,
                    summary = summary,
                    cmd = jsonObj.get("cmd")?.asString
                )
            }
        }
    }

    // ---------- 解析结果密封类 ----------
    sealed class ParseResult {
        data class Success(val actions: List<Action>) : ParseResult()
        data class Error(val message: String) : ParseResult()
    }

    companion object {
        fun getInstance(project: Project): JsonActionParserService {
            return project.service()
        }
    }
}
