package com.dopanest.app.core

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// 앱의 글자는 글꼴이 아니라 글자 그림이다. core_letters_*.webp에 칸마다 한 글자씩 그려져 있다.
// 밑그림은 주아체(OFL 1.1)를 다듬어 만들었다.
private const val EmPerCell = 0.8f
private const val Space = 0.28f
private const val LineHeight = 1.3f

class LetterSheet(val image: ImageBitmap, private val columns: Int, letters: String, widths: List<Int>) {
    val cell = image.width / columns
    private val index = letters.withIndex().associate { it.value to it.index }
    private val advances = widths.map { it / 100f }

    fun has(text: String) = text.all { it.isWhitespace() || it in index }
    fun place(letter: Char) = index[letter]?.let { IntOffset(it % columns * cell, it / columns * cell) }
    fun advance(letter: Char) = index[letter]?.let { advances[it] } ?: if (letter == ' ') Space else 1f
}

/** [small]에는 한글 2350자가 다 있고, [big]에는 앱 문구에 나오는 글자만 크게 있다. */
class Letters(val small: LetterSheet, val big: LetterSheet) {
    companion object {
        fun load(resources: Resources): Letters {
            val (small, smallWidths, big, bigWidths) = resources.openRawResource(R.raw.core_letters).bufferedReader().readLines()
            fun sheet(id: Int, columns: Int, letters: String, widths: String): LetterSheet {
                val drawn = BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inScaled = false })
                // 색은 그릴 때 입히므로 투명도만 남겨 메모리를 4분의 1로 줄인다.
                return LetterSheet(drawn.extractAlpha().asImageBitmap().also { drawn.recycle() }, columns, letters, widths.split(",").map(String::toInt))
            }
            return Letters(sheet(R.drawable.core_letters_small, 49, small, smallWidths), sheet(R.drawable.core_letters_big, 20, big, bigWidths))
        }
    }
}

val LocalLetters = staticCompositionLocalOf<Letters> { error("Letters가 없다") }

private class Line(val text: String, val width: Float)

private class Block(val lines: List<Line>, val em: Float, val sheet: LetterSheet)

private fun LetterSheet.width(text: String) = text.sumOf { advance(it).toDouble() }.toFloat()

/** 낱말 단위로 줄을 바꾼다. 낱말 하나가 [maxWidth]보다 길면 전체를 줄여서 맞춘다. */
private fun arrange(text: String, em: Float, maxWidth: Float, sheet: LetterSheet): Block {
    val longest = text.split(' ', '\n').maxOf(sheet::width) * em
    val size = if (longest > maxWidth && maxWidth > 0f) em * maxWidth / longest else em
    val lines = text.split('\n').flatMap { paragraph ->
        val out = mutableListOf<String>()
        for (word in paragraph.split(' ')) {
            val joined = if (out.isEmpty()) word else "${out.last()} $word"
            if (out.isNotEmpty() && sheet.width(joined) * size <= maxWidth + 0.5f) out[out.lastIndex] = joined else out += word
        }
        out
    }
    return Block(lines.map { Line(it, sheet.width(it) * size) }, size, sheet)
}

@Composable
private fun Drawn(text: String, size: Int, modifier: Modifier, align: TextAlign, edge: Float, draw: DrawScope.(Block, (LetterPen) -> Unit) -> Unit) {
    val letters = LocalLetters.current
    val sheet = if (size >= 18 && letters.big.has(text)) letters.big else letters.small
    var block by remember { mutableStateOf<Block?>(null) }
    Spacer(
        modifier
            .semantics { this.text = AnnotatedString(text) }
            .layout { measurable, constraints ->
                val em = size.dp.toPx() * fontScale
                val pad = em * edge
                val max = if (constraints.hasBoundedWidth) constraints.maxWidth - pad * 2 else Float.MAX_VALUE
                val made = arrange(text, em, max, sheet)
                block = made
                val w = ceil(made.lines.maxOf { it.width } + pad * 2).toInt().coerceIn(constraints.minWidth, constraints.maxWidth)
                val h = ceil(made.lines.size * made.em * LineHeight + pad).toInt().coerceIn(constraints.minHeight, constraints.maxHeight)
                val placed = measurable.measure(Constraints.fixed(w, h))
                layout(w, h) { placed.place(0, 0) }
            }
            .drawBehind {
                val now = block ?: return@drawBehind
                val pad = now.em * edge
                val top = (this.size.height - now.lines.size * now.em * LineHeight) / 2
                draw(now) { pen ->
                    var count = 0
                    now.lines.forEachIndexed { row, line ->
                        var x = if (align == TextAlign.Start) pad else (this.size.width - line.width) / 2
                        for (letter in line.text) {
                            val wide = now.sheet.advance(letter) * now.em
                            pen.letter(this, now, letter, Offset(x + wide / 2, top + (row + 0.5f) * now.em * LineHeight), count++)
                            x += wide
                        }
                    }
                }
            },
    )
}

