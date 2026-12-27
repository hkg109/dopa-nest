package com.dopanest.app.core

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Screen { Intro, Nest, WeekResult, Hit, Shop, Demo }

/** [screen]을 뺀 나머지 값은 폰에 저장된다. 값을 추가하면 AppStorage.kt에도 추가한다. */
data class AppState(
    val screen: Screen = Screen.Intro,
    val hatched: Boolean = false,
    val pet: PetState = PetState(species = "blue"),
    val petName: String = "",
    val stars: Int = 500,
    val owned: Set<String> = emptySet(),
)

// DP-11에서 점수와 마지막 계산 날짜도 여기에 추가한다.
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = AppStorage(application)
    private val _state = MutableStateFlow<AppState?>(null)

    /** 저장된 값을 다 읽기 전에는 null이다. */
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = storage.load()
            _state.filterNotNull().collect(storage::save)
        }
    }

    fun goTo(screen: Screen) = change { it.copy(screen = screen) }

    fun hatch(species: String, name: String) = change {
        it.copy(screen = Screen.Nest, hatched = true, pet = PetState(species = species), petName = name)
    }

    fun hit() = change {
        it.copy(pet = it.pet.copy(bumps = (it.pet.bumps + 1).coerceAtMost(3)))
    }

    fun reset() = change { AppState() }

    private fun change(transform: (AppState) -> AppState) = _state.update { it?.let(transform) }
}
