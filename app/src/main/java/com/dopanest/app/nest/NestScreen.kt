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
import com.dopanest.app.R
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
    myPet: PetState, myName: String, petLine: String, lines: Map<Cue, String>, today: DailyRecord?, goals: Goals, impulses: Int,
    onGo: (Screen) -> Unit, onTalk: () -> Unit,
) {
    var lineIndex by remember { mutableIntStateOf(0) }
    var talking by remember { mutableStateOf(false) }
    var talks by remember { mutableIntStateOf(0) }
    val bounce = remember { Animatable(1f) }
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val says = petLines(myPet, petLine, lines)
    val line = says[lineIndex % says.size]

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
    LaunchedEffect(myPet, petLine) {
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
    Box(Modifier.fillMaxSize()) {
        Background(R.drawable.nest_bg)
        Fireflies()
        Box(Modifier.align(Alignment.TopCenter).padding(top = 50.dp).size(200.dp, 50.dp).painted(), Alignment.Center) { Lettering("내 둥지", 27) }
        PaintButton("시연", { onGo(Screen.Demo) }, Modifier.align(Alignment.TopStart).padding(top = 53.dp, start = 18.dp), main = false, size = 16)
        IconButton(MenuIcon, "내 정보 열기", Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 18.dp)) { onGo(Screen.My) }
        NestPet(
            myPet, Modifier.align(Alignment.BottomCenter).aboveTabs().padding(bottom = 22.dp).requiredWidth(400.dp), branch = true,
            talk = line,
            petModifier = Modifier
                .graphicsLayer {
                    scaleY = bounce.value
                    scaleX = 2f - bounce.value
                    translationY = -hop.value * 34.dp.toPx()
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
                        if (inTime == null) openDemo() else if (released) talk()
                    }
                },
        )
        TodayCard(
            today, goals, impulses, Modifier.align(Alignment.TopCenter).padding(20.dp, 114.dp, 20.dp, 0.dp),
            onOpen = { onGo(Screen.Records) }, onLink = { onGo(Screen.My) },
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
