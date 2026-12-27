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
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Growth
import com.dopanest.app.core.Ink
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Plate
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.growthName
import com.dopanest.app.core.look
import com.dopanest.app.core.painted
import com.dopanest.app.core.press
import com.dopanest.app.pet.PetView

/** 내 요괴와 기록 연동 상태 */
@Composable
fun MyScreen(pet: PetState, name: String, days: Int, goals: Goals, onGoal: () -> Unit, onRecords: () -> Unit) {
    val context = LocalContext.current
    val usage = remember { Usage(context) }
    var linked by remember { mutableStateOf(usage.allowed()) }
    // 설정에서 켜고 돌아오면 바로 바뀐다.
    LifecycleResumeEffect(Unit) {
        linked = usage.allowed()
        onPauseOrDispose { }
    }
    Page("MY", tabs = true) {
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
        Label("하루 목표", 20, Modifier.padding(top = 6.dp), Cream)
        Column(Modifier.fillMaxWidth().painted(corner = 20.dp)) {
            Link("스마트폰 사용", "${duration(goals.phoneMinutes)} 이하", onGoal)
            Divider()
            Link("수면", "${duration(goals.sleepMinutes)} 이상", onGoal)
            Divider()
            Link("내 기록", "보기", onRecords)
        }
        Label("기록 연동", 20, Modifier.padding(top = 6.dp), Cream)
        Column(Modifier.fillMaxWidth().painted(corner = 20.dp)) {
            Link("스마트폰 사용 시간", if (linked) "연동 완료" else "연동하기", usage::openSettings)
            Divider()
            Link("수면 시간", if (linked) "연동 완료" else "연동하기", usage::openSettings)
            Divider()
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 18.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Label("결제 알림", 17)
                Label("준비 중", 16, color = SubInk)
            }
        }
        Label("기록은 이 휴대폰에서만 처리하며 외부로 전송하지 않습니다", 15, Modifier.fillMaxWidth(), Cream)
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
private val habits = listOf<Triple<String, List<String>, (PetState) -> Int>>(
    Triple("스마트폰", listOf("눈이 맑고 반짝임", "눈이 조금 피곤함", "눈이 어질어질함", "눈이 화면으로 변함")) { it.eyeStage },
    Triple("소비", listOf("짐 없이 깔끔함", "짐이 조금 생김", "택배가 쌓임", "택배에 파묻힘")) { it.loadStage },
    Triple("수면", listOf("몸이 탱탱함", "몸이 조금 지침", "다크서클이 생김", "몸이 흐물흐물해짐")) { it.bodyStage },
)

@Composable
private fun HabitCard(pet: PetState) = Card {
    Label("습관이 만든 변화", 18)
    habits.forEach { (name, words, stageOf) ->
        val stage = stageOf(pet)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(name, 16, color = SubInk)
            Label(words[stage], 16, color = if (stage == 0) Blue else if (stage == 1) Ink else Color(0xFFB8431F))
        }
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
    Label(if (next == null) "다 자란 요괴입니다" else "${next.label}까지 ${next.fromDay - days}일 남았습니다", 14, color = SubInk, align = TextAlign.Start)
}
