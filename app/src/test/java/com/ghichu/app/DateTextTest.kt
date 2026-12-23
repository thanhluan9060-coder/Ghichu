package com.ghichu.app

import com.ghichu.app.util.DateText
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class DateTextTest {
    private val now = at(2026, Calendar.JANUARY, 1, 9, 30)

    @Test
    fun `hiển thị theo khoảng cách thời gian`() {
        assertEquals("08:05", label(at(2026, Calendar.JANUARY, 1, 8, 5)))
        assertEquals("Hôm qua", label(at(2025, Calendar.DECEMBER, 31, 23, 59)))
        assertEquals("30/12/2025", label(at(2025, Calendar.DECEMBER, 30, 12, 0)))
        assertEquals(
            "3 thg 9",
            DateText.short(at(2026, Calendar.SEPTEMBER, 3, 7, 0), at(2026, Calendar.DECEMBER, 1, 7, 0), "Hôm qua"),
        )
    }

    private fun label(time: Long) = DateText.short(time, now, "Hôm qua")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int) =
        GregorianCalendar(year, month, day, hour, minute).timeInMillis
}
