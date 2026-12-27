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
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Card
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.growthName
import com.dopanest.app.core.press
import com.dopanest.app.pet.PetView
import java.time.DayOfWeek
import java.time.LocalDate

/** 섬 위에 둥지가 놓이는 자리. 뒤에 있는 것부터 그리고, 내 둥지는 맨 앞이다. */
private val spots = listOf(114 to -22, -4 to 24, 231 to 24)
private val mySpot = 114 to 72

/** 섬 그림을 카드 안에 맞추는 배율 */
private const val Scale = 0.92f

/** 섬. 나와 친구들의 둥지가 한곳에 모인다. */
@Composable
fun IslandScreen(me: Member, friends: List<Member>, onVisit: (Member) -> Unit, onHome: () -> Unit, onInvite: () -> Unit) {
    val float by rememberInfiniteTransition(label = "섬").animateFloat(-1f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "섬")
    val daysLeft = DayOfWeek.SUNDAY.value - LocalDate.now().dayOfWeek.value
    Page("우리 섬", tabs = true) {
        NestPanel(Modifier.height(364.dp)) {
            Box(Modifier.offset((Scale * 4 - 10).dp, 2.dp).size((Scale * 382).dp, (Scale * 394).dp).graphicsLayer { translationY = float * 4.dp.toPx() }) {
                Image(painterResource(R.drawable.island_isle), "둥지들이 모인 섬", Modifier.fillMaxSize())
                (friends.zip(spots) + (me to mySpot)).forEach { (member, spot) ->
                    NestPet(
                        member.pet,
                        // 그림 좌표를 화면 좌표로 옮긴다. 섬 그림은 (-6, -72)에서 시작하고, 둥지는 0.37배로 놓인다.
                        Modifier.offset(((spot.first + 6 - 20 * 0.37f) * 1.027f * Scale).dp, ((spot.second + 72 - 206 * 0.37f) * 1.027f * Scale).dp)
                            .requiredWidth((400 * 0.37f * 1.027f * Scale).dp),
                    )
                }
            }
        }
        Card {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Label("주간 재판", 18)
                Label(if (daysLeft == 0) "오늘 밤" else "${daysLeft}일 전", 16, color = Blue)
            }
            Label("매주 일요일 밤 베스트와 워스트를 선정합니다", 14, color = SubInk, align = TextAlign.Start)
        }
        Card {
            (listOf(me) + friends).forEach { member ->
                Row(
                    Modifier.fillMaxWidth().press("둥지 방문") { if (member.isMe) onHome() else onVisit(member) }.height(52.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                ) {
                    PetView(member.pet, Modifier.size(52.dp))
                    Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
                        Label(member.name, 17, align = TextAlign.Start)
                        Label(member.pet.growthName, 14, color = SubInk, align = TextAlign.Start)
                    }
                    Label(if (member.isMe) "내 둥지" else "방문", 15, color = Blue)
                }
            }
        }
        if (friends.size < MaxFriends) PaintButton("친구 초대", onInvite, Modifier.fillMaxWidth())
    }
}
