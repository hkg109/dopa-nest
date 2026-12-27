package com.dopanest.app.nest

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Card
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.Growth
import com.dopanest.app.core.Icon
import androidx.compose.ui.graphics.Color
import com.dopanest.app.core.Ink
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Plate
import com.dopanest.app.core.Screen
import com.dopanest.app.core.ShirtIcon
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.growthName
import com.dopanest.app.core.painted
import com.dopanest.app.core.press
import com.dopanest.app.talk.SpeechBubble
import com.dopanest.app.talk.petLines
import com.dopanest.app.tracking.Goals
import com.dopanest.app.tracking.TodayCard
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DemoPressMillis = 3000L
private const val TalkMillis = 2800L

/** DP-4 둥지. 내 요괴를 톡 누르면 말하고, 3초 동안 누르면 시연 화면이 열린다. */
@Composable
fun NestScreen(
    myPet: PetState, myName: String, days: Int, today: DailyRecord?, goals: Goals, impulses: Int,
    onGo: (Screen) -> Unit,
) {
    var lineIndex by remember { mutableIntStateOf(0) }
    var talking by remember { mutableStateOf(false) }
    var talks by remember { mutableIntStateOf(0) }
    val bounce = remember { Animatable(1f) }
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val lines = petLines(myPet)
    val line = lines[lineIndex % lines.size]

    // 움츠렸다가 폴짝 뛰고, 착지하며 출렁인다.
    suspend fun squish() = coroutineScope {
        bounce.animateTo(0.82f, tween(90))
        launch { bounce.animateTo(1.1f, tween(130)) }
        hop.animateTo(1f, tween(170, easing = LinearOutSlowInEasing))
        hop.animateTo(0f, tween(150, easing = FastOutLinearInEasing))
        bounce.snapTo(0.84f)
        bounce.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium))
    }
    // 눈, 짐, 몸이 하나씩 변할 때마다 한 번 뛰고 말한다.
    LaunchedEffect(myPet) {
        lineIndex = 0
        talks++
        squish()
    }
    LaunchedEffect(talks) {
        talking = true
        delay(TalkMillis)
        talking = false
    }

    val openDemo by rememberUpdatedState { onGo(Screen.Demo) }
    val talk = {
        lineIndex++
        talks++
        scope.launch { squish() }
        Unit
    }
    Page("$myName 둥지", tabs = true) {
        TodayCard(today, goals, impulses, Modifier, onOpen = { onGo(Screen.Records) }, onLink = { onGo(Screen.My) })
        NestPanel(Modifier.height(346.dp)) {
            NestPet(
                myPet, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).width(286.dp),
                talk = line,
                petModifier = Modifier
                    .graphicsLayer {
                        scaleY = bounce.value
                        scaleX = 2f - bounce.value
                        translationY = -hop.value * 34.dp.toPx()
                        transformOrigin = TransformOrigin(0.5f, 0.9f)
                    }
                    .semantics {
                        contentDescription = "내 요괴 $myName"
                        onClick("말 걸기") { talk(); true }
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown()
                            var released = false
                            val inTime = withTimeoutOrNull(DemoPressMillis) {
                                released = waitForUpOrCancellation() != null
                                true
                            }
                            if (inTime == null) openDemo() else if (released) talk()
                        }
                    },
            )
            androidx.compose.animation.AnimatedVisibility(
                talking, Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
                enter = scaleIn(spring(0.5f, Spring.StiffnessMedium), transformOrigin = TransformOrigin(0.5f, 1f)), exit = fadeOut(tween(200)),
            ) { SpeechBubble(line, Modifier.width(300.dp)) }
            Row(
                Modifier.align(Alignment.BottomEnd).padding(12.dp).height(44.dp).press { onGo(Screen.Closet) }.painted(corner = 22.dp).padding(horizontal = 14.dp),
                Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
            ) {
                Icon(ShirtIcon, Modifier.size(19.dp), Blue)
                Label("꾸미기", 15)
            }
        }
        HabitCard(myPet)
        GrowthCard(myPet, days)
    }
}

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
