package com.dopanest.app.tracking

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Card
import com.dopanest.app.core.Label
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PopUp
import com.dopanest.app.core.SubInk
import java.text.NumberFormat
import kotlinx.coroutines.delay

internal fun won(amount: Int) = NumberFormat.getIntegerInstance().format(amount) + "원"

/** 결제 알림이 오면 묻는다. 닫으면 세지 않는다. */
@Composable
fun PaymentPopUp(notice: Notice, onAnswer: (Boolean) -> Unit, onLater: () -> Unit) = PopUp(onLater, buttons = {
    PaintButton("필요했어요", { onAnswer(false) }, Modifier.weight(1f), main = false, size = 18)
    PaintButton("충동이에요", { onAnswer(true) }, Modifier.weight(1f), size = 18)
}) {
    Label(notice.note.ifEmpty { "꼭 필요했어?" }, 22)
    Label("${notice.what} ${won(notice.amount)}", 18, color = SubInk)
    if (notice.sort.isNotEmpty()) Label("AI 분석: ${notice.sort}", 15, color = Blue)
}

private const val AiWait = 25

/** 시연용. 알림이 와서 도파몬이 읽고 AI가 분석하기까지를 차례로 보여준다. */
@Composable
fun ReadingPopUp(example: Example, notices: List<Notice>, ai: Boolean, onNest: () -> Unit, onClose: () -> Unit) {
    var waited by remember(example) { mutableIntStateOf(0) }
    LaunchedEffect(example) { while (waited < AiWait) { delay(1000); waited++ } }
    // 너무 빨리 지나가면 보이지 않아서 읽는 모습을 2초는 보여준다.
    val read = notices.lastOrNull { it.time >= example.time }.takeIf { waited >= 2 }
    PopUp(onClose, buttons = {
        PaintButton("닫기", onClose, Modifier.weight(1f), main = false)
        if (read?.asking == true) PaintButton("질문 보기", onNest, Modifier.weight(1f))
    }) {
        Label("알림 읽기", 24)
        Step("1", "알림이 도착했습니다") {
            Label(example.title, 16, align = TextAlign.Start)
            Label(example.text, 15, color = SubInk, align = TextAlign.Start)
        }
        Step("2", if (read != null) "필요한 내용만 골라냈습니다" else if (waited < 8) "도파몬이 읽는 중입니다" else "같은 주문의 알림이라 하나로 합쳤습니다") {
            if (read != null) {
                Label("${read.kind.label} ${read.what}" + if (read.amount > 0) " ${won(read.amount)}" else "", 18, color = Blue, align = TextAlign.Start)
                Label("이름과 카드 정보는 저장하지 않습니다", 14, color = SubInk, align = TextAlign.Start)
            }
        }
        if (read != null) Step(
            "3", if (read.sort.isNotEmpty()) "AI가 분석했습니다" else if (!ai) "AI 이야기를 켜면 분석합니다" else if (waited < AiWait) "AI가 분석하는 중입니다" else "AI 분석을 받지 못했습니다",
        ) {
            if (read.sort.isNotEmpty()) Label("분류: ${read.sort}", 18, color = Blue, align = TextAlign.Start)
            if (read.note.isNotEmpty()) Label(read.note, 16, align = TextAlign.Start)
        }
        if (!example.real) Label("알림 접근이 꺼져 있어 앱 안에서만 읽었습니다", 14, color = SubInk)
    }
}

@Composable
private fun Step(number: String, title: String, content: @Composable ColumnScope.() -> Unit) = Row(Modifier.fillMaxWidth().animateContentSize(), Arrangement.spacedBy(12.dp)) {
    Label(number, 22, color = Blue)
    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
        Label(title, 17, align = TextAlign.Start)
        content()
    }
}

/** 최근 7일의 결제, 배달, 배송 알림. 나에게만 보인다. */
@Composable
fun NoticeCard(notices: List<Notice>) = Card {
    Label("결제와 배달 알림", 18)
    if (notices.isEmpty()) Label("최근 7일 동안 받은 알림이 없습니다", 15, Modifier.padding(vertical = 10.dp).fillMaxWidth(), SubInk)
    notices.asReversed().forEach { notice ->
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Label(notice.what, 16, align = TextAlign.Start)
                Label(
                    listOf("${notice.day.monthValue}월 ${notice.day.dayOfMonth}일", notice.kind.label, notice.sort).filter { it.isNotEmpty() }.joinToString(" "),
                    14, color = SubInk, align = TextAlign.Start,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (notice.amount > 0) Label(won(notice.amount), 16)
                if (notice.impulse != null) Label(if (notice.impulse) "충동 소비" else "필요한 소비", 14, color = if (notice.impulse) Blue else SubInk)
            }
        }
    }
}
