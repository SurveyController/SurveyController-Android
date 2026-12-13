package com.surveycontroller.android.core.backend

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.util.UUID

private val Context.deviceStore by preferencesDataStore(name = "device_identity")

/**
 * 持久设备标识。1:1 复刻 software/system/device_fingerprint.py：
 * 首次生成 "sc-v2-" + 32位十六进制，后续复用。
 */
class DeviceIdentity internal constructor(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.deviceStore)

    private val key = stringPreferencesKey("device_id")

    suspend fun get(): String {
        val existing = store.data.first()[key]?.trim()
        if (!existing.isNullOrEmpty()) return existing
        return store.edit {
            if (it[key].isNullOrBlank()) it[key] = "sc-v2-" + UUID.randomUUID().toString().replace("-", "")
        }[key]!!.trim()
    }
}
