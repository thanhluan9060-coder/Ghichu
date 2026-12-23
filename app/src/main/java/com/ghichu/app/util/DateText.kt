package com.ghichu.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Hiển thị thời gian ngắn gọn: "14:05", "Hôm qua", "3 thg 9" hoặc "03/09/2024". */
object DateText {
    fun short(time: Long, now: Long, yesterday: String): String {
        val then = Calendar.getInstance().apply { timeInMillis = time }
        val today = Calendar.getInstance().apply { timeInMillis = now }
        val dayBefore = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val pattern = when {
            sameDay(then, today) -> "HH:mm"
            sameDay(then, dayBefore) -> return yesterday
            then.get(Calendar.YEAR) == today.get(Calendar.YEAR) -> "d 'thg' M"
            else -> "dd/MM/yyyy"
        }
        return SimpleDateFormat(pattern, Locale.ROOT).format(Date(time))
    }

    private fun sameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}
