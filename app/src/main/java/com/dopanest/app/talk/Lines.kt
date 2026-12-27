package com.dopanest.app.talk

import com.dopanest.app.core.PetState
import com.dopanest.app.core.worn

/** 지금 모습에 맞는 대사. 요괴를 누를 때마다 다음 대사로 넘어간다. */
fun petLines(pet: PetState): List<String> = buildList {
    if (pet.bumps > 0) add("네가 또 밤새 폰 봐서 나만 맞았잖아!")
    if ("hat" in pet.worn && pet.mood >= 3) add("봤지? 다 네 덕분이야!")
    if (pet.mood == 0) add("나 이제 너 없이는 못 살아.")
    if (pet.eyeStage >= 2) add("눈을 감아도 화면이 보여…")
    if (pet.loadStage >= 2) add("택배 또 왔어! 이거 우리 거 맞아?")
    if (pet.bodyStage >= 2) add("나 녹는 중이야… 제발 자자…")
    if (pet.bandage) add("반창고 붙였으니까 괜찮아. 아마도!")
    if (isEmpty()) {
        if (pet.mood >= 4) add("나 지금 반짝이지? 더 봐도 돼!")
        if (pet.mood >= 3) add("오늘 나 좀 예쁘지 않아?")
        add("오늘은 폰 말고 나 봐줘!")
        add("장바구니는 비우고 나는 채워줘.")
        add("오늘 밤엔 일찍 자자. 약속!")
    }
}
