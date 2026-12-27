package com.dopanest.app.tracking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.Card
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PetState
import com.dopanest.app.core.SubInk
import com.dopanest.app.pet.PetView

/** 한 주를 돌아보는 리포트. 친구가 있으면 이어서 주간 재판으로 간다. */
@Composable
fun ReportScreen(pet: PetState, history: List<DayLog>, weekDays: Int, goals: Goals, hasFriends: Boolean, onNext: () -> Unit) = Page("주간 일지") {
    val week = remember(history, weekDays, goals) { report(history, goals, weekDays) }
    if (week == null) Label("이번 주에 측정한 기록이 없습니다", 17, Modifier.padding(vertical = 60.dp).fillMaxWidth(), Cream)
    else {
        Card {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                PetView(pet, Modifier.size(104.dp))
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    Label("약속 지킨 날 ${week.metDays}일", 26, align = TextAlign.Start)
                    Label("측정한 ${week.days.size}일 가운데 하루 약속을 모두 지킨 날", 15, color = SubInk, align = TextAlign.Start)
                }
            }
        }
        Card {
            Average("스마트폰 하루 평균", duration(week.phoneAverage), change(week.phoneChange))
            Average("수면 하루 평균", duration(week.sleepAverage), change(week.sleepChange))
            Average("충동 소비", "${week.impulses}건", null)
        }
        Card {
            Label("하루마다 쓴 시간", 18)
            WeekChart(week.days, goals.phoneMinutes) { it.phoneMinutes }
        }
    }
    PaintButton(if (hasFriends) "도깨비 재판으로 이동" else "확인", onNext, Modifier.fillMaxWidth())
}

@Composable
private fun Average(name: String, value: String, change: String?) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
        Label(name, 17, align = TextAlign.Start)
        if (change != null) Label(change, 14, color = SubInk, align = TextAlign.Start)
    }
    Label(value, 20)
}
