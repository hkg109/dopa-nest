package com.dopanest.app.tracking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Card
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Plate
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.look
import com.dopanest.app.core.painted
import com.dopanest.app.core.press
import com.dopanest.app.pet.PetView

/** 내 요괴와 기록 연동 상태 */
@Composable
fun MyScreen(pet: PetState, name: String, goals: Goals, onGoal: () -> Unit, onRecords: () -> Unit) {
    val context = LocalContext.current
    val usage = remember { Usage(context) }
    var linked by remember { mutableStateOf(usage.allowed()) }
    // 설정에서 켜고 돌아오면 바로 바뀐다.
    LifecycleResumeEffect(Unit) {
        linked = usage.allowed()
        onPauseOrDispose { }
    }
    Page("MY", tabs = true) {
        Card {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                PetView(pet, Modifier.size(104.dp))
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    Label(name, 24, align = TextAlign.Start)
                    Label(pet.look, 16, color = SubInk, align = TextAlign.Start)
                }
            }
        }
        Label("하루 목표", 18, Modifier.padding(top = 6.dp))
        Column(Modifier.fillMaxWidth().painted(corner = 20.dp)) {
            Link("스마트폰 사용", "${duration(goals.phoneMinutes)} 이하", onGoal)
            Divider()
            Link("수면", "${duration(goals.sleepMinutes)} 이상", onGoal)
            Divider()
            Link("내 기록", "보기", onRecords)
        }
        Label("기록 연동", 18, Modifier.padding(top = 6.dp))
        Column(Modifier.fillMaxWidth().painted(corner = 20.dp)) {
            Link("스마트폰 사용 시간", if (linked) "연동 완료" else "연동하기", usage::openSettings)
            Divider()
            Link("수면 시간", if (linked) "연동 완료" else "연동하기", usage::openSettings)
            Divider()
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 18.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Label("결제 알림", 17)
                Label("준비 중", 16, color = SubInk)
            }
        }
        Label("기록은 이 휴대폰에서만 처리하며 외부로 전송하지 않습니다", 14, Modifier.fillMaxWidth(), SubInk)
    }
}

@Composable
private fun Link(name: String, value: String, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().press(value, onClick = onClick).height(56.dp).padding(horizontal = 18.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Label(name, 17)
        Label(value, 16, color = Blue)
    }

@Composable
private fun Divider() = Box(Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(1.dp).background(Plate.White.line))
