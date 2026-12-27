package com.dopanest.app.tracking

import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Card
import com.dopanest.app.core.Cause
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Growth
import com.dopanest.app.core.Ink
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Plate
import com.dopanest.app.core.PopUp
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.growthName
import com.dopanest.app.core.look
import com.dopanest.app.core.painted
import com.dopanest.app.core.press
import com.dopanest.app.core.stageOf
import com.dopanest.app.pet.PetView
import com.dopanest.app.talk.AiPopUp
import com.dopanest.app.talk.PersonaPopUp

/** 내 요괴와 기록 연동 상태 */
@Composable
fun MyScreen(pet: PetState, name: String, days: Int, goals: Goals, persona: String, onPersona: (String) -> Unit, ai: Boolean, onAi: (Boolean) -> Unit, onGoal: () -> Unit, onRecords: () -> Unit) {
    val context = LocalContext.current
    val usage = remember { Usage(context) }
    var linked by remember { mutableStateOf(usage.allowed()) }
    var listening by remember { mutableStateOf(NoticeListener.allowed(context)) }
    var asking by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var explaining by remember { mutableStateOf(false) }
    // 설정에서 켜고 돌아오면 바로 바뀐다.
    LifecycleResumeEffect(Unit) {
        linked = usage.allowed()
        listening = NoticeListener.allowed(context)
        onPauseOrDispose { }
    }
    Page("도파민 일지", tabs = true) {
        Card {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                PetView(pet, Modifier.size(104.dp))
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    Label(name, 24, align = TextAlign.Start)
                    Label(pet.look, 16, color = SubInk, align = TextAlign.Start)
                }
            }
        }
        HabitCard(pet)
        GrowthCard(pet, days)
        Label("하루 약속", 20, Modifier.padding(top = 6.dp), Cream)
        Column(Modifier.fillMaxWidth().painted(corner = 20.dp)) {
            Link("스마트폰", "${duration(goals.phoneMinutes)} 이하", onGoal)
            Divider()
            Link("수면", "${duration(goals.sleepMinutes)} 이상", onGoal)
            Divider()
            Link("도파민 기록", "보기", onRecords)
        }
        Label("기록 연동", 20, Modifier.padding(top = 6.dp), Cream)
        Column(Modifier.fillMaxWidth().painted(corner = 20.dp)) {
            Link("스마트폰", if (linked) "연동 완료" else "연동하기", usage::openSettings)
            Divider()
            Link("수면", if (linked) "연동 완료" else "연동하기", usage::openSettings)
            Divider()
            Link("결제와 배달 알림", if (listening) "연동 완료" else "연동하기") { if (listening) NoticeListener.openSettings(context) else explaining = true }
            Divider()
            Link("Claude AI", if (ai) "켜짐" else "꺼짐") { if (ai) onAi(false) else asking = true }
            Divider()
            Link("도파몬 성격", "바꾸기") { editing = true }
        }
        Label("기록은 이 스마트폰에 저장됩니다\nClaude AI를 켜면 분석할 기록만 전송합니다", 15, Modifier.fillMaxWidth(), Cream)
    }
    if (asking) AiPopUp({ asking = false }) {
        onAi(true)
        asking = false
    }
    if (editing) PersonaPopUp(persona, { editing = false }) {
        onPersona(it)
        editing = false
    }
    if (explaining) PopUp({ explaining = false }, buttons = {
        PaintButton("닫기", { explaining = false }, Modifier.weight(1f), main = false)
        PaintButton("설정 열기", {
            explaining = false
            NoticeListener.openSettings(context)
        }, Modifier.weight(1f))
    }) {
        Label("결제와 배달 알림 연동", 22)
        Label("카드, 배달, 쇼핑 앱과 문자의 알림만 읽습니다\n가게와 금액만 저장하고 원문은 저장하지 않습니다", 16, color = SubInk)
    }
}

@Composable
private fun Link(name: String, value: String, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().press(value, onClick = onClick).height(56.dp).padding(horizontal = 18.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Label(name, 17)
        Label(value, 16, color = Blue)
    }

@Composable
private fun Divider() = Box(Modifier.padding(horizontal = 4.dp).fillMaxWidth().height(2.dp).background(Plate.White.shade))

/** 습관마다 요괴의 다른 부위가 변한다는 것을 보여준다. 말은 단계 0~3 순서다. */
private val habits = listOf(
    Triple("스마트폰", listOf("눈이 맑고 반짝임", "눈이 충혈됨", "한쪽 눈이 뿅 튀어나옴", "두 눈이 뿅 튀어나옴"), Cause.Phone),
    Triple("충동 소비", listOf("깨끗하고 깔끔함", "꼬질꼬질해짐", "날개가 찢어짐", "파리가 꼬임"), Cause.Spend),
    Triple("수면", listOf("몸이 탱탱함", "다크서클이 생김", "살이 조금 빠짐", "홀쭉하고 초점이 없음"), Cause.Sleep),
)

@Composable
private fun HabitCard(pet: PetState) = Card {
    Label("습관이 만든 변화", 18)
    habits.forEach { (name, words, cause) ->
        val stage = pet.stageOf(cause)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(name, 16, color = SubInk)
            Label(words[stage], 16, color = if (stage == 0) Blue else if (stage == 1) Ink else Color(0xFFB8431F))
        }
        pet.quirks.filter { it.cause == cause }.forEach { Label(it.words, 14, Modifier.fillMaxWidth(), SubInk, TextAlign.End) }
    }
}

/** 성장 단계와 다음 단계까지 남은 날 */
@Composable
private fun GrowthCard(pet: PetState, days: Int) = Card {
    val next = Growth.entries.getOrNull(pet.growth + 1)
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Label(pet.growthName, 18)
        Label(if (days == 0) "오늘 처음 만났습니다" else "함께한 지 ${days}일", 15, color = SubInk)
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
        Growth.entries.forEach { step ->
            val until = Growth.entries.getOrNull(step.ordinal + 1)?.fromDay ?: (step.fromDay + 1)
            val part = ((days + 1f - step.fromDay) / (until - step.fromDay)).coerceIn(0f, 1f)
            Box(Modifier.weight(1f).height(6.dp).drawBehind {
                val round = CornerRadius(size.height / 2)
                drawRoundRect(Plate.Sky.fill, cornerRadius = round)
                if (part > 0f) drawRoundRect(Blue, size = Size(size.width * part, size.height), cornerRadius = round)
            })
        }
    }
    Label(if (next == null) "다 자란 도파몬입니다" else "${next.label}까지 ${next.fromDay - days}일 남았습니다", 14, color = SubInk, align = TextAlign.Start)
}
