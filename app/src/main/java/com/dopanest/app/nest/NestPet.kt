package com.dopanest.app.nest

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.PetState
import com.dopanest.app.pet.PetView

/** 둥지에 앉은 요괴. 가로 400, 세로 466 비율이고, [unit]은 가로의 1/400이다. */
@Composable
fun NestPet(
    pet: PetState?,
    modifier: Modifier = Modifier,
    branch: Boolean = false,
    petModifier: Modifier = Modifier,
    spin: () -> Float = { 0f },
    talk: Any? = null,
    inside: @Composable BoxScope.(unit: Dp) -> Unit = {},
) = BoxWithConstraints(modifier.aspectRatio(400f / 466f)) {
    val u = maxWidth / 400
    if (branch) Layer(R.drawable.nest_branch, u, 376, 90)
    Layer(R.drawable.nest_back, u, 246, 190)
    if (pet != null) PetView(
        pet,
        // 발밑이 아니라 몸 가운데를 축으로 돌아야 공중제비처럼 보인다.
        Modifier.offset(x = u * 17.8f).size(u * 363.8f).then(petModifier).graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 0.62f)
            rotationZ = spin()
        },
        talk = talk,
    )
    inside(u)
    Layer(R.drawable.nest_front, u, 246, 190)
}

@Composable
private fun Layer(@DrawableRes image: Int, u: Dp, y: Int, height: Int) = Image(
    painterResource(image), null, Modifier.offset(y = u * y).size(u * 400, u * height), contentScale = ContentScale.FillBounds,
)

/** 밝은 화면에서 둥지를 올려놓는 하늘색 자리 */
@Composable
fun NestPanel(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFFDCEBF8)), content = content)
