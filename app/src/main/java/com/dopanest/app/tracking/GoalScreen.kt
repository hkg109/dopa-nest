package com.dopanest.app.tracking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Card
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.SubInk
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val StepMinutes = 30

/** 목표 설정. 부화한 직후에 한 번 나오고, MY와 내 기록에서 다시 열 수 있다. */
@Composable
fun GoalScreen(goals: Goals, onSave: (Goals) -> Unit) {
    val context = LocalContext.current
    val usage = remember { Usage(context) }
    var linked by remember { mutableStateOf(usage.allowed()) }
    LifecycleResumeEffect(Unit) {
        linked = usage.allowed()
        onPauseOrDispose { }
    }
    // 남이 아니라 과거의 나를 보고 목표를 정하게 한다.
    val usual by produceState<Report?>(null, linked) {
        if (linked) value = withContext(Dispatchers.Default) {
            report((7L downTo 1L).mapNotNull { ago ->
                val day = LocalDate.now().minusDays(ago)
                usage.read(day)?.let { DayLog(day.toEpochDay(), it) }
            }, goals)
        }
    }
    var phone by rememberSaveable { mutableIntStateOf(goals.phoneMinutes) }
    var sleep by rememberSaveable { mutableIntStateOf(goals.sleepMinutes) }

    Page("도파몬과 약속") {
        Label("도파몬과 지킬 하루 약속을 정하세요\n약속을 지킬수록 도파몬이 건강해집니다", 17, Modifier.fillMaxWidth(), Cream)
        Card {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Label("기록 자동 측정", 19, align = TextAlign.Start)
                    Label("스마트폰과 수면을 자동으로 기록합니다", 14, color = SubInk, align = TextAlign.Start)
                }
                if (linked) Label("연동 완료", 17, color = Blue) else PaintButton("연동하기", usage::openSettings, size = 17)
            }
        }
        Target("스마트폰", "하루", "이하", phone, usual?.phoneAverage, 60..12 * 60) { phone = it }
        Target("수면", "하루", "이상", sleep, usual?.sleepAverage, 4 * 60..12 * 60) { sleep = it }
        PaintButton("저장", { onSave(Goals(phone, sleep)) }, Modifier.fillMaxWidth())
        Label("기록은 이 스마트폰에 저장됩니다\nClaude AI를 켜면 분석할 기록만 전송합니다", 15, Modifier.fillMaxWidth(), Cream)
    }
}

@Composable
private fun Target(name: String, per: String, limit: String, value: Int, usual: Int?, range: IntRange, onChange: (Int) -> Unit) = Card {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Label(name, 19, align = TextAlign.Start)
            Label("$per 약속 $limit", 14, color = SubInk, align = TextAlign.Start)
        }
        Stepper("$name 약속", duration(value), 96, value > range.first, value < range.last) { onChange((value + it * StepMinutes).coerceIn(range)) }
    }
    if (usual != null) Label("최근 7일 평균 ${duration(usual)}", 15, color = Blue, align = TextAlign.Start)
}
