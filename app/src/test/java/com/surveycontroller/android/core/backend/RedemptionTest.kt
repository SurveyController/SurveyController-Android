package com.surveycontroller.android.core.backend

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.surveycontroller.android.core.network.HttpClient
import com.surveycontroller.android.core.network.HttpResponse
import com.surveycontroller.android.ui.redemptionMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import javax.crypto.KeyGenerator

class RedemptionTest {
    @get:Rule val folder = TemporaryFolder()
    private val card = "a".repeat(16)
    private val key = KeyGenerator.getInstance("AES").generateKey()
    private var job = SupervisorJob()
    private val pending = stringPreferencesKey("encrypted_activation_token")
    private val legacyToken = stringPreferencesKey("access_token")
    private val userId = intPreferencesKey("user_id")
    private var devices = dataStore("device")
    private var sessions = dataStore("sessions")

    private suspend fun restart() {
        job.cancelAndJoin()
        job = SupervisorJob()
        devices = dataStore("device")
        sessions = dataStore("sessions")
    }

    private fun dataStore(name: String) = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(Dispatchers.IO + job),
        produceFile = { folder.root.resolve("$name.preferences_pb") },
    )

    private fun client(
        data: DataStore<Preferences> = sessions,
        respond: suspend (String, JSONObject, Map<String, String>) -> JSONObject,
    ): BackendClient {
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
                val reply = respond(url, JSONObject(body), headers)
                return HttpResponse(reply.optInt("status", 200), reply.toString(), url)
            }
        }
        return BackendClient(http, DeviceIdentity(devices), RandomIpSessionStore(data, SessionCipher { key }))
    }

    private fun reply(body: JSONObject, redeemed: Boolean = true): JSONObject = JSONObject()
        .put("access_token", body.getString("activation_token"))
        .put("token_type", "Bearer")
        .put("user_id", 73)
        .put("remaining_quota", 12.5)
        .put("total_quota", 20)
        .put("redeemed", redeemed)

    private suspend fun failure(detail: String, block: suspend () -> Unit) {
        val error = runCatching { block() }.exceptionOrNull()
        assertEquals(detail, (error as? BackendException)?.detail)
    }

    @After
    fun tearDown() = runBlocking { job.cancelAndJoin() }

    @Test
    fun lostResponseAndFullRestartRecoverTheSameAccount() = runBlocking {
        var first = ""
        var device = ""
        val lost = client { url, body, headers ->
            assertEquals(BackendEndpoints.cardRedeem, url)
            assertEquals(card, body.getString("card_code"))
            assertFalse(headers.containsKey("Authorization"))
            first = body.getString("activation_token")
            device = headers.getValue("X-Device-ID")
            assertTrue(first.matches(Regex("[0-9a-f]{64}")))
            val saved = sessions.data.first()
            assertTrue(saved.contains(pending))
            assertFalse(saved.asMap().values.any { it == card || it == first })
            throw IOException("lost response")
        }
        assertTrue(runCatching { lost.redeemCard(" $card ") }.exceptionOrNull() is IOException)
        restart()
        val result = client { _, body, headers ->
            assertTrue(first == body.getString("activation_token"))
            assertEquals(device, headers["X-Device-ID"])
            reply(body, false)
        }.redeemCard(card)
        assertEquals(RedemptionOutcome.RECOVERED, result.outcome)
        assertEquals("已恢复上次兑换的账号，额度未重复增加", redemptionMessage(result.outcome))
        assertEquals(12.5, result.session.remainingQuota, 0.0)
        assertEquals(7.5, result.session.usedQuota, 0.0)
        restart()
        val current = client { _, _, _ -> error("unexpected request") }.currentSession()
        assertTrue(current.ready && current.accessToken == first)
        val saved = sessions.data.first()
        assertFalse(saved.contains(pending))
        assertFalse(saved.asMap().values.any { it == card || it == first })
    }

    @Test
    fun storageFailurePreventsSendingTheCard() = runBlocking {
        var sent = false
        val store = FailingStore(sessions)
        store.fail = true
        val backend = client(store) { _, body, _ -> sent = true; reply(body) }
        failure("session_persist_failed") { backend.redeemCard(card) }
        assertFalse(sent)
    }

    @Test
    fun failedFinalCommitKeepsTheActivationCredential() = runBlocking {
        var first = ""
        val store = FailingStore(sessions)
        val backend = client(store) { _, body, _ ->
            first = body.getString("activation_token")
            store.fail = true
            reply(body)
        }
        failure("session_persist_failed") { backend.redeemCard(card) }
        assertFalse(backend.currentSession().ready)
        restart()
        val result = client { _, body, _ ->
            assertTrue(first == body.getString("activation_token"))
            reply(body, false)
        }.redeemCard(card)
        assertEquals(RedemptionOutcome.RECOVERED, result.outcome)
    }

    @Test
    fun unreadablePendingCredentialDoesNotGetReplacedOrSent() = runBlocking {
        sessions.edit {
            it[pending] = "corrupt"
            it[stringPreferencesKey("activation_device")] = DeviceIdentity(devices).get()
        }
        val backend = client { _, _, _ -> error("unexpected request") }
        failure("session_persist_failed") { backend.redeemCard(card) }
        assertEquals("corrupt", sessions.data.first()[pending])
    }

    @Test
    fun invalidActivationResponsesDoNotSaveOrReportRecovery() = runBlocking {
        var token = ""
        for (field in listOf("redeemed", "user_id", "token_type", "access_token", "mismatch", "wrong_type", "string_flag")) {
            val backend = client { _, body, _ ->
                if (token.isEmpty()) token = body.getString("activation_token")
                assertTrue(token == body.getString("activation_token"))
                reply(body, false).apply {
                    when (field) {
                        "mismatch" -> put("access_token", "b".repeat(64))
                        "wrong_type" -> put("token_type", "Basic")
                        "string_flag" -> put("redeemed", "false")
                        else -> remove(field)
                    }
                }
            }
            val error = runCatching { backend.redeemCard(card) }.exceptionOrNull()
            assertTrue(error is BackendException && (error.detail.startsWith("invalid_response") || error.detail == "card_not_redeemed"))
            assertFalse(backend.currentSession().authenticated)
        }
        assertTrue(sessions.data.first().contains(pending))
    }

    @Test
    fun newActivationAndTopUpUseDifferentRequestsAndMessages() = runBlocking {
        val activated = client { _, body, _ -> reply(body) }.redeemCard(card)
        assertEquals(RedemptionOutcome.ACTIVATED, activated.outcome)
        assertEquals("兑换成功，账号已激活", redemptionMessage(activated.outcome))
        val topUp = client { _, body, headers ->
            assertTrue(headers["Authorization"] == "Bearer " + activated.session.accessToken)
            assertEquals(1, body.length())
            assertFalse(body.has("activation_token"))
            JSONObject().put("redeemed", true).put("remaining_quota", 18)
        }.redeemCard("b".repeat(16))
        assertEquals(RedemptionOutcome.TOPPED_UP, topUp.outcome)
        assertEquals("兑换成功，额度已更新", redemptionMessage(topUp.outcome))
        assertEquals(18.0, topUp.session.remainingQuota, 0.0)
    }

    @Test
    fun unsuccessfulTopUpDoesNotOverwriteQuotaOrClaimSuccess() = runBlocking {
        val original = client { _, body, _ -> reply(body) }.redeemCard(card)
        for (detail in listOf("redeem_card_already_redeemed", "", card)) {
            val backend = client { _, _, _ ->
                JSONObject().put("redeemed", false).put("detail", detail).put("remaining_quota", 999)
            }
            failure(if (detail.startsWith("redeem_")) detail else "card_not_redeemed") { backend.redeemCard(card) }
            assertEquals(original.session.remainingQuota, backend.currentSession().remainingQuota, 0.0)
        }
    }

    @Test
    fun oldPlaintextAccountKeepsItsIdentityOnUpgrade() = runBlocking {
        sessions.edit { it[userId] = 91; it[legacyToken] = "old" }
        val backend = client { _, body, headers ->
            assertFalse(body.has("activation_token"))
            assertTrue(headers["Authorization"] == "Bearer old")
            JSONObject().put("redeemed", true).put("remaining_quota", 100)
        }
        assertEquals(91, backend.redeemCard(card).session.userId)
        assertFalse(sessions.data.first().contains(legacyToken))
        assertTrue(backend.currentSession().accessToken == "old")
    }

    @Test
    fun onlyInvalidLegacyIdFallsBackToFreshActivation() = runBlocking {
        sessions.edit { it[userId] = 99 }
        val denied = client { url, _, _ ->
            assertEquals(BackendEndpoints.authTrial, url)
            JSONObject().put("status", 403).put("detail", "device_not_bound")
        }
        failure("device_not_bound") { denied.redeemCard(card) }
        assertFalse(sessions.data.first().contains(pending))
        val result = client { url, body, _ ->
            if (url == BackendEndpoints.authTrial) {
                JSONObject().put("status", 401).put("detail", "invalid_user_id")
            } else {
                assertFalse(body.has("user_id"))
                reply(body)
            }
        }.redeemCard(card)
        assertEquals(73, result.session.userId)
    }

    @Test
    fun concurrentRequestAndLateResponseCannotReplaceAnotherAccount() = runBlocking {
        withTimeout(5000) {
            val sent = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val backend = client { _, body, _ ->
                sent.complete(Unit)
                release.await()
                reply(body)
            }
            val first = async { failure("session_changed") { backend.redeemCard(card) } }
            sent.await()
            failure("redemption_in_progress") { backend.redeemCard(card) }
            sessions.edit { it[userId] = 452; it[legacyToken] = "other" }
            release.complete(Unit)
            first.await()
            assertEquals(452, backend.currentSession().userId)
            assertTrue(sessions.data.first().contains(pending))
        }
    }

    @Test
    fun legacyRecoveryRetriesWithoutReplacingPendingCredentials() = runBlocking {
        sessions.edit { it[userId] = 99 }
        var token = ""
        val first = client { url, body, _ ->
            if (url == BackendEndpoints.authTrial) {
                JSONObject().put("status", 401).put("detail", "invalid_user_id")
            } else {
                token = body.getString("activation_token")
                throw IOException("response lost")
            }
        }
        assertTrue(runCatching { first.redeemCard(card) }.exceptionOrNull() is IOException)
        restart()
        val recovered = client { url, body, _ ->
            assertEquals(BackendEndpoints.cardRedeem, url)
            assertTrue(token == body.getString("activation_token"))
            reply(body, false)
        }.redeemCard(card)
        assertEquals(RedemptionOutcome.RECOVERED, recovered.outcome)
    }

    @Test
    fun deviceChangeBlocksPendingActivationBeforeNetwork() = runBlocking {
        val backend = client { _, _, _ -> throw IOException("response lost") }
        assertTrue(runCatching { backend.redeemCard(card) }.exceptionOrNull() is IOException)
        devices.edit { it[stringPreferencesKey("device_id")] = "different" }
        failure("session_changed") { backend.redeemCard(card) }
        assertTrue(sessions.data.first().contains(pending))
    }

    @Test
    fun wrongAccountCannotUpdateTopUpQuota() = runBlocking {
        client { _, body, _ -> reply(body) }.redeemCard(card)
        val backend = client { _, _, _ ->
            JSONObject().put("redeemed", true).put("user_id", 75).put("remaining_quota", 999)
        }
        failure("session_changed") { backend.redeemCard(card) }
        assertEquals(12.5, backend.currentSession().remainingQuota, 0.0)
    }

    @Test
    fun malformedCardIsRejectedLocally() = runBlocking {
        val backend = client { _, _, _ -> error("unexpected request") }
        failure("invalid_redeem_card_code") { backend.redeemCard("bad") }
        assertFalse(sessions.data.first().contains(pending))
    }

    private class FailingStore(private val delegate: DataStore<Preferences>) : DataStore<Preferences> by delegate {
        var fail = false

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            delegate.updateData {
                val updated = transform(it)
                if (fail) throw IOException("commit failed")
                updated
            }
    }
}
