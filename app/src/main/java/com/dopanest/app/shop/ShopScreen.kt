package com.dopanest.app.shop

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Card
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.Plate
import com.dopanest.app.core.PopUp
import com.dopanest.app.core.StarBurst
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.painted
import com.dopanest.app.core.press

private val shelves = listOf("의상" to goods.filter { it.slot != null }, "벌칙 도구" to goods.filter { it.slot == null && it.id != UndoId }, "회복" to goods.filter { it.id == UndoId })

/** DP-6 상점. 실제 결제는 없고 별만 줄어든다. [undoUsed]면 이번 주 되돌리기를 이미 썼다. */
@Composable
fun ShopScreen(stars: Int, owned: Set<String>, undoUsed: Boolean, onBuy: (itemId: String) -> Unit, onWear: (itemId: String) -> Unit) {
    var selected by remember { mutableStateOf<Goods?>(null) }
    var done by remember { mutableStateOf(false) }
    var bought by remember { mutableIntStateOf(0) }
    val shownStars by animateIntAsState(stars, tween(700), label = "별")
    fun has(item: Goods) = if (item.id == UndoId) undoUsed else item.id in owned
    fun close() {
        selected = null
        done = false
    }

    Box(Modifier.fillMaxSize()) {
        Page("상점", tabs = true) {
            Card {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Label("보유한 별", 17)
                    Price("$shownStars", 22)
                }
            }
            shelves.forEach { (name, items) ->
                Label(name, 18, Modifier.padding(top = 6.dp))
                items.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                        row.forEach { item -> Product(item, has(item), Modifier.weight(1f)) { selected = item } }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        selected?.let { item ->
            val short = stars < item.price
            PopUp(::close, {
                when {
                    done && item.slot != null -> {
                        PaintButton("착용", {
                            onWear(item.id)
                            close()
                        }, Modifier.weight(1f), main = false)
                        PaintButton("확인", ::close, Modifier.weight(1f))
                    }
                    done || has(item) -> PaintButton("확인", ::close, Modifier.weight(1f))
                    else -> {
                        PaintButton("취소", ::close, Modifier.weight(1f), main = false)
                        PaintButton(if (short) "별 부족" else "구매", {
                            onBuy(item.id)
                            done = true
                            bought++
                        }, Modifier.weight(1f), enabled = !short)
                    }
                }
            }) {
                Image(painterResource(item.image), null, Modifier.size(112.dp))
                if (done) {
                    Label("구매 완료", 23)
                    Label("${item.name} 구매가 완료되었습니다", 16, color = SubInk)
                } else {
                    Label(item.name, 23)
                    Label(item.info, 16, color = SubInk)
                    when {
                        has(item) -> Label(if (item.id == UndoId) "이번 주 사용 완료" else "구매 완료", 17, color = Blue)
                        else -> {
                            Price("${item.price}", 21)
                            Label(if (short) "별 ${item.price - stars}개가 부족합니다" else "구매 후 남는 별 ${stars - item.price}개", 15, color = SubInk)
                        }
                    }
                }
            }
        }
        StarBurst(bought, Offset(0.5f, 0.4f))
    }
}

@Composable
private fun Price(text: String, size: Int) = Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
    Image(painterResource(R.drawable.shop_star), "별", Modifier.size(size.dp))
    Label(text, size)
}

@Composable
private fun Product(item: Goods, has: Boolean, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.press("상품 보기", onClick = onClick).painted(corner = 18.dp).padding(8.dp, 8.dp, 8.dp, 12.dp),
    Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally,
) {
    Box(Modifier.fillMaxWidth().height(88.dp).painted(Plate.Field, 12.dp, Plate.Field.fill), Alignment.Center) {
        Image(painterResource(item.image), null, Modifier.size(70.dp))
    }
    Label(item.name, 15)
    if (has) Label(if (item.id == UndoId) "사용 완료" else "구매 완료", 14, color = Blue) else Price("${item.price}", 15)
}
