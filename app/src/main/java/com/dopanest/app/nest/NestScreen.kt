package com.dopanest.app.nest

import android.os.SystemClock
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dopanest.app.BuildConfig
import com.dopanest.app.R
import com.dopanest.app.share.ShareOverlay
import com.dopanest.app.tracking.DayCards
import com.dopanest.app.tracking.DayLog
import com.dopanest.app.tracking.TodayPopUp
import com.dopanest.app.tracking.TracePopUp
import com.dopanest.app.core.Background
import com.dopanest.app.core.Blue
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.Fireflies
import com.dopanest.app.core.Icon
import com.dopanest.app.core.IconButton
import com.dopanest.app.core.Label
import com.dopanest.app.core.Lettering
import com.dopanest.app.core.MenuIcon
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Screen
import com.dopanest.app.core.ShirtIcon
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.TalkIcon
import com.dopanest.app.core.aboveTabs
import com.dopanest.app.core.growthName
import com.dopanest.app.core.painted
import com.dopanest.app.core.press
import com.dopanest.app.talk.Cue
import com.dopanest.app.talk.SpeechBubble
import com.dopanest.app.talk.petLines
import com.dopanest.app.talk.says
import com.dopanest.app.tracking.Goals
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DemoPressMillis = 3000L
private const val TalkMillis = 2800L

/** 건드렸을 때의 몸짓. [hop]은 뛰는 높이, [lean]은 갸웃거리는 각도다. [sulks]면 여러 번 건드렸을 때 고개를 돌린다. */
private class Manner(val hop: Float, val hops: Int, val lean: Float, val squash: Float, val sulks: Boolean = false)

/** 유아기는 작게 폴짝, 아동기는 신나서 두 번, 청소년기는 무심하게, 성체는 느긋하게 움직인다. */
private val manners = listOf(Manner(18f, 1, 9f, 0.2f), Manner(36f, 2, 5f, 0.18f), Manner(7f, 1, -4f, 0.07f, sulks = true), Manner(22f, 1, 3f, 0.12f))

private val cheers = setOf(Cue.First, Cue.Morning, Cue.Missed, Cue.Grown, Cue.Recovered, Cue.Streak, Cue.NewItem)
private const val PokeTaps = 5
private const val PokeMillis = 1500L
private const val SulkMillis = 1600L

