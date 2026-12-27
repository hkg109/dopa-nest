package com.dopanest.app.tracking

import com.dopanest.app.tracking.NoticeKind.Food
import com.dopanest.app.tracking.NoticeKind.Parcel
import com.dopanest.app.tracking.NoticeKind.Pay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoticesTest {
    private val all = setOf(Pay, Food, Parcel)
    private fun read(text: String, kinds: Set<NoticeKind> = all) = parseNotice(kinds, text, 0)?.let { Triple(it.kind, it.what, it.amount) }

    @Test
    fun `결제 알림에서 가게와 금액만 뽑는다`() {
        assertEquals(Triple(Pay, "달밤치킨", 23000), read("[Web발신] 신한카드(1234)승인 홍*동 23,000원 일시불 12/27 22:41 달밤치킨 누적1,234,000원"))
        assertEquals(Triple(Pay, "구름옷장", 89000), read("KB국민카드1234승인 홍*동님 89,000원 일시불 12/27 01:12 구름옷장 사용"  .removeSuffix(" 사용")))
        assertEquals(Triple(Pay, "숲속커피", 4500), read("4,500원 결제 숲속커피 | 토스뱅크 체크카드 잔액 120,000원"))
        assertEquals(Triple(Pay, "가게", 9900), read("결제 완료 9,900원"))
    }

    @Test
    fun `결제가 아닌 돈 이야기는 버린다`() {
        for (text in listOf(
            "신한카드 승인취소 홍*동 23,000원 달밤치킨", "승인거절 23,000원 한도초과", "입금 50,000원 홍길동", "(광고) 오늘만 9,900원 결제 혜택",
            "결제 인증번호 [123456] 23,000원", "12월 카드 결제 예정 금액 540,000원", "오늘 저녁에 만날래?",
        )) assertNull(text, read(text))
    }

    @Test
    fun `배달과 배송 알림을 알아본다`() {
        assertEquals(Triple(Food, "달밤치킨", 0), read("달밤치킨 라이더가 음식을 가지고 출발했습니다"))
        assertEquals(Triple(Parcel, "구름옷장 겨울 후드티", 0), read("구름옷장 주문하신 겨울 후드티 배송이 시작되었습니다"))
        assertNull(read("첫 주문 무료배달 쿠폰이 도착했어요", setOf(Food)))
        assertNull(read("23,000원 결제 달밤치킨", setOf(Food)))
    }

    @Test
    fun `이름과 전화번호와 주소는 남기지 않는다`() =
        assertEquals(Triple(Parcel, "겨울 후드티", 0), read("홍길동님 겨울 후드티 상품이 010-1234-5678 서울시 강남구 테헤란로 12길 문앞에 배송 완료"))

    @Test
    fun `이어서 온 같은 알림은 하나로 합친다`() {
        val minute = 60_000L
        fun pay(at: Long, amount: Int) = Notice(Pay, at, "달밤치킨", amount)
        fun food(at: Long) = Notice(Food, at, "달밤치킨")
        val list = listOf(pay(0, 23000), pay(minute, 23000), pay(minute, 5000), pay(3 * minute, 23000), food(0), food(40 * minute), food(200 * minute))
            .fold(emptyList<Notice>()) { all, one -> all.adding(one) }
        assertEquals(listOf(pay(0, 23000), pay(minute, 5000), pay(3 * minute, 23000), food(0), food(200 * minute)), list)
    }

    @Test
    fun `저장했다가 읽으면 그대로다`() {
        val list = listOf(Notice(Pay, 5, "달밤치킨", 23000, impulse = true, sort = "배달 음식", note = "또 치킨?"), Notice(Food, 9, "숲속커피"))
        assertEquals(list, noticesOf(list.toText()))
    }
}
