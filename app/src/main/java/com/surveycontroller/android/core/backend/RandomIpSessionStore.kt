package com.surveycontroller.android.core.backend

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.SecureRandom

private val Context.ipSessionStore by preferencesDataStore(name = "random_ip_session")

/**
 * 随机IP账号会话（用户ID + Bearer 令牌 + 额度）。对应官方 v5 `RandomIPSession`。
 *
 * v5.0.0 起后端改为 `Authorization: Bearer <access_token>` 鉴权：
 * 只有同时具备 user_id 与 access_token 的会话才算就绪（`ready`），
 * 仅剩 user_id 的旧会话为 `legacy`，需要走一次令牌交换。
 */
data class RandomIpSession(
    val userId: Int = 0,
    val accessToken: String = "",
    val remainingQuota: Double = 0.0,
    val totalQuota: Double = 0.0,
    val usedQuota: Double = 0.0,
) {
    /** 具备账号身份（兼容仅 user_id 的旧会话）。 */
    val authenticated: Boolean get() = userId > 0

    /** 具备完整凭据，可直接调用需要鉴权的接口。 */
    val ready: Boolean get() = userId > 0 && accessToken.isNotEmpty()

    /** 会话状态：ready / legacy / anonymous，对齐官方 _session_state_name。 */
    val state: String
        get() = when {
            ready -> "ready"
            authenticated -> "legacy"
            else -> "anonymous"
        }
}

class RandomIpSessionStore internal constructor(
    private val store: DataStore<Preferences>,
    private val cipher: SessionCipher = SessionCipher(),
) {
    constructor(context: Context) : this(context.ipSessionStore)

    private val kUser = intPreferencesKey("user_id")
    private val kLegacyToken = stringPreferencesKey("access_token")
    private val kToken = stringPreferencesKey("encrypted_access_token")
    private val kPending = stringPreferencesKey("encrypted_activation_token")
    private val kDevice = stringPreferencesKey("activation_device")
    private val kRemain = doublePreferencesKey("remaining_quota")
    private val kTotal = doublePreferencesKey("total_quota")
    private val kUsed = doublePreferencesKey("used_quota")

    private suspend fun <T> storage(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackendException) {
            throw e
        } catch (e: Exception) {
            throw BackendException("session_persist_failed")
        }
    }

    private fun read(p: Preferences) = RandomIpSession(
        userId = p[kUser] ?: 0,
        accessToken = p[kToken]?.let(cipher::decrypt) ?: p[kLegacyToken].orEmpty(),
        remainingQuota = p[kRemain] ?: 0.0,
        totalQuota = p[kTotal] ?: 0.0,
        usedQuota = p[kUsed] ?: 0.0,
    )

    suspend fun load(): RandomIpSession = storage { read(store.data.first()) }

    private fun verifyAccount(p: Preferences, expected: RandomIpSession) {
        val current = read(p)
        if (current.userId != expected.userId || current.accessToken != expected.accessToken) {
            throw BackendException("session_changed")
        }
    }

    internal suspend fun hasPendingActivation(): Boolean = storage { store.data.first().contains(kPending) }

    internal suspend fun activationToken(device: String, expected: RandomIpSession): String = storage {
        val saved = store.edit { p ->
            verifyAccount(p, expected)
            if (p[kPending] == null) {
                val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
                p[kPending] = cipher.encrypt(bytes.joinToString("") { "%02x".format(it) })
                p[kDevice] = device
            }
        }
        if (saved[kDevice] != device) throw BackendException("session_changed")
        cipher.decrypt(checkNotNull(saved[kPending])).also { check(it.matches(Regex("[a-f0-9]{64}"))) }
    }

    internal suspend fun save(
        session: RandomIpSession,
        expected: RandomIpSession,
        activationDevice: String? = null,
    ) = storage {
        store.edit { p ->
            verifyAccount(p, expected)
            if (activationDevice != null) {
                if (p[kDevice] != activationDevice || !session.ready) throw BackendException("session_changed")
                p[kToken] = checkNotNull(p[kPending])
                p.remove(kPending)
                p.remove(kDevice)
            } else if (session.accessToken.isEmpty()) {
                p.remove(kToken)
            } else if (session.accessToken != expected.accessToken || p[kToken] == null) {
                p[kToken] = cipher.encrypt(session.accessToken)
            }
            p.remove(kLegacyToken)
            p[kUser] = session.userId
            p[kRemain] = session.remainingQuota
            p[kTotal] = session.totalQuota
            p[kUsed] = session.usedQuota
            verifyAccount(p, session)
        }
        Unit
    }

    suspend fun clear() {
        store.edit { it.clear() }
    }
}
