package com.dopanest.app.hit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.Background
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Gold
import com.dopanest.app.core.Label
import com.dopanest.app.core.Lettering
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Plate
import com.dopanest.app.core.StarBurst
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.Title
import com.dopanest.app.core.painted
import com.dopanest.app.core.press
import com.dopanest.app.nest.Member
import com.dopanest.app.nest.NestPet
import com.dopanest.app.pet.GrowthPivot
import com.dopanest.app.pet.Paw
import com.dopanest.app.pet.PetView
import com.dopanest.app.pet.pawAt
import com.dopanest.app.pet.growthScale
import com.dopanest.app.talk.Cue
import com.dopanest.app.talk.SpeechBubble
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Slam = CubicBezierEasing(0.7f, 0f, 1f, 0.6f)
private val Powers = listOf(1f, 1.35f, 1.9f)

/** 때리기 한 번에 움직이는 값들. 0~1로 움직이고 실제 크기는 그릴 때 곱한다. */
private class Stage {
    val enter = Animatable(0f) // 친구가 오른쪽에서 뛰어든다
    val windUp = Animatable(0f) // 도구를 뒤로 젖힌다
    val strike = Animatable(0f) // 내려친다
    val after = Animatable(0f) // 맞은 다음 도구의 움직임
    val leave = Animatable(0f) // 도구가 사라진다
    val roll = Animatable(0f) // 요괴가 발밑을 축으로 휘청인다(도)
    val push = Animatable(0f) // 요괴가 뒤로 밀려난다
    val squash = Animatable(1f)
    val fly = Animatable(0f)
    val spin = Animatable(0f)
    val shake = Animatable(0f)
    val zoom = Animatable(0f)
    val flash = Animatable(0f)
    val word = Animatable(0f)
}

