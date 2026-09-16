package com.tpw.webchathelp.utils

import java.io.File

/**
 * 简单的 .gitignore 匹配器（不支持完整的 Git 模式，但覆盖常见用法）
 * 支持：
 * - 空行和 # 注释忽略
 * - 前导 / 表示相对于根目录
 * - 后缀 / 表示仅匹配目录
 * - * 匹配任意字符（不含路径分隔符）
 * - ** 匹配任意路径（含路径分隔符）
 * - ? 匹配单个字符（不含路径分隔符）
 * - ! 否定规则（最后一个匹配生效）
 *
 * 注意：
 * - 不处理嵌套 .gitignore（只读取根目录的一个文件）
 * - 不支持 [abc] 字符类
 * - 不支持转义
 */
class GitignoreMatcher(private val rootDir: File) {

    private data class Pattern(val regex: Regex, val isNegated: Boolean)

    private val patterns: List<Pattern> = loadPatterns()

    private fun loadPatterns(): List<Pattern> {
        val gitignoreFile = File(rootDir, ".gitignore")
        if (!gitignoreFile.exists()) return emptyList()

        return gitignoreFile.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { line ->
                val isNegated = line.startsWith("!")
                val patternStr = if (isNegated) line.drop(1) else line
                val regex = convertToRegex(patternStr)
                Pattern(regex, isNegated)
            }
    }

    private fun convertToRegex(pattern: String): Regex {
        var p = pattern
        val anchored = p.startsWith("/")
        if (anchored) p = p.drop(1)
        val dirOnly = p.endsWith("/")
        if (dirOnly) p = p.dropLast(1)

        // 转义正则特殊字符（除了 * 和 ?）
        var regexStr = p
            .replace(".", "\\.")
            .replace("+", "\\+")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .replace("[", "\\[")
            .replace("]", "\\]")
            .replace("{", "\\{")
            .replace("}", "\\}")

        // 处理 ** 和 *
        regexStr = regexStr
            .replace("**", ".*")     // ** 匹配任何字符（包括 /）
            .replace("*", "[^/]*")   // * 匹配非路径分隔符字符
            .replace("?", "[^/]")    // ? 匹配单个非路径分隔符字符

        // 前导锚点：如果是以 / 开头，则从根目录开始
        val fullPattern = if (anchored) "^$regexStr" else "(^|/)$regexStr"

        // 如果是目录模式，要求以 / 结尾
        val finalPattern = if (dirOnly) "$fullPattern(/|$)" else fullPattern
        return Regex(finalPattern)
    }

    /**
     * 判断给定相对路径（使用 / 分隔）是否应该被忽略
     */
    fun isIgnored(relativePath: String): Boolean {
        if (patterns.isEmpty()) return false

        var ignored = false
        for (pattern in patterns) {
            if (pattern.regex.matches(relativePath)) {
                ignored = !pattern.isNegated
            }
            // 注意：如果规则是 !，则设置 ignored = false（由于非否定模式先匹配，后否定则恢复）
            // 但根据 Git 规则，最后一个匹配的规则决定是否忽略
        }
        return ignored
    }
}
