package com.surveycontroller.android.provider

import com.surveycontroller.android.core.model.AnswerAction
import com.surveycontroller.android.core.psychometrics.PsychoMath
import com.surveycontroller.android.core.questions.HttpLogicPlanner
import com.surveycontroller.android.data.ConfigCodec
import com.surveycontroller.android.data.SurveyConfigDraft
import com.surveycontroller.android.provider.credamo.CredamoApi
import com.surveycontroller.android.provider.tencent.TencentApi
import com.surveycontroller.android.provider.tencent.TencentLogic
import com.surveycontroller.android.provider.tencent.TencentUnavailableException
import com.surveycontroller.android.provider.wjx.WjxHtmlParser
import com.surveycontroller.android.provider.wjx.WjxPageStateException
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderStateTest {
    @Test
    fun serverCountdownAcrossMidnight() {
        val html = """
            <script type="text/javascript">
            var isRunning = 0;
            var nowTime = "2026-12-31 23:59:50";
            </script><div id="divstarttime" left="15"></div>
        """.trimIndent()
        fun message(page: String) = assertThrows(WjxPageStateException::class.java) {
            WjxHtmlParser.assertAnswerable(page)
        }.message.orEmpty()
        assertTrue(message(html).contains("2027-01-01 00:00:05（北京时间）"))
        assertTrue(message(html.replace("15", "0")).contains("已停止"))
        for (invalid in listOf(
            "<div id='divstarttime' left='1'></div>",
            "<div id='divstarttime' left='-1'></div>",
            html + "<div id='divstarttime' left='0'></div>",
            html + "<script>var isRunning = 1;</script>",
            html.replace("12-31", "02-31"),
        )) {
            assertFalse(message(invalid).contains("预计开放"))
        }
        WjxHtmlParser.assertAnswerable("""
            <script src="unused">var isRunning = 0;</script>
            <script type="application/json">var isRunning = 0;</script>
            <div id="divQuestion"><div type="1" topic="1">问卷已停止，问卷已暂停，开放时间</div></div>
        """)
    }

    @Test
    fun weixinFlagSurvivesConfigurationWithoutChangingUserAgentSettings() {
        val question = "<div id='divQuestion'><div type='1' topic='1'><input type='text'></div></div>"
        for (flag in listOf(0, 1)) {
            val html = "<script>var allowWeiXin = $flag;</script>$question"
            val def = WjxHtmlParser.parseDefinition(html, "https://www.wjx.cn/vm/example.aspx")
            val draft = SurveyConfigDraft.fromDefinition(def)
            val loaded = ConfigCodec.deserialize(ConfigCodec.serialize(draft))
            assertEquals(flag == 1, loaded.definition.allowWeixin)
            assertEquals(draft.params.randomUserAgentRatios, loaded.params.randomUserAgentRatios)
        }
    }

    @Test
    fun typedPlatformStatus() {
        fun payload(data: String) = JSONObject().put("code", "OK").put("data", JSONObject(data))
        assertThrows(TencentUnavailableException::class.java) {
            TencentApi.ensureOk(payload("""{"status":3}"""), "meta")
        }
        val notOpen = assertThrows(TencentUnavailableException::class.java) {
            TencentApi.ensureOk(payload("""{"code":20001}"""), "questions", JSONObject().put("started_on", 1))
        }
        assertTrue(notOpen.message.orEmpty().contains("1970-01-01 08:00:01"))
        TencentApi.ensureOk(payload("""{"status":"3"}"""), "meta")
        assertTrue(CredamoApi.isPaused(JSONObject().put("surveyStatus", 1)))
        assertFalse(CredamoApi.isPaused(JSONObject().put("surveyStatus", true)))
        assertEquals("新标题", CredamoApi.surveyTitle(JSONObject("""{"surveyName":"新标题","title":"旧标题"}""")))
    }

    @Test
    fun tencentMultiOptionModelAndEnd() = runBlocking {
        val raw = JSONArray("""[{"id":"q-1","page_id":"p-1","title":"入口","type":"checkbox","options":[{"id":"o-1","text":"选项1"},{"id":"o-2","text":"选项2"},{"id":"o-3","text":"选项3"}]},{"id":"q-2","page_id":"p-1","type":"text","title":"内容"}]""")
        val rule = """{"version":"3.0","model":[{"type":"ConditionStatement","condition":[{"condition":{"action":"selectOn","subjects":["q-1::o-3","q-1::o-1","q-1::o-3"]}}],"expects":[{"action":"ShowAction","objects":["q-2"]}]}]}"""
        val metas = TencentApi.standardize(raw)
        val show = TencentLogic.attach(metas, raw, JSONObject(rule))
        assertEquals(listOf(2, 0), show[1].displayConditions.single().conditionOptionIndices)
        assertEquals(2, show[0].controlsDisplayTargets.single().targetQuestionNum)
        for (selection in 0..2) {
            val plan = HttpLogicPlanner.build(show) { AnswerAction(it.num, selectedIndices = listOf(selection)) }
            assertEquals(if (selection == 1) listOf(2) else emptyList(), plan.skippedQuestionNums)
        }
        val branch = TencentLogic.attach(metas, raw, """{"version":"3.0","model":[{"type":"ConditionStatement","condition":[{"condition":{"action":"selectOn","subjects":["q-1::o-3","q-1::o-1","q-1::o-3"]}}],"expects":[{"action":"BranchToAction","from":"q-1","to":"END"}]}]}""")
        assertEquals(2, branch[0].jumpRules.size)
        val end = HttpLogicPlanner.build(branch) { AnswerAction(it.num, selectedIndices = listOf(2)) }
        assertTrue(end.terminatedEarly)
        assertEquals(listOf(2), end.skippedQuestionNums)
        assertThrows(IllegalStateException::class.java) { TencentLogic.attach(metas, raw, rule.replace("o-1", "missing")) }
        assertThrows(IllegalArgumentException::class.java) { TencentLogic.attach(metas, raw, rule.replace("3.0", "4.0")) }
        Unit
    }

    @Test
    fun conditionalEndBeatsUnconditionalRejection() = runBlocking {
        val raw = listOf(
            JSONObject("""
                {"questionType":2,"questionId":"a","choices":[{"choiceNo":7},{"choiceNo":8}],
                 "skipLogic":[{"condition":3,"skipToDestination":"ENDOFERROR"},
                              {"condition":1,"choiceLocator":"8","skipToDestination":"ENDOFSURVEY"}]}
            """),
            JSONObject("""{"questionType":1,"questionId":"b"}"""),
        )
        val questions = CredamoApi.standardize(raw).first
        val end = HttpLogicPlanner.build(questions) { AnswerAction(it.num, selectedIndices = listOf(1)) }
        assertTrue(end.terminatedEarly)
        val rejected = runCatching {
            HttpLogicPlanner.build(questions) { AnswerAction(it.num, selectedIndices = listOf(0)) }
        }.exceptionOrNull()
        assertTrue(rejected?.message.orEmpty().contains("拒收"))
    }

    @Test
    fun credamoRoundTripRejectionAndDefaults() = runBlocking {
        val array = JSONArray("""[{"questionId":"a","questionType":2,"qstNo":"Q3","choices":[{"choiceNo":11,"display":"是"},{"choiceNo":12,"display":"否"}],"skipLogic":[{"condition":2,"choiceLocator":"11","skipToDestination":"c"}]},{"questionId":"b","questionType":1,"qstNo":"Q1","setting":{"isForceResponse":true},"displayLogic":[{"sourceQuestionId":"a","choiceLocator":"11","operator":1,"logicType":1}],"skipLogic":[{"condition":5,"inputValue":"取消","skipToDestination":"ENDOFERROR"}]},{"questionId":"c","questionType":1,"qstNo":"Q2"}]""")
        val raw = (0 until array.length()).map { array.getJSONObject(it) }
        val parsed = CredamoApi.standardize(raw).first
        val draft = SurveyConfigDraft.fromDefinition(
            SurveyDefinition(SurveyProviderType.CREDAMO, "https://example.invalid", "标题", parsed),
        )
        assertEquals(0.75, draft.params.psychoTargetAlpha, 0.0)
        assertEquals(0.75, PsychoMath.normalizeTargetAlpha(Double.NaN), 0.0)
        val saved = ConfigCodec.serialize(draft.copy(params = draft.params.copy(psychoTargetAlpha = 0.85)))
        val restored = ConfigCodec.deserialize(saved)
        assertEquals(0.85, restored.params.psychoTargetAlpha, 0.0)
        val questions = restored.definition.questions
        assertEquals(listOf(1, 2, 3), questions.map { it.num })
        assertTrue(questions[1].required)
        assertEquals(1, questions[1].displayNum)
        assertEquals("not_selected", questions.first().jumpRules.single().conditionMode)
        val plan = HttpLogicPlanner.build(questions) { AnswerAction(it.num, selectedIndices = listOf(1)) }
        assertEquals(listOf(2), plan.skippedQuestionNums)
        val rejected = runCatching {
            HttpLogicPlanner.build(questions) { AnswerAction(it.num, selectedIndices = listOf(0), textValues = listOf(" 取消 ")) }
        }.exceptionOrNull()
        assertTrue(rejected?.message.orEmpty().contains("拒收"))
        assertThrows(IllegalArgumentException::class.java) { CredamoApi.standardize(listOf(raw[0], raw[0])) }
        raw.first().getJSONArray("skipLogic").getJSONObject(0).put("choiceLocator", "77")
        assertTrue(HttpLogicPlanner.fallbackReason(CredamoApi.standardize(raw).first).isNotEmpty())
    }
}
