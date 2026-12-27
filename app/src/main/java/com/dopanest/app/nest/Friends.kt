package com.dopanest.app.nest

import com.dopanest.app.core.PetState

/** 둥지 식구. [weekChange]는 화면에 숫자로 보여주지 않는다. */
data class Member(val id: String, val name: String, val pet: PetState, val weekChange: Int, val isMe: Boolean = false)

/** 기본 인원 4명에서 나를 뺀 수 */
const val MaxFriends = 3

/** 발표용 예시 이웃. 시연 화면에서 부를 때만 나온다. 점수 변화는 SPEC.md 6장에 있다. */
val exampleFriends = listOf(
    Member("ex1", "콩이", PetState("green", mood = 2, growth = 1), 0),
    Member("ex2", "먹구", PetState("blue", itemId = "ribbon", mood = 3), 10),
    Member("ex3", "반디", PetState("green", itemId = "mushroom", mood = 4, growth = 2), 20),
)

/** 새 친구는 뒤에 더하고, 이미 있는 친구는 새 모습으로 바꾼다. 자리가 없으면 null이다. */
fun List<Member>.adding(friend: Member): List<Member>? = when {
    any { it.id == friend.id } -> map { if (it.id == friend.id) friend else it }
    size < MaxFriends -> this + friend
    else -> null
}

data class WeekResult(val best: Member, val worst: Member?)

fun weekResult(me: Member, friends: List<Member>): WeekResult {
    val all = friends + me
    val best = all.maxBy { it.weekChange }
    // 모두의 점수가 오른 주에는 홀림몬(워스트)이 없다.
    val worst = all.minBy { it.weekChange }.takeIf { it.weekChange <= 0 && it.id != best.id }
    return WeekResult(best, worst?.let { it.copy(pet = it.pet.shabby()) })
}

/** 벌칙을 주는 식구들. 이웃이 홀림몬이면 내가 가장 먼저 때린다. */
fun hitters(guilty: Member, me: Member, friends: List<Member>): List<Member> = (listOf(me) + friends).filter { it.id != guilty.id }

/** 지금 모습이 멀쩡한 도파몬이 홀림몬으로 뽑히면, 이유가 보이도록 꼬질꼬질하게 만든다. */
private fun PetState.shabby() = if (maxOf(eyeStage, loadStage, bodyStage) > 0) this else copy(loadStage = 2)

val PetState.bestReason: String
    get() = when (minOf(eyeStage, loadStage, bodyStage)) {
        bodyStage -> "이번 주\n가장 푹 잔 도파몬"
        eyeStage -> "이번 주\n눈이 가장 맑은 도파몬"
        else -> "이번 주\n충동 소비를 가장 잘 참은 도파몬"
    }

val PetState.worstReason: String
    get() = when (maxOf(eyeStage, loadStage, bodyStage)) {
        eyeStage -> "밤새 폰을\n놓지 못한 도파몬"
        loadStage -> "충동 소비로\n꼬질꼬질해진 도파몬"
        else -> "잠을 가장\n못 잔 도파몬"
    }
