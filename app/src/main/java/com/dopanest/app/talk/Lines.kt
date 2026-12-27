package com.dopanest.app.talk

import com.dopanest.app.core.PetState

/**
 * 도파몬이 말하는 상황. [ask]가 있으면 AI가 하루에 한 번 미리 써 두고, 없으면 늘 [says]의 말을 쓴다.
 * AI가 꺼져 있거나 답을 못 받으면 모든 상황에서 [says]의 말을 쓴다.
 */
enum class Cue(val ask: String? = null) {
    First, Morning, Missed, Grown, Poke, Phone, Spend, Sleep, Good, Streak, Recovered, NewItem, Visit, Trial, Worst,
    Tap1("둥지에서 사용자가 톡 건드렸을 때. 기록에서 가장 눈에 띄는 일을 꺼낸다"),
    Tap2("또 건드렸을 때. 지금 네 모습을 두고 말한다"),
    Tap3("한 번 더 건드렸을 때. 오늘 밤을 어떻게 보낼지 조른다"),
    Before("도깨비 재판에서 이번 주에 도파민에 가장 홀린 '홀림몬'으로 뽑혀 장난감 벌칙을 받기 직전"),
    Hit1("장난감으로 처음 맞은 순간. 열두 자 안팎"),
    Hit2("두 번째로 맞은 순간. 열두 자 안팎"),
    Hit3("마지막으로 세게 맞고 날아가는 순간. 열두 자 안팎"),
    After("벌칙이 끝나 사용자를 장난스럽게 탓하는 말. 반드시 '너 없이는 못 살아.'로 끝낸다"),
    Bruised("머리에 혹이 난 채 둥지로 돌아왔을 때"),
    Best("도깨비 재판에서 이번 주에 가장 반짝인 '반짝몬'으로 뽑혀 상을 받았을 때"),
}

/** AI에게 부탁하는 상황 */
val askedCues = Cue.entries.filter { it.ask != null }

/**
 * 둥지에서 차례로 하는 말. 도파몬을 누를 때마다 다음 말로 넘어간다.
 * [greet]는 방금 일어난 일(첫 접속, 성장, 회복 등)이고, [today]와 [lines]는 AI가 쓴 말이다.
 */
fun petLines(pet: PetState, today: String = "", lines: Map<Cue, String> = emptyMap(), greet: Cue? = null): List<String> = buildList {
    if (greet != null) add(pet.says(greet))
    if (today.isNotEmpty()) add(today)
    if (pet.bumps > 0) add(lines[Cue.Bruised] ?: pet.says(Cue.Bruised))
    if (lines.isEmpty()) {
        if (pet.eyeStage >= 2) add(pet.says(Cue.Phone))
        if (pet.loadStage >= 2) add(pet.says(Cue.Spend))
        if (pet.bodyStage >= 2) add(pet.says(Cue.Sleep))
        if (pet.mood >= 3 && pet.eyeStage + pet.loadStage + pet.bodyStage == 0) add(pet.says(Cue.Good))
    }
    listOf(Cue.Tap1, Cue.Tap2, Cue.Tap3).forEach { add(lines[it] ?: pet.says(it)) }
}.distinct()