/** DP-14 때리기. [guilty]를 나머지 식구 [hitters]가 차례로 때린다. [onHit]은 내 도파몬이 한 번 맞을 때마다, [onDone]은 끝나고 둥지로 갈 때 부른다. */
@Composable
fun HitScene(guilty: Member, hitters: List<Member>, ownedToys: Set<String>, lines: Map<Cue, String>, onHit: () -> Unit, onDone: () -> Unit) {
    // AI가 써 둔 대사는 내 도파몬의 말이라서 이웃이 맞을 때는 쓰지 않는다.
    val lines = if (guilty.isMe) lines else emptyMap()
    // 이웃의 혹은 이 화면에서만 보인다. 이웃의 폰에 있는 모습은 바꿀 수 없다.
    var bumps by remember { mutableIntStateOf(0) }
    val pet = if (guilty.isMe) guilty.pet else guilty.pet.copy(bumps = maxOf(guilty.pet.bumps, bumps))
    var picked by remember { mutableStateOf(toys[0]) }
    var turn by remember { mutableIntStateOf(-1) }
    var done by remember { mutableStateOf(false) }
    var line by remember { mutableStateOf(lines[Cue.Before] ?: "살살 해줘…") }
    var bursts by remember { mutableIntStateOf(0) }
    var landings by remember { mutableIntStateOf(0) }
    val stage = remember { Stage() }
    val currentOnHit by rememberUpdatedState(onHit)
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val sounds = remember { ToySounds(context) }
    DisposableEffect(Unit) { onDispose(sounds::release) }

    // 첫 친구의 도구는 직접 고르고, 나머지는 미리 정해둔 도구를 쓴다. 같은 동작이 잇달아 나오지 않게 한다.
    val turns = hitters.zip(listOf(picked, if (picked == toys[1]) toys[2] else toys[1], toys[0]))
    // 마지막 친구가 가장 세게 때린다.
    val powers = Powers.takeLast(turns.size)

    val started = turn >= 0
    LaunchedEffect(started) {
        if (!started) return@LaunchedEffect
        for (i in turns.indices) {
            turn = i
            val (friend, toy) = turns[i]
            stage.hit(
                powers[i], toy,
                onImpact = {
                    if (guilty.isMe) currentOnHit() else bumps++
                    bursts++
                    sounds.play(toy, 1.15f - powers[i] * 0.15f)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val cry = if (i == turns.lastIndex) lines[Cue.Hit3] ?: "나 날아간다아아!"
                    else if (i == 0) lines[Cue.Hit1] ?: "아야! ${friend.name} 너무해!"
                    else lines[Cue.Hit2] ?: "으앙, 또야?!"
                    line = "${toy.word} $cry"
                },
                onTap = {
                    bursts++
                    sounds.play(toy, 1.25f)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onLand = {
                    landings++
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
            )
        }
        line = lines[Cue.After] ?: if (guilty.isMe) "너 때문에 맞았잖아! 그래도 나, 너 없이는 못 살아." else "두고 봐! 다음 주에는 내가 반짝몬이야!"
        done = true
    }

    val power = powers[turn.coerceAtLeast(0)]
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val u = maxWidth / 390
        val sheet = 268.dp
        val floor = maxHeight - sheet
        // 어린 요괴는 작아서 머리가 더 아래에 있다. 다 자라면 바닥에서 210칸 위다.
        val headY = floor - u * 328 + u * 263.8f * (GrowthPivot - (GrowthPivot - 0.37f) * growthScale(pet.growth))
        val headX = u * 145
        val head = Offset(headX / maxWidth, headY / maxHeight)
        val feet = Offset(head.x, (floor - u * 60) / maxHeight)

        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val s = stage.shake.value
                transformOrigin = TransformOrigin(head.x, head.y)
                scaleX = 1.02f + stage.zoom.value * 0.2f
                scaleY = scaleX
                translationX = sin(s * 47f) * s * 15.dp.toPx() * power
                translationY = cos(s * 61f) * s * 11.dp.toPx() * power
                rotationZ = sin(s * 33f) * s * 1.6f * power
            },
        ) {
            Background(R.drawable.hit_bg)
            SpeedLines(stage, head)
            NestPet(
                pet,
                Modifier.offset(0.dp, floor - u * 328).width(u * 290).graphicsLayer {
                    // 맞는 순간 둥지도 같이 눌린다.
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    scaleY = 1f - (1f - stage.squash.value).coerceAtLeast(0f) * 0.18f
                },
                petModifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.92f)
                    scaleY = stage.squash.value
                    scaleX = 1f + (1f - stage.squash.value) * 0.75f
                    translationY = -stage.fly.value * u.toPx() * 105 * power
                    translationX = -stage.push.value * u.toPx() * 46
                    rotationZ = stage.roll.value - stage.push.value * 20f
                },
                spin = { stage.spin.value },
            )
            StarBurst(bursts, head)
            StarBurst(landings, feet)
            if (started && !done) {
                Attacker(turns[turn].first, turns[turn].second, stage, u, headY)
                if (turns[turn].second.motion != Motion.Slam) FlyingToy(turns[turn].second, stage, u, headX, headY)
                Word(turns[turn].second.word, stage, power, Modifier.offset(u * 24, headY - u * 190))
            }
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = stage.flash.value }.background(Color.White))

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Title("벌칙 시간", top = 44.dp)
            SpeechBubble(line, Modifier.padding(34.dp, 12.dp).fillMaxWidth())
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(sheet).painted(Plate.Sheet, 28.dp).navigationBarsPadding().padding(18.dp, 14.dp),
            verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!started) {
                Label("${hitters[0].name} 도구 선택", 18)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    toys.forEach { toy ->
                        ToyCard(toy, picked == toy, toy == toys[0] || toy.id in ownedToys, Modifier.weight(1f)) { picked = toy }
                    }
                }
                PaintButton("시작", { turn = 0 }, Modifier.fillMaxWidth())
            } else {
                Label(if (!done) "${guilty.name} 벌칙을 받는 중입니다" else if (guilty.isMe) "하루 약속을 모두 지키면 혹이 사라집니다" else "이번 주 벌칙이 끝났습니다", 17)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    turns.forEachIndexed { i, (friend, toy) ->
                        TurnCard(friend, toy, if (done || i < turn) "완료" else if (i == turn) "진행 중" else "대기", !done && i == turn, Modifier.weight(1f))
                    }
                }
                PaintButton(if (done) "확인" else "진행 중", onDone, Modifier.fillMaxWidth(), enabled = done)
            }
        }
    }
}

