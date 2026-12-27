package com.dopanest.app.hit

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.BlankScreen
import com.dopanest.app.core.PetState
import com.dopanest.app.pet.PetView

/** DP-14 때리기. [onHit]은 한 번 맞을 때마다, [onDone]은 끝나고 둥지로 갈 때 부른다. */
@Composable
fun HitScene(pet: PetState, ownedToys: Set<String>, onHit: () -> Unit, onDone: () -> Unit) {
    BlankScreen("때리기 (DP-14)") {
        PetView(pet, Modifier.size(200.dp))
        Button(onClick = onHit) { Text("뿅망치") }
        Button(onClick = onDone) { Text("둥지로") }
    }
}
