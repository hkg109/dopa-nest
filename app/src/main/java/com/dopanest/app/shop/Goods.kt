package com.dopanest.app.shop

import com.dopanest.app.R
import com.dopanest.app.core.PetState
import com.dopanest.app.core.wearing
import com.dopanest.app.core.worn
import com.dopanest.app.hit.DuckId

enum class Slot(val label: String) { Head("머리"), Eyes("눈"), Neck("목"), Ear("귀"), Back("등"), Hand("손") }

/** [slot]이 있으면 요괴에게 입히는 아이템이다. 가격은 SPEC.md 7장의 [가정]이다. */
data class Goods(val id: String, val name: String, val info: String, val price: Int, val image: Int, val slot: Slot? = null)

const val UndoId = "undo"
const val BestHatId = "hat"

val goods = listOf(
    Goods("ribbon", "노란 리본", "귀에 착용하는 아이템", 100, R.drawable.shop_ribbon, Slot.Ear),
    Goods("mushroom", "버섯 모자", "머리에 착용하는 아이템", 200, R.drawable.shop_mushroom, Slot.Head),
    Goods("glasses", "빨간 안경", "눈에 착용하는 아이템", 150, R.drawable.shop_glasses, Slot.Eyes),
    Goods(DuckId, "고무 오리", "벌칙 시간에 쓰는 도구", 50, R.drawable.hit_toy_duck),
    Goods("toy_pie", "생크림 파이", "벌칙 시간에 쓰는 도구", 150, R.drawable.hit_toy_pie),
    Goods(UndoId, "되돌리기 물약", "모습만 회복, 주 1회 사용", 100, R.drawable.shop_undo),
    Goods("bell", "방울 목걸이", "목에 착용하는 아이템", 150, R.drawable.shop_bell, Slot.Neck),
    Goods("wings", "나비 날개", "등에 착용하는 아이템", 300, R.drawable.shop_wings, Slot.Back),
    Goods("orb", "여우 구슬", "손에 드는 아이템", 300, R.drawable.shop_orb, Slot.Hand),
)

/** 돈으로 살 수 없는 베스트 한정 아이템 */
val bestHat = Goods(BestHatId, "도깨비 감투", "주간 베스트 한정 아이템", 0, R.drawable.shop_hat, Slot.Head)

val clothes = goods.filter { it.slot != null } + bestHat

/** 입고 있으면 벗고, 아니면 입는다. 같은 자리의 아이템은 바뀐다. */
fun PetState.toggled(itemId: String): PetState {
    if (itemId in worn) return wearing(worn - itemId)
    val slot = clothes.first { it.id == itemId }.slot
    return wearing(worn.filterTo(mutableSetOf()) { id -> clothes.find { it.id == id }?.slot != slot } + itemId)
}
