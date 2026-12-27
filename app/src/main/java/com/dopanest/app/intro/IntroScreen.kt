package com.dopanest.app.intro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dopanest.app.R
import com.dopanest.app.core.Background
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Fireflies
import com.dopanest.app.core.Ink
import com.dopanest.app.core.Label
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Plate
import com.dopanest.app.core.StarBurst
import com.dopanest.app.core.painted
import com.dopanest.app.nest.NestPet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val Night = 0
private const val Morning = 1
private const val Cracking = 2
private const val Naming = 3
private const val MaxName = 8

/** 도깨비불. x, y는 화면을 가로 390, 세로 844로 봤을 때의 위치다. */
private class Flame(val species: String, val label: String, val image: Int, val x: Int, val y: Int, val width: Int)

private val flames = listOf(
    Flame("blue", "파란 도깨비불", R.drawable.intro_flame_blue, 22, 330, 124),
    Flame("red", "빨간 도깨비불", R.drawable.intro_flame_red, 134, 452, 140),
    Flame("green", "초록 도깨비불", R.drawable.intro_flame_green, 250, 316, 122),
)

/** DP-3 시작 장면. 밤 → 아침 → 부화가 저절로 이어지고, 이름까지 지으면 [onDone]을 부른다. */
@Composable
fun IntroScreen(onDone: (species: String, name: String) -> Unit) {
    var phase by remember { mutableIntStateOf(Night) }
    var chosen by remember { mutableStateOf<Flame?>(null) }
    val fly = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    val pop = remember { Animatable(0.2f) }
    val flash = remember { Animatable(0f) }

    LaunchedEffect(chosen) {
        if (chosen == null) return@LaunchedEffect
        delay(900)
        phase = Morning
        delay(900)
        fly.animateTo(1f, tween(1000))
        repeat(3) { count ->
            if (count == 1) phase = Cracking
            for (angle in listOf(9f, -9f, 6f, 0f)) shake.animateTo(angle, tween(80))
            delay(280)
        }
        phase = Naming
        launch {
            flash.snapTo(1f)
            flash.animateTo(0f, tween(700))
        }
        pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        Crossfade(phase == Night, animationSpec = tween(900), label = "해가 뜬다") { night ->
            Background(if (night) R.drawable.intro_bg_night else R.drawable.intro_bg_morning)
        }
        if (phase == Night) Fireflies()
        Label(
            when (phase) {
                Night -> "너와 함께할\n도깨비불을 골라줘"
                Naming -> "요괴가 태어났습니다"
                else -> "아침이 밝았습니다"
            },
            30, Modifier.align(Alignment.TopCenter).padding(top = if (phase == Morning || phase == Cracking) 214.dp else 88.dp), if (phase == Night) Color.White else Ink,
        )

        val lift by animateDpAsState(if (phase == Naming) 226.dp else 96.dp, tween(500), label = "둥지 높이")
        if (phase != Night) {
            NestPet(
                pet = if (phase == Naming) PetState(chosen!!.species, mood = 4, growth = 0) else null,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = lift).fillMaxWidth(),
                branch = true,
                petModifier = Modifier.graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                },
            ) { u ->
                if (phase == Naming) {
                    Image(painterResource(R.drawable.intro_shell), null, Modifier.offset(x = u * 17.8f).size(u * 363.8f))
                } else {
                    val egg = Modifier.offset(u * 134, u * 138).size(u * 132, u * 164).graphicsLayer {
                        rotationZ = shake.value
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    Image(painterResource(R.drawable.intro_egg), "둥지에 놓인 알", egg)
                    if (phase == Cracking) Image(painterResource(R.drawable.intro_crack), null, egg)
                }
            }
        }

        val float by rememberInfiniteTransition(label = "둥둥").animateFloat(
            -1f, 1f, infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "둥둥",
        )
        if (phase == Night || (phase == Morning && fly.value < 1f)) flames.forEachIndexed { index, flame ->
            val alpha by animateFloatAsState(if (chosen == null || chosen == flame) 1f else 0f, tween(600), label = "꺼진다")
            // 고른 도깨비불은 알 쪽으로 날아가며 작아진다.
            val go = if (chosen == flame) fly.value else 0f
            val fromX = w * (flame.x + flame.width / 2) / 390
            val fromY = h * flame.y / 844 + w * flame.width / 390 * 0.6f
            val toY = h - 96.dp - w * (466 - 220) / 400
            val size = w * flame.width / 390
            Image(
                painterResource(flame.image), null,
                Modifier
                    .offset(fromX + (w / 2 - fromX) * go - size / 2, fromY + (toY - fromY) * go - size * 0.63f + 9.dp * float * (if (index == 1) -1 else 1) * (1 - go))
                    .width(size)
                    .graphicsLayer {
                        this.alpha = alpha * (1f - go * go * 0.8f)
                        scaleX = 1f - go * 0.6f
                        scaleY = 1f - go * 0.6f
                    }
                    .semantics { contentDescription = flame.label }
                    .clickable(remember { MutableInteractionSource() }, null, enabled = chosen == null) { chosen = flame },
            )
        }

        StarBurst(if (phase == Naming) 1 else 0, Offset(0.5f, 0.52f))
        // 알이 깨지는 순간 번쩍
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = flash.value }.background(Color.White))

        AnimatedVisibility(phase == Naming, Modifier.align(Alignment.BottomCenter), enter = slideInVertically(tween(500, 500)) { it }) {
            NameSheet(onDone = { onDone(chosen!!.species, it) })
        }
    }
}

@Composable
private fun NameSheet(onDone: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().imePadding().painted(Plate.Sheet, 28.dp).navigationBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Label("요괴 이름", 18)
        BasicTextField(
            name, { name = it.replace("\n", "").take(MaxName) },
            Modifier.fillMaxWidth().semantics { contentDescription = "요괴 이름" },
            textStyle = TextStyle(Color.Transparent, 21.sp), singleLine = true, cursorBrush = SolidColor(Color.Transparent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        ) { field ->
            // 글자 그림으로 보여주려고, 진짜 입력 칸은 투명하게 뒤에 둔다.
            Box(Modifier.painted(Plate.Field).heightIn(min = 56.dp).padding(18.dp, 10.dp), contentAlignment = Alignment.CenterStart) {
                field()
                if (name.isEmpty()) Label("최대 8자까지 입력", 20, color = Color(0xFF8C8272))
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(name, 22)
                    Box(Modifier.padding(start = 2.dp).size(2.5.dp, 24.dp).background(Blue))
                }
            }
        }
        PaintButton("시작하기", { onDone(name.trim()) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
    }
}
