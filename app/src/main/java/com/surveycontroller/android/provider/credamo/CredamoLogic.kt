package com.surveycontroller.android.provider.credamo

import com.surveycontroller.android.core.model.DisplayCondition
import com.surveycontroller.android.core.model.DisplayTarget
import com.surveycontroller.android.core.model.JumpRule
import com.surveycontroller.android.core.model.SurveyQuestionMeta
import com.surveycontroller.android.provider.integerField
import org.json.JSONArray
import org.json.JSONObject

internal object CredamoLogic {
    private fun present(value: Any?): Boolean = when (value) {
        null, JSONObject.NULL, "" -> false
        is Boolean -> value
        is Number -> value.toDouble() != 0.0
        is JSONArray -> value.length() > 0
        is JSONObject -> value.length() > 0
        else -> true
    }

    private fun option(raw: JSONObject, rule: JSONObject): Int? {
        val locator = (rule.opt("choiceLocator") as? String)?.takeIf { it.isNotEmpty() } ?: return null
        val options = raw.optJSONArray("choices") ?: return null
        return (0 until options.length()).firstOrNull { options.optJSONObject(it)?.optString("choiceNo") == locator }
    }

    private fun jump(raw: JSONObject, rule: JSONObject, byId: Map<String, Int>, end: Int): JumpRule? {
        if (present(rule.opt("locator")) || present(rule.opt("skipEndUrl"))) return null
        if (!rule.isNull("questionId") && rule.optString("questionId") != raw.optString("questionId")) return null
        val destination = rule.optString("skipToDestination")
        val terminates = destination == "ENDOFSURVEY" || destination == "ENDOFERROR"
        val target = if (terminates) end else byId[destination] ?: return null
        val result = JumpRule(-1, target, terminates = terminates, rejectsSurvey = destination == "ENDOFERROR")
        val type = raw.optInt("questionType")
        val op = rule.integerField("condition") ?: return null
        return when {
            (type == 2 && op in 1L..2L) || (type == 11 && raw.optInt("appType") != 0 && op in 5L..6L) ->
                result.copy(
                    optionIndex = option(raw, rule) ?: return null,
                    conditionMode = if (op == 1L || op == 5L) "selected" else "not_selected",
                )
            type == 2 && op == 3L -> result
            type == 1 && op in 5L..6L -> result.copy(
                conditionMode = if (op == 5L) "text_equals" else "text_not_equals",
                conditionValue = rule.opt("inputValue") as? String ?: return null,
            )
            else -> null
        }
    }

    fun attach(metas: List<SurveyQuestionMeta>, raw: Map<Int, JSONObject>): List<SurveyQuestionMeta> {
        val byId = metas.associate { it.providerQuestionId to it.num }
        require(byId.size == metas.size) { "见数问卷返回了重复的题目 ID" }
        val end = (raw.keys.maxOrNull() ?: 0) + 1
        val incomplete = mutableSetOf<Int>()
        val jumps = mutableMapOf<Int, List<JumpRule>>()
        val displays = mutableMapOf<Int, DisplayCondition>()
        val targets = mutableMapOf<Int, MutableList<DisplayTarget>>()
        for ((num, item) in raw) {
            if (present(item.opt("skipLogic"))) {
                val rules = item.optJSONArray("skipLogic")
                val count = rules?.length() ?: 0
                val parsed = (0 until count).mapNotNull { i ->
                    rules?.optJSONObject(i)?.let { jump(item, it, byId, end) }
                }
                jumps[num] = parsed
                if (count == 0 || parsed.size != count) incomplete.add(num)
            }
            if (!present(item.opt("displayLogic"))) continue
            val rule = item.optJSONArray("displayLogic")?.takeIf { it.length() == 1 }?.optJSONObject(0)
            val source = rule?.let { byId[it.optString("sourceQuestionId")] }
            val sourceRaw = raw[source]
            val op = rule?.let { it.integerField("operator") }
            val choice = if (sourceRaw != null && rule != null) option(sourceRaw, rule) else null
            if (rule == null || source == null || sourceRaw?.optInt("questionType") != 2 || choice == null ||
                (op != 1L && op != 2L) || rule.integerField("logicType") != 1L ||
                present(rule.opt("questionIsInLoop")) || present(rule.opt("leftOperand")) || present(rule.opt("rightOperand"))
            ) {
                incomplete.add(num)
                continue
            }
            val mode = if (op == 1L) "selected" else "not_selected"
            displays[num] = DisplayCondition(source, mode, listOf(choice), source > num)
            targets.getOrPut(source) { mutableListOf() }.add(DisplayTarget(num, mode, listOf(choice), source > num))
        }
        return metas.map { q ->
            val num = q.num
            val hasDisplay = present(raw[num]?.opt("displayLogic"))
            if (num !in jumps && !hasDisplay && num !in targets) q else q.copy(
                hasJump = num in jumps,
                jumpRules = jumps[num].orEmpty(),
                hasDisplayCondition = hasDisplay,
                displayConditions = listOfNotNull(displays[num]),
                hasDependentDisplayLogic = num in targets,
                controlsDisplayTargets = targets[num].orEmpty(),
                logicParseStatus = if (num in incomplete) "incomplete" else "complete",
            )
        }
    }
}
