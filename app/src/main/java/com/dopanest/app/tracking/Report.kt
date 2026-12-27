package com.dopanest.app.tracking

import com.dopanest.app.core.DailyRecord
import kotlin.math.abs

/** 하루치 기록. [day]는 LocalDate.toEpochDay 값이다. */
data class DayLog(val day: Long, val record: DailyRecord)

/** 지난 기간과 비교할 수 있게 두 주를 보관한다. */
const val KeptDays = 14

fun List<DayLog>.with(log: DayLog) = (filter { it.day != log.day } + log).sortedBy { it.day }.takeLast(KeptDays)

fun Goals.met(record: DailyRecord) =
    record.phoneMinutes <= phoneMinutes && record.sleepMinutes >= sleepMinutes && record.impulseCount == 0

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
        days, days.count { goals.met(it.record) }, phone, sleep, days.sumOf { it.record.impulseCount },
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