private suspend fun Stage.hit(power: Float, toy: Toy, onImpact: () -> Unit, onTap: () -> Unit, onLand: () -> Unit) = coroutineScope {
    listOf(enter, windUp, strike, after, leave, word, spin, fly, roll, push).forEach { it.snapTo(0f) }
    // 1. 뛰어들기
    enter.animateTo(1f, spring(0.55f, 420f))
    // 2. 준비: 천천히 젖히면서 화면이 다가간다
    launch { zoom.animateTo(power * 0.6f, tween(460, easing = FastOutSlowInEasing)) }
    windUp.animateTo(1f, tween((380 + 90 * power).toInt(), easing = FastOutSlowInEasing))
    delay((60 * power).toLong())
    // 3. 순간 가속
    strike.animateTo(1f, tween(if (toy.motion == Motion.Slam) 95 else 170, easing = Slam))
    // 4. 타격: 번쩍이고 화면이 흔들린다
    onImpact()
    launch {
        flash.snapTo(0.35f + 0.2f * power)
        flash.animateTo(0f, tween(160))
    }
    launch { word.animateTo(1f, spring(0.38f, 700f)) }
    launch { jolt(1f, (300 + 170 * power).toInt()) }
    // 5. 도구마다 다른 반응
    when (toy.motion) {
        Motion.Slam -> slam(power, onLand)
        Motion.Bounce -> bounce(onTap)
        Motion.Splat -> splat(power, onLand)
    }
    // 6. 친구가 물러나고 요괴는 젤리처럼 출렁
    launch { enter.animateTo(0f, tween(320, 100, FastOutLinearInEasing)) }
    launch { word.animateTo(0f, tween(160)) }
    if (toy.motion == Motion.Slam) launch { jolt(0.5f, 260) }
    squash.animateTo(1f, spring(0.22f, Spring.StiffnessMediumLow))
}

private suspend fun Stage.jolt(strength: Float, millis: Int) {
    shake.snapTo(strength)
    shake.animateTo(0f, tween(millis, easing = LinearEasing))
}

/** 뿅망치: 종잇장처럼 눌린 채 멈칫, 그다음 하늘로 솟아 돌다가 쿵 떨어진다. */
private suspend fun Stage.slam(power: Float, onLand: () -> Unit) = coroutineScope {
    squash.snapTo((1f - 0.4f * power).coerceAtLeast(0.3f))
    delay((80 * power).toLong())
    launch { zoom.animateTo(0f, tween(380)) }
    launch { after.animateTo(1f, tween(500, easing = LinearOutSlowInEasing)) }
    launch { leave.animateTo(1f, tween(250, 200)) }
    launch { squash.animateTo(1.25f, tween(120)) }
    val up = (130 + 130 * power).toInt()
    if (power > 1.2f) launch { spin.animateTo(if (power > 1.6f) -720f else -360f, tween(up * 2, easing = LinearEasing)) }
    fly.animateTo(1f, tween(up, easing = LinearOutSlowInEasing))
    fly.animateTo(0f, tween(up, easing = FastOutLinearInEasing))
    onLand()
    spin.snapTo(0f)
    squash.snapTo(0.5f)
}

/** 고무 오리: [Stage.after]가 1 늘 때마다 한 번 튀었다가 다시 머리에 떨어진다. */
private suspend fun Stage.bounce(onTap: () -> Unit) = coroutineScope {
    launch { zoom.animateTo(0.25f, tween(300)) }
    for (hop in 1..3) {
        squash.snapTo(0.62f + hop * 0.06f)
        launch { squash.animateTo(1f, spring(0.3f, 500f)) }
        launch { roll.animateTo(if (hop % 2 == 1) -17f else 17f, spring(0.4f, 260f)) }
        after.animateTo(hop.toFloat(), tween(470 - hop * 70, easing = LinearEasing))
        if (hop < 3) {
            onTap()
            launch { jolt(0.35f, 200) }
        }
    }
    // 머리 위에 잠깐 앉아 있다가 훌쩍 뛰어내린다.
    squash.snapTo(0.88f)
    launch { roll.animateTo(0f, spring(0.3f, 180f)) }
    launch { zoom.animateTo(0f, tween(400)) }
    squash.animateTo(1f, spring(0.35f, 300f))
    onTap()
    leave.animateTo(1f, tween(460, easing = FastOutLinearInEasing))
}

/** 생크림 파이: 크림을 뒤집어쓴 채 뒤로 밀려났다가, 부르르 떨어 털어낸다. */
private suspend fun Stage.splat(power: Float, onLand: () -> Unit) = coroutineScope {
    squash.snapTo(0.8f)
    launch { squash.animateTo(1f, spring(0.4f, 300f)) }
    launch { zoom.animateTo(0f, tween(700)) }
    launch { after.animateTo(1f, tween(900, easing = LinearOutSlowInEasing)) }
    push.animateTo(0.8f * power.coerceAtMost(1.4f), tween(150, easing = LinearOutSlowInEasing))
    delay(520)
    launch { push.animateTo(0f, spring(0.5f, 260f)) }
    launch { leave.animateTo(1f, tween(420)) }
    onLand()
    repeat(7) { roll.animateTo((if (it % 2 == 0) 9f else -9f) * (1f - it / 8f), tween(45)) }
    roll.animateTo(0f, tween(60))
    squash.snapTo(0.8f)
}

