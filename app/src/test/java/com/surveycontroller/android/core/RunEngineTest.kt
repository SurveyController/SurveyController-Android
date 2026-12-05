package com.surveycontroller.android.core

import com.surveycontroller.android.core.engine.RunEngine
import com.surveycontroller.android.core.engine.RunStatus
import com.surveycontroller.android.core.model.ExecutionConfig
import com.surveycontroller.android.core.network.SurveySubmitTransportError
import com.surveycontroller.android.core.questions.ReverseFillAnswer
import com.surveycontroller.android.core.reverse_fill.ReverseFillSample
import com.surveycontroller.android.core.reverse_fill.ReverseFillSpec
import com.surveycontroller.android.provider.SubmitResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

class RunEngineTest {
    @Test
    fun retries_proxy_failure_without_exceeding_target() = runBlocking {
        val attempts = AtomicInteger()
        val engine = RunEngine(submit = { _, _, _, _, _ ->
            if (attempts.incrementAndGet() == 1) throw SurveySubmitTransportError.ProxyTunnel("tunnel failed")
            SubmitResult.Success
        })

        engine.start(config(target = 2, workers = 4), this)
        val progress = withTimeout(5000) { engine.progress.first { it.status == RunStatus.FINISHED } }
        assertEquals(3, attempts.get())
        assertEquals(2, progress.success)
        assertEquals(1, progress.failureReasons["代理连接失败"])
    }

    @Test
    fun stop_waits_for_in_flight_result_and_ignores_duplicate_start() = runBlocking {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val engine = RunEngine(submit = { _, _, _, _, _ ->
            entered.complete(Unit)
            release.await()
            SubmitResult.Success
        })
        engine.start(config(target = 2, workers = 1), this)
        withTimeout(5000) { entered.await() }
        engine.start(config(target = 3, workers = 1), this)
        val stopping = async { engine.stop() }
        withTimeout(5000) { engine.progress.first { it.status == RunStatus.STOPPING } }
        release.complete(Unit)
        withTimeout(5000) { stopping.await() }

        val final = engine.progress.value
        assertEquals(RunStatus.IDLE, final.status)
        assertEquals(1, final.success)
        assertEquals(2, final.target)
    }

    @Test
    fun stops_at_five_consecutive_unknown_results() = runBlocking {
        val attempts = AtomicInteger()
        val engine = RunEngine(submit = { _, _, _, _, _ ->
            attempts.incrementAndGet()
            throw SurveySubmitTransportError.ResultUnknown("read timed out", IOException())
        })

        engine.start(config(target = 2, workers = 1), this)
        val progress = withTimeout(5000) { engine.progress.first { it.status == RunStatus.FAILED } }
        assertEquals(5, attempts.get())
        assertEquals(5, progress.failureReasons["提交结果不确定"])
        assertEquals(5, progress.fail)
    }

    @Test
    fun confirmed_success_resets_the_unknown_result_streak() = runBlocking {
        val attempts = AtomicInteger()
        val engine = RunEngine(submit = { _, _, _, _, _ ->
            when (attempts.incrementAndGet()) {
                5, 10 -> SubmitResult.Success
                else -> SubmitResult.Unknown("连接中断")
            }
        })

        engine.start(config(target = 2, workers = 1).copy(stopOnFailEnabled = true, failThreshold = 1), this)
        val progress = withTimeout(5000) { engine.progress.first { it.status == RunStatus.FINISHED } }
        assertEquals(10, attempts.get())
        assertEquals(2, progress.success)
        assertEquals(8, progress.failureReasons["提交结果不确定"])
    }

    @Test
    fun unknown_result_does_not_requeue_reverse_fill_row() = runBlocking {
        val attempts = AtomicInteger()
        val spec = ReverseFillSpec(
            format = "auto",
            totalSamples = 2,
            samples = listOf(
                ReverseFillSample(2, mapOf(1 to ReverseFillAnswer(kind = "text", textValues = listOf("第一行")))),
                ReverseFillSample(3, mapOf(1 to ReverseFillAnswer(kind = "text", textValues = listOf("第二行")))),
            ),
        )
        val engine = RunEngine(submit = { _, state, worker, _, _ ->
            val value = state.reverseFillResolver?.resolve(1, worker)?.textValues?.single()
            if (attempts.incrementAndGet() == 1) {
                assertEquals("第一行", value)
                SubmitResult.Unknown("响应中断")
            } else {
                assertEquals("第二行", value)
                SubmitResult.Success
            }
        })

        engine.start(config(target = 1, workers = 1), this, reverseFillSpec = spec)
        val progress = withTimeout(5000) { engine.progress.first { it.status == RunStatus.FINISHED } }
        assertEquals(2, attempts.get())
        assertEquals(1, progress.success)
        assertEquals(1, progress.failureReasons["提交结果不确定"])
    }

    @Test
    fun unknown_limit_is_shared_across_workers() = runBlocking {
        val attempts = AtomicInteger()
        val engine = RunEngine(submit = { _, _, _, _, _ ->
            attempts.incrementAndGet()
            delay(5)
            SubmitResult.Unknown("连接中断")
        })

        engine.start(config(target = 10, workers = 2), this)
        val progress = withTimeout(5000) { engine.progress.first { it.status == RunStatus.FAILED } }
        assertEquals(true, attempts.get() in 5..6)
        assertEquals(attempts.get(), progress.failureReasons["提交结果不确定"])
        assertEquals(0, progress.success)
    }

    private fun config(target: Int, workers: Int): ExecutionConfig = ExecutionConfig(
        url = "https://www.wjx.cn/vm/demo.aspx",
        targetNum = target,
        numThreads = workers,
        stopOnFailEnabled = false,
        reliabilityModeEnabled = false,
    )
}
