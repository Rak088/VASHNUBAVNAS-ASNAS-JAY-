package com.example.notice

import com.example.data.NoticeLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateDayUtils {

    private val hindiDays = mapOf(
        Calendar.SUNDAY to "रविवार",
        Calendar.MONDAY to "सोमवार",
        Calendar.TUESDAY to "मंगलवार",
        Calendar.WEDNESDAY to "बुधवार",
        Calendar.THURSDAY to "गुरुवार",
        Calendar.FRIDAY to "शुक्रवार",
        Calendar.SATURDAY to "शनिवार"
    )

    private val hindiMonths = arrayOf(
        "जनवरी", "फरवरी", "मार्च", "अप्रैल", "मई", "जून",
        "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"
    )

    data class FormattedDateAndDay(
        val formattedDate: String,
        val dayOfWeek: String
    )

    fun formatUtcDateMillis(
        utcMillis: Long,
        language: NoticeLanguage = NoticeLanguage.ENGLISH
    ): FormattedDateAndDay {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return if (language == NoticeLanguage.HINDI) {
            val day = calendar.get(Calendar.DAY_OF_MONTH)
            val month = hindiMonths[calendar.get(Calendar.MONTH)]
            val year = calendar.get(Calendar.YEAR)
            val dayName = hindiDays[calendar.get(Calendar.DAY_OF_WEEK)] ?: ""
            FormattedDateAndDay("$day $month $year", dayName)
        } else {
            val dateFmt = SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val dayFmt = SimpleDateFormat("EEEE", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val dateObj = Date(utcMillis)
            FormattedDateAndDay(dateFmt.format(dateObj), dayFmt.format(dateObj))
        }
    }

    fun formatTime(
        hour24: Int,
        minute: Int,
        language: NoticeLanguage = NoticeLanguage.ENGLISH
    ): String {
        val minuteStr = minute.toString().padStart(2, '0')
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return if (language == NoticeLanguage.HINDI) {
            val period = when {
                hour24 < 12 -> "प्रातः"
                hour24 < 17 -> "दोपहर"
                else -> "सायं"
            }
            "$period $hour12:$minuteStr बजे"
        } else {
            val amPm = if (hour24 < 12) "AM" else "PM"
            "$hour12:$minuteStr $amPm"
        }
    }

    fun combineDateAndDay(date: String, day: String): String {
        val d = date.trim()
        val w = day.trim()
        return when {
            d.isNotEmpty() && w.isNotEmpty() -> "$w, $d"
            d.isNotEmpty() -> d
            w.isNotEmpty() -> w
            else -> ""
        }
    }

    fun addDaysUtcMillis(baseUtcMillis: Long, daysToAdd: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = baseUtcMillis
            add(Calendar.DAY_OF_MONTH, daysToAdd)
        }
        return cal.timeInMillis
    }

    fun addMonthsUtcMillis(baseUtcMillis: Long, monthsToAdd: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = baseUtcMillis
            add(Calendar.MONTH, monthsToAdd)
        }
        return cal.timeInMillis
    }

    fun parseDateStringToUtcMillis(dateStr: String): Long? {
        val cleaned = dateStr.trim()
        if (cleaned.isEmpty()) return null
        val patterns = listOf("dd MMMM yyyy", "d MMMM yyyy", "dd MMM yyyy", "dd/MM/yyyy", "dd-MM-yyyy")
        for (pattern in patterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.ENGLISH).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                val parsed = fmt.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return null
    }
}
