package com.dopanest.app.tracking

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import android.provider.Settings
import com.dopanest.app.core.DailyRecord
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** 앱 화면 하나가 켜지거나([on]) 꺼진 기록. [app]이 null이면 폰 화면 전체가 꺼진 것이다. */
data class UseEvent(val time: Long, val app: String?, val window: String, val on: Boolean)

/** 하루의 자세한 기록. 도파몬과 이야기할 때만 쓴다. [apps]는 많이 쓴 앱부터 이름과 사용 시간(분)이다. */
data class DayDetail(
    val day: LocalDate, val record: DailyRecord, val apps: List<Pair<String, Int>>,
    /** 0시부터 5시까지 폰을 쓴 시간(분) */
    val nightMinutes: Int,
    val sleepFrom: LocalTime, val sleepTo: LocalTime,
    /** 잠들기 직전에 쓴 앱 */
    val lastApp: String?,
)

private const val TopApps = 6

/** DP-10 폰에 남은 사용 기록으로 하루를 잰다. */
class Usage(private val context: Context) {
    // Android 10부터 이름만 바뀐 함수라서, 8과 9에서도 되는 예전 함수를 쓴다.
    @Suppress("DEPRECATION")
    fun allowed(): Boolean = context.getSystemService(AppOpsManager::class.java)
        .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED

    fun openSettings() {
        val list = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        // 우리 앱의 스위치로 바로 가고, 안 되는 폰에서는 목록을 연다.
        runCatching { context.startActivity(Intent(list).setData(Uri.parse("package:${context.packageName}"))) }
            .onFailure { context.startActivity(list) }
    }

    /** [start]부터 [end]까지가 하루이고, [night]는 전날 밤 9시, [noon]은 잠을 재는 마지막 시각이다. */
    private class DayEvents(val events: List<UseEvent>, val ignored: Set<String>, val night: Long, val start: Long, val noon: Long, val end: Long) {
        val record get() = DailyRecord(
            phoneMinutes = usedMinutes(events, ignored, start, end),
            impulseCount = 0, // 소비는 여기서 재지 않는다. 직접 기록한 값을 계산할 때 넣는다
            sleepMinutes = sleepMinutes(events, night, noon),
        )
    }

    /** [day] 하루의 기록. 권한이 없거나 남은 기록이 없으면 null이다. */
    fun read(day: LocalDate): DailyRecord? = events(day)?.record

    fun detail(day: LocalDate): DayDetail? = events(day)?.run {
        val sleep = sleepRange(events, night, noon)
        fun time(at: Long) = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalTime()
        DayDetail(
            day, record,
            apps = appMinutes(events, ignored, start, end).take(TopApps).map { (app, minutes) -> nameOf(app) to minutes },
            nightMinutes = usedMinutes(events, ignored, start, minOf(start + 5 * 3_600_000, end)),
            sleepFrom = time(sleep.first), sleepTo = time(sleep.last),
            lastApp = events.lastOrNull { it.on && it.time < sleep.first && it.app !in ignored }?.app?.let(::nameOf),
        )
    }

    private fun nameOf(app: String): String =
        runCatching { context.packageManager.run { getApplicationLabel(getApplicationInfo(app, 0)).toString() } }.getOrDefault(app)

    private fun events(day: LocalDate): DayEvents? {
        if (!allowed()) return null
        fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val dayStart = at(day, 0)
        // 오늘을 재면 지금까지만 센다.
        val dayEnd = minOf(at(day.plusDays(1), 0), System.currentTimeMillis())
        val nightStart = at(day.minusDays(1), 21)

        val events = mutableListOf<UseEvent>()
        val found = context.getSystemService(UsageStatsManager::class.java).queryEvents(nightStart, dayEnd) ?: return null
        val event = UsageEvents.Event()
        while (found.getNextEvent(event)) {
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> events += UseEvent(event.timeStamp, event.packageName, event.className.orEmpty(), true)
                UsageEvents.Event.ACTIVITY_PAUSED -> events += UseEvent(event.timeStamp, event.packageName, event.className.orEmpty(), false)
                UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.DEVICE_SHUTDOWN -> events += UseEvent(event.timeStamp, null, "", false)
            }
        }
        if (events.none { it.time >= dayStart }) return null

        val home = context.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
        return DayEvents(events, setOfNotNull(context.packageName, home?.activityInfo?.packageName), nightStart, dayStart, minOf(at(day, 12), dayEnd), dayEnd)
    }
}

/** [from]부터 [to]까지 폰을 쓴 시간(분). [ignored] 앱은 뺀다. */
internal fun usedMinutes(events: List<UseEvent>, ignored: Set<String>, from: Long, to: Long): Int {
    val used = usedRanges(events.filter { it.app !in ignored }, from, to)
    return (used.sumOf { it.last - it.first } / 60_000).toInt()
}

/** 앱마다 쓴 시간(분). 많이 쓴 앱이 먼저다. */
internal fun appMinutes(events: List<UseEvent>, ignored: Set<String>, from: Long, to: Long): List<Pair<String, Int>> =
    (events.mapNotNull { it.app }.toSet() - ignored)
        .map { app -> app to usedMinutes(events.filter { it.app == null || it.app == app }, emptySet(), from, to) }
        .filter { it.second > 0 }.sortedByDescending { it.second }

/** [from]부터 [to]까지 폰을 쓰지 않은 가장 긴 구간 */
internal fun sleepRange(events: List<UseEvent>, from: Long, to: Long): LongRange {
    var longest = from..from
    var last = from
    for (range in usedRanges(events, from, to) + listOf(to..to)) {
        if (range.first - last > longest.last - longest.first) longest = last..range.first
        last = range.last
    }
    return longest
}

internal fun sleepMinutes(events: List<UseEvent>, from: Long, to: Long): Int =
    sleepRange(events, from, to).let { (it.last - it.first) / 60_000 }.toInt()

/** 화면이 하나라도 켜져 있던 구간들. 두 앱이 겹친 시간은 한 번만 센다. */
private fun usedRanges(events: List<UseEvent>, from: Long, to: Long): List<LongRange> {
    val ranges = mutableListOf<LongRange>()
    val open = mutableSetOf<Pair<String?, String>>()
    var start = 0L
    for (event in events.sortedBy { it.time }) {
        val wasOn = open.isNotEmpty()
        val window = event.app to event.window
        if (event.on) open += window else if (event.app == null) open.clear() else open -= window
        if (!wasOn && open.isNotEmpty()) start = event.time
        if (wasOn && open.isEmpty()) ranges += start..event.time
    }
    if (open.isNotEmpty()) ranges += start..to
    return ranges.map { it.first.coerceIn(from, to)..it.last.coerceIn(from, to) }.filter { it.last > it.first }
}
