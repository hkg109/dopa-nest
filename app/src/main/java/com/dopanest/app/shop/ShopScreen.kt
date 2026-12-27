package com.dopanest.app.shop

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.dopanest.app.core.BlankScreen

/** DP-6 상점. 휴대폰의 뒤로 가기를 누르면 둥지로 돌아간다. */
@Composable
fun ShopScreen(stars: Int, owned: Set<String>, onBuy: (itemId: String) -> Unit) {
    BlankScreen("상점 (DP-6)") {
        Text("별 ${stars}개")
        Button(onClick = { onBuy("toy_duck") }) { Text("고무 오리 사기") }
    }
}
