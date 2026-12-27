package com.dopanest.app.tracking

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.dopanest.app.core.BlankScreen
import com.dopanest.app.core.DailyRecord

/** DP-5 시연용 입력. */
@Composable
fun DemoScreen(onDay: (DailyRecord) -> Unit, onWeek: () -> Unit, onReset: () -> Unit) {
    BlankScreen("시연용 입력 (DP-5)") {
        Button(onClick = { onDay(DailyRecord(phoneMinutes = 420, impulseCount = 2, sleepMinutes = 300)) }) {
            Text("하루 지나기")
        }
        Button(onClick = onWeek) { Text("일주일 지나기") }
        Button(onClick = onReset) { Text("처음으로") }
    }
}
