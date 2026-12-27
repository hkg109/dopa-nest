package com.dopanest.app.core

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Screen { Intro, Nest, WeekResult, Hit, Shop, Demo }

data class AppState(
    val screen: Screen = Screen.Intro,
    val pet: PetState = PetState(species = "blue"),
    val petName: String = "",
    val stars: Int = 500,
    val owned: Set<String> = emptySet(),
)

// shortcut: 앱을 완전히 끄면 값이 사라진다. DP-11에서 점수 계산과 DataStore 저장을 붙인다.
class AppViewModel : ViewModel() {
    private val _state = MutableStateFlow(AppState())
    val state = _state.asStateFlow()

    fun goTo(screen: Screen) = _state.update { it.copy(screen = screen) }

    fun hatch(species: String, name: String) = _state.update {
        it.copy(screen = Screen.Nest, pet = PetState(species = species), petName = name)
    }

    fun hit() = _state.update {
        it.copy(pet = it.pet.copy(bumps = (it.pet.bumps + 1).coerceAtMost(3)))
    }

    fun reset() = _state.update { AppState() }
}
