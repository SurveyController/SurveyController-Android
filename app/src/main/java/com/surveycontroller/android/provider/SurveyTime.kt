package com.surveycontroller.android.provider

import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

internal object SurveyTime {
    val format: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT)

    fun notOpen(seconds: Long?): String {
        if (seconds == null || seconds !in 1L until 253402272000L) return "腾讯问卷尚未开放"
        return notOpen(LocalDateTime.ofEpochSecond(seconds, 0, ZoneOffset.ofHours(8)))
    }

    fun notOpen(date: LocalDateTime) = "该问卷尚未开放，预计开放时间为 " + format.format(date) + "（北京时间）"
}
