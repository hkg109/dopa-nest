package com.dopanest.app.shop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.Background
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Cream
import com.dopanest.app.core.DeepBlue
import com.dopanest.app.core.Icon
import com.dopanest.app.core.Ink
import com.dopanest.app.core.Label
import com.dopanest.app.core.LockIcon
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Plate
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.Title
import com.dopanest.app.core.painted
import com.dopanest.app.core.press
import com.dopanest.app.core.worn
import com.dopanest.app.nest.NestPet

private val hammer = Goods("toy_hammer", "뿅망치", "벌칙 시간에 쓰는 기본 도구", 0, R.drawable.hit_toy_hammer)
private val bags = listOf("의상" to clothes, "벌칙 도구" to listOf(hammer) + goods.filter { it.slot == null && it.id != UndoId })
private const val Columns = 6
private const val Rows = 6

/** 꾸미기. 부위마다 하나씩 입힌다. 아래 칸은 가진 물건과 아직 없는 물건을 함께 보여준다. */
@Composable
fun ClosetScreen(pet: PetState, owned: Set<String>, onToggle: (itemId: String) -> Unit, onDone: () -> Unit) {
    var bag by remember { mutableStateOf(bags[0]) }
    var selected by remember { mutableStateOf(clothes.find { it.id in pet.worn } ?: clothes[0]) }
    val hop = remember { Animatable(1f) }
    LaunchedEffect(pet.itemId) {
        hop.snapTo(0.84f)
        hop.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium))
    }
    fun has(item: Goods) = item == hammer || item.id in owned

    Box(Modifier.fillMaxSize()) {
        Background(R.drawable.nest_bg)
        Title("꾸미기", onBack = onDone)
        NestPet(
            pet, Modifier.align(Alignment.TopCenter).padding(top = 104.dp).width(200.dp),
            petModifier = Modifier.graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.9f)
                scaleY = hop.value
                scaleX = 2f - hop.value
            },
        )
        Slot.entries.forEachIndexed { index, slot ->
            val item = clothes.find { it.slot == slot && it.id in pet.worn }
            Column(
                Modifier.offset((if (index < 3) 14 else 322).dp, (108 + index % 3 * 74).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(54.dp, 50.dp).semantics { contentDescription = "${slot.label} ${item?.name ?: "비어 있음"}" }
                        .press(enabled = item != null) { selected = item!! }.painted(corner = 14.dp),
                    Alignment.Center,
                ) { if (item != null) Image(painterResource(item.image), null, Modifier.size(42.dp)) }
                Label(slot.label, 14, Modifier.padding(top = 2.dp), Cream)
            }
        }
        Row(
            Modifier.offset(y = 342.dp).padding(horizontal = 20.dp).fillMaxWidth().height(74.dp).painted(corner = 20.dp).padding(18.dp, 0.dp, 13.dp, 0.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                Label(selected.name, 20, align = TextAlign.Start)
                Label(selected.info, 15, color = SubInk, align = TextAlign.Start)
            }
            when {
                !has(selected) -> Label(if (selected.price == 0) "반짝몬 한정" else "미보유", 17, Modifier.padding(end = 8.dp), SubInk)
                selected.slot == null -> Label("보유 중", 17, Modifier.padding(end = 8.dp), Blue)
                selected.id in pet.worn -> PaintButton("해제", { onToggle(selected.id) }, Modifier.width(88.dp), main = false, size = 19)
                else -> PaintButton("착용", { onToggle(selected.id) }, Modifier.width(88.dp), size = 19)
            }
        }
        Column(Modifier.fillMaxSize().padding(top = 432.dp).painted(Plate.Sheet, 26.dp).padding(18.dp, 13.dp, 18.dp, 0.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                bags.forEach { one ->
                    Box(
                        Modifier.weight(1f).height(44.dp).press { bag = one }.painted(if (one == bag) Plate.Pick else Plate.White, 14.dp), Alignment.Center,
                    ) { Label(one.first, 17, color = if (one == bag) DeepBlue else Ink) }
                }
            }
            Column(
                Modifier.padding(top = 12.dp).fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 12.dp),
                Arrangement.spacedBy(5.dp),
            ) {
                repeat(Rows) { row ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
                        repeat(Columns) { column ->
                            Cell(bag.second.getOrNull(row * Columns + column), selected, pet.worn, ::has, Modifier.weight(1f)) { selected = it }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Cell(item: Goods?, selected: Goods, worn: Set<String>, has: (Goods) -> Boolean, modifier: Modifier, onSelect: (Goods) -> Unit) {
    val mine = item != null && has(item)
    val box = modifier.aspectRatio(1f)
    if (item == null) {
        Box(box.painted(Plate.Off, 13.dp))
        return
    }
    Box(
        box.semantics { contentDescription = item.name + if (item.id in worn) " 착용 중" else if (mine) " 보유 중" else " 미보유" }
            .press { onSelect(item) }.painted(if (item == selected) Plate.Pick else if (mine) Plate.Field else Plate.Off, 13.dp),
        Alignment.Center,
    ) {
        Image(painterResource(item.image), null, Modifier.size(40.dp).graphicsLayer { alpha = if (mine) 1f else 0.35f })
        if (!mine) Icon(LockIcon, Modifier.align(Alignment.BottomEnd).padding(5.dp).size(15.dp), SubInk)
        if (item.id in worn) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).painted(Plate.Main, 6.dp).padding(horizontal = 5.dp)) {
            Label("착용", 11, color = Cream)
        }
    }
}
