package com.dopanest.app.tracking

import com.dopanest.app.core.DailyRecord

/** 하루 목표. 처음 값은 SPEC.md 4장의 시연용 목표다. */
data class Goals(val phoneMinutes: Int = 4 * 60, val sleepMinutes: Int = 7 * 60)

data class DayResult(
    val score: Int,
    val change: Int,
    val mood: Int,
    val eyeStage: Int,
    val loadStage: Int,
    val bodyStage: Int,
)

fun calculateDay(score: Int, record: DailyRecord, goals: Goals = Goals()): DayResult {
    val phone = timePoints(record.phoneMinutes - goals.phoneMinutes)
    val spend = if (record.impulseCount <= 0) 10 else (record.impulseCount * -5).coerceAtLeast(-10)
    val sleep = timePoints(goals.sleepMinutes - record.sleepMinutes)
    val change = phone + spend + sleep
    val newScore = (score + change).coerceIn(0, 100)
    return DayResult(newScore, change, (newScore / 20).coerceAtMost(4), stageOf(phone), record.impulseCount.coerceIn(0, 3), stageOf(sleep))
}

/** 목표를 지키면 +10, 어긴 시간이 1시간 미만이면 0, 그다음은 1시간마다 -5(최대 -10) */
private fun timePoints(overMinutes: Int) =
    if (overMinutes <= 0) 10 else (overMinutes / 60 * -5).coerceAtLeast(-10)

private fun stageOf(points: Int) = when (points) {
    10 -> 0
    0 -> 1
    -5 -> 2
    else -> 3
}
