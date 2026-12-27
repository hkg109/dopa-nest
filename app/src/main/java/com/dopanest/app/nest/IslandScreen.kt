package com.dopanest.app.nest

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.Background
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Fireflies
import com.dopanest.app.core.Gold
import com.dopanest.app.core.Label
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.Title
import com.dopanest.app.core.aboveTabs
import com.dopanest.app.core.painted
import com.dopanest.app.core.press
import java.time.DayOfWeek
import java.time.LocalDate

/** 섬 위에 둥지가 놓이는 자리. 뒤에 있는 것부터 그리고, 내 둥지는 맨 앞이다. */
private val spots = listOf(114 to -22, -4 to 24, 231 to 24)
private val mySpot = 114 to 72

/** 섬. 나와 친구들의 둥지가 한곳에 모인다. */
@Composable
fun IslandScreen(me: Member, friends: List<Member>, onVisit: (Member) -> Unit, onHome: () -> Unit, onInvite: () -> Unit) {
    val float by rememberInfiniteTransition(label = "섬").animateFloat(-1f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "섬")
    val daysLeft = DayOfWeek.SUNDAY.value - LocalDate.now().dayOfWeek.value
    Box(Modifier.fillMaxSize()) {
        Background(R.drawable.island_bg)
        Fireflies()
        Title("도깨비 섬")
        Row(Modifier.align(Alignment.TopCenter).padding(top = 116.dp), Arrangement.spacedBy(8.dp)) {
            Label("도깨비 재판", 18, color = Cream)
            Label(if (daysLeft == 0) "오늘 밤" else "${daysLeft}일 전", 18, color = Gold)
        }
        Label("매주 일요일 밤 반짝몬과 홀림몬을 선정합니다", 15, Modifier.align(Alignment.TopCenter).padding(top = 142.dp), Cream)
        Box(Modifier.offset(4.dp, 172.dp).size(382.dp, 394.dp).graphicsLayer { translationY = float * 6.dp.toPx() }) {
            Image(painterResource(R.drawable.island_isle), "둥지들이 모인 섬", Modifier.fillMaxSize())
            (friends.zip(spots) + (me to mySpot)).forEach { (member, spot) ->
                NestPet(
                    member.pet,
                    // 그림 좌표를 화면 좌표로 옮긴다. 섬 그림은 (-6, -72)에서 시작하고, 둥지는 0.37배로 놓인다.
                    Modifier.offset(((spot.first + 6 - 20 * 0.37f) * 1.027f).dp, ((spot.second + 72 - 206 * 0.37f) * 1.027f).dp)
                        .requiredWidth((400 * 0.37f * 1.027f).dp),
                )
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).aboveTabs().padding(20.dp, 0.dp, 20.dp, 22.dp).fillMaxWidth(),
            Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                (friends + me).forEach { member ->
                    Box(
                        Modifier.weight(1f).height(48.dp).press("둥지 방문") { if (member.isMe) onHome() else onVisit(member) }.painted(corner = 16.dp).padding(horizontal = 6.dp),
                        Alignment.Center,
                    ) { Label(member.name, 18) }
                }
            }
            if (friends.size < MaxFriends) PaintButton("이웃 초대", onInvite, Modifier.fillMaxWidth())
        }
    }
}
