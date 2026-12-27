package com.dopanest.app.tracking

import com.dopanest.app.core.Cause
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.PetState
import com.dopanest.app.core.stageOf

/** 습관마다 변하는 부위와 단계 0~3의 모습 */
val partOf = mapOf(Cause.Phone to "눈", Cause.Spend to "짐과 몸", Cause.Sleep to "몸")
val habitOf = mapOf(Cause.Phone to "스마트폰", Cause.Spend to "충동 소비", Cause.Sleep to "추정 수면")
val looksOf = mapOf(
    Cause.Phone to listOf("눈이 맑고 반짝임", "눈이 작아짐", "눈이 반쯤 감김", "눈이 실눈이 됨"),
    Cause.Spend to listOf("깨끗하고 깔끔함", "상자 하나에 꼬질함", "상자가 두 개 쌓임", "상자 더미에 파리"),
    Cause.Sleep to listOf("몸이 탱탱함", "다크서클이 생김", "살이 조금 빠짐", "홀쭉하고 시무룩함"),
)

/** 한 부위가 왜 이런 모습인지. [gap]은 약속과의 차이, [recover]는 내일 돌아오는 조건이다. */
data class Reason(val cause: Cause, val stage: Int, val look: String, val record: String, val goal: String, val gap: String, val recover: String)

fun amountOf(cause: Cause, record: DailyRecord): String = when (cause) {
    Cause.Phone -> duration(record.phoneMinutes)
    Cause.Spend -> "${record.impulseCount}건"
    Cause.Sleep -> duration(record.sleepMinutes)
}

fun goalOf(cause: Cause, goals: Goals): String = when (cause) {
    Cause.Phone -> "${duration(goals.phoneMinutes)} 이하"
    Cause.Spend -> "0건"
    Cause.Sleep -> "${duration(goals.sleepMinutes)} 이상"
}

/** 그날 기록과 그날의 약속으로 부위별 이유를 만든다. 회복 조건은 지금 약속([now])을 따른다. */
fun reasons(log: DayLog, now: Goals): List<Reason> {
    val goals = log.goals ?: now
    val (phone, count, sleep) = log.record
    return Cause.entries.map { cause ->
        val gap = when (cause) {
            Cause.Phone -> if (phone > goals.phoneMinutes) "${duration(phone - goals.phoneMinutes)} 초과" else "약속 지킴"
            Cause.Spend -> if (count > 0) "${count}건 초과" else "약속 지킴"
            Cause.Sleep -> if (sleep < goals.sleepMinutes) "${duration(goals.sleepMinutes - sleep)} 부족" else "약속 지킴"
        }
        val stage = log.stages().getValue(cause)
        Reason(cause, stage, looksOf.getValue(cause)[stage], amountOf(cause, log.record), goalOf(cause, goals), gap, recovery(cause, stage, now))
    }
}

private fun recovery(cause: Cause, stage: Int, goals: Goals) = when (cause) {
    Cause.Phone -> "오늘 ${duration(goals.phoneMinutes)} 이하로 쓰면 내일 눈이 " + if (stage == 0) "계속 맑습니다" else "돌아옵니다"
    Cause.Spend -> "오늘 충동 소비가 없으면 내일 몸이 " + if (stage == 0) "계속 깨끗합니다" else "깨끗해집니다"
    Cause.Sleep -> "오늘 밤 ${duration(goals.sleepMinutes)} 이상 자면 몸이 " + if (stage == 0) "계속 탱탱합니다" else "돌아옵니다"
}

/** 오늘 지금까지의 진행 상황. 어제 모습은 바꾸지 않는다. */
fun progress(cause: Cause, today: DailyRecord, goals: Goals): String = when (cause) {
    Cause.Phone -> (goals.phoneMinutes - today.phoneMinutes).let { if (it >= 0) "${duration(it)} 남음" else "${duration(-it)} 초과" }
    Cause.Spend -> if (today.impulseCount == 0) "지키는 중" else "${today.impulseCount}건 초과"
    Cause.Sleep -> (goals.sleepMinutes - today.sleepMinutes).let { if (it <= 0) "지킴" else "${duration(it)} 부족" }
}

/** 그 부위에 붙은 조각들 */
fun PetState.extras(cause: Cause): List<String> = if (stageOf(cause) == 0) emptyList() else quirks.filter { it.cause == cause }.map { it.words }
