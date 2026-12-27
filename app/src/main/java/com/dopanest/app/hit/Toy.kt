package com.dopanest.app.hit

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.dopanest.app.R

/** 도구마다 때리는 방법과 맞는 반응이 다르다. */
enum class Motion {
    /** 머리 위로 휘둘러 납작하게 찍고 하늘로 날려 보낸다. */
    Slam,

    /** 머리에 통통 세 번 튀고 잠깐 앉았다 간다. 맞을 때마다 좌우로 휘청인다. */
    Bounce,

    /** 얼굴 정면으로 날아가 붙는다. 뒤로 밀려났다가 부르르 털어낸다. */
    Splat,
}

data class Toy(val id: String, val name: String, val word: String, val image: Int, val sound: Int, val motion: Motion)

const val DuckId = "toy_duck"

val toys = listOf(
    Toy("toy_hammer", "뿅망치", "뿅!", R.drawable.hit_toy_hammer, R.raw.hit_toy_hammer, Motion.Slam),
    Toy(DuckId, "고무 오리", "꽥!", R.drawable.hit_toy_duck, R.raw.hit_toy_duck, Motion.Bounce),
    Toy("toy_pie", "생크림 파이", "철퍽!", R.drawable.hit_toy_pie, R.raw.hit_toy_pie, Motion.Splat),
)

class ToySounds(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(3)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()).build()
    private val ids = toys.associate { it.id to pool.load(context, it.sound, 1) }

    /** [speed]가 1보다 작으면 묵직하게, 크면 가볍게 들린다. */
    fun play(toy: Toy, speed: Float) {
        pool.play(ids.getValue(toy.id), 1f, 1f, 1, 0, speed)
    }

    fun release() = pool.release()
}
