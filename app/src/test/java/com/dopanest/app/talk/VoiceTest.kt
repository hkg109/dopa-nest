package com.dopanest.app.talk

import com.dopanest.app.core.AppState
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.PetState
import com.dopanest.app.core.greeting
import com.dopanest.app.tracking.DayLog
import com.dopanest.app.tracking.Notice
import com.dopanest.app.tracking.NoticeKind
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceTest {
    private val pets = listOf("blue", "red", "green").flatMap { species -> (0..3).map { PetState(species, growth = it) } }
    private val roles = listOf("할머니", "할아버지", "할미", "엄마", "아빠", "아저씨", "아줌마", "선생님", "주인님", "1등")

    @Test
    fun `종족 3과 성장 4의 열두 조합이 같은 상황에서 모두 다르게 말한다`() {
        for (cue in listOf(Cue.Phone, Cue.Spend, Cue.Sleep, Cue.Good, Cue.Tap1, Cue.Worst)) assertEquals(cue.name, 12, pets.map { it.says(cue) }.toSet().size)
    }

    @Test
    fun `모든 상황에 말이 있고 사람 역할을 하지 않으며 글자 그림에 다 있다`() {
        val letters = File("src/main/res/raw/core_letters.txt").readLines().first().toSet()
        for (pet in pets) for (cue in Cue.entries) {
            val line = pet.says(cue)
            assertTrue("$cue $line", line.isNotBlank() && line.length <= 45)
            assertFalse(line, roles.any { it in line })
            assertEquals(line, emptySet<Char>(), line.filterNot { it == ' ' }.toSet() - letters)
        }
        assertTrue(pets.all { it.says(Cue.After).endsWith("너 없이는 못 살아.") })
        assertFalse(personaExamples.any { example -> example.length > MaxPersona || roles.any { it in example } })
    }

    @Test
    fun `AI에 보내는 규칙도 종족과 성장 단계마다 다르다`() {
        val voices = pets.map { it.voice("호롱이", "") }
        assertEquals(12, voices.toSet().size)
        assertTrue(voices.all { "가족, 어른, 상담원 역할을 하지 않고" in it && it.indexOf("성장 단계 말투") < it.indexOf("사용자가 정해 준 성격") && it.indexOf("사용자가 정해 준 성격") < it.indexOf("타고난 성격") })
    }

    @Test
    fun `대화에는 가게 이름과 금액을 보내지 않는다`() {
        val today = LocalDate.now()
        val paid = Notice(NoticeKind.Pay, System.currentTimeMillis(), "달밤치킨", 23000, impulse = true, sort = "배달 음식")
        val brief = AppState(hatched = true, petName = "호롱이").brief(today, emptyList(), listOf(paid), "안녕")
        assertTrue("배달 음식" in brief && "충동 소비라고 답함" in brief)
        assertFalse("달밤치킨" in brief || "23,000" in brief)
    }

    @Test
    fun `성장, 오랜만, 회복, 연속 달성을 알아보고 먼저 말한다`() {
        val good = DailyRecord(180, 0, 480)
        fun state(vararg days: DailyRecord) = AppState(hatched = true, pet = PetState("red", growth = 0), history = days.mapIndexed { day, record -> DayLog(day.toLong(), record) })
        val before = state(good, good)
        val after = state(good, good, good)
        assertEquals(Cue.Streak, after.greeting(before, 0, 1))
        assertEquals(Cue.Missed, after.greeting(before, 0, 3))
        assertEquals(Cue.Recovered, after.greeting(before.copy(pet = PetState("red", eyeStage = 2)), 0, 1))
        assertEquals(Cue.Grown, after.copy(pet = PetState("red", growth = 1)).greeting(before, 0, 5))
        assertEquals(Cue.Morning, state(good, good, good.copy(impulseCount = 1)).greeting(before, 0, 1))
        assertEquals(after.pet.says(Cue.Streak), petLines(after.pet, greet = Cue.Streak).first())
    }
}
