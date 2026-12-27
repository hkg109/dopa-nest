package com.dopanest.app.pet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.PetState

/** DP-2가 진짜 그림으로 바꿀 임시 요괴. 지금은 종족 색과 혹 개수만 보인다. */
@Composable
fun PetView(state: PetState, modifier: Modifier = Modifier, silhouette: Boolean = false) {
    val bodyColor = when {
        silhouette -> Color.Black
        state.species == "red" -> Color(0xFFE57373)
        state.species == "green" -> Color(0xFF81C784)
        else -> Color(0xFF64B5F6)
    }
    Canvas(modifier) {
        val unit = size.minDimension / 10
        drawCircle(bodyColor, radius = unit * 3.5f, center = Offset(center.x, center.y + unit))
        if (silhouette) return@Canvas
        for (side in listOf(-1, 1)) {
            drawCircle(Color.Black, radius = unit * 0.4f, center = Offset(center.x + side * unit * 1.3f, center.y + unit * 0.5f))
        }
        repeat(state.bumps) { index ->
            drawCircle(Color(0xFFFF8A80), radius = unit * 0.7f, center = Offset(center.x + (index - 1) * unit * 1.6f, center.y - unit * 2.4f))
        }
    }
}

@Preview
@Composable
private fun PetViewPreview() = PetView(PetState(species = "blue", bumps = 3), Modifier.size(200.dp))
