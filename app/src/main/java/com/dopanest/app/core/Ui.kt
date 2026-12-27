package com.dopanest.app.core

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dopanest.app.R
import kotlin.math.sin

val Ink = Color(0xFF33304A)
val SubInk = Color(0xFF66564A)
val Cream = Color(0xFFFFF6E0)
val Gold = Color(0xFFFFD76A)
val Blue = Color(0xFF1476C6)
val DeepBlue = Color(0xFF0A4577)

/** 붓으로 칠한 판의 색. 시안의 색 그대로다. [under]는 아래로 비치는 두께다. */
enum class Plate(val fill: Color, val shade: Color, val line: Color, val under: Color?, val light: Color = Color.White) {
    White(Color(0xFFFFF6E0), Color(0xFFE3C993), Color(0xFF6B4A33), Color(0xFF4A3226)),
    Main(Color(0xFF1476C6), Color(0xFF0A4577), Color(0xFF0C4A7E), Color(0xFF0A3558), Color(0xFF7CC4F7)),
    Sky(Color(0xFFCFEAF7), Color(0xFF8CC4E0), Color(0xFF2C7FB5), null),
    Pick(Color(0xFFCFEAF7), Color(0xFF8CC4E0), Color(0xFF1476C6), Color(0xFF1476C6)),
    Field(Color(0xFFFFFCF2), Color(0xFFEAD9B4), Color(0xFF8A6A4A), null),
    Off(Color(0xFFE6DCC6), Color(0xFFCDBF9F), Color(0xFFA08C6E), null),
    Sheet(Color(0xFFFFF6E0), Color(0xFFEAD9B4), Color(0xFF6B4A33), null),
}

/** 화면을 꽉 채우는 배경. 폰 비율이 달라도 땅이 잘리지 않게 아래를 맞춘다. */
@Composable
fun Background(@DrawableRes image: Int) = Image(
    painterResource(image), null, Modifier.fillMaxSize(),
    contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter,
)

/** 손으로 그은 것처럼 살짝 구불거리는 둥근 네모 */
private fun wobbly(size: Size, corner: Float, unit: Float): Path {
    val round = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(minOf(corner, size.minDimension / 2)))) }
    val measure = PathMeasure().apply { setPath(round, true) }
    val count = (measure.length / (7 * unit)).toInt().coerceAtLeast(12)
    val points = List(count) {
        val at = measure.getPosition(measure.length * it / count)
        at + Offset(sin(it * 2.1f + size.width) + sin(it * 0.9f), sin(it * 1.7f + size.height) + sin(it * 0.7f + 2f)) * (0.75f * unit)
    }
    return Path().apply {
        val first = (points[0] + points[1]) / 2f
        moveTo(first.x, first.y)
        for (i in 1..count) {
            val p = points[i % count]
            val middle = (p + points[(i + 1) % count]) / 2f
            quadraticTo(p.x, p.y, middle.x, middle.y)
        }
        close()
    }
}

