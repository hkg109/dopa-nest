package com.dopanest.app.shop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.Background
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Gold
import com.dopanest.app.core.Icon
import com.dopanest.app.core.Label
import com.dopanest.app.core.Lettering
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.Plate
import com.dopanest.app.core.PlusIcon
import com.dopanest.app.core.PopUp
import com.dopanest.app.core.StarBurst
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.aboveTabs
import com.dopanest.app.core.painted
import com.dopanest.app.core.press

/** DP-6 요괴 상점. 실제 결제는 없고 별만 줄어든다. [undoUsed]면 이번 주 되돌리기를 이미 썼다. */
@Composable
fun ShopScreen(stars: Int, owned: Set<String>, undoUsed: Boolean, onBuy: (itemId: String) -> Unit, onWear: (itemId: String) -> Unit, onStars: (count: Int) -> Unit) {
    var selected by remember { mutableStateOf(goods[1]) }
    var asking by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var charging by remember { mutableStateOf(false) }
    var charged by remember { mutableIntStateOf(0) }
    var bought by remember { mutableIntStateOf(0) }
    val keeper = remember { Animatable(0f) }
    val shownStars by animateIntAsState(stars, tween(700), label = "별")
    fun has(item: Goods) = if (item.id == UndoId) undoUsed else item.id in owned
    // 물건을 팔면 상점 도깨비가 신나서 들썩인다.
    LaunchedEffect(bought) {
        if (bought > 0) repeat(3) {
            keeper.animateTo(1f, tween(90))
            keeper.animateTo(0f, tween(90))
        }
    }

    Box(Modifier.fillMaxSize()) {
        Background(R.drawable.shop_bg)
        Column(
            Modifier.fillMaxSize().padding(top = 300.dp).aboveTabs().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            goods.chunked(3).forEach { row ->
                Box(Modifier.fillMaxWidth()) {
                    Image(painterResource(R.drawable.shop_shelf), null, Modifier.padding(top = 92.dp).padding(horizontal = 12.dp).fillMaxWidth().height(26.dp), contentScale = ContentScale.FillBounds)
                    Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth()) {
                        row.forEach { item -> ShelfItem(item, item == selected, has(item), Modifier.weight(1f)) { selected = item } }
                    }
                }
            }
        }
        Box(Modifier.size(390.dp, 306.dp)) {
            Image(
                painterResource(R.drawable.shop_top), null,
                Modifier.fillMaxSize().graphicsLayer { translationY = -keeper.value * 6.dp.toPx() }, contentScale = ContentScale.FillBounds,
            )
            Lettering("도깨비 시장", 27, Modifier.offset(98.dp, 66.dp).width(162.dp))
            Row(
                Modifier.align(Alignment.TopEnd).padding(top = 64.dp, end = 14.dp).press("별 구매") { charging = true }.height(46.dp).painted(corner = 16.dp).padding(horizontal = 12.dp),
                Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
            ) {
                Image(painterResource(R.drawable.shop_star), "보유한 별", Modifier.size(22.dp))
                Label("$shownStars", 20)
                Icon(PlusIcon, Modifier.size(15.dp), Blue)
            }
            Column(Modifier.offset(184.dp, 124.dp).size(194.dp, 134.dp).painted(corner = 20.dp).padding(14.dp, 13.dp, 14.dp, 12.dp), Arrangement.SpaceBetween) {
                Column {
                    Label(selected.name, 19)
                    Label(selected.info, 14, Modifier.padding(top = 3.dp), SubInk, TextAlign.Start)
                }
                val short = stars < selected.price
                PaintButton(
                    if (has(selected)) "구매 완료" else if (short) "별 구매" else "구매", { if (short) charging = true else asking = true },
                    Modifier.fillMaxWidth(), enabled = !has(selected), size = 19,
                )
            }
        }
        if (asking) PopUp({ asking = false }, {
            PaintButton("취소", { asking = false }, Modifier.weight(1f), main = false)
            PaintButton("구매", {
                onBuy(selected.id)
                asking = false
                done = true
                bought++
            }, Modifier.weight(1f))
        }) {
            Image(painterResource(selected.image), null, Modifier.size(104.dp))
            Label("${selected.name} 구매", 24)
            Row(Modifier.padding(top = 2.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Image(painterResource(R.drawable.shop_star), null, Modifier.size(22.dp))
                Label("${selected.price}개를 사용합니다", 18)
            }
            Label("구매 후 남는 별 ${stars - selected.price}개", 16, color = SubInk)
        }
        if (done) PopUp({ done = false }, {
            if (selected.slot != null) PaintButton("착용", {
                onWear(selected.id)
                done = false
            }, Modifier.weight(1f), main = false)
            PaintButton("확인", { done = false }, Modifier.weight(1f))
        }) {
            Image(painterResource(selected.image), null, Modifier.size(104.dp))
            Label("구매 완료", 26)
            Label("${selected.name} 구매를 완료했습니다", 17, color = SubInk)
        }
        if (charging) StarPopUp({ charging = false }) {
            onStars(it)
            charging = false
            charged = it
            bought++
        }
        if (charged > 0) PopUp({ charged = 0 }, { PaintButton("확인", { charged = 0 }, Modifier.weight(1f)) }) {
            Image(painterResource(R.drawable.shop_star), null, Modifier.size(84.dp))
            Label("구매 완료", 26)
            Label("별 ${charged}개를 받았습니다", 17, color = SubInk)
        }
        StarBurst(bought, Offset(0.5f, 0.42f))
    }
}

