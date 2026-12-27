package com.dopanest.app.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageTest {
    // 0시를 0으로 두고 분 단위로 적는다. 전날 21시는 -180이다.
    private fun on(minute: Int, app: String) = UseEvent(minute * 60_000L, app, "main", true)
    private fun off(minute: Int, app: String?) = UseEvent(minute * 60_000L, app, "main", false)
    private fun used(vararg events: UseEvent) = usedMinutes(events.toList(), setOf("home"), 0, 24 * 60 * 60_000L)
    private fun slept(vararg events: UseEvent) = sleepMinutes(events.toList(), -180 * 60_000L, 720 * 60_000L)

    @Test
    fun `앱을 쓴 시간을 더하고 홈 화면은 뺀다`() =
        assertEquals(50, used(on(60, "a"), off(90, "a"), on(90, "home"), off(100, "home"), on(100, "b"), off(120, "b")))

    @Test
    fun `두 앱이 겹친 시간은 한 번만 센다`() = assertEquals(40, used(on(0, "a"), on(20, "b"), off(30, "a"), off(40, "b")))

    @Test
    fun `자정을 넘겨 쓴 시간은 그날 몫만 센다`() = assertEquals(30, used(on(-60, "a"), off(30, "a")))

    @Test
    fun `꺼진 기록이 없어도 화면이 꺼지면 멈춘다`() = assertEquals(10, used(on(0, "a"), off(10, null)))

    @Test
    fun `수면은 밤에 폰을 쓰지 않은 가장 긴 시간이다`() {
        assertEquals(300, slept(on(-100, "a"), off(60, "a"), on(360, "a"), off(400, "a"), on(500, "home"), off(700, "home")))
        assertEquals(480, slept(on(-180, "a"), off(0, "a"), on(480, "a")))
    }

    @Test
    fun `앱마다 쓴 시간을 많이 쓴 순서로 센다`() = assertEquals(
        listOf("b" to 30, "a" to 20),
        appMinutes(listOf(on(0, "a"), off(20, "a"), on(20, "home"), off(25, "home"), on(30, "b"), off(60, null)), setOf("home"), 0, 24 * 60 * 60_000L),
    )

    @Test
    fun `잠든 시각과 일어난 시각을 찾는다`() = assertEquals(
        60 * 60_000L..360 * 60_000L,
        sleepRange(listOf(on(-100, "a"), off(60, "a"), on(360, "a"), off(400, "a")), -180 * 60_000L, 420 * 60_000L),
    )
}
