package com.dopanest.app.intro

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.dopanest.app.core.BlankScreen

/** DP-3 시작 장면. 이름까지 지으면 [onDone]을 부른다. */
@Composable
fun IntroScreen(onDone: (species: String, name: String) -> Unit) {
    BlankScreen("너와 함께할 도깨비불을 골라줘 (DP-3)") {
        Button(onClick = { onDone("blue", "이름 없는 요괴") }) { Text("파란 도깨비불") }
        Button(onClick = { onDone("red", "이름 없는 요괴") }) { Text("빨간 도깨비불") }
        Button(onClick = { onDone("green", "이름 없는 요괴") }) { Text("초록 도깨비불") }
    }
}
