package com.dopanest.app.nest

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.BlankScreen
import com.dopanest.app.core.PetState
import com.dopanest.app.pet.PetView

/** DP-8 베스트·워스트 발표. [myWeekChange]는 7일 점수 변화의 합이며 화면에 숫자로 보여주지 않는다. */
@Composable
fun WeekResultScreen(myPet: PetState, myWeekChange: Int, onHitWorst: () -> Unit, onDone: () -> Unit) {
    BlankScreen("베스트·워스트 발표 (DP-8)") {
        PetView(myPet, Modifier.size(200.dp))
        Button(onClick = onHitWorst) { Text("워스트 때리기") }
        Button(onClick = onDone) { Text("둥지로") }
    }
}
