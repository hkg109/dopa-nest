package com.dopanest.app.pet

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.PetState
import com.dopanest.app.core.worn
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class Part { Wings, Body, Neck, Eyes, Mouth, Glasses, Ear, Head, Load, Hand, Bump, Tear, Bandage }

/**
 * 부위별 그림을 아래에서 위 순서로 겹쳐 요괴를 그린다. 부위마다 따로 움직여서 살아 있는 것처럼 보인다.
 * [talk]이 바뀔 때마다 입을 오물거린다.
 */
@Composable
fun PetView(state: PetState, modifier: Modifier = Modifier, silhouette: Boolean = false, talk: Any? = null) {
    BoxWithConstraints(modifier) {
        val sample = if (maxWidth < 170.dp) 2 else 1
        if (silhouette) {
            LayerImage(bodies(state.species)[0], sample, Modifier, ColorFilter.tint(Color.Black))
        } else {
            LivingPet(state, sample, talk)
        }
    }
}

@Composable
private fun LivingPet(state: PetState, sample: Int, talk: Any?) {
    val clock = rememberInfiniteTransition(label = "요괴")
    // 잠이 부족할수록 천천히, 크게 출렁인다.
    val tired = state.bodyStage
    val breath by clock.wave(1300 + tired * 350, "숨")
    val sway by clock.wave(2300, "흔들")
    val fast by clock.wave(260, "파르르")
    val drip by clock.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "눈물")

    val blink = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(1600, 4200))
            repeat(if (Random.nextInt(4) == 0) 2 else 1) {
                blink.animateTo(0.08f, tween(70))
                blink.animateTo(1f, tween(110))
            }
        }
    }
    val chew = remember { Animatable(1f) }
    LaunchedEffect(talk) {
        if (talk != null) repeat(5) {
            chew.animateTo(0.55f, tween(80))
            chew.animateTo(1.08f, tween(80))
        }
        chew.animateTo(1f)
    }

    val swell = 0.016f + tired * 0.009f
    val grown by animateFloatAsState(growthScale(state.growth), spring(0.4f, Spring.StiffnessLow), label = "성장")
    // 어릴수록 눈이 커 보인다.
    val babyEyes = 1f + (3 - state.growth) * 0.05f
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, GrowthPivot)
            scaleX = grown
            scaleY = grown
        }.graphicsLayer {
            transformOrigin = Feet
            scaleY = 1f + breath * swell
            scaleX = 1f - breath * swell * 0.8f
            rotationZ = sway * 0.9f
        },
    ) {
        val parts = petLayers(state)
        Part.entries.forEach { part ->
            PartImage(part, parts[part], sample) { size ->
                if (part == Part.Eyes) {
                    scaleX *= babyEyes
                    scaleY *= babyEyes
                }
                when (part) {
                    Part.Wings -> scaleX = 1f - 0.16f * (fast * 0.25f + breath * 0.75f + 1f) / 2f
                    Part.Eyes -> when {
                        state.eyeStage == 3 -> { // 용수철 화면 눈이 달달 떨린다
                            translationY += fast * size * 0.006f
                            rotationZ = sway * 2.5f
                        }
                        state.eyeStage == 2 -> { // 어질어질
                            rotationZ = sway * 3f
                            scaleY *= blink.value
                        }
                        state.loadStage >= 2 -> { // 별 눈이 반짝인다
                            scaleX *= 1f + breath * 0.05f
                            scaleY *= 1f + breath * 0.05f
                        }
                        state.bodyStage < 2 -> scaleY *= blink.value
                    }
                    Part.Mouth -> {
                        scaleY *= chew.value * (1f + breath * 0.03f)
                        if (state.bodyStage == 3 && state.eyeStage < 2) translationY += breath * size * 0.004f
                    }
                    Part.Head, Part.Ear -> rotationZ = sway * 1.4f
                    Part.Load -> rotationZ = -sway * (0.5f + state.loadStage * 0.5f) // 쌓인 택배가 휘청인다
                    Part.Bump -> {
                        scaleX *= 1f + fast * 0.02f
                        scaleY *= 1f + breath * 0.06f
                    }
                    Part.Tear -> {
                        translationY += drip * size * 0.07f
                        alpha = if (drip > 0.75f) (1f - drip) * 4f else (drip * 5f).coerceAtMost(1f)
                    }
                    else -> Unit
                }
            }
            // 손에 든 아이템 위에 손을 한 번 더 그려서 꼭 쥔 것처럼 보이게 한다.
            if (part == Part.Hand && parts[part] != null) Paw(state.species, sample, left = false)
        }
    }
}

