package com.example.util

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val displayDateFormat get() = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val displayDateTimeFormat get() = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault())
    private val keyFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun formatMatchDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "TBD"
        return displayDateFormat.format(date)
    }

    fun formatMatchDateTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "TBD"
        return displayDateTimeFormat.format(date)
    }

    fun toDateKey(date: Date): String = keyFormat.format(date)

    fun parseDateKeyToTimestamp(dateKey: String, hour: Int = 19, minute: Int = 30): Timestamp? {
        return try {
            val parsed = keyFormat.parse(dateKey.trim()) ?: return null
            val millis = parsed.time + (hour * 3600_000L) + (minute * 60_000L)
            Timestamp(Date(millis))
        } catch (_: Exception) {
            null
        }
    }

    fun todayDateKey(): String = keyFormat.format(Date())
}