/** DP-4 둥지. 내 요괴를 톡 누르면 말하고, 3초 동안 누르면 시연 화면이 열린다. */
@Composable
fun NestScreen(
    myPet: PetState, myName: String, petLine: String, lines: Map<Cue, String>, greet: Cue?, today: DailyRecord?, goals: Goals, impulses: Int,
    onGo: (Screen) -> Unit, onTalk: () -> Unit, history: List<DayLog>,
) {
    var detail by remember { mutableStateOf<Int?>(null) }
    var sharing by remember { mutableStateOf(false) }
    // 모습이 저장된 마지막 날이 '어제의 흔적'이다.
    val trace = history.lastOrNull { it.pet != null }
    var lineIndex by remember { mutableIntStateOf(0) }
    var talking by remember { mutableStateOf(false) }
    var talks by remember { mutableIntStateOf(0) }
    val bounce = remember { Animatable(1f) }
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val lean = remember { Animatable(0f) }
    val turn = remember { Animatable(1f) }
    var lastTap by remember { mutableLongStateOf(0L) }
    var taps by remember { mutableIntStateOf(0) }
    val poked = taps >= PokeTaps
    val says = petLines(myPet, petLine, lines, greet)
    val line = if (poked) myPet.says(Cue.Poke) else says[lineIndex % says.size]
    val manner = manners[myPet.growth]

    // 움츠렸다가 폴짝 뛰고, 착지하며 출렁인다. 뛰는 높이와 횟수, 갸웃거리는 정도는 성장 단계마다 다르다.
    suspend fun squish(times: Int = manner.hops) = coroutineScope {
        launch {
            lean.animateTo(manner.lean, tween(180))
            lean.animateTo(0f, spring(0.4f, Spring.StiffnessLow))
        }
        repeat(times) {
            bounce.animateTo(1f - manner.squash, tween(90))
            launch { bounce.animateTo(1f + manner.squash / 2, tween(130)) }
            hop.animateTo(manner.hop, tween(170, easing = LinearOutSlowInEasing))
            hop.animateTo(0f, tween(150, easing = FastOutLinearInEasing))
            bounce.snapTo(1f - manner.squash)
        }
        bounce.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium))
    }
    // 삐져서 고개를 휙 돌렸다가 슬그머니 돌아온다.
    suspend fun sulk() {
        turn.animateTo(-1f, tween(260))
        delay(SulkMillis)
        turn.animateTo(1f, tween(420))
    }
    // 눈, 짐, 몸이 하나씩 변할 때마다 한 번 뛰고 말한다.
    LaunchedEffect(myPet, petLine, greet) {
        lineIndex = 0
        taps = 0
        talks++
        // 반갑거나 자랑할 일이 있으면 한 번 더 뛴다.
        squish(manner.hops + if (greet in cheers) 1 else 0)
    }
    LaunchedEffect(talks) {
        talking = true
        delay(TalkMillis)
        talking = false
    }

    val openDemo by rememberUpdatedState { onGo(Screen.Demo) }
    val talk = {
        val now = SystemClock.uptimeMillis()
        // 삐져 있는 동안에는 눌러도 풀리지 않는다.
        if (now - lastTap < PokeMillis) taps++ else taps = 1
        lastTap = now
        if (taps < PokeTaps) lineIndex++
        talks++
        scope.launch { if (taps >= PokeTaps && manner.sulks) { if (turn.value == 1f) sulk() } else squish() }
        Unit
    }
    Box(Modifier.fillMaxSize()) {
        Background(R.drawable.nest_bg)
        Fireflies()
        Box(Modifier.align(Alignment.TopCenter).padding(top = 50.dp).size(200.dp, 50.dp).painted(), Alignment.Center) { Lettering("내 둥지", 27) }
        PaintButton("공유", { sharing = true }, Modifier.align(Alignment.TopStart).padding(top = 53.dp, start = 18.dp), main = false, size = 16)
        IconButton(MenuIcon, "내 정보 열기", Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 18.dp)) { onGo(Screen.My) }
        NestPet(
            myPet, Modifier.align(Alignment.BottomCenter).aboveTabs().padding(bottom = 22.dp).requiredWidth(400.dp), branch = true,
            talk = line,
            petModifier = Modifier
                .graphicsLayer {
                    scaleY = bounce.value
                    scaleX = (2f - bounce.value) * turn.value
                    rotationZ = lean.value
                    translationY = -hop.value.dp.toPx()
                    transformOrigin = TransformOrigin(0.5f, 0.9f)
                }
                .semantics {
                    contentDescription = "내 도파몬 $myName"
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
                        // 시연 화면은 개발용 빌드에서만 열린다.
                        if (inTime == null) { if (BuildConfig.DEBUG) openDemo() } else if (released) talk()
                    }
                },
        )
        DayCards(
            trace, today, goals, impulses, Modifier.align(Alignment.TopCenter).padding(16.dp, 114.dp, 16.dp, 0.dp),
            onTrace = { detail = 0 }, onToday = { if (today == null) onGo(Screen.My) else detail = 1 },
        )
        androidx.compose.animation.AnimatedVisibility(
            talking, Modifier.align(Alignment.BottomCenter).aboveTabs().padding(bottom = 402.dp),
            enter = scaleIn(spring(0.5f, Spring.StiffnessMedium), transformOrigin = TransformOrigin(0.5f, 1f)), exit = fadeOut(tween(200)),
        ) { SpeechBubble(line, Modifier.width(300.dp)) }
        Column(
            Modifier.align(Alignment.BottomCenter).aboveTabs().padding(bottom = 14.dp).height(62.dp).painted().padding(horizontal = 26.dp),
            Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            Label(myName, 23)
            Label(myPet.growthName, 14, color = SubInk)
        }
        SideButton(TalkIcon, "수다", Modifier.align(Alignment.BottomStart).aboveTabs().padding(start = 16.dp, bottom = 14.dp), onTalk)
        SideButton(ShirtIcon, "꾸미기", Modifier.align(Alignment.BottomEnd).aboveTabs().padding(end = 16.dp, bottom = 14.dp)) { onGo(Screen.Closet) }
        val records = { detail = null; onGo(Screen.Records) }
        if (detail == 0) TracePopUp(trace, myPet, goals, records) { detail = null }
        if (detail == 1 && today != null) TodayPopUp(today, goals, impulses, records) { detail = null }
        if (sharing) ShareOverlay(myPet, myName, trace) { sharing = false }
    }
}

@Composable
private fun SideButton(icon: String, name: String, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.size(68.dp, 70.dp).press(onClick = onClick).painted(corner = 20.dp),
    Arrangement.Center, Alignment.CenterHorizontally,
) {
    Icon(icon, Modifier.size(32.dp), Blue)
    Label(name, 15, Modifier.padding(top = 3.dp))
}
