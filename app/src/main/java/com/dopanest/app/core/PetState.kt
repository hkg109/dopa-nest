package com.dopanest.app.core

/** 요괴의 모습. 값의 뜻은 docs/SPEC.md 3장에 있다. */
data class PetState(
    val species: String,
    val eyeStage: Int = 0,
    val loadStage: Int = 0,
    val bodyStage: Int = 0,
    val bumps: Int = 0,
    val itemId: String? = null,
    val mood: Int = 2,
    val bandage: Boolean = false,
)
