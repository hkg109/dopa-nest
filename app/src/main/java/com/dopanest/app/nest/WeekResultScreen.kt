package com.dopanest.app.nest

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.Background
import com.dopanest.app.core.Confetti
import com.dopanest.app.core.Gold
import com.dopanest.app.core.Label
import com.dopanest.app.core.Lettering
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Plate
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.Title
import com.dopanest.app.core.painted
import com.dopanest.app.core.worn
import com.dopanest.app.pet.PetView
import com.dopanest.app.shop.BestHatId
import com.dopanest.app.shop.toggled
import com.dopanest.app.talk.Cue
import com.dopanest.app.talk.SpeechBubble
import com.dopanest.app.talk.Words
import com.dopanest.app.talk.says
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private val BestColor = Color(0xFF94600A)
private val WorstColor = Color(0xFFB3271D)

/** DP-8 주간 재판. 7일 점수 변화로 정하지만 숫자는 보여주지 않는다. */
@Composable
fun WeekResultScreen(me: Member, friends: List<Member>, bestLine: String?, onHitWorst: (Member) -> Unit, onDone: () -> Unit, minDays: Int = TrialDays) {
    val result = remember { weekResult(me, friends, minDays) }
    var reward by remember { mutableStateOf(false) }
    // 누가 뽑혔든 홀림몬이 있으면 벌칙 장면까지 보여준다.
    val next = { result.worst?.let(onHitWorst) ?: onDone() }
    val best = result.best
    if (reward && best != null) BestReward(best.pet, bestLine ?: me.pet.says(Cue.Best), if (result.worst != null) "벌칙 주러 가기" else "확인", next)
    else Trial(me, result, onReward = { reward = true }, next)
}

@Composable
private fun Trial(me: Member, result: WeekResult, onReward: () -> Unit, onNext: () -> Unit) {
    var judged by remember { mutableStateOf(false) }
    val rise = remember { Animatable(1f) }
    val bang = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        delay(700)
        // 땅! 땅! 땅!
        repeat(3) {
            bang.snapTo(1f)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            bang.animateTo(0f, tween(380))
        }
        judged = true
        rise.animateTo(0f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow))
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val u = maxWidth / 390
        Background(R.drawable.nest_bg_trial)
        Image(
            painterResource(R.drawable.nest_trial_back), null,
            Modifier.size(u * 390, u * 600).graphicsLayer {
                val b = bang.value
                translationX = sin(b * 40f) * b * 9.dp.toPx()
                translationY = cos(b * 50f) * b * 7.dp.toPx()
                scaleX = 1f + b * 0.05f
                scaleY = scaleX
            },
        )
        if (judged) {
            result.best?.let { Defendant(it.pet, u, -24, rise.value) }
            result.worst?.let { Defendant(it.pet, u, 175, rise.value) }
        }
        Image(painterResource(R.drawable.nest_trial_front), null, Modifier.size(u * 390, u * 600))
        if (judged && result.best?.isMe == true) Confetti()
        if (judged) {
            if (result.best != null) Sign("반짝몬", BestColor, -4f, Modifier.offset(u * 46, u * 492))
            if (result.worst != null) Sign("홀림몬", WorstColor, 7f, Modifier.offset(u * 254, u * 492))
        }
        Title("도깨비 재판", top = 44.dp)

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().painted(Plate.Sheet, 28.dp).navigationBarsPadding()
                .heightIn(min = maxHeight - u * 600).padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!judged) {
                Label("판결을 준비하고 있습니다", 20, Modifier.padding(top = 30.dp))
                Words("\"${me.pet.says(Cue.Trial)}\"", 17, Modifier.padding(top = 12.dp))
            } else if (result.best == null) {
                Label("이번 주 재판은 보류합니다", 22, Modifier.padding(top = 24.dp))
                Label("같은 주에 ${TrialDays}일 넘게 기록한 식구가\n둘 이상이면 재판이 열립니다", 16, Modifier.padding(top = 10.dp, bottom = 16.dp), SubInk)
                PaintButton("확인", onNext, Modifier.fillMaxWidth())
            } else {
                val best = result.best
                if (result.worst?.isMe == true) Words("\"${me.pet.says(Cue.Worst)}\"", 17, Modifier.padding(bottom = 10.dp))
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
                    Verdict("반짝몬 ${best.name}", best.bestReason, BestColor, Modifier.weight(1f))
                    val worst = result.worst
                    if (worst != null) Verdict("홀림몬 ${worst.name}", worst.worstReason, WorstColor, Modifier.weight(1f))
                    else Verdict("홀림몬 없음", "모두가 약속을\n지킨 한 주", SubInk, Modifier.weight(1f))
                }
                when {
                    result.worst?.isMe == true -> PaintButton("벌칙 받기", onNext, Modifier.fillMaxWidth())
                    best.isMe -> PaintButton("보상 받기", onReward, Modifier.fillMaxWidth())
                    else -> PaintButton(if (result.worst != null) "벌칙 주러 가기" else "확인", onNext, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Defendant(pet: PetState, u: Dp, x: Int, rise: Float) =
    PetView(pet, Modifier.offset(u * x, u * 251 + u * 130 * rise).size(u * 238))

@Composable
private fun Sign(text: String, color: Color, angle: Float, modifier: Modifier) = Box(
    modifier.rotate(angle).painted(Plate.White, 8.dp, color).padding(16.dp, 5.dp),
) { Label(text, 22, color = color) }

@Composable
private fun Verdict(title: String, reason: String, color: Color, modifier: Modifier) =
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Label(title, 23, color = color)
        Label(reason, 17, Modifier.padding(top = 8.dp))
    }

@Composable
private fun BestReward(pet: PetState, line: String, button: String, onNext: () -> Unit) {
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    Box(Modifier.fillMaxSize()) {
        Background(R.drawable.nest_bg_trial)
        Column(
            Modifier.fillMaxWidth().padding(24.dp, 64.dp, 24.dp, 0.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Lettering("이번 주 반짝몬", 36)
            Label("한정 아이템 도깨비 감투를 획득했습니다", 18, color = Gold)
            SpeechBubble(line, Modifier.fillMaxWidth())
        }
        NestPet(
            (if (BestHatId in pet.worn) pet else pet.toggled(BestHatId)).copy(bandage = false),
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 92.dp).fillMaxWidth()
                .graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        )
        Confetti()
        PaintButton(button, onNext, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp, 18.dp).fillMaxWidth())
    }
}
