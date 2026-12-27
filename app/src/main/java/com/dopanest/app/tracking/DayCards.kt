package com.dopanest.app.tracking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Cause
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.Label
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PetState
import com.dopanest.app.core.PopUp
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.painted
import com.dopanest.app.core.press

private fun DailyRecord.withImpulses(extra: Int) = copy(impulseCount = impulseCount + extra)

/** 둥지의 두 카드. 왼쪽은 어제 기록이 남긴 모습, 오른쪽은 오늘 약속의 진행 상황이다. */
@Composable
fun DayCards(trace: DayLog?, today: DailyRecord?, goals: Goals, impulses: Int, modifier: Modifier, onTrace: () -> Unit, onToday: () -> Unit) =
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        SmallCard("어제의 흔적", onTrace) {
            if (trace == null) Label("하루가 지나면 남아요", 14, color = SubInk)
            else {
                val worst = reasons(trace, goals).maxBy { it.stage }
                Label(if (worst.stage == 0) "모두 지켰어요" else worst.look, 15)
                Label(trace.title, 14, color = Blue)
            }
        }
        SmallCard("오늘의 약속", onToday) {
            if (today == null) Label("눌러서 연동하기", 14, color = SubInk)
            else {
                val now = today.withImpulses(impulses)
                Label("폰 ${progress(Cause.Phone, now, goals)}", 14)
                Label("소비 ${progress(Cause.Spend, now, goals)}", 14)
            }
        }
    }

@Composable
private fun RowScope.SmallCard(title: String, onClick: () -> Unit, content: @Composable () -> Unit) = Column(
    Modifier.weight(1f).height(96.dp).press(title, onClick = onClick).painted(corner = 18.dp).padding(12.dp, 10.dp),
    Arrangement.spacedBy(3.dp),
) {
    Label(title, 17)
    content()
}

/** 부위마다 왜 이런 모습이 됐고 어떻게 돌아오는지 알려준다. */
@Composable
fun TracePopUp(trace: DayLog?, pet: PetState, goals: Goals, onRecords: () -> Unit, onClose: () -> Unit) = PopUp(onClose, {
    PaintButton("기록 보기", onRecords, Modifier.weight(1f), main = false)
    PaintButton("확인", onClose, Modifier.weight(1f))
}) {
    Label("어제의 흔적", 22)
    if (trace == null) Label("하루가 지나면 어제의 기록이 몸에 남아요", 15, color = SubInk)
    else reasons(trace, goals).forEach { reason ->
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
            Label("${partOf.getValue(reason.cause)} · ${reason.look}", 16)
            Label("${reason.record} (약속 ${reason.goal}) · ${reason.gap}", 14, color = SubInk)
            pet.extras(reason.cause).forEach { Label(it, 14, color = SubInk) }
            Label(reason.recover, 13, color = Blue)
        }
    }
}

@Composable
fun TodayPopUp(today: DailyRecord, goals: Goals, impulses: Int, onRecords: () -> Unit, onClose: () -> Unit) = PopUp(onClose, {
    PaintButton("기록 보기", onRecords, Modifier.weight(1f), main = false)
    PaintButton("확인", onClose, Modifier.weight(1f))
}) {
    Label("오늘의 약속", 22)
    Cause.entries.forEach { cause ->
        Label("${habitOf.getValue(cause)} ${goalOf(cause, goals)}", 16)
        Label(progress(cause, today.withImpulses(impulses), goals), 14, color = SubInk)
    }
}
