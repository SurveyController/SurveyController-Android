package com.surveycontroller.android.core.update

import com.surveycontroller.android.BuildConfig
import com.surveycontroller.android.app.AppVersion
import com.surveycontroller.android.core.network.HttpClient
import com.surveycontroller.android.core.network.HttpResponse
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun publishedAndroidBuildsCanUpgrade() {
        assertEquals(BuildConfig.VERSION_NAME, AppVersion.VERSION)
        for ((version, code) in mapOf("2.3.0" to 20300, "1.3.4" to 20301)) {
            assertTrue(AppVersion.compareVersions("v${AppVersion.VERSION}", version) > 0)
            assertTrue(BuildConfig.VERSION_CODE > code)
        }
    }

    @Test
    fun latestReleaseUsesCanonicalRepositoryAndRecognizesApk() = runBlocking {
        val repo = "SurveyController/SurveyController-Android"
        val tag = "v${AppVersion.VERSION}"
        val apk = "https://github.com/$repo/releases/download/$tag/SurveyController-$tag.APK"
        val http = object : HttpClient() {
            override suspend fun get(
                url: String,
                headers: Map<String, String>,
                timeoutSeconds: Long,
                proxyAddress: String?,
            ): HttpResponse {
                assertEquals("https://api.github.com/repos/$repo/releases/latest", url)
                val json = JSONObject().put("tag_name", tag)
                    .append("assets", JSONObject().put("name", "SurveyController-$tag.APK").put("browser_download_url", apk))
                return HttpResponse(200, json.toString(), url)
            }
        }
        val result = UpdateChecker(http).check()
        assertEquals(tag, result.latestVersion)
        assertEquals(apk, result.apkDownloadUrl)
        assertFalse(result.hasUpdate)
    }
}
