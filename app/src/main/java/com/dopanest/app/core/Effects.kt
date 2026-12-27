package com.dopanest.app.core

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Party = listOf(Color(0xFFFFD76A), Color(0xFFF2709C), Color(0xFF63D6AC), Color(0xFF7AA5F7), Color.White)

private class Bit(random: Random) {
    val x = random.nextFloat()
    val y = random.nextFloat()
    val size = 0.5f + random.nextFloat()
    val color = Party[random.nextInt(Party.size)]
    val turn = random.nextFloat() * 2 * PI.toFloat()
}

@Composable
private fun rememberBits(count: Int) = remember { List(count) { Bit(Random(it * 31 + 7)) } }

/** 밤 숲을 떠다니는 불빛 */
@Composable
fun Fireflies(modifier: Modifier = Modifier) {
    val bits = rememberBits(16)
    val time by rememberInfiniteTransition(label = "불빛")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "불빛")
    Canvas(modifier.fillMaxSize()) {
        bits.forEach { bit ->
            // 한 바퀴가 끝나는 곳과 시작하는 곳이 이어지도록 정수 배로 돈다.
            val angle = time * 2 * PI.toFloat() + bit.turn
            val at = Offset(size.width * bit.x + sin(angle) * 26.dp.toPx(), size.height * (0.1f + bit.y * 0.7f) + cos(angle * 2) * 16.dp.toPx())
            val glow = 0.35f + 0.65f * (sin(angle * 4) + 1) / 2
            drawCircle(Gold.copy(alpha = 0.16f * glow), 9.dp.toPx() * bit.size, at)
            drawCircle(Gold.copy(alpha = 0.9f * glow), 2.4.dp.toPx() * bit.size, at)
        }
    }
}

/** [trigger]가 바뀔 때마다 [center](0~1)에서 별이 터져 나간다. 0이면 터지지 않는다. */
@Composable
fun StarBurst(trigger: Int, center: Offset, modifier: Modifier = Modifier) {
    val bits = rememberBits(18)
    val go = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        go.snapTo(0f)
        go.animateTo(1f, tween(650, easing = LinearOutSlowInEasing))
    }
    Canvas(modifier.fillMaxSize()) {
        val t = go.value
        if (t >= 1f) return@Canvas
        bits.forEachIndexed { index, bit ->
            val angle = (index + bit.x) / bits.size * 2 * PI.toFloat()
            val far = size.width * (0.18f + bit.y * 0.3f) * t
            val at = Offset(size.width * center.x + cos(angle) * far, size.height * center.y + sin(angle) * far + size.width * 0.15f * t * t)
            star(at, 11.dp.toPx() * bit.size * (1f - t * 0.6f), t * 300f + bit.turn * 57f, bit.color.copy(alpha = 1f - t * t))
        }
    }
}

/** 베스트를 축하하는 꽃가루 */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val bits = rememberBits(44)
    val time by rememberInfiniteTransition(label = "꽃가루")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "꽃가루")
    Canvas(modifier.fillMaxSize()) {
        bits.forEach { bit ->
            val fall = (time + bit.y) % 1f
            val at = Offset(size.width * bit.x + sin(fall * 9f + bit.turn) * 18.dp.toPx(), size.height * (fall * 1.1f - 0.05f))
            val w = 9.dp.toPx() * bit.size
            rotate(fall * 720f + bit.turn * 57f, at) {
                drawRect(bit.color, at - Offset(w / 2, w / 4), Size(w, w / 2 * (0.4f + 0.6f * (cos(fall * 20f + bit.turn) + 1) / 2)))
            }
        }
    }
}

private fun DrawScope.star(at: Offset, radius: Float, degrees: Float, color: Color) {
    val path = Path().apply {
        repeat(8) {
            val r = if (it % 2 == 0) radius else radius * 0.42f
            val a = it * PI.toFloat() / 4
            val p = Offset(at.x + cos(a) * r, at.y + sin(a) * r)
            if (it == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    rotate(degrees, at) { drawPath(path, color) }
}