private fun interface LetterPen {
    fun letter(scope: DrawScope, block: Block, letter: Char, center: Offset, count: Int)
}

private fun DrawScope.stamp(block: Block, letter: Char, center: Offset, color: Color) {
    val from = block.sheet.place(letter) ?: return
    val side = block.em / EmPerCell
    drawImage(
        block.sheet.image, from, IntSize(block.sheet.cell, block.sheet.cell),
        IntOffset((center.x - side / 2).roundToInt(), (center.y - side / 2).roundToInt()), IntSize(side.roundToInt(), side.roundToInt()),
        colorFilter = ColorFilter.tint(color),
    )
}

/** 안내 글자. 읽기 쉽게 꾸밈 없이 한 색으로 그린다. */
@Composable
fun Label(text: String, size: Int = 16, modifier: Modifier = Modifier, color: Color = Ink, align: TextAlign = TextAlign.Center) =
    Drawn(text, size, modifier, align, 0f) { _, write -> write { scope, block, letter, center, _ -> scope.stamp(block, letter, center, color) } }

/** 제목과 버튼 글자. 요괴 그림처럼 진한 테두리와 붓결을 넣는다. [playful]이면 글자마다 살짝 기울어진다. */
@Composable
fun Lettering(
    text: String, size: Int, modifier: Modifier = Modifier,
    top: Color = Color(0xFFFFFBEA), bottom: Color = Color(0xFFFFD98A), edge: Color = Color(0xFF2A2145), playful: Boolean = true,
) = Drawn(text, size, modifier, TextAlign.Center, 0.12f) { block, write ->
    val thick = block.em * 0.085f
    fun tilt(count: Int) = if (playful) sin(count * 2.4f + 0.6f) * 3.2f else 0f
    fun shift(center: Offset, count: Int) = if (playful) center + Offset(0f, cos(count * 1.9f) * block.em * 0.025f) else center
    write { scope, b, letter, center, count ->
        val at = shift(center, count)
        scope.rotate(tilt(count), at) {
            stamp(b, letter, at + Offset(0f, thick * 1.7f), edge)
            repeat(12) { stamp(b, letter, at + Offset(cos(it * PI.toFloat() / 6), sin(it * PI.toFloat() / 6)) * thick, edge) }
        }
    }
    drawContext.canvas.saveLayer(Rect(Offset.Zero, this.size), Paint())
    write { scope, b, letter, center, count ->
        val at = shift(center, count)
        scope.rotate(tilt(count), at) { stamp(b, letter, at, Color.White) }
    }
    drawRect(Brush.verticalGradient(listOf(top, bottom)), blendMode = BlendMode.SrcAtop)
    // 글자 안쪽에만 남는 비스듬한 붓결
    val step = block.em * 0.62f
    var x = -this.size.height
    while (x < this.size.width) {
        drawLine(
            Color.White.copy(alpha = 0.55f), Offset(x + this.size.height * 0.62f, this.size.height * 0.16f), Offset(x + this.size.height * 0.4f, this.size.height * 0.5f),
            block.em * 0.09f, blendMode = BlendMode.SrcAtop,
        )
        x += step
    }
    drawContext.canvas.restore()
}