/** 때리는 친구. 도구를 손에 쥔 채로 뛰어들고, 젖힐 때 웅크리고, 때릴 때 앞으로 쏠린다. */
@Composable
private fun Attacker(friend: Member, toy: Toy, stage: Stage, u: Dp, headY: Dp) {
    val size = u * 176
    val leftPaw = pawAt(friend.pet, left = true)
    Box(
        Modifier.offset(u * 212, headY - u * 50).size(size).graphicsLayer {
            val away = 1f - stage.enter.value
            val lean = stage.windUp.value - stage.strike.value * 2f + stage.after.value.coerceAtMost(1f)
            transformOrigin = TransformOrigin(0.5f, 0.93f)
            translationX = (away * 240 + lean * 16) * u.toPx()
            translationY = -sin(stage.enter.value.coerceIn(0f, 1f) * PI.toFloat()) * 70 * u.toPx()
            rotationZ = lean * 8f
            val crouch = stage.windUp.value * (1f - stage.strike.value)
            scaleX = 1f + crouch * 0.08f
            scaleY = 1f - crouch * 0.14f
        },
    ) {
        // 손 위치를 도구에 맞추려고 때릴 때는 모두 같은 크기로 그린다.
        PetView(friend.pet.copy(growth = 3), Modifier.fillMaxSize())
        if (toy.motion == Motion.Slam) {
            // 자루 끝을 왼손에 맞추고, 손을 축으로 돌린다.
            for (ghost in 2 downTo 0) Image(
                painterResource(toy.image), null,
                Modifier.offset(size * leftPaw.x - u * 210 * Grip.pivotFractionX, size * leftPaw.y - u * 199 * Grip.pivotFractionY)
                    // 망치가 친구보다 커서, 상자 크기에 맞춰 줄어들지 않게 한다.
                    .wrapContentSize(Alignment.TopStart, unbounded = true).size(u * 210, u * 199).graphicsLayer {
                    val s = (stage.strike.value - ghost * 0.24f).coerceAtLeast(0f)
                    transformOrigin = Grip
                    alpha = if (ghost == 0) 1f else if (stage.strike.value in 0.05f..0.99f) 0.38f / ghost else 0f
                    rotationZ = 58f * stage.windUp.value - 88f * s + 34f * stage.after.value
                },
            )
        } else {
            // 던지는 도구는 두 손으로 들고 있다가 던지는 순간 손을 떠난다.
            Image(
                painterResource(toy.image), null,
                Modifier.offset(size * 0.5f - u * 36, size * (leftPaw.y - 0.05f) - u * 44).size(u * 72, u * 63).graphicsLayer {
                    alpha = if (stage.strike.value > 0f) 0f else 1f
                    translationY = stage.windUp.value * 7 * u.toPx()
                    rotationZ = stage.windUp.value * 14f
                },
            )
            Paw(friend.pet, 2, left = false, Modifier.fillMaxSize())
        }
        // 손을 도구 위에 한 번 더 그려서 꼭 쥔 것처럼 보이게 한다.
        Paw(friend.pet, 2, left = true, Modifier.fillMaxSize())
    }
}

/** 뿅망치 그림에서 손이 잡는 자리 */
private val Grip = TransformOrigin(0.64f, 0.775f)