/** 붓으로 칠한 판. 버튼, 카드, 탭이 모두 이것을 쓴다. */
fun Modifier.painted(plate: Plate = Plate.White, corner: Dp = 18.dp, line: Color = plate.line) = drawWithCache {
    val u = 1.dp.toPx()
    val shape = wobbly(size, corner.toPx(), u)
    val w = size.width
    val h = size.height
    val brush = (h * 0.11f).coerceIn(2.5f * u, 9 * u)
    val shade = Path().apply {
        moveTo(w * 0.03f, h * 0.62f)
        quadraticTo(w * 0.04f, h * 0.9f, w * 0.12f + 8 * u, h * 0.9f)
        lineTo(w * 0.42f, h * 0.91f)
        moveTo(w * 0.09f, h * 0.76f)
        quadraticTo(w * 0.12f, h * 0.79f, w * 0.27f, h * 0.78f)
    }
    val reach = minOf(w * 0.2f, 58 * u)
    val shine = Path().apply {
        moveTo(w - reach * 1.35f, h * 0.13f)
        quadraticTo(w - reach * 0.55f, h * 0.12f, w - 9 * u, h * 0.42f)
        moveTo(w - reach * 1.05f, h * 0.26f)
        quadraticTo(w - reach * 0.6f, h * 0.27f, w - reach * 0.35f, h * 0.44f)
    }
    onDrawBehind {
        plate.under?.let { translate(top = 5 * u) { drawPath(shape, it) } }
        drawPath(shape, plate.fill)
        clipPath(shape) {
            drawPath(shade, plate.shade.copy(alpha = 0.6f), style = Stroke(brush, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(shine, plate.light.copy(alpha = 0.75f), style = Stroke(brush * 0.55f, cap = StrokeCap.Round))
        }
        drawPath(shape, line, style = Stroke(3 * u, join = StrokeJoin.Round))
    }
}

/** 누르면 쏙 들어갔다가 통 튀어나온다. */
@Composable
fun Modifier.press(label: String? = null, enabled: Boolean = true, role: Role = Role.Button, onClick: () -> Unit): Modifier {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(0.4f, Spring.StiffnessMedium), label = "누름")
    return graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(touch, null, enabled, label, role, onClick)
}

@Composable
fun PaintButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, main: Boolean = true, enabled: Boolean = true, size: Int = 20) = Box(
    modifier.press(enabled = enabled, onClick = onClick)
        .painted(if (!enabled) Plate.Off else if (main) Plate.Main else Plate.White)
        .heightIn(min = if (size >= 20) 56.dp else 44.dp).padding(horizontal = 14.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
) {
    if (enabled && main) Lettering(text, size, top = Color.White, bottom = Color(0xFFE4F3FF), edge = DeepBlue, playful = false)
    else Label(text, size, color = if (enabled) Ink else Color(0xFF7A6D58))
}

/** 글자를 적는 칸. 글자 그림으로 보여주려고 진짜 입력 칸은 투명하게 뒤에 둔다. */
@Composable
fun PaintField(value: String, onChange: (String) -> Unit, hint: String, max: Int, modifier: Modifier = Modifier) = BasicTextField(
    value, { onChange(it.replace("\n", " ").take(max)) },
    modifier.semantics { contentDescription = hint },
    textStyle = TextStyle(Color.Transparent, 21.sp), singleLine = true, cursorBrush = SolidColor(Color.Transparent),
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
) { field ->
    Box(Modifier.painted(Plate.Field).heightIn(min = 56.dp).padding(18.dp, 10.dp), contentAlignment = Alignment.CenterStart) {
        field()
        if (value.isEmpty()) Label(hint, 18, color = Color(0xFF766C5C), align = TextAlign.Start)
        else Row(verticalAlignment = Alignment.CenterVertically) {
            Label(value, if (value.length > 8) 18 else 22, Modifier.weight(1f, fill = false), align = TextAlign.Start)
            Box(Modifier.padding(start = 2.dp).size(2.5.dp, 24.dp).background(Blue))
        }
    }
}

// 아이콘. 32×32 칸에 그린 선 그림이다.
const val ShopIcon = "M5 12H27L29 28H3ZM10 14V10A6 6 0 0 1 22 10V14H18.5V10A2.5 2.5 0 0 0 13.5 10V14Z"
const val FriendsIcon = "M5.5 11a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0 -11 0ZM1 28C1 15 21 15 21 28ZM18.5 12a4.5 4.5 0 1 0 9 0a4.5 4.5 0 1 0 -9 0ZM23 28C23 23 22 20 20 18C26 16 31 20 31 28Z"
const val NestIcon = "M10.5 10a5.5 7 0 1 0 11 0a5.5 7 0 1 0 -11 0ZM2 18.500H30C30 25 25 29 16 29C7 29 2 25 2 18.500Z"
const val IslandIcon = "M10.500 7a5.500 5.500 0 1 0 11 0a5.500 5.500 0 1 0 -11 0ZM14.500 10H17.500V17H14.500ZM1 16H31C29 22 22 22 19 29H13C10 22 3 22 1 16Z"
const val MyIcon = "M9.500 10a6.500 6.500 0 1 0 13 0a6.500 6.500 0 1 0 -13 0ZM4 29C4 14 28 14 28 29Z"
const val ShirtIcon = "M11 4L1 10L5 17L9 15V28H23V15L27 17L31 10L21 4C19 8 13 8 11 4Z"
const val LockIcon = "M6 14H26V29H6ZM9 14V10A7 7 0 0 1 23 10V14H19V10A3 3 0 0 0 13 10V14Z"
const val PlusIcon = "M13 4H19V13H28V19H19V28H13V19H4V13H13Z"
const val BackIcon = "M20 4L24 8L15.500 16L24 24L20 28L8 16Z"
const val TalkIcon = "M4 5H28V22H16L9 29V22H4Z"
const val MenuIcon = "M4 5H28V10H4ZM4 13.500H28V18.500H4ZM4 22H28V27H4Z"

@Composable
fun Icon(path: String, modifier: Modifier = Modifier, color: Color = SubInk) {
    val shape = remember(path) { PathParser().parsePathString(path).toPath() }
    Spacer(modifier.drawBehind {
        scale(size.width / 32f, size.height / 32f, Offset.Zero) {
            drawPath(shape, color)
            drawPath(shape, color, style = Stroke(1.6f, join = StrokeJoin.Round))
        }
    })
}

/** 네모난 아이콘 버튼. 뒤로 가기와 메뉴에 쓴다. */
@Composable
fun IconButton(icon: String, name: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Box(
    modifier.size(48.dp, 46.dp).semantics { contentDescription = name }.press(onClick = onClick).painted(corner = 16.dp),
    contentAlignment = Alignment.Center,
) { Icon(icon, Modifier.size(22.dp), Ink) }

/** 화면 맨 위 제목. 시안처럼 위에서 [top]만큼 내려온다. */
@Composable
fun Title(text: String, modifier: Modifier = Modifier, top: Dp = 54.dp, onBack: (() -> Unit)? = null) = Box(modifier.fillMaxWidth().padding(top = top).height(48.dp)) {
    Lettering(text, 34, Modifier.align(Alignment.Center).padding(horizontal = 70.dp))
    if (onBack != null) IconButton(BackIcon, "뒤로 가기", Modifier.padding(start = 18.dp), onBack)
}

/** 숲 그림 위에 카드를 놓는 화면. 기록, 목표, 리포트, 친구, MY가 쓴다. */
@Composable
fun Page(title: String, onBack: (() -> Unit)? = null, tabs: Boolean = false, content: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxSize()) {
    Background(R.drawable.friends_bg)
    Fireflies()
    Column(
        Modifier.fillMaxSize().then(if (tabs) Modifier.aboveTabs() else Modifier.navigationBarsPadding())
            .verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        Arrangement.spacedBy(16.dp),
    ) {
        Title(title, Modifier.requiredWidth(390.dp), onBack = onBack)
        content()
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().painted(corner = 20.dp).padding(18.dp, 16.dp), Arrangement.spacedBy(12.dp), content = content)

/** 확인 창. 바깥을 눌러도 닫힌다. */
@Composable
fun PopUp(onClose: () -> Unit, buttons: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val pop = remember { Animatable(0.7f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(0.5f, Spring.StiffnessMediumLow)) }
    Box(
        Modifier.fillMaxSize().background(Color(0xAA12182E)).clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(horizontal = 34.dp).fillMaxWidth().graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                .painted(corner = 26.dp).clickable(remember { MutableInteractionSource() }, null) {}.padding(20.dp, 24.dp, 20.dp, 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(12.dp), content = buttons)
        }
    }
}

private class Tab(val name: String, val icon: String, val screen: Screen)

private val tabs = listOf(
    Tab("시장", ShopIcon, Screen.Shop), Tab("이웃", FriendsIcon, Screen.Friends), Tab("둥지", NestIcon, Screen.Nest),
    Tab("섬", IslandIcon, Screen.Island), Tab("일지", MyIcon, Screen.My),
)

val Screen.hasTabs get() = tabs.any { it.screen == this }

/** 아래 탭이 차지하는 높이만큼 비운다. */
@Composable
fun Modifier.aboveTabs() = navigationBarsPadding().padding(bottom = 76.dp)

@Composable
fun TabBar(now: Screen, modifier: Modifier = Modifier, onSelect: (Screen) -> Unit) = Box(modifier.fillMaxWidth()) {
    // 판의 둥근 모서리와 옆 테두리가 화면 밖으로 나가게 조금 크게 그린다.
    Spacer(Modifier.matchParentSize().offset(y = 2.dp).graphicsLayer { scaleX = 1.06f }.painted(Plate.Sheet, 2.dp))
    Row(Modifier.navigationBarsPadding().padding(10.dp, 9.dp, 10.dp, 5.dp), Arrangement.spacedBy(4.dp)) {
        tabs.forEach { tab ->
            val on = tab.screen == now
            Column(
                Modifier.weight(1f).height(62.dp).semantics { contentDescription = "${tab.name} 탭"; selected = on }
                    .press(role = Role.Tab) { if (!on) onSelect(tab.screen) }
                    .then(if (on) Modifier.painted(Plate.Sky, 16.dp) else Modifier),
                Arrangement.Center, Alignment.CenterHorizontally,
            ) {
                Icon(tab.icon, Modifier.size(27.dp), if (on) DeepBlue else SubInk)
                Label(tab.name, 14, Modifier.padding(top = 3.dp), if (on) DeepBlue else SubInk)
            }
        }
    }
}
