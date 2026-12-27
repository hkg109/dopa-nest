package com.dopanest.app.nest

import com.dopanest.app.core.Cause
import com.dopanest.app.core.PetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekResultTest {
    private fun result(change: Int) = weekResult(Member("me", "땡땡이", PetState("red"), change, isMe = true, days = 7), exampleFriends)

    @Test
    fun `시연 첫 주에는 내가 워스트, 다음 주에는 베스트다`() {
        val first = result(-30)
        assertTrue(first.worst!!.isMe)
        assertEquals("반디", first.best!!.name)
        val second = result(60)
        assertTrue(second.best!!.isMe)
        assertEquals("콩이", second.worst!!.name)
    }

    @Test
    fun `친구와 점수가 같으면 내가 뽑히지 않는다`() {
        assertFalse(result(0).worst!!.isMe)
        assertFalse(result(20).best!!.isMe)
    }

    @Test
    fun `초대 코드로 친구를 추가하고 다시 받으면 모습만 바뀐다`() {
        val friend = Member("abcd2345", "용용이", PetState("blue", 1, 2, 3, bumps = 2, itemId = "ribbon,wings", mood = 0, bandage = true, growth = 1), -30)
        assertEquals(friend, readCode("같이 살자!\n${friend.toCode()}\n코드를 붙여넣어 줘"))
        val newer = friend.copy(pet = PetState("blue", mood = 4))
        assertEquals(listOf(newer), listOf(friend).adding(newer))
        assertNull(exampleFriends.adding(friend))
    }

    @Test
    fun `잘못된 코드는 받지 않는다`() {
        val code = exampleFriends[0].toCode()
        for (bad in listOf("", "안녕", "NEST-", "NEST-abcd", code.dropLast(3), code.replaceFirst("NEST-Z", "NEST-a"))) assertNull(bad, readCode(bad))
        assertNull(readCode(exampleFriends[0].copy(pet = PetState("green", eyeStage = 9)).toCode()))
        assertNull(readCode(exampleFriends[0].copy(name = "아홉글자가넘는이름").toCode()))
    }

    @Test
    fun `내가 뽑히지 않아도 홀림몬이 있고, 벌칙은 내가 먼저 준다`() {
        val me = Member("me", "땡땡이", PetState("red"), 15, isMe = true, days = 7)
        val result = weekResult(me, exampleFriends)
        assertEquals(listOf("반디", "콩이"), listOf(result.best!!.name, result.worst!!.name))
        assertEquals(listOf("땡땡이", "먹구", "반디"), hitters(result.worst!!, me, exampleFriends).map { it.name })
        assertEquals(exampleFriends, hitters(me, me, exampleFriends))
    }

    @Test
    fun `초대 코드는 주간 기록까지 그대로 돌아온다`() {
        val friend = Member("abcd2345", "용용이", PetState("blue"), -5, week = 20000, days = 4, weak = Cause.Phone, strong = Cause.Sleep, madeAt = 123)
        assertEquals(friend, readCode(friend.toCode()))
    }
}
