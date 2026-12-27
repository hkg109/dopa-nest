package com.dopanest.app.talk

import com.dopanest.app.core.PetState
import com.dopanest.app.core.worn

/** AI가 하루에 한 번 미리 써 두는 상황별 대사. [ask]는 어떤 상황인지 AI에 알려주는 말이다. */
enum class Cue(val ask: String) {
    Tap1("둥지에서 주인이 톡 건드렸을 때. 기록에서 가장 눈에 띄는 일을 꺼낸다"),
    Tap2("또 건드렸을 때. 지금 네 모습을 두고 말한다"),
    Tap3("자꾸 건드렸을 때. 오늘 밤을 어떻게 보낼지 조른다"),
    Before("도깨비 재판에서 이번 주에 도파민에 가장 홀린 '홀림몬'으로 뽑혀 장난감 벌칙을 받기 직전"),
    Hit1("장난감으로 처음 맞은 순간. 열두 자 안팎"),
    Hit2("두 번째로 맞은 순간. 열두 자 안팎"),
    Hit3("마지막으로 세게 맞고 날아가는 순간. 열두 자 안팎"),
    After("벌칙이 끝나 주인을 탓하는 말. 반드시 '너 없이는 못 살아.'로 끝낸다"),
    Bruised("머리에 혹이 난 채 둥지로 돌아왔을 때"),
    Best("도깨비 재판에서 이번 주에 가장 반짝인 '반짝몬'으로 뽑혀 상을 받았을 때"),
}

/** 지금 모습에 맞는 대사. 도파몬을 누를 때마다 다음 대사로 넘어간다. AI가 쓴 [lines]가 없으면 정해 둔 말을 쓴다. */
fun petLines(pet: PetState, today: String = "", lines: Map<Cue, String> = emptyMap()): List<String> = buildList {
    if (today.isNotEmpty()) add(today)
    if (lines.isNotEmpty()) {
        if (pet.bumps > 0) lines[Cue.Bruised]?.let(::add)
        addAll(listOf(Cue.Tap1, Cue.Tap2, Cue.Tap3).mapNotNull(lines::get))
        return@buildList
    }
    if (pet.bumps > 0) add("네가 또 밤새 폰 봐서 나만 맞았잖아!")
    if ("hat" in pet.worn && pet.mood >= 3) add("봤지? 다 네 덕분이야!")
    if (pet.mood == 0) add("나 이제 너 없이는 못 살아.")
    if (pet.eyeStage >= 2) add("눈을 감아도 화면이 보여…")
    if (pet.loadStage >= 2) add(if (pet.loadStage == 3) "나 며칠째 못 씻었어… 파리가 따라와!" else "택배만 뜯고 나는 안 씻겨줘?")
    if (pet.bodyStage >= 2) add("너무 졸려서 살이 다 빠졌어… 제발 자자…")
    if (pet.bandage) add("반창고 붙였으니까 괜찮아. 아마도!")
    if (isEmpty()) {
        if (pet.mood >= 4) add("나 지금 반짝이지? 더 봐도 돼!")
        if (pet.mood >= 3) add("오늘 나 좀 예쁘지 않아?")
        add("오늘은 폰 말고 나 봐줘!")
        add("장바구니는 비우고 나는 채워줘.")
        add("오늘 밤엔 일찍 자자. 약속!")
    }
}
