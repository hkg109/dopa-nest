package com.dopanest.app.share

import com.dopanest.app.core.Cause
import com.dopanest.app.tracking.DayLog
import com.dopanest.app.tracking.met
import com.dopanest.app.tracking.stages
import com.dopanest.app.tracking.weakSpot

/** 하루를 한 단어로 부르는 칭호의 갈래. 새벽 칭호는 시각까지 확인해야 해서 쓰지 않는다. */
private enum class Kind(val titles: List<String>, val phrases: List<String>) {
    Phone(
        listOf("알고리즘의 노예", "무한 스크롤 장인", "배터리의 천적", "화면 속 주민"),
        listOf("내 눈 못 봤어? 방금까지 여기 있었는데", "눈이 먼저 퇴근했어", "잠깐만, 눈 좀 다시 끼우고"),
    ),
    Spend(
        listOf("택배계의 큰손", "결제의 신", "할인에 약한 자", "지갑 다이어트 전문가"),
        listOf("꼬질꼬질해도 나는 나야", "날개는 잃었지만 웃음은 남았다", "지갑이 가벼우니 나도 가벼워"),
    ),
    Sleep(
        listOf("잠을 잊은 몬스터", "다크서클 수집가", "이불과의 불화", "수면 부채 보유자"),
        listOf("이불아, 오늘은 우리 화해하자", "지금 서서 자는 중이야", "다크서클도 패션이라면서"),
    ),
    Mixed(
        listOf("도파민 종합선물세트", "생활 패턴 미아", "오늘도 레전드"),
        listOf("망한 날은 웃음으로 넘긴다", "이 얼굴, 하루 만에 완성했어", "내일의 나에게 맡긴다"),
    ),
    Light(listOf("내일부터 갓생", "생활 패턴 미아"), listOf("거의 다 왔어. 내일은 반짝일 거야", "조금 흐트러졌지만 귀엽지?")),
    Good(
        listOf("도파민 청정구역", "갓생 입문자", "생활 습관 모범생", "알고리즘 해방자", "수면의 정석", "장바구니 수호자"),
        listOf("잘한 날은 자랑해도 돼", "오늘 나 좀 반짝이지?", "이 얼굴이 하루의 증거야"),
    ),
}

private fun DayLog.kind(): Kind {
    val heavy = stages().filterValues { it >= 2 }.keys
    return when {
        heavy.size > 1 -> Kind.Mixed
        heavy.size == 1 -> when (heavy.first()) { Cause.Phone -> Kind.Phone; Cause.Spend -> Kind.Spend; Cause.Sleep -> Kind.Sleep }
        stages().values.all { it == 0 } -> Kind.Good
        else -> Kind.Light
    }
}

/** 그날의 칭호. 기록을 고쳐도 어울리면 그대로 두고, 최근 세 번 쓴 칭호는 피한다. */
fun titleOf(log: DayLog, before: List<DayLog>): String {
    val all = log.kind().titles + when (log.pet?.mood) { 0 -> listOf("도파민에 홀린 자"); 4 -> if (log.kind() == Kind.Good) listOf("반짝이는 하루") else emptyList(); else -> emptyList() }
    if (log.title in all) return log.title
    val recent = before.takeLast(3).map { it.title }
    val fresh = all.filter { it !in recent }.ifEmpty { all }
    return fresh[Math.floorMod(log.day, fresh.size)]
}

/** 공유할 때만 쓰는 안전한 한마디. 기록이나 대화 내용은 들어가지 않는다. */
fun phraseOf(log: DayLog): String = log.kind().phrases.let { it[Math.floorMod(log.day, it.size)] }

/** 한 주에 받는 특별 칭호와 조건. 세 날 이상 기록한 주에만 준다. */
fun awardsOf(week: List<DayLog>, before: List<DayLog>): List<String> = buildList {
    if (week.size < 3) return@buildList
    fun always(cause: Cause) = week.all { it.stages().getValue(cause) == 0 }
    val met = week.count { it.met() }
    if (met == week.size) add("꾸준함의 달인")
    if (before.size >= 3 && met * before.size >= (before.count { it.met() } + 2) * week.size) add("개과천선상")
    if (week.dropLast(1).any { (it.pet?.mood ?: 2) <= 1 } && (week.last().pet?.mood ?: 2) >= 3) add("부활의 아이콘")
    if (always(Cause.Phone)) add("알고리즘 해방상")
    if (always(Cause.Sleep)) add("수면요정상")
    if (always(Cause.Spend)) add("지갑방어상")
}

/** 한 주를 대표하는 칭호 하나 */
fun weekTitle(week: List<DayLog>, before: List<DayLog>): String = awardsOf(week, before).firstOrNull() ?: when (weakSpot(week)) {
    Cause.Phone -> "알고리즘과 함께한 한 주"
    Cause.Spend -> "장바구니와 씨름한 한 주"
    Cause.Sleep -> "이불이 그리웠던 한 주"
    null -> "도파민 청정 주간"
}
