package com.surveycontroller.android.core

import com.surveycontroller.android.core.model.ExecutionState
import com.surveycontroller.android.core.model.SurveyQuestionMeta
import com.surveycontroller.android.core.questions.AiTextProvider
import com.surveycontroller.android.core.questions.AnswerContext
import com.surveycontroller.android.core.questions.ReverseFillAnswer
import com.surveycontroller.android.core.questions.ReverseFillResolver
import com.surveycontroller.android.core.questions.SurveyAnswerBuilder
import com.surveycontroller.android.data.ConfigCompiler
import com.surveycontroller.android.data.SurveyConfigDraft
import com.surveycontroller.android.provider.SurveyDefinition
import com.surveycontroller.android.provider.SurveyProviderType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ReverseFillAiTest {
    @Test
    fun onlyMissingAnswersAreSentToTheAIProvider() = runBlocking {
        val questions = (1..2).map { SurveyQuestionMeta(num = it, title = "地点$it", typeCode = "1", textInputs = 1) }
        val draft = SurveyConfigDraft.fromDefinition(
            SurveyDefinition(SurveyProviderType.WJX, "https://example.invalid", "测试", questions),
        )
        val config = ConfigCompiler.compile(draft.copy(questions = draft.questions.map { it.copy(useAiText = true) }))
        val reverse = object : ReverseFillResolver {
            override fun resolve(questionNum: Int, threadName: String) =
                if (questionNum == 1) ReverseFillAnswer("text", textValue = "甲") else null
        }
        val ai = object : AiTextProvider {
            override suspend fun generate(question: SurveyQuestionMeta, blankCount: Int, threadName: String) =
                error("不应重复请求")
            override suspend fun prefill(questions: List<Pair<SurveyQuestionMeta, Int>>, threadName: String): Map<Int, List<String>> {
                assertEquals(listOf(2), questions.map { it.first.num })
                return mapOf(2 to listOf("乙"))
            }
        }
        val context = AnswerContext(config, ExecutionState(config), reverseFill = reverse, aiText = ai)
        val plan = SurveyAnswerBuilder(context).buildPlan()
        assertEquals(listOf("甲", "乙"), plan.actions.flatMap { it.textValues })
    }
}
