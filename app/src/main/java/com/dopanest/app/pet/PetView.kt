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
import androidx.compose.runtime.key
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
import com.dopanest.app.core.Headwear
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Quirk
import com.dopanest.app.core.shownQuirks
import com.dopanest.app.core.worn
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class Part { Wings, Body, Load, Bags, Eyes, Mouth, Neck, Glasses, Ear, Head, Hand, Bump, Tear, Bandage }

/**
 * 부위별 그림을 아래에서 위 순서로 겹쳐 요괴를 그린다. 부위마다 따로 움직여서 살아 있는 것처럼 보인다.
 * [talk]이 바뀔 때마다 입을 오물거린다.
 */
@Composable
fun PetView(state: PetState, modifier: Modifier = Modifier, silhouette: Boolean = false, talk: Any? = null) {
    BoxWithConstraints(modifier) {
        val sample = if (maxWidth < 170.dp) 2 else 1
        if (silhouette) {
            LayerImage(looks(state.species).bodies[0], sample, Modifier, ColorFilter.tint(Color.Black))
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

    val shut = remember { mutableStateOf(false) }
    // 어릴수록 자주 깜빡이고 몸을 많이 갸웃거린다. 청소년기에는 무심하고, 성체는 차분하다.
    val blink = listOf(900L..2400L, 1300L..3400L, 2400L..5400L, 1800L..4400L)[state.growth]
    val lean = listOf(2.4f, 1.6f, 0.6f, 0.9f)[state.growth]
    LaunchedEffect(blink) {
        while (true) {
            delay(Random.nextLong(blink.first, blink.last))
            repeat(if (Random.nextInt(4) == 0) 2 else 1) {
                shut.value = true
                delay(120)
                shut.value = false
                delay(110)
            }
        }
    }
    val canBlink = state.eyeStage < 2 && state.bodyStage < 3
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
            rotationZ = sway * lean
        },
    ) {
        val look = looks(state.species)
        val parts = petLayers(state)
        Part.entries.forEach { part ->
            PartImage(part, parts[part], sample, Modifier.at(spot(part, state))) { size ->
                when (part) {
                    Part.Wings -> scaleX = 1f - 0.16f * (fast * 0.25f + breath * 0.75f + 1f) / 2f
                    Part.Eyes -> {
                        scaleX *= babyEyes
                        scaleY *= babyEyes
                        if (canBlink && shut.value) alpha = 0f
                        // 2단계와 3단계 눈 그림이 거의 같아서, 3단계는 실눈으로 가늘게 만든다.
                        if (state.eyeStage == 3) {
                            scaleX *= 1.2f
                            scaleY *= 0.55f
                        }
                    }
                    // 초록은 마른 몸 그림이 따로 없어서 폭을 줄인다.
                    Part.Body -> if (state.species == "green") scaleX *= 1f - 0.05f * (state.bodyStage - 1).coerceAtLeast(0)
                    Part.Mouth -> scaleY *= chew.value * (1f + breath * 0.03f)
                    Part.Head, Part.Ear -> rotationZ += sway * 1.4f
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
            if (part == Part.Eyes && canBlink) LayerImage(look.shut, sample, Modifier.graphicsLayer {
                transformOrigin = EyeLine
                scaleX = babyEyes
                scaleY = babyEyes
                alpha = if (shut.value) 1f else 0f
            })
            // 이불은 얼굴 아래에, 나머지 못생긴 조각은 모자 위에 붙인다.
            if (part == Part.Body || part == Part.Head) state.shownQuirks.filter { it.behind == (part == Part.Body) }.forEach { quirk ->
                key(quirk) {
                    QuirkImage(quirk, Modifier.at(look.fit.of(quirk))) { size ->
                        when (quirk) {
                            Quirk.Snot -> { // 숨 쉴 때마다 콧물 방울이 부푼다
                                transformOrigin = TransformOrigin(0.52f, 0.66f)
                                scaleX *= 1f + breath * 0.16f
                                scaleY *= 1f + breath * 0.16f
                            }
                            Quirk.Steam -> {
                                translationY -= drip * size * 0.04f
                                alpha = 1f - drip * 0.8f
                            }
                            Quirk.Battery, Quirk.Bubbles, Quirk.Cloud -> translationY += breath * size * 0.012f
                            Quirk.Badge -> {
                                scaleX *= 1f + fast * 0.02f
                                scaleY *= 1f + fast * 0.02f
                            }
                            Quirk.Tag, Quirk.Hair, Quirk.Headset, Quirk.Invoice -> rotationZ = sway * 1.4f
                            Quirk.Bags, Quirk.Wallet, Quirk.Cup -> rotationZ = -sway * 0.8f
                            else -> Unit
                        }
                    }
                }
            }
            // 손에 든 아이템 위에 손을 한 번 더 그려서 꼭 쥔 것처럼 보이게 한다. 지팡이는 한 손으로 쥔다.
            if (part == Part.Hand && parts[part] != null) {
                Paw(state, sample, left = false)
                if (state.worn.none { it.startsWith("wand") }) Paw(state, sample, left = true)
            }
        }
        if (state.loadStage == 3) Flies(sample, sway, breath, fast)
    }
}

/** 소비 4단계: 점선을 그리며 맴도는 파리 세 마리 */
@Composable
private fun Flies(sample: Int, sway: Float, breath: Float, fast: Float) = FlySpots.forEachIndexed { index, (x, y, side) ->
    val turn = if (index % 2 == 0) 1f else -1f
    LayerImage(R.drawable.pet_fly, sample, Modifier.graphicsLayer {
        translationX = (x - 0.5f + turn * sway * 0.03f) * size.width
        translationY = (y - 0.5f + turn * breath * 0.025f + fast * 0.003f) * size.height
        scaleX = 0.17f * side
        scaleY = 0.17f
    })
}

private val FlySpots = listOf(Triple(0.10f, 0.42f, 1f), Triple(0.80f, 0.20f, -1f), Triple(0.92f, 0.58f, -1f))

/** 몸 그림에서 손만 오려낸 것. 물건 위에 겹치면 손으로 쥔 모습이 된다. */
@Composable
internal fun Paw(pet: PetState, sample: Int, left: Boolean, modifier: Modifier = Modifier) =
    LayerImage(bodyOf(pet), sample, modifier.clip(PawShape(pawAt(pet, left), if (pet.bodyStage == 3) 0.026f else 0.034f)))

private class PawShape(private val at: Offset, private val half: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = Outline.Generic(Path().apply {
        addOval(Rect(Offset(size.width * (at.x - half), size.height * (at.y - 0.035f)), Size(size.width * half * 2, size.height * 0.07f)))
    })
}

/** 손의 가운데. 그림을 1로 봤을 때의 위치이고, 몸이 마르면 가운데로 모인다. */
internal fun pawAt(pet: PetState, left: Boolean): Offset {
    val fit = looks(pet.species).fit
    val slim = slimness(pet)
    return Offset(fit.middle + (fit.hands - fit.middle + if (left) -fit.handGap else fit.handGap) * slim, fit.handY)
}

private fun slimness(pet: PetState) = when (pet.bodyStage) { 3 -> 0.66f; 2 -> 0.86f; else -> 1f }

/** 그림을 놓을 자리. [x], [y]는 그림의 가운데이고 [size]는 전체를 1로 본 크기다. */
private class Spot(val x: Float, val y: Float, val size: Float, val turn: Float = 0f)

private fun Modifier.at(spot: Spot?) = if (spot == null) this else graphicsLayer {
    translationX = (spot.x - 0.5f) * size.width
    translationY = (spot.y - 0.5f) * size.height
    scaleX = spot.size
    scaleY = spot.size
    rotationZ = spot.turn
}

/** 1024 그림의 ([fromX], [fromY])가 ([x], [y])에 오도록 줄여서 놓는다. */
private fun moved(size: Float, fromX: Float, fromY: Float, x: Float, y: Float) = Spot(x + (0.5f - fromX) * size, y + (0.5f - fromY) * size, size)

/** 종족마다 다른 머리, 귀, 목, 손의 자리. [brim]은 모자챙이 닿는 높이다. */
private class Fit(
    val headX: Float, val brim: Float, val earX: Float, val earY: Float, val neckX: Float, val neckY: Float,
    val hands: Float, val handGap: Float, val handY: Float, val middle: Float,
) {
    fun of(quirk: Quirk): Spot = when (quirk) {
        Quirk.Cable -> moved(0.95f, 0.47f, 0.86f, 0.47f, 0.86f)
        Quirk.Steam -> moved(0.9f, 0.5f, 0.43f, 0.5f, 0.42f)
        Quirk.Badge -> moved(0.85f, 0.72f, 0.43f, 0.66f, 0.37f)
        Quirk.Headset -> moved(0.66f, 0.5f, 0.59f, 0.5f, 0.55f)
        Quirk.Battery -> moved(1f, 0.11f, 0.34f, 0.13f, 0.36f)
        Quirk.Bubbles -> moved(1f, 0.86f, 0.4f, 0.87f, 0.38f)
        Quirk.Tag -> moved(0.9f, 0.21f, 0.5f, 0.29f, 0.46f)
        Quirk.Invoice -> moved(0.7f, 0.5f, 0.45f, 0.5f, 0.42f)
        Quirk.Bags -> moved(1f, 0.5f, 0.88f, 0.5f, 0.88f)
        Quirk.Cup -> moved(0.95f, 0.64f, 0.83f, 0.67f, 0.84f)
        Quirk.Wallet -> moved(1f, 0.1f, 0.85f, 0.14f, 0.86f)
        Quirk.Tape -> moved(0.6f, 0.7f, 0.69f, 0.62f, 0.62f)
        Quirk.Snot -> moved(0.6f, 0.55f, 0.67f, 0.53f, 0.615f)
        Quirk.Hair -> moved(0.85f, 0.5f, 0.39f, headX, brim - 0.065f)
        Quirk.Pillow -> moved(0.7f, 0.29f, 0.68f, 0.385f, 0.62f)
        Quirk.Blanket -> moved(0.85f, 0.5f, 0.73f, 0.5f, neckY - 0.04f)
        Quirk.Cloud -> moved(0.9f, 0.49f, 0.2f, headX, brim - 0.24f)
    }
}

/** 머리에 쓰는 것의 크기와, 가운데에서 챙까지의 높이(크기를 1로 봤을 때) */
private fun hat(id: String) = when (id) {
    "leafhat" -> 0.37f to 0.34f
    "mushroom" -> 0.38f to 0.28f
    "beanie" -> 0.37f to 0.36f
    "hat" -> 0.33f to 0.34f
    else -> 0.31f to 0.31f // 왕관
}

private fun spot(part: Part, pet: PetState): Spot? {
    val fit = looks(pet.species).fit
    return when (part) {
        Part.Wings -> Spot(0.5f, 0.6f, 0.86f)
        Part.Neck -> Spot(fit.neckX, fit.neckY + 0.03f, 0.16f)
        Part.Glasses -> Spot(0.5f, fit.brim + 0.13f, 0.30f)
        Part.Ear -> Spot(fit.earX, fit.earY, 0.2f, -16f)
        Part.Head -> pet.worn.find { it in Headwear }?.let(::hat)?.let { (size, down) -> Spot(fit.headX, fit.brim - down * size + 0.02f, size) }
        Part.Hand -> {
            val x = fit.middle + (fit.hands - fit.middle) * slimness(pet)
            when {
                pet.worn.any { it.startsWith("wand") } -> Spot(pawAt(pet, left = false).x + 0.075f, fit.handY - 0.085f, 0.32f)
                "orb" in pet.worn -> Spot(x, fit.handY - 0.03f, 0.17f)
                else -> Spot(x, fit.handY - 0.02f, 0.2f)
            }
        }
        Part.Bump -> moved(0.9f, 0.5f, 0.43f, fit.headX, fit.brim - 0.045f)
        Part.Tear -> moved(0.72f, 0.5f, 0.64f, 0.5f, 0.635f)
        Part.Bandage -> Spot(0.63f, fit.earY + 0.01f, 0.15f)
        else -> null
    }
}

private val EyeLine = TransformOrigin(0.5f, 0.54f)
private val Feet = TransformOrigin(0.5f, 0.93f)

/** 작은 요괴도 둥지 밖으로 얼굴이 보이게, 발이 아니라 몸 아래쪽을 기준으로 커진다. */
const val GrowthPivot = 0.72f

fun growthScale(growth: Int) = 0.64f + 0.12f * growth

@Composable
private fun InfiniteTransition.wave(millis: Int, label: String) =
    animateFloat(-1f, 1f, infiniteRepeatable(tween(millis, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = label)

/** 그림이 바뀌면 부위에 맞게 등장한다: 택배와 모자는 위에서 쿵, 눈과 혹은 뿅. [move]는 늘 하는 움직임이다. */
@Composable
private fun PartImage(part: Part, image: Int?, sample: Int, place: Modifier, move: GraphicsLayerScope.(size: Float) -> Unit) {
    var shown by remember { mutableStateOf(image) }
    val enter = remember { Animatable(1f) }
    LaunchedEffect(image) {
        if (image == shown) return@LaunchedEffect
        enter.snapTo(0f)
        shown = image
        enter.animateTo(1f, spring(0.4f, Spring.StiffnessMediumLow))
    }
    LayerImage(
        shown ?: return, sample,
        place.graphicsLayer {
            val e = enter.value
            transformOrigin = when (part) {
                Part.Eyes, Part.Bags -> EyeLine
                Part.Mouth -> TransformOrigin(0.5f, 0.62f)
                Part.Bump -> TransformOrigin(0.5f, 0.45f)
                Part.Body -> Feet
                else -> TransformOrigin.Center
            }
            when (part) {
                Part.Head, Part.Load -> {
                    translationY = (e - 1f) * size.height * 1.4f
                    // 바닥에 닿은 뒤 반동은 위로만 튄다.
                    if (e > 1f) translationY = -translationY * 0.5f
                }
                Part.Body -> {
                    scaleY = 0.72f + 0.28f * e
                    scaleX = 1.2f - 0.2f * e
                }
                Part.Eyes, Part.Bags, Part.Bump, Part.Bandage, Part.Glasses, Part.Ear, Part.Neck, Part.Hand -> {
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

/** 못생긴 조각은 하나씩 뿅 하고 나타난다. */
@Composable
private fun QuirkImage(quirk: Quirk, place: Modifier, move: GraphicsLayerScope.(size: Float) -> Unit) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(quirk.ordinal % 5 * 90L)
        enter.animateTo(1f, spring(0.4f, Spring.StiffnessMediumLow))
    }
    LayerImage(quirk.image, 2, place.graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, 0.6f)
        scaleX = enter.value
        scaleY = enter.value
        move(size.height)
    })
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

/** 한 종족의 그림. [bodies]는 몸 단계(보통, 조금 마름, 많이 마름)마다 깨끗함, 꼬질함, 더 꼬질함 순서로 있다. [lost]는 잠을 못 잔 눈이다. */
private class Looks(
    val fit: Fit, val bodies: List<Int>, val eyes: List<Int>, val lost: List<Int>, val low: Int, val shut: Int, val bags: List<Int>,
    val smile: Int, val laugh: Int, val sad: Int, val drool: Int,
)

private val Red = Looks(
    Fit(0.5f, 0.40f, 0.36f, 0.43f, 0.5f, 0.67f, 0.486f, 0.065f, 0.752f, 0.49f),
    listOf(
        R.drawable.pet_red_body_0_0, R.drawable.pet_red_body_0_1, R.drawable.pet_red_body_0_2,
        R.drawable.pet_red_body_1_0, R.drawable.pet_red_body_1_1, R.drawable.pet_red_body_1_2,
        R.drawable.pet_red_body_2_0, R.drawable.pet_red_body_2_1, R.drawable.pet_red_body_2_2,
    ),
    listOf(R.drawable.pet_red_eye_0, R.drawable.pet_red_eye_1, R.drawable.pet_red_eye_2, R.drawable.pet_red_eye_3),
    listOf(R.drawable.pet_red_eye_1_lost, R.drawable.pet_red_eye_1_lost, R.drawable.pet_red_eye_2_lost, R.drawable.pet_red_eye_3_lost),
    R.drawable.pet_red_eye_low, R.drawable.pet_red_eye_shut, listOf(R.drawable.pet_red_bags_1, R.drawable.pet_red_bags_2),
    R.drawable.pet_red_mouth_0, R.drawable.pet_red_mouth_laugh, R.drawable.pet_red_mouth_low, R.drawable.pet_red_mouth_drool,
)

private val Green = Looks(
    Fit(0.497f, 0.40f, 0.37f, 0.45f, 0.5f, 0.66f, 0.486f, 0.052f, 0.758f, 0.49f),
    listOf(
        R.drawable.pet_green_body_0_0, R.drawable.pet_green_body_0_1, R.drawable.pet_green_body_0_2,
        R.drawable.pet_green_body_1_0, R.drawable.pet_green_body_1_1, R.drawable.pet_green_body_1_2,
        R.drawable.pet_green_body_2_0, R.drawable.pet_green_body_2_1, R.drawable.pet_green_body_2_2,
    ),
    listOf(R.drawable.pet_green_eye_0, R.drawable.pet_green_eye_1, R.drawable.pet_green_eye_2, R.drawable.pet_green_eye_3),
    listOf(R.drawable.pet_green_eye_1_lost, R.drawable.pet_green_eye_1_lost, R.drawable.pet_green_eye_2_lost, R.drawable.pet_green_eye_3_lost),
    R.drawable.pet_green_eye_low, R.drawable.pet_green_eye_shut, listOf(R.drawable.pet_green_bags_1, R.drawable.pet_green_bags_2),
    R.drawable.pet_green_mouth_0, R.drawable.pet_green_mouth_laugh, R.drawable.pet_green_mouth_low, R.drawable.pet_green_mouth_drool,
)

private val Blue = Looks(
    Fit(0.504f, 0.43f, 0.38f, 0.48f, 0.5f, 0.68f, 0.508f, 0.058f, 0.775f, 0.505f),
    listOf(
        R.drawable.pet_blue_body_0_0, R.drawable.pet_blue_body_0_1, R.drawable.pet_blue_body_0_2,
        R.drawable.pet_blue_body_1_0, R.drawable.pet_blue_body_1_1, R.drawable.pet_blue_body_1_2,
        R.drawable.pet_blue_body_2_0, R.drawable.pet_blue_body_2_1, R.drawable.pet_blue_body_2_2,
    ),
    listOf(R.drawable.pet_blue_eye_0, R.drawable.pet_blue_eye_1, R.drawable.pet_blue_eye_2, R.drawable.pet_blue_eye_3),
    listOf(R.drawable.pet_blue_eye_1_lost, R.drawable.pet_blue_eye_1_lost, R.drawable.pet_blue_eye_2_lost, R.drawable.pet_blue_eye_3_lost),
    R.drawable.pet_blue_eye_low, R.drawable.pet_blue_eye_shut, listOf(R.drawable.pet_blue_bags_1, R.drawable.pet_blue_bags_2),
    R.drawable.pet_blue_mouth_0, R.drawable.pet_blue_mouth_laugh, R.drawable.pet_blue_mouth_low, R.drawable.pet_blue_mouth_drool,
)

private fun looks(species: String) = when (species) { "red" -> Red; "green" -> Green; else -> Blue }

private fun bodyOf(pet: PetState) = looks(pet.species).bodies[(pet.bodyStage - 1).coerceAtLeast(0) * 3 + pet.loadStage.coerceAtMost(2)]

private val items = mapOf(
    "wings" to R.drawable.pet_item_wings, "bell" to R.drawable.pet_item_bell, "glasses" to R.drawable.pet_item_glasses,
    "ribbon" to R.drawable.pet_item_ribbon, "pin_flower" to R.drawable.pet_item_pin_flower, "pin_gem" to R.drawable.pet_item_pin_gem,
    "hat" to R.drawable.pet_item_hat, "leafhat" to R.drawable.pet_item_leafhat, "mushroom" to R.drawable.pet_item_mushroom, "beanie" to R.drawable.pet_item_beanie,
    "crown_leaf" to R.drawable.pet_item_crown_leaf, "crown_fire" to R.drawable.pet_item_crown_fire, "crown_ice" to R.drawable.pet_item_crown_ice,
    "wand_flower" to R.drawable.pet_item_wand_flower, "wand_fire" to R.drawable.pet_item_wand_fire, "wand_ice" to R.drawable.pet_item_wand_ice,
    "pudding" to R.drawable.pet_item_pudding, "cookie" to R.drawable.pet_item_cookie, "icecream" to R.drawable.pet_item_icecream, "orb" to R.drawable.pet_item_orb,
)
private val Pins = setOf("ribbon", "pin_flower", "pin_gem")

/** 지금 상태에서 부위마다 어떤 그림을 쓸지 고른다. 겹치는 순서는 [Part]의 순서다. */
private fun petLayers(state: PetState): Map<Part, Int?> {
    val look = looks(state.species)
    val eye = state.eyeStage
    val body = state.bodyStage
    val fine = maxOf(eye, state.loadStage, body) == 0
    val worn = state.worn
    fun item(fits: (String) -> Boolean) = worn.find(fits)?.let(items::get)
    return mapOf(
        Part.Wings to item { it == "wings" },
        Part.Body to bodyOf(state),
        Part.Load to listOf(null, R.drawable.pet_load_1, R.drawable.pet_load_2, R.drawable.pet_load_3)[state.loadStage.coerceIn(0, 3)],
        // 수면 2단계부터 다크서클이 생기고 3단계부터 짙어진다.
        Part.Bags to if (body == 0) null else look.bags[if (body == 1) 0 else 1],
        Part.Eyes to if (body == 3) look.lost[eye] else if (eye == 0 && state.mood < 2 && !fine) look.low else look.eyes[eye],
        Part.Mouth to when {
            eye == 3 || body == 3 -> look.drool
            fine && state.mood >= 3 -> look.laugh
            !fine && state.mood < 2 -> look.sad
            else -> look.smile
        },
        Part.Neck to item { it == "bell" },
        Part.Glasses to item { it == "glasses" },
        Part.Ear to item { it in Pins },
        Part.Head to item { it in Headwear },
        Part.Hand to item { it == "orb" || it.startsWith("wand") || it == "pudding" || it == "cookie" || it == "icecream" },
        Part.Bump to listOf(null, R.drawable.pet_bump_1, R.drawable.pet_bump_2, R.drawable.pet_bump_3)[state.bumps],
        Part.Tear to R.drawable.pet_tear.takeIf { state.bumps > 0 },
        Part.Bandage to R.drawable.pet_item_bandage.takeIf { state.bandage },
    )
}

@Preview
@Composable
private fun PetViewPreview() = PetView(PetState(species = "red", eyeStage = 3, bumps = 3), Modifier.size(200.dp))
