package com.dopanest.app.tracking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Card
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.DeepBlue
import com.dopanest.app.core.Ink
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.Plate
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.painted
import com.dopanest.app.core.press

/** 둥지에 놓는 오늘의 기록. [today]가 null이면 아직 연동하지 않았거나 남은 기록이 없다. */
@Composable
fun TodayCard(today: DailyRecord?, goals: Goals, impulses: Int, modifier: Modifier, onOpen: (() -> Unit)?, onLink: () -> Unit) {
    val onClick = if (today == null) onLink else onOpen
    Card(if (onClick == null) modifier else modifier.press("기록 보기", onClick = onClick)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label("오늘의 기록", 18)
            if (onClick != null) Label(if (today == null) "연동하기" else "자세히", 16, color = Blue)
        }
        if (today == null) Label("사용 기록을 연동하면 스마트폰과 수면을 자동으로 기록합니다", 15, Modifier.fillMaxWidth(), SubInk, TextAlign.Start)
        else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            Metric("스마트폰", duration(today.phoneMinutes), "약속 ${duration(goals.phoneMinutes)}", today.phoneMinutes, goals.phoneMinutes, Modifier.weight(1f))
            Metric("수면", duration(today.sleepMinutes), "약속 ${duration(goals.sleepMinutes)}", today.sleepMinutes, goals.sleepMinutes, Modifier.weight(1f))
            Metric("충동 소비", "${today.impulseCount + impulses}건", "약속 0건", null, 0, Modifier.weight(0.8f))
        }
    }
}

@Composable
private fun Metric(name: String, value: String, goal: String, now: Int?, target: Int, modifier: Modifier) = Column(modifier, Arrangement.spacedBy(2.dp)) {
    Label(name, 14, color = SubInk, align = TextAlign.Start)
    Label(value, 17, align = TextAlign.Start)
    if (now != null) Box(
        Modifier.padding(vertical = 3.dp).fillMaxWidth().height(5.dp).drawBehind {
            val round = CornerRadius(size.height / 2)
            drawRoundRect(Plate.Sky.fill, cornerRadius = round)
            drawRoundRect(Blue, size = size.copy(width = size.width * (now.toFloat() / target).coerceIn(0f, 1f)), cornerRadius = round)
        },
    ) else Box(Modifier.height(11.dp))
    Label(goal, 13, color = SubInk, align = TextAlign.Start)
}

/** 내 기록. 나에게만 보이고 친구에게는 보이지 않는다. */
@Composable
fun RecordsScreen(
    today: DailyRecord?, goals: Goals, history: List<DayLog>, impulses: Int, notices: List<Notice>,
    onImpulse: (count: Int) -> Unit, onGoal: () -> Unit, onLink: () -> Unit, onDone: () -> Unit,
) = Page("도파민 기록", onDone) {
    TodayCard(today, goals, impulses, Modifier, onOpen = null, onLink = onLink)
    Card {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Label("오늘의 충동 소비", 18, align = TextAlign.Start)
                Label("꼭 필요하지 않았던 소비를 기록하세요", 14, color = SubInk, align = TextAlign.Start)
            }
            Stepper("충동 소비", "${impulses}건", 56, impulses > 0, true) { onImpulse(it) }
        }
    }
    Card {
        var sleep by remember { mutableStateOf(false) }
        Label("최근 7일", 18)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Choice("스마트폰", !sleep, Modifier.weight(1f)) { sleep = false }
            Choice("수면", sleep, Modifier.weight(1f)) { sleep = true }
        }
        val days = remember(history) { history.takeLast(7) }
        if (days.isEmpty()) Label("하루가 지나면 그래프가 표시됩니다", 15, Modifier.padding(vertical = 24.dp).fillMaxWidth(), SubInk)
        else if (sleep) WeekChart(days, goals.sleepMinutes) { it.sleepMinutes }
        else WeekChart(days, goals.phoneMinutes) { it.phoneMinutes }
    }
    NoticeCard(notices)
    PaintButton("약속 정하기", onGoal, Modifier.fillMaxWidth(), main = false)
}

@Composable
private fun Choice(name: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) =
    Box(modifier.height(44.dp).press(onClick = onClick).painted(if (on) Plate.Pick else Plate.Field, 12.dp), Alignment.Center) {
        Label(name, 16, color = if (on) DeepBlue else Ink)
    }

/** 빼기와 더하기 버튼. 누를 때마다 [onStep]에 -1이나 1을 준다. */
@Composable
internal fun Stepper(name: String, value: String, wide: Int, canLess: Boolean, canMore: Boolean, onStep: (Int) -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Step("-", "$name 줄이기", canLess) { onStep(-1) }
        Label(value, 18, Modifier.width(wide.dp))
        Step("+", "$name 늘리기", canMore) { onStep(1) }
    }

@Composable
private fun Step(sign: String, action: String, enabled: Boolean, onClick: () -> Unit) = Box(
    Modifier.size(48.dp).semantics { contentDescription = action }.press(enabled = enabled, onClick = onClick).padding(3.dp).painted(if (enabled) Plate.Field else Plate.Off, 12.dp),
    Alignment.Center,
) { Label(sign, 22, color = if (enabled) Blue else SubInk) }
