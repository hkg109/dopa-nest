package com.dopanest.app.nest

import com.dopanest.app.core.Cause
import com.dopanest.app.core.PetState

/**
 * 둥지 식구. [weekChange]는 화면에 숫자로 보여주지 않는다.
 * 이웃은 초대 코드를 만든 순간([madeAt], 분 단위)의 모습이다. 실시간으로 바뀌지 않는다.
 * [week]는 이 기록이 속한 주의 월요일, [days]는 그 주에 기록한 날수다. [weak]와 [strong]은 그 주에 가장 어긴 습관과 내내 지킨 습관이다.
 */
data class Member(
    val id: String, val name: String, val pet: PetState, val weekChange: Int, val isMe: Boolean = false,
    val week: Long = 0, val days: Int = 0, val weak: Cause? = null, val strong: Cause? = null, val madeAt: Long = 0,
) {
    val isExample get() = week == ExampleWeek
}

/** 기본 인원 4명에서 나를 뺀 수 */
const val MaxFriends = 3

/** 예시 이웃은 언제나 같은 주의 기록으로 친다. */
private const val ExampleWeek = -1L

/** 재판을 받으려면 한 주에 기록해야 하는 날수. 시연에서는 하루면 된다. */
const val TrialDays = 3

/** 발표용 예시 이웃. 시연 화면에서 부를 때만 나온다. 점수 변화는 SPEC.md 6장에 있다. */
val exampleFriends = listOf(
    Member("ex1", "콩이", PetState("green", eyeStage = 2, mood = 2, growth = 1), 0, week = ExampleWeek, days = 7, weak = Cause.Phone),
    Member("ex2", "먹구", PetState("blue", itemId = "ribbon", mood = 3), 10, week = ExampleWeek, days = 7, weak = Cause.Sleep, strong = Cause.Spend),
    Member("ex3", "반디", PetState("green", itemId = "mushroom", mood = 4, growth = 2), 20, week = ExampleWeek, days = 7, strong = Cause.Sleep),
)

/** 새 친구는 뒤에 더하고, 이미 있는 친구는 더 최근에 만든 코드일 때만 바꾼다. 자리가 없으면 null이다. */
fun List<Member>.adding(friend: Member): List<Member>? = when {
    any { it.id == friend.id } -> map { if (it.id == friend.id && friend.madeAt >= it.madeAt) friend else it }
    size < MaxFriends -> this + friend
    else -> null
}

/** 견줄 수 있는 식구가 둘보다 적으면 [best]가 null이고 재판을 미룬다. [left]는 기록이 모자라거나 다른 주라서 빠진 식구다. */
data class WeekResult(val best: Member?, val worst: Member?, val left: List<Member> = emptyList())

/**
 * 같은 주에 [minDays]일 넘게 기록한 식구끼리, 기록한 하루의 평균 점수 변화로 견준다. 며칠 덜 기록했다고 유리하거나 불리하지 않다.
 * 같으면 이웃이 먼저 뽑힌다. 산 아이템은 결과에 쓰지 않는다.
 */
fun weekResult(me: Member, friends: List<Member>, minDays: Int = TrialDays): WeekResult {
    val (judged, left) = (friends + me).partition { it.isExample || it.week == me.week && it.days >= minDays }
    if (judged.size < 2) return WeekResult(null, null, left)
    fun Member.average() = weekChange.toDouble() / days.coerceAtLeast(1)
    val best = judged.maxBy { it.average() }
    // 모두의 점수가 오른 주에는 홀림몬(워스트)이 없다.
    val worst = judged.minBy { it.average() }.takeIf { it.weekChange <= 0 && it.id != best.id }
    return WeekResult(best, worst, left)
}

/** 벌칙을 주는 식구들. 이웃이 홀림몬이면 내가 가장 먼저 때린다. */
fun hitters(guilty: Member, me: Member, friends: List<Member>): List<Member> = (listOf(me) + friends).filter { it.id != guilty.id }

/** 뽑힌 이유는 마지막 날의 모습이 아니라 한 주 기록으로 정한다. 기록이 없는 이웃에게는 두루뭉술하게 말한다. */
val Member.bestReason: String
    get() = when (strong) {
        Cause.Sleep -> "이번 주\n가장 푹 잔 도파몬"
        Cause.Phone -> "이번 주\n눈이 가장 맑은 도파몬"
        Cause.Spend -> "장바구니를 가장\n잘 참은 도파몬"
        null -> "이번 주\n가장 반짝인 도파몬"
    }

val Member.worstReason: String
    get() = when (weak) {
        Cause.Phone -> "알고리즘에 가장\n오래 홀린 도파몬"
        Cause.Spend -> "장바구니를 가장\n참지 못한 도파몬"
        Cause.Sleep -> "이불과 가장\n멀어진 도파몬"
        null -> "이번 주 도파민에\n가장 홀린 도파몬"
    }
