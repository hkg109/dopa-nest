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

/** DP-4 둥지. [onOpenDemo]는 완성되면 버튼 대신 내 요괴를 3초 눌렀을 때 부른다. */
@Composable
fun NestScreen(myPet: PetState, myName: String, onOpenShop: () -> Unit, onOpenDemo: () -> Unit) {
    BlankScreen("둥지 (DP-4)") {
        PetView(myPet, Modifier.size(200.dp))
        Text(myName)
        Button(onClick = onOpenShop) { Text("상점") }
        Button(onClick = onOpenDemo) { Text("시연용 입력") }
    }
}
