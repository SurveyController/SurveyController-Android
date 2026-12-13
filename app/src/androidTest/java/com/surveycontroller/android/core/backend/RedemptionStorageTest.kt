package com.surveycontroller.android.core.backend

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.surveycontroller.android.core.network.HttpClient
import com.surveycontroller.android.core.network.HttpResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.security.MessageDigest

class RedemptionStorageTest {
    private val directory = InstrumentationRegistry.getInstrumentation().targetContext.noBackupFilesDir
    private val fingerprint = directory.resolve("redemption-test.digest")
    private val card = "a".repeat(16)

    @Test
    fun keystoreAndDataStoreSurviveReopening() = runBlocking {
        val phase = InstrumentationRegistry.getArguments().getString("phase")
        for (step in listOf("interrupt", "restore", "reload")) {
            if (phase == null || phase == step) exercise(step)
        }
    }

    private suspend fun exercise(step: String) {
        val job = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + job)
        val file = directory.resolve("redemption-test.preferences_pb")
        val deviceFile = directory.resolve("redemption-test-device.preferences_pb")
        val sessions = RandomIpSessionStore(PreferenceDataStoreFactory.create(scope = scope) { file })
        val device = DeviceIdentity(PreferenceDataStoreFactory.create(scope = scope) { deviceFile })
        val http = object : HttpClient() {
            override suspend fun postBody(
                url: String,
                body: String,
                contentType: String,
                headers: Map<String, String>,
                timeoutSeconds: Long,
                proxyAddress: String?,
                surveySubmission: Boolean,
            ): HttpResponse {
                val token = JSONObject(body).getString("activation_token")
                val digest = digest(headers.getValue("X-Device-ID"), token)
                if (step == "interrupt") {
                    fingerprint.writeBytes(digest)
                    throw IOException("response lost")
                }
                assertEquals("restore", step)
                assertTrue(fingerprint.readBytes().contentEquals(digest))
                val response = JSONObject().put("access_token", token).put("token_type", "Bearer")
                    .put("user_id", 73).put("redeemed", false).put("remaining_quota", 12.5)
                return HttpResponse(200, response.toString(), url)
            }
        }
        val client = BackendClient(http, device, sessions)
        try {
            when (step) {
                "interrupt" -> {
                    sessions.clear()
                    assertTrue(runCatching { client.redeemCard(card) }.exceptionOrNull() is IOException)
                    assertTrue(!client.currentSession().ready)
                }
                "restore" -> assertEquals(RedemptionOutcome.RECOVERED, client.redeemCard(card).outcome)
                "reload" -> {
                    val session = client.currentSession()
                    assertTrue(session.ready)
                    assertEquals(73, session.userId)
                    assertEquals(12.5, session.remainingQuota, 0.0)
                    assertTrue(fingerprint.readBytes().contentEquals(digest(device.get(), session.accessToken)))
                    assertTrue(!file.readBytes().decodeToString().contains(session.accessToken))
                }
            }
        } finally {
            job.cancelAndJoin()
            if (step == "reload") listOf(file, deviceFile, fingerprint).forEach { it.delete() }
        }
    }

    private fun digest(device: String, token: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest((device + token).toByteArray())
}
