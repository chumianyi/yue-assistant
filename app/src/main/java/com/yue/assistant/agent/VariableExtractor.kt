package com.yue.assistant.agent

import com.yue.assistant.data.repository.MemoryRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 变量记忆：从对话中抽取用户偏好、习惯、忌口、作息、爱好等碎片化信息，
 * 自动归档到用户档案，用户可随时查看、修改、删除。
 */
@Singleton
class VariableExtractor @Inject constructor(private val memoryRepo: MemoryRepository) {

    /** 基于关键词规则的变量抽取（本地执行，无需网络） */
    suspend fun extractAndStore(agentId: String, text: String) {
        val patterns = listOf(
            Pair("忌口", Regex("(不吃|忌口|过敏|不能吃)([^，。！？\\s]{1,12})")),
            Pair("爱好", Regex("(喜欢|爱好|爱)([^，。！？\\s]{1,12})")),
            Pair("作息", Regex("(每天|通常|一般)([^，。！？\\s]{1,12})(起床|睡觉|睡|起)")),
            Pair("习惯", Regex("(我习惯|我一般|我经常)([^，。！？\\s]{1,15})")),
            Pair("城市", Regex("(我在|我住在|我在)([^，。！？\\s]{2,8})(市|城)")),
            Pair("职业", Regex("(我是|我做)([^，。！？\\s]{2,10})(工作|职业|程序员|老师|学生|医生|设计)")),
            Pair("生日", Regex("(生日| birthday )是?([^，。！？\\s]{4,12})")),
            Pair("宠物", Regex("(我养|我家有)([^，。！？\\s]{1,10})(猫|狗|宠物)"))
        )
        for ((category, regex) in patterns) {
            regex.find(text)?.let { match ->
                val value = match.groupValues.drop(1).joinToString("").trim()
                if (value.isNotBlank() && value.length <= 30) {
                    memoryRepo.setVariable(agentId, "${category}_${value.hashCode()}", value, category)
                }
            }
        }
    }

    /** 生成注入 Prompt 的变量描述 */
    suspend fun describeForPrompt(agentId: String): String {
        val vars = memoryRepo.variables(agentId)
        if (vars.isEmpty()) return ""
        return vars.groupBy { it.category }.map { (cat, list) ->
            "[$cat] " + list.joinToString("、") { it.value }
        }.joinToString("\n")
    }
}
