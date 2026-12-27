package com.dopanest.app.core

import com.dopanest.app.nest.exampleFriends
import com.dopanest.app.shop.toggled
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppRulesTest {
    private val badDay = DailyRecord(phoneMinutes = 420, impulseCount = 3, sleepMinutes = 300)
    private val goodDay = DailyRecord(phoneMinutes = 180, impulseCount = 0, sleepMinutes = 480)
    private val start = AppState(hatched = true, pet = PetState("red"), petName = "땡땡이", myId = "me", friends = exampleFriends)

    @Test
    fun `발표 시연 순서대로 홀림몬이 됐다가 반짝몬이 된다`() {
        // 시연은 오늘 이후의 날짜로 넘어가므로 하루 기록으로도 재판이 열린다.
        val today = LocalDate.now().toEpochDay()
        val bad = start.afterDay(badDay, today)
        assertEquals(PetState("red", 3, 3, 3, mood = 1), bad.pet.copy(quirks = emptySet()))
        assertEquals(6, bad.pet.quirks.size)
        assertEquals(-30, bad.weekChange)

        val hit = bad.afterWeek().let { it.copy(pet = it.pet.copy(bumps = 3)) }
        assertEquals(0, hit.weekChange)
        assertFalse("hat" in hit.owned)

        val good = hit.afterDay(goodDay, today + 1).afterDay(goodDay, today + 2)
        assertEquals(PetState("red", mood = 4), good.pet)
        assertEquals(60, good.weekChange)
        val best = good.afterWeek()
        assertEquals("hat", best.pet.itemId)
        assertTrue("hat" in best.owned)
    }

    private val saturday = LocalDate.of(2026, 12, 26)
    private val born = start.copy(screen = Screen.Nest, lastDay = saturday.toEpochDay())

    @Test
    fun `앱을 열면 지난 날을 한 번만 계산하고 월요일에는 주간 리포트를 연다`() {
        assertEquals(born, born.afterOpening(saturday, emptyMap()))
        val sunday = born.copy(impulses = 2).afterOpening(saturday.plusDays(1), mapOf(saturday to badDay.copy(impulseCount = 0)))
        assertEquals(20, sunday.score)
        assertEquals(0, sunday.impulses)
        assertEquals(Screen.Nest, sunday.screen)
        assertEquals(sunday, sunday.afterOpening(saturday.plusDays(1), mapOf(saturday to badDay)))
        assertEquals(Screen.Report, sunday.afterOpening(saturday.plusDays(2), mapOf(saturday.plusDays(1) to badDay)).screen)
    }

    @Test
    fun `며칠 만에 열면 월요일에서 멈췄다가 나머지 날을 이어서 계산한다`() {
        val wednesday = saturday.plusDays(4)
        val records = (0L..3L).associate { saturday.plusDays(it) to badDay }
        val report = born.afterOpening(wednesday, records)
        assertEquals(Screen.Report, report.screen)
        assertEquals(2, report.weekDays)
        val rest = report.afterWeek().copy(screen = Screen.Nest).afterOpening(wednesday, records)
        assertEquals(2, rest.weekDays)
        assertEquals(4, rest.history.size)
        assertEquals(wednesday.toEpochDay(), rest.lastDay)
    }

    @Test
    fun `리포트를 못 보고 앱이 꺼졌으면 다시 연다`() {
        val report = born.afterOpening(saturday.plusDays(2), mapOf(saturday to badDay, saturday.plusDays(1) to badDay))
        assertEquals(Screen.Report, report.screen)
        val again = report.copy(screen = Screen.Nest)
        assertEquals(Screen.Report, again.afterOpening(saturday.plusDays(2), emptyMap()).screen)
        assertEquals(Screen.Nest, again.afterWeek().afterOpening(saturday.plusDays(2), emptyMap()).screen)
    }

    @Test
    fun `함께 지낸 날수만큼 자라고 시연으로 넘긴 날도 센다`() {
        assertEquals(listOf(0, 0, 1, 1, 2, 2, 3, 3), listOf(0, 2, 3, 6, 7, 13, 14, 99).map { growthOf(it).ordinal })
        val baby = born.copy(bornDay = saturday.toEpochDay()).grown(saturday)
        assertEquals(0, baby.pet.growth)
        val demo = (0L..2L).fold(baby) { state, day -> state.afterDay(badDay, saturday.toEpochDay() + day) }.grown(saturday)
        assertEquals(3, demo.daysTogether(saturday))
        assertEquals(1, demo.pet.growth)
        assertEquals(3, baby.grown(saturday.plusDays(14)).pet.growth)
    }

    @Test
    fun `요괴를 만나기 전 기록은 비교에만 쓴다`() {
        val seeded = born.afterOpening(saturday, mapOf(saturday.minusDays(1) to badDay))
        assertEquals(50, seeded.score)
        assertEquals(1, seeded.history.size)
        assertEquals(born.pet, seeded.pet)
    }

    @Test
    fun `혹은 목표를 하나라도 어기면 남는다`() {
        val bumped = start.copy(pet = start.pet.copy(bumps = 2))
        assertEquals(2, bumped.afterDay(goodDay.copy(impulseCount = 1), 1).pet.bumps)
        assertEquals(0, bumped.afterDay(goodDay, 1).pet.bumps)
    }

    @Test
    fun `별이 모자라거나 이미 가진 것은 살 수 없다`() {
        val bought = start.afterBuying("wings")
        assertEquals(200, bought.stars)
        assertTrue("wings" in bought.owned)
        assertEquals(bought, bought.afterBuying("wings"))
        val poor = bought.copy(stars = 99)
        assertEquals(poor, poor.afterBuying("ribbon"))
    }

    @Test
    fun `자리가 다르면 함께 입고 같은 자리는 바꿔 입는다`() {
        val dressed = PetState("red").toggled("ribbon").toggled("mushroom").toggled("wings")
        assertEquals(setOf("ribbon", "mushroom", "wings"), dressed.worn)
        assertEquals(setOf("ribbon", "wings", "hat"), dressed.toggled("hat").worn)
        assertEquals(null, PetState("red").toggled("bell").toggled("bell").itemId)
    }

    @Test
    fun `친구가 없으면 한정 아이템 없이 새 주를 시작한다`() {
        val alone = start.copy(friends = emptyList(), weekChange = 60, weekDays = 7).afterWeek()
        assertFalse("hat" in alone.owned)
        assertEquals(0, alone.weekDays)
    }

    @Test
    fun `되돌리기는 모습만 바꾸고 일주일에 한 번만 된다`() {
        val undone = start.afterDay(badDay, 1).afterBuying("undo")
        assertEquals(PetState("red", bandage = true), undone.pet)
        assertEquals(20, undone.score)
        assertEquals(-30, undone.weekChange)
        assertEquals(undone, undone.afterBuying("undo"))
        assertFalse(undone.afterWeek().pet.bandage)
    }
}
