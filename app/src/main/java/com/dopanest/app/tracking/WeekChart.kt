package com.dopanest.app.tracking

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.Blue
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.Ink
import com.dopanest.app.core.Label
import com.dopanest.app.core.Plate
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.press
import java.time.LocalDate

private const val WeekDayNames = "월화수목금토일"

/** 최근 7일 막대그래프. 점선은 목표다. 막대를 누르면 그날의 값이 위에 나온다. */
@Composable
fun WeekChart(days: List<DayLog>, goal: Int, minutes: (DailyRecord) -> Int) {
    var picked by remember(days) { mutableIntStateOf(days.lastIndex) }
    val grow = remember(days, goal) { Animatable(0f) }
    LaunchedEffect(days, goal) { grow.animateTo(1f, tween(450)) }
    val top = maxOf(goal, days.maxOf { minutes(it.record) }, 1) * 1.1f
    fun DrawScope.goalLine(y: Float) = drawLine(
        SubInk, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
    )
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            val date = LocalDate.ofEpochDay(days[picked].day)
            Label("${date.monthValue}월 ${date.dayOfMonth}일 ${duration(minutes(days[picked].record))}", 17)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(20.dp, 2.dp).drawBehind { goalLine(size.height / 2) })
                Label("목표 ${duration(goal)}", 14, color = SubInk)
            }
        }
        Row(
            Modifier.fillMaxWidth().height(140.dp).drawWithContent {
                drawContent()
                drawLine(Plate.White.shade, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                goalLine(size.height * (1f - goal / top))
            },
        ) {
            days.forEachIndexed { index, log ->
                val value = minutes(log.record)
                val day = LocalDate.ofEpochDay(log.day)
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .semantics { contentDescription = "${day.monthValue}월 ${day.dayOfMonth}일 ${duration(value)}, 목표 ${duration(goal)}" }
                        .press("값 보기") { picked = index }
                        .drawBehind {
                            val wide = 22.dp.toPx()
                            val high = size.height * value / top * grow.value
                            val round = CornerRadius(minOf(4.dp.toPx(), high))
                            val bar = Rect(Offset((size.width - wide) / 2, size.height - high), Size(wide, high))
                            drawPath(Path().apply { addRoundRect(RoundRect(bar, topLeft = round, topRight = round)) }, if (index == picked) Blue else Color(0xFF8DBDE6))
                        },
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
            days.forEachIndexed { index, log ->
                Label("${WeekDayNames[LocalDate.ofEpochDay(log.day).dayOfWeek.value - 1]}", 14, Modifier.weight(1f), if (index == picked) Ink else SubInk)
            }
        }
    }
}
