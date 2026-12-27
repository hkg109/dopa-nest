package com.dopanest.app.tracking

import com.dopanest.app.core.DailyRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class ScoreTest {
    private val badDay = DailyRecord(phoneMinutes = 420, impulseCount = 3, sleepMinutes = 300)
    private val goodDay = DailyRecord(phoneMinutes = 240, impulseCount = 0, sleepMinutes = 420)

    @Test
    fun `SPEC 검산 예시대로 50에서 20, 50, 80이 된다`() {
        val bad = calculateDay(50, badDay)
        assertEquals(DayResult(20, -30, 1, 3, 3, 3), bad)
        val good = calculateDay(bad.score, goodDay)
        assertEquals(DayResult(50, 30, 2, 0, 0, 0), good)
        assertEquals(DayResult(80, 30, 4, 0, 0, 0), calculateDay(good.score, goodDay))
    }

    @Test
    fun `목표를 1시간 미만 어기면 0점, 1시간이면 -5점이다`() {
        val result = calculateDay(50, DailyRecord(phoneMinutes = 299, impulseCount = 1, sleepMinutes = 360))
        assertEquals(DayResult(40, -10, 2, 1, 1, 2), result)
    }

    @Test
    fun `점수는 0에서 100을 벗어나지 않는다`() {
        assertEquals(0, calculateDay(10, badDay).score)
        assertEquals(100, calculateDay(90, goodDay).score)
        assertEquals(4, calculateDay(90, goodDay).mood)
    }

    @Test
    fun `충동 소비는 건수만큼 단계가 오르고 점수는 두 건부터 같다`() {
        val days = (0..4).map { calculateDay(50, goodDay.copy(impulseCount = it)) }
        assertEquals(listOf(0, 1, 2, 3, 3), days.map { it.loadStage })
        assertEquals(listOf(30, 15, 10, 10, 10), days.map { it.change })
    }
}
