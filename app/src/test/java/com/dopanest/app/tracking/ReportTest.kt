package com.dopanest.app.tracking

import com.dopanest.app.core.DailyRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReportTest {
    private fun days(range: LongRange, phone: Int, sleep: Int) = range.map { DayLog(it, DailyRecord(phone, 0, sleep)) }

    @Test
    fun `이번 7일을 그 앞의 7일과 비교한다`() {
        val report = report(days(1L..7L, 300, 400) + days(8L..14L, 240, 430), Goals())!!
        assertEquals(7, report.metDays)
        assertEquals("지난 7일보다 1시간 감소", change(report.phoneChange))
        assertEquals("지난 7일보다 30분 증가", change(report.sleepChange))
    }

    @Test
    fun `비교할 기록이 없으면 비교하지 않는다`() {
        assertNull(report(emptyList(), Goals()))
        assertNull(report(days(1L..3L, 300, 400), Goals())!!.phoneChange)
    }

    @Test
    fun `한 해만 보관하고 같은 날은 새 기록으로 바꾼다`() {
        val logs = days(1L..400L, 100, 400).fold(emptyList<DayLog>()) { all, log -> all.with(log) }
        assertEquals(35L..400L, logs.first().day..logs.last().day)
        assertEquals(366, logs.with(DayLog(400, DailyRecord(1, 0, 1))).size)
    }

    @Test
    fun `시간을 읽기 쉽게 적는다`() = assertEquals(listOf("0분", "2시간", "3시간 20분"), listOf(0, 120, 200).map(::duration))
}
