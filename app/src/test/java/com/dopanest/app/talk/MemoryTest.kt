package com.dopanest.app.talk

import com.dopanest.app.core.AppState
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.PetState
import com.dopanest.app.tracking.DayDetail
import com.dopanest.app.tracking.DayLog
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val state = AppState(hatched = true, pet = PetState("red"), petName = "호롱이", score = 37, impulses = 2, bornDay = today.toEpochDay())
    private val detail = DayDetail(today, DailyRecord(200, 0, 310), listOf("유튜브" to 80, "카카오톡" to 45), 65, LocalTime.of(2, 31), LocalTime.of(7, 41), "유튜브")

    @Test
    fun `앱 이름과 잠든 시각까지 알려준다`() = assertEquals(
        "- 오늘(지금까지) 일요일: 폰 3시간 20분 (유튜브 1시간 20분, 카카오톡 45분), 0시부터 5시 사이 1시간 5분, " +
            "잠 5시간 10분 (2시 31분부터 7시 41분까지), 잠들기 직전에 쓴 앱 유튜브, 충동 소비 2건",
        state.records(today, listOf(detail)),
    )

    @Test
    fun `시연으로 날짜를 넘기면 입력한 기록만 알려준다`() {
        val demo = state.copy(history = listOf(DayLog(today.toEpochDay(), DailyRecord(420, 2, 300))))
        assertEquals("- 가장 최근 하루: 폰 7시간, 잠 5시간, 충동 소비 2건", demo.records(today, listOf(detail)))
    }

    @Test
    fun `적은 성격을 종족 성격보다 앞에 둔다`() {
        assertTrue("장난꾸러기" in state.brief(today, listOf(detail), emptyList(), "안녕"))
        val mine = state.copy(persona = "허세가 심하지만 겁이 많은 성격").brief(today, listOf(detail), emptyList(), "안녕")
        assertTrue("허세가 심하지만 겁이 많은 성격" in mine && defaultPersona("red") in mine)
    }

    @Test
    fun `혹이 나면 그 말부터 하고 AI가 쓴 말만 돌려 쓴다`() {
        val lines = Cue.entries.associateWith { it.name }
        assertEquals(listOf("Tap1", "Tap2", "Tap3"), petLines(PetState("red", eyeStage = 3), lines = lines))
        assertEquals("Bruised", petLines(PetState("red", bumps = 1), lines = lines).first())
        assertTrue(petLines(PetState("red")).isNotEmpty())
    }

    @Test
    fun `잘 지낸 날에는 못생긴 모습을 고르게 하지 않는다`() {
        assertFalse("looks" in state.lookBrief(today, listOf(detail), emptyList()))
        assertTrue("looks" in state.copy(pet = PetState("red", eyeStage = 2)).lookBrief(today, listOf(detail), emptyList()))
    }

    @Test
    fun `점수는 보내지 않는다`() {
        val brief = state.brief(today, emptyList(), emptyList(), "안녕")
        assertFalse("37" in brief || "점수" in brief)
    }
}
