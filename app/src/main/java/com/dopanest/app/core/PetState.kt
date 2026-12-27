package com.dopanest.app.core

/** 요괴의 모습. 값의 뜻은 docs/SPEC.md 3장에 있다. */
data class PetState(
    val species: String,
    val eyeStage: Int = 0,
    val loadStage: Int = 0,
    val bodyStage: Int = 0,
    val bumps: Int = 0,
    val itemId: String? = null,
    val mood: Int = 2,
    val bandage: Boolean = false,
    /** 성장 단계 0(유아기)~3(성체). 함께 지낸 날수로만 정하고 점수와는 상관없다. */
    val growth: Int = 3,
    /** 못생긴 모습의 조각들. 단계가 0인 원인의 조각은 없다. */
    val quirks: Set<Quirk> = emptySet(),
)

/** 성장 단계의 이름과 시작하는 날 [가정] */
enum class Growth(val label: String, val fromDay: Int) { Baby("유아기", 0), Child("아동기", 3), Teen("청소년기", 7), Adult("성체", 14) }

fun growthOf(days: Int) = Growth.entries.last { days >= it.fromDay || it == Growth.Baby }

val PetState.growthName get() = Growth.entries[growth].label

/** 착용한 아이템들. itemId 하나에 쉼표로 이어 적는다. 예: "ribbon,wings" */
val PetState.worn: Set<String> get() = itemId?.split(",")?.toSet().orEmpty()

fun PetState.wearing(items: Set<String>) = copy(itemId = items.joinToString(",").ifEmpty { null })

/** 친구에게도 보여주는 말. 점수 대신 전체 모습만 알려준다. */
val PetState.look: String
    get() = when (mood) {
        0 -> "도파민에 홀린 도파몬"
        1 -> "못생긴 도파몬"
        2 -> "평범한 도파몬"
        3 -> "예쁜 도파몬"
        else -> "반짝이는 도파몬"
    }