/** 몸 그림에서 손만 오려낸 것. 물건 위에 겹치면 손으로 쥔 모습이 된다. */
@Composable
internal fun Paw(species: String, sample: Int, left: Boolean, modifier: Modifier = Modifier) =
    LayerImage(bodies(species)[0], sample, modifier.clip(if (left) LeftPaw else RightPaw))

private class PawShape(private val x: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Generic(Path().apply { addOval(Rect(Offset(size.width * x, size.height * 0.845f), Size(size.width * 0.072f, size.height * 0.096f))) })
}

private val LeftPaw = PawShape(0.364f)
private val RightPaw = PawShape(0.564f)

private val Feet = TransformOrigin(0.5f, 0.93f)

/** 작은 요괴도 둥지 밖으로 얼굴이 보이게, 발이 아니라 몸 아래쪽을 기준으로 커진다. */
const val GrowthPivot = 0.72f

fun growthScale(growth: Int) = 0.64f + 0.12f * growth

@Composable
private fun InfiniteTransition.wave(millis: Int, label: String) =
    animateFloat(-1f, 1f, infiniteRepeatable(tween(millis, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = label)

/** 그림이 바뀌면 부위에 맞게 등장한다: 택배와 모자는 위에서 쿵, 눈과 혹은 뿅. [move]는 늘 하는 움직임이다. */
@Composable
private fun PartImage(part: Part, image: Int?, sample: Int, move: GraphicsLayerScope.(size: Float) -> Unit) {
    var shown by remember { mutableStateOf(image) }
    val enter = remember { Animatable(1f) }
    LaunchedEffect(image) {
        if (image == shown) return@LaunchedEffect
        enter.snapTo(0f)
        shown = image
        enter.animateTo(1f, spring(if (part == Part.Load) 0.45f else 0.35f, Spring.StiffnessMediumLow))
    }
    LayerImage(
        shown ?: return, sample,
        Modifier.graphicsLayer {
            val e = enter.value
            transformOrigin = when (part) {
                Part.Eyes -> TransformOrigin(0.5f, 0.58f)
                Part.Mouth -> TransformOrigin(0.5f, 0.68f)
                Part.Bump -> TransformOrigin(0.5f, 0.45f)
                Part.Head, Part.Ear, Part.Glasses, Part.Bandage -> TransformOrigin(0.5f, 0.48f)
                Part.Neck, Part.Hand -> TransformOrigin(0.55f, 0.82f)
                else -> Feet
            }
            when (part) {
                Part.Load, Part.Head -> {
                    translationY = (e - 1f) * size.height * 0.6f
                    // 바닥에 닿은 뒤 반동은 위로만 튄다.
                    if (e > 1f) translationY = -translationY * 0.5f
                }
                Part.Body -> {
                    scaleY = 0.72f + 0.28f * e
                    scaleX = 1.2f - 0.2f * e
                }
                Part.Eyes, Part.Bump, Part.Bandage, Part.Glasses, Part.Ear, Part.Neck, Part.Hand -> {
                    scaleX = e
                    scaleY = e
                }
                Part.Mouth -> scaleX = 0.4f + 0.6f * e
                Part.Wings -> alpha = e.coerceIn(0f, 1f)
                Part.Tear -> Unit
            }
            move(size.height)
        },
    )
}

@Composable
private fun LayerImage(id: Int, sample: Int, modifier: Modifier, filter: ColorFilter? = null) {
    val resources = LocalContext.current.resources
    val image = remember(id, sample) { loadLayer(resources, id, sample) }
    Image(image, null, modifier.fillMaxSize(), colorFilter = filter)
}

// 둥지에는 요괴가 네 마리라 같은 그림을 여러 번 읽지 않게 모아 둔다. 작은 요괴는 절반 크기로 읽는다.
private val layerCache = object : LruCache<Pair<Int, Int>, ImageBitmap>(64 * 1024 * 1024) {
    override fun sizeOf(key: Pair<Int, Int>, value: ImageBitmap) = value.width * value.height * 4
}

private fun loadLayer(resources: Resources, id: Int, sample: Int): ImageBitmap =
    layerCache[id to sample] ?: BitmapFactory
        .decodeResource(resources, id, BitmapFactory.Options().apply { inSampleSize = sample })
        .asImageBitmap()
        .also { layerCache.put(id to sample, it) }

private fun bodies(species: String) = when (species) {
    "red" -> listOf(R.drawable.pet_red_body_0, R.drawable.pet_red_body_1, R.drawable.pet_red_body_2, R.drawable.pet_red_body_3)
    "green" -> listOf(R.drawable.pet_green_body_0, R.drawable.pet_green_body_1, R.drawable.pet_green_body_2, R.drawable.pet_green_body_3)
    else -> listOf(R.drawable.pet_blue_body_0, R.drawable.pet_blue_body_1, R.drawable.pet_blue_body_2, R.drawable.pet_blue_body_3)
}

private fun bySpecies(species: String, red: Int, green: Int, blue: Int) =
    when (species) { "red" -> red; "green" -> green; else -> blue }

/** 지금 상태에서 부위마다 어떤 그림을 쓸지 고른다. 겹치는 순서는 [Part]의 순서다. */
private fun petLayers(state: PetState): Map<Part, Int?> {
    val eye = state.eyeStage
    val load = state.loadStage
    val body = state.bodyStage
    val worst = maxOf(eye, load, body)
    val eyes = when {
        eye == 3 && load == 3 -> R.drawable.pet_eye_3_low // 택배탑에 안 가리게 낮춘 눈
        eye == 3 -> R.drawable.pet_eye_3
        eye == 2 -> R.drawable.pet_eye_2
        eye == 1 || (body == 1 && load < 2) -> R.drawable.pet_eye_1
        body >= 2 -> R.drawable.pet_eye_sleep
        load >= 2 -> R.drawable.pet_eye_star
        else -> bySpecies(state.species, R.drawable.pet_red_eye_0, R.drawable.pet_green_eye_0, R.drawable.pet_blue_eye_0)
    }
    val mouth = when {
        worst == 0 -> if (state.mood >= 3) R.drawable.pet_mouth_laugh else R.drawable.pet_mouth_smile
        eye == 3 && load == 3 && body == 3 ->
            bySpecies(state.species, R.drawable.pet_red_mouth_all, R.drawable.pet_green_mouth_all, R.drawable.pet_blue_mouth_all)
        worst == 1 -> if (eye == 0 && body == 0) R.drawable.pet_mouth_pout else R.drawable.pet_mouth_meh
        eye == worst -> R.drawable.pet_mouth_phone
        load == worst -> R.drawable.pet_mouth_load
        else -> R.drawable.pet_mouth_sleep
    }
    val worn = state.worn
    return mapOf(
        Part.Wings to R.drawable.pet_item_wings.takeIf { "wings" in worn },
        Part.Body to bodies(state.species)[body],
        Part.Eyes to eyes,
        Part.Mouth to mouth,
        Part.Neck to R.drawable.pet_item_bell.takeIf { "bell" in worn },
        // 네모 화면 눈 위에는 안경이 맞지 않아서 잠깐 벗는다.
        Part.Glasses to R.drawable.pet_item_glasses.takeIf { "glasses" in worn && eye < 2 },
        Part.Ear to R.drawable.pet_item_ribbon.takeIf { "ribbon" in worn },
        Part.Head to if ("hat" in worn) R.drawable.pet_item_hat else R.drawable.pet_item_mushroom.takeIf { "mushroom" in worn },
        Part.Hand to R.drawable.pet_item_orb.takeIf { "orb" in worn },
        Part.Load to listOf(null, R.drawable.pet_load_1, R.drawable.pet_load_2, R.drawable.pet_load_3)[load],
        Part.Bump to listOf(null, R.drawable.pet_bump_1, R.drawable.pet_bump_2, R.drawable.pet_bump_3)[state.bumps],
        Part.Tear to R.drawable.pet_tear.takeIf { state.bumps > 0 },
        Part.Bandage to R.drawable.pet_item_bandage.takeIf { state.bandage },
    )
}

@Preview
@Composable
private fun PetViewPreview() = PetView(PetState(species = "red", eyeStage = 3, bumps = 3), Modifier.size(200.dp))