/** 별 묶음과 가격(원). 별 100개를 1,000원으로 가정한다. */
private val starPacks = listOf(100 to "1,000원", 300 to "3,000원", 500 to "5,000원")

/** 별을 사는 창. 시연용이라 실제로 결제하지 않는다. */
@Composable
private fun StarPopUp(onClose: () -> Unit, onBuy: (count: Int) -> Unit) {
    var picked by remember { mutableIntStateOf(starPacks[1].first) }
    PopUp(onClose, {
        PaintButton("취소", onClose, Modifier.weight(1f), main = false)
        PaintButton("구매", { onBuy(picked) }, Modifier.weight(1f))
    }) {
        Label("별 구매", 24)
        starPacks.forEach { (count, price) ->
            Row(
                Modifier.fillMaxWidth().semantics { selected = count == picked }.press("고르기", role = Role.RadioButton) { picked = count }
                    .painted(if (count == picked) Plate.Pick else Plate.Field).padding(16.dp, 13.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
            ) {
                Image(painterResource(R.drawable.shop_star), null, Modifier.size(26.dp))
                Label("별 ${count}개", 19, Modifier.weight(1f), align = TextAlign.Start)
                Label(price, 18, color = Blue)
            }
        }
        Label("시연용 화면이라 실제로 결제되지 않습니다", 14, color = SubInk)
    }
}

@Composable
private fun ShelfItem(item: Goods, selected: Boolean, has: Boolean, modifier: Modifier, onClick: () -> Unit) {
    // 고른 물건은 커져서 살랑살랑 흔들린다.
    val grow by animateFloatAsState(if (selected) 1.12f else 1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium), label = "고름")
    val swing by rememberInfiniteTransition(label = "흔들").animateFloat(-5f, 5f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "흔들")
    val glow by animateFloatAsState(if (selected) 1f else 0f, tween(150), label = "테두리")
    Column(
        modifier.press("고르기", onClick = onClick).drawBehind {
            drawRoundRect(Color(0xFF7CC4F7).copy(alpha = 0.16f * glow), cornerRadius = CornerRadius(18.dp.toPx()))
            drawRoundRect(Blue.copy(alpha = glow), cornerRadius = CornerRadius(18.dp.toPx()), style = Stroke(4.5.dp.toPx()))
        }.padding(top = 10.dp, bottom = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painterResource(item.image), null,
            Modifier.size(84.dp).graphicsLayer {
                scaleX = grow
                scaleY = grow
                rotationZ = if (selected) swing else 0f
            },
        )
        Label(item.name, 16, Modifier.padding(top = 24.dp), Cream)
        Row(Modifier.height(24.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            if (has) Label("구매 완료", 15, color = Gold)
            else {
                Image(painterResource(R.drawable.shop_star), "별", Modifier.size(17.dp))
                Label("${item.price}", 17, color = Gold)
            }
        }
    }
}
