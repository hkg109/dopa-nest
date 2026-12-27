package com.dopanest.app.core

/** 하루 기록. 실제 측정과 시연용 입력이 모두 이 형태를 쓴다. */
data class DailyRecord(
    val phoneMinutes: Int,
    val impulseCount: Int,
    val sleepMinutes: Int,
)