/** 손을 떠난 도구. 잔상 둘([ghost] 1, 2)이 한발 늦게 따라온다. */
@Composable
private fun FlyingToy(toy: Toy, stage: Stage, u: Dp, headX: Dp, headY: Dp) {
    for (ghost in 2 downTo 0) Image(
        painterResource(toy.image), null,
        Modifier.offset(headX - u * 56, headY - u * 62).size(u * 112, u * 98).graphicsLayer {
            val px = u.toPx()
            val s = (stage.strike.value - ghost * 0.16f).coerceAtLeast(0f)
            val a = stage.after.value
            val gone = stage.leave.value
            alpha = when {
                stage.strike.value <= 0f -> 0f
                ghost > 0 -> if (stage.strike.value < 0.99f) 0.34f / ghost else 0f
                else -> 1f - gone * gone
            }
            when {
                stage.strike.value < 1f -> { // 친구 손에서 출발한다. 오리는 높이 던지고 파이는 곧게 던진다
                    val arc = if (toy.motion == Motion.Bounce) 120 else 24
                    translationX = (1f - s) * 168 * px
                    translationY = ((1f - s) * 104 - sin(s * PI.toFloat()) * arc) * px
                    rotationZ = if (toy.motion == Motion.Bounce) -s * 360f else -s * 90f
                    scaleX = 0.64f + 0.36f * s + 0.3f * sin(s * PI.toFloat())
                    scaleY = 0.64f + 0.36f * s
                }
                toy.motion == Motion.Bounce -> { // 통, 통, 통
                    val hop = a % 1f
                    val high = listOf(150, 105, 60, 0)[a.toInt().coerceAtMost(3)]
                    val side = if (a.toInt() % 2 == 0) -1 else 1
                    translationY = (-20 - 4 * hop * (1f - hop) * high - sin(gone * PI.toFloat()) * 60 + gone * 190) * px
                    translationX = (side * sin(hop * PI.toFloat()) * 34 - gone * 190) * px
                    rotationZ = (if (a < 3f) side * hop * 360f else 0f) - gone * 220f
                    val land = 1f - 4 * hop * (1f - hop)
                    scaleY = 1f - 0.22f * land * land * (1f - gone)
                    scaleX = 2f - scaleY
                }
                else -> { // 얼굴에 붙어 흘러내린다. 요괴와 같이 밀린다
                    translationX = -stage.push.value * 74 * px
                    translationY = (34 + 40 * a + 120 * gone) * px
                    rotationZ = -90f - stage.push.value * 20f + stage.roll.value * 2f
                    scaleX = 1.5f + 0.2f * a - gone * 0.5f
                    scaleY = 1.75f - 0.25f * a + gone * 0.4f
                }
            }
        },
    )
}

@Composable
private fun Word(text: String, stage: Stage, power: Float, modifier: Modifier) = Lettering(
    text, 70,
    modifier.graphicsLayer {
        val w = stage.word.value
        alpha = w.coerceIn(0f, 1f)
        scaleX = w * (0.75f + power * 0.3f)
        scaleY = scaleX
        rotationZ = -14f + stage.shake.value * 10f
    },
    bottom = Gold,
)

/** 맞기 직전 머리로 모이는 만화 집중선 */
@Composable
private fun SpeedLines(stage: Stage, center: Offset) = Canvas(Modifier.fillMaxSize()) {
    val strength = (stage.zoom.value * 1.4f).coerceIn(0f, 1f)
    if (strength <= 0.02f) return@Canvas
    val middle = Offset(size.width * center.x, size.height * center.y)
    val far = size.height
    val jitter = stage.strike.value * 0.5f + stage.shake.value * 2f
    repeat(34) { i ->
        val angle = i / 34f * 2 * PI.toFloat() + sin(i * 12.9f + jitter * 9f) * 0.09f
        val near = size.width * (0.5f + 0.16f * sin(i * 7.3f)) * (1.35f - 0.35f * strength)
        val thick = 0.012f + 0.014f * (sin(i * 3.7f) + 1f)
        drawPath(
            Path().apply {
                moveTo(middle.x + cos(angle) * near, middle.y + sin(angle) * near)
                lineTo(middle.x + cos(angle - thick) * far, middle.y + sin(angle - thick) * far)
                lineTo(middle.x + cos(angle + thick) * far, middle.y + sin(angle + thick) * far)
                close()
            },
            Cream.copy(alpha = 0.5f * strength),
        )
    }
}

@Composable
private fun ToyCard(toy: Toy, selected: Boolean, owned: Boolean, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.press(enabled = owned, onClick = onClick).painted(if (selected) Plate.Pick else Plate.White)
        .graphicsLayer { alpha = if (owned) 1f else 0.45f }.padding(6.dp, 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Image(painterResource(toy.image), null, Modifier.size(54.dp, 46.dp))
    Label(if (owned) toy.name else "미보유", 15)
}

@Composable
private fun TurnCard(friend: Member, toy: Toy, state: String, now: Boolean, modifier: Modifier) = Column(
    modifier.painted(if (now) Plate.Pick else Plate.White).padding(4.dp, 6.dp), horizontalAlignment = Alignment.CenterHorizontally,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PetView(friend.pet, Modifier.size(46.dp))
        Image(painterResource(toy.image), null, Modifier.size(32.dp, 28.dp))
    }
    Label(friend.name, 16)
    Label(state, 13, color = if (now) Blue else SubInk)
}
