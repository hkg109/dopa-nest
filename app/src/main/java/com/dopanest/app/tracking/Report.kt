package com.dopanest.app.tracking

import com.dopanest.app.core.Cause
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.PetState
import kotlin.math.abs

/**
 * 하루치 기록과 그날의 모습. [day]는 LocalDate.toEpochDay 값이다.
 * [goals]는 그날의 약속이라서 나중에 약속을 바꿔도 지난 결과가 바뀌지 않는다.
 * [pet]이 null이면 모습을 저장하기 전이거나 도파몬을 만나기 전의 기록이다. 없는 모습을 지어내지 않는다.
 * [moved]는 그날 실제로 움직인 내부 점수다. 지난 기록을 고칠 때 점수를 되돌리는 데 쓴다.
 */
data class DayLog(
    val day: Long, val record: DailyRecord, val goals: Goals? = null, val pet: PetState? = null, val moved: Int = 0, val title: String = "",
)

/** 처음 열었을 때 거슬러 읽는 날수. 안드로이드가 최근 기록만 보관한다. */
const val KeptDays = 14

/** 모습과 연속 달성을 보려고 한 해를 보관한다. */
private const val KeptLogs = 366

fun List<DayLog>.with(log: DayLog) = (filter { it.day != log.day } + log).sortedBy { it.day }.takeLast(KeptLogs)

fun Goals.met(record: DailyRecord) =
    record.phoneMinutes <= phoneMinutes && record.sleepMinutes >= sleepMinutes && record.impulseCount == 0

/** 그날의 약속으로 따진다. 약속이 저장되지 않은 옛 기록은 [now]로 따진다. */
fun DayLog.met(now: Goals = Goals()) = (goals ?: now).met(record)

/** 그날 기록의 원인별 단계 */
fun DayLog.stages(): Map<Cause, Int> = calculateDay(0, record, goals ?: Goals()).let {
    mapOf(Cause.Phone to it.eyeStage, Cause.Spend to it.loadStage, Cause.Sleep to it.bodyStage)
}

private fun List<DayLog>.total(cause: Cause) = sumOf { it.stages().getValue(cause) }

/** 한 주 동안 가장 많이 어긴 습관. 모두 지켰으면 null이다. 같으면 스마트폰, 소비, 수면 순서다. */
fun weakSpot(week: List<DayLog>): Cause? = Cause.entries.maxBy { week.total(it) }.takeIf { week.total(it) > 0 }

/** 한 주 내내 지킨 습관. 없으면 null이다. 같으면 수면, 스마트폰, 소비 순서다. */
fun strongSpot(week: List<DayLog>): Cause? =
    if (week.isEmpty()) null else listOf(Cause.Sleep, Cause.Phone, Cause.Spend).firstOrNull { week.total(it) == 0 }

private fun DayLog.health() = (pet?.mood ?: 2) - stages().values.sum() * 5

fun List<DayLog>.healthiest(): DayLog? = maxByOrNull { it.health() }
fun List<DayLog>.shabbiest(): DayLog? = minByOrNull { it.health() }

/** 약속을 모두 지킨 날. [now]는 지금 이어지는 날수, [best]는 가장 길었던 날수다. 기록이 없는 날은 지킨 것도 어긴 것도 아니다. */
data class Streak(val total: Int, val now: Int, val best: Int)

fun streakOf(logs: List<DayLog>, goals: Goals): Streak {
    var now = 0
    var best = 0
    for (log in logs) {
        now = if (log.met(goals)) now + 1 else 0
        best = maxOf(best, now)
    }
    return Streak(logs.count { it.met(goals) }, now, best)
}

/** 남이 아니라 과거의 나와 비교한다. 비교할 기록이 없으면 change 값들이 null이다. */
data class Report(
    val days: List<DayLog>, val metDays: Int, val phoneAverage: Int, val sleepAverage: Int, val impulses: Int,
    val phoneChange: Int?, val sleepChange: Int?,
)

/** 마지막 [count]일을 그 앞의 7일과 비교한다. 기록이 하나도 없으면 null이다. */
fun report(history: List<DayLog>, goals: Goals, count: Int = 7): Report? {
    val days = history.takeLast(count.coerceIn(1, 7)).ifEmpty { return null }
    val before = history.dropLast(days.size).takeLast(7)
    fun List<DayLog>.average(pick: (DailyRecord) -> Int) = sumOf { pick(it.record) } / size
    val phone = days.average { it.phoneMinutes }
    val sleep = days.average { it.sleepMinutes }
    return Report(
        days, days.count { it.met(goals) }, phone, sleep, days.sumOf { it.record.impulseCount },
        if (before.isEmpty()) null else phone - before.average { it.phoneMinutes },
        if (before.isEmpty()) null else sleep - before.average { it.sleepMinutes },
    )
}

fun duration(minutes: Int): String = when {
    minutes < 60 -> "${minutes}분"
    minutes % 60 == 0 -> "${minutes / 60}시간"
    else -> "${minutes / 60}시간 ${minutes % 60}분"
}

fun change(minutes: Int?): String = when {
    minutes == null -> "비교할 지난 기록 없음"
    minutes == 0 -> "지난 7일과 동일"
    else -> "지난 7일보다 ${duration(abs(minutes))} ${if (minutes < 0) "감소" else "증가"}"
}
