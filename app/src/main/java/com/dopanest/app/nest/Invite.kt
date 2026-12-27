package com.dopanest.app.nest

import com.dopanest.app.core.Cause
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Quirk
import com.dopanest.app.core.wearing
import com.dopanest.app.core.worn
import com.dopanest.app.shop.clothes
import java.util.Base64
import java.util.zip.CRC32

// shortcut: 코드는 만든 순간의 모습만 담는다. 친구의 변화를 바로 보려면 Firebase 연결로 바꾼다.
private const val Prefix = "NEST-"
private val species = setOf("red", "green", "blue")

private fun checksum(text: String) = CRC32().apply { update(text.toByteArray()) }.value.toString(36)

/** 친구에게 보내는 초대 코드. 이름과 요괴 모습, 주간 비교에 쓸 값만 담는다. 사용 시간과 금액은 넣지 않고, 가장 어긴 습관의 종류만 넣는다. */
fun Member.toCode(): String {
    val p = pet
    val body = listOf(
        id, name, p.species, p.eyeStage, p.loadStage, p.bodyStage, p.bumps, p.itemId.orEmpty(), p.mood, if (p.bandage) 1 else 0, weekChange, p.growth,
        p.quirks.joinToString(",") { it.name }, week, days.coerceAtMost(7), weak?.name.orEmpty(), strong?.name.orEmpty(), madeAt,
    ).joinToString("\t")
    return Prefix + Base64.getUrlEncoder().withoutPadding().encodeToString("$body\t${checksum(body)}".toByteArray())
}

/** 메시지 전체를 붙여넣어도 코드를 찾아 읽는다. 잘못됐거나 고친 코드면 null이다. */
fun readCode(message: String): Member? = runCatching {
    val code = Regex("$Prefix([A-Za-z0-9_-]+)").find(message)!!.groupValues[1]
    val text = String(Base64.getUrlDecoder().decode(code))
    val body = text.substringBeforeLast("\t")
    require(checksum(body) == text.substringAfterLast("\t"))
    val part = body.split("\t")
    fun number(at: Int, range: IntRange) = part[at].toInt().also { require(it in range) }
    require((part.size in 12..13 || part.size == 18) && part[0].isNotEmpty() && part[1].length in 1..8 && part[2] in species)
    val pet = PetState(
        part[2], number(3, 0..3), number(4, 0..3), number(5, 0..3), number(6, 0..3), part[7].ifEmpty { null }, number(8, 0..4), number(9, 0..1) == 1, number(11, 0..3),
        part.getOrElse(12) { "" }.split(",").mapNotNull { name -> Quirk.entries.find { it.name == name } }.toSet(),
    )
    fun cause(at: Int) = Cause.entries.find { it.name == part.getOrNull(at) }
    Member(
        part[0], part[1], pet.wearing(pet.worn.filterTo(mutableSetOf()) { id -> clothes.any { it.id == id } }), number(10, -1000..1000),
        week = part.getOrNull(13)?.toLong() ?: 0, days = if (part.size > 14) number(14, 0..7) else 0, weak = cause(15), strong = cause(16),
        madeAt = part.getOrNull(17)?.toLong() ?: 0,
    )
}.getOrNull()
