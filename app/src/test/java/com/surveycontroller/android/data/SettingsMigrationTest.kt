package com.surveycontroller.android.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsMigrationTest {
    @Test
    fun removes_legacy_telemetry_setting_without_changing_other_preferences() = runBlocking {
        val removed = booleanPreferencesKey("submission_report_telemetry")
        val theme = stringPreferencesKey("theme_mode")
        val notify = booleanPreferencesKey("task_result_notification")
        for (oldValue in listOf(true, false)) {
            val original = preferencesOf(removed to oldValue, theme to "DARK", notify to true)
            assertTrue(RemoveLegacySubmissionTelemetry.shouldMigrate(original))

            val migrated = RemoveLegacySubmissionTelemetry.migrate(original)
            assertNull(migrated[removed])
            assertEquals("DARK", migrated[theme])
            assertEquals(true, migrated[notify])
            assertFalse(RemoveLegacySubmissionTelemetry.shouldMigrate(migrated))
        }
    }
}
