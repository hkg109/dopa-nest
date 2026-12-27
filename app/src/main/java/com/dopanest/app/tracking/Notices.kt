package com.dopanest.app.tracking

import android.content.Context
import com.dopanest.app.tracking.NoticeKind.Food
import com.dopanest.app.tracking.NoticeKind.Parcel
import com.dopanest.app.tracking.NoticeKind.Pay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class NoticeKind(val label: String) { Pay("결제"), Food("배달"), Parcel("배송") }

/**
 * 알림에서 뽑아낸 것. 알림 원문은 저장하지 않는다. [what]은 가게나 상품 이름이다.
 * [impulse]는 내가 고른 답이고, [sort]와 [note]는 AI가 분석한 종류와 한마디다.
 */
data class Notice(
    val kind: NoticeKind, val time: Long, val what: String, val amount: Int = 0,
    val impulse: Boolean? = null, val sort: String = "", val note: String = "",
) {
    val day: LocalDate get() = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()

    /** 결제만 충동 소비인지 묻는다. 배달과 배송까지 물으면 같은 소비를 두 번 세게 된다. */
    val asking get() = kind == Pay && impulse == null
}

private val Amount = Regex("""(\d{1,3}(?:,\d{3})+|\d+)\s*원""")
private val Total = Regex("""(누적|잔액|잔여|한도|총|합계)\S*\s*[\d,]+\s*원""")
private val NotPaid = Regex("취소|거절|실패|입금|광고|환불|예정|인증|한도초과|쿠폰|이벤트")
private val Ad = Regex("광고|쿠폰|할인|혜택|이벤트|무료|특가|적립|리뷰|취소")
private val FoodStep = Regex("(배달|조리|라이더|주문|픽업).*(접수|시작|출발|완료|도착|준비)")
private val ParcelStep = Regex("(배송|택배|상품|물품).*(출발|시작|완료|도착|발송|예정)")

/** 알림 글에서 기록할 것만 뽑는다. [kinds]에 없는 종류이거나 광고면 null이다. */
internal fun parseNotice(kinds: Set<NoticeKind>, text: String, time: Long): Notice? {
    val line = text.replace(Regex("\\s+"), " ").replace("[Web발신]", "").trim()
    if (Pay in kinds && ("승인" in line || "결제" in line) && !NotPaid.containsMatchIn(line)) {
        val paid = line.replace(Total, " ")
        val amount = Amount.find(paid)?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull()
        if (amount != null && amount > 0) {
            // 카드 문자는 결제 시각 뒤에 가게 이름이 온다.
            val shop = nameIn(paid.substringAfterLast(Regex("""\d{1,2}:\d{2}""").find(paid)?.value ?: "\n", "")).ifEmpty { nameIn(paid) }
            return Notice(Pay, time, shop.ifEmpty { "가게" }, amount)
        }
    }
    if (Ad.containsMatchIn(line)) return null
    val kind = if (Parcel in kinds && ParcelStep.containsMatchIn(line)) Parcel else if (Food in kinds && FoodStep.containsMatchIn(line)) Food else return null
    return Notice(kind, time, nameIn(line).ifEmpty { kind.label })
}

private val Private = Regex("""님|\*|\d|카드|뱅크|은행|https?:|[시군구읍동로길]$|아파트|빌라|오피스텔""")
private val Common = Regex("승인|결제|완료|일시불|할부|체크|신용|주문|배달|배송|택배|접수|출발|도착|시작|조리|라이더|픽업|준비|발송|예정|고객|상품|물품|오늘|내일|곧|문앞|문 앞|안전하게|안내|되었|됐|했|음식|가지고|위해|습니다|입니다|합니다|해요|어요")

/** 이름, 전화번호, 주소, 카드 번호로 보이는 낱말을 모두 버리고 가게나 상품 이름만 남긴다. */
private fun nameIn(text: String): String = text.split(Regex("[\\s\\[\\]()<>·|:,!.'\"]+"))
    .filter { it.isNotEmpty() && !Private.containsMatchIn(it) && !Common.containsMatchIn(it) }
    .joinToString(" ") { it.removeSuffix("에서") }.take(20).trim()

private const val MergePay = 2 * 60_000L
private const val MergeFood = 3 * 3_600_000L
private const val MergeParcel = 20 * 3_600_000L
private const val KeptNotices = 60

/** 새 알림을 더한다. 같은 결제나 주문의 알림이 이어서 오면 하나로 합친다. */
internal fun List<Notice>.adding(new: Notice): List<Notice> {
    val same = any { old ->
        old.kind == new.kind && when (new.kind) {
            Pay -> old.amount == new.amount && new.time - old.time < MergePay
            Food -> new.time - old.time < MergeFood
            Parcel -> old.what == new.what && new.time - old.time < MergeParcel
        }
    }
    return if (same) this else (this + new).takeLast(KeptNotices)
}

internal fun List<Notice>.toText() = joinToString("\n") { n ->
    listOf(n.kind.name, n.time, n.what, n.amount, n.impulse ?: "", n.sort, n.note).joinToString("\t") { it.toString().replace(Regex("[\\t\\n]"), " ") }
}

internal fun noticesOf(text: String): List<Notice> = text.lines().mapNotNull { line ->
    runCatching {
        val (kind, time, what, amount, impulse) = line.split("\t")
        Notice(NoticeKind.valueOf(kind), time.toLong(), what, amount.toInt(), impulse.toBooleanStrictOrNull(), line.split("\t")[5], line.split("\t")[6])
    }.getOrNull()
}

/** 알림에서 뽑은 기록. 앱이 꺼져 있을 때도 [NoticeListener]가 적으므로 [com.dopanest.app.core.AppStorage]와 따로 저장한다. */
class Notices private constructor(context: Context) {
    private val file = context.getSharedPreferences("notices", Context.MODE_PRIVATE)
    private val _list = MutableStateFlow(noticesOf(file.getString("list", "").orEmpty()))
    val list = _list.asStateFlow()

    fun add(notice: Notice) = change { it.adding(notice) }

    fun replace(old: Notice, new: (Notice) -> Notice) = change { list -> list.map { if (it.time == old.time && it.kind == old.kind) new(it) else it } }

    fun remove(notice: Notice) = change { list -> list.filterNot { it.kind == notice.kind && it.what == notice.what && it.amount == notice.amount } }

    fun clear() = change { emptyList() }

    @Synchronized
    private fun change(transform: (List<Notice>) -> List<Notice>) {
        _list.update(transform)
        file.edit().putString("list", _list.value.toText()).apply()
    }

    companion object {
        @Volatile private var made: Notices? = null
        fun of(context: Context): Notices = made ?: synchronized(this) { made ?: Notices(context.applicationContext).also { made = it } }
    }
}
