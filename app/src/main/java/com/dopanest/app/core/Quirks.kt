package com.dopanest.app.core

import androidx.annotation.DrawableRes
import com.dopanest.app.R
import com.dopanest.app.core.Cause.Phone
import com.dopanest.app.core.Cause.Sleep
import com.dopanest.app.core.Cause.Spend
import kotlin.random.Random

/** 못생겨지는 원인. SPEC.md 3장의 눈, 짐, 몸과 짝이다. */
enum class Cause { Phone, Spend, Sleep }

/**
 * 못생긴 모습의 조각. 원인마다 몇 개씩 겹쳐서 날마다 다른 얼굴이 된다. AI가 기록을 보고 고르고, AI가 없으면 아무거나 고른다.
 * 1단계는 캐릭터 그림만 바뀌고, 2단계부터 원인마다 하나, 3단계는 두 개가 붙는다.
 */
enum class Quirk(
    val cause: Cause, @DrawableRes val image: Int, val words: String,
    val onHead: Boolean = false, val behind: Boolean = false,
) {
    Cable(Phone, R.drawable.pet_quirk_cable, "충전선에 칭칭 감김"),
    Steam(Phone, R.drawable.pet_quirk_steam, "과열되어 귀에서 김이 남"),
    Badge(Phone, R.drawable.pet_quirk_badge, "이마에 알림 99개가 붙음"),
    Headset(Phone, R.drawable.pet_quirk_headset, "헤드폰을 벗지 못함", onHead = true),
    Battery(Phone, R.drawable.pet_quirk_battery, "배터리가 바닥남"),
    Bubbles(Phone, R.drawable.pet_quirk_bubbles, "읽지 않은 메시지가 따라다님"),

    Tag(Spend, R.drawable.pet_quirk_tag, "뿔에 할인 가격표가 달림"),
    Invoice(Spend, R.drawable.pet_quirk_invoice, "이마에 택배 송장이 붙음"),
    Bags(Spend, R.drawable.pet_quirk_bags, "쇼핑백에 둘러싸임"),
    Cup(Spend, R.drawable.pet_quirk_cup, "배달 음료를 놓지 못함"),
    Wallet(Spend, R.drawable.pet_quirk_wallet, "빈 지갑에서 나방이 나옴"),
    Tape(Spend, R.drawable.pet_quirk_tape, "볼에 포장 테이프가 붙음"),

    Snot(Sleep, R.drawable.pet_quirk_snot, "콧물 방울이 부풀어 오름"),
    Hair(Sleep, R.drawable.pet_quirk_hair, "머리에 까치집이 생김", onHead = true),
    Pillow(Sleep, R.drawable.pet_quirk_pillow, "볼에 베개 자국이 남음"),
    Blanket(Sleep, R.drawable.pet_quirk_blanket, "이불을 벗지 못함", behind = true),
    Cloud(Sleep, R.drawable.pet_quirk_cloud, "머리 위에 먹구름이 낌", onHead = true),
}

fun PetState.stageOf(cause: Cause) = when (cause) { Phone -> eyeStage; Spend -> loadStage; Sleep -> bodyStage }

private fun PetState.roomFor(cause: Cause) = (stageOf(cause) - 1).coerceAtLeast(0)

/** 지금 단계에서 고를 수 있는 조각 */
fun PetState.quirkChoices(): List<Quirk> = Quirk.entries.filter { roomFor(it.cause) > 0 }

/** [wanted]를 먼저 쓰고 모자라면 [random]으로 채운다. */
fun PetState.withQuirks(wanted: List<Quirk>, random: Random): PetState {
    val order = (wanted.filter { it in quirkChoices() } + quirkChoices().shuffled(random)).distinct()
    return copy(quirks = Cause.entries.flatMap { cause -> order.filter { it.cause == cause }.take(roomFor(cause)) }.toSet())
}

/** 모자나 왕관과 겹치는 조각은 잠깐 감춘다. */
val PetState.shownQuirks: List<Quirk>
    get() = quirks.filterNot { it.onHead && worn.any { id -> id in Headwear } }

/** 머리에 쓰는 아이템 */
val Headwear = setOf("hat", "mushroom", "leafhat", "beanie", "crown_leaf", "crown_fire", "crown_ice")
