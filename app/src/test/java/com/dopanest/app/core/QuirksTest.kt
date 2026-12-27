package com.dopanest.app.core

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuirksTest {
    private fun pet(eye: Int, load: Int, body: Int) = PetState("red", eyeStage = eye, loadStage = load, bodyStage = body)

    @Test
    fun `목표를 지킨 원인에는 못생긴 조각이 붙지 않는다`() {
        assertEquals(emptySet<Quirk>(), pet(0, 0, 0).withQuirks(Quirk.entries, Random(1)).quirks)
        assertEquals(setOf(Cause.Sleep), pet(0, 0, 3).withQuirks(Quirk.entries, Random(1)).quirks.map { it.cause }.toSet())
    }

    @Test
    fun `AI가 고른 것을 먼저 쓰고 모자라면 채운다`() {
        val quirks = pet(3, 2, 1).withQuirks(listOf(Quirk.Cable, Quirk.Wallet, Quirk.Cup, Quirk.Hair), Random(1)).quirks
        assertTrue(quirks.containsAll(listOf(Quirk.Cable, Quirk.Wallet)))
        assertTrue(Quirk.Cup !in quirks && Quirk.Hair !in quirks) // 개수가 넘치거나 아직 1단계인 것
        assertEquals(listOf(2, 1, 0), Cause.entries.map { cause -> quirks.count { it.cause == cause } })
    }

    @Test
    fun `한 종족이 못생겨지는 모습은 8천 가지가 넘는다`() {
        fun ways(cause: Cause): List<Set<Pair<Int, Set<Quirk>>>> = (0..3).map { stage ->
            val pet = when (cause) { Cause.Phone -> pet(stage, 0, 0); Cause.Spend -> pet(0, stage, 0); Cause.Sleep -> pet(0, 0, stage) }
            (0..3000).map { stage to pet.withQuirks(emptyList(), Random(it)).quirks }.toSet()
        }
        val total = Cause.entries.map { cause -> ways(cause).sumOf { it.size }.toLong() }.reduce(Long::times)
        println("모습의 수: $total")
        assertTrue(total > 8_000)
    }
}
