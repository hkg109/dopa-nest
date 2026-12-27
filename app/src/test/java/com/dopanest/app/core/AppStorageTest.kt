package com.dopanest.app.core

import androidx.datastore.preferences.core.emptyPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class AppStorageTest {
    @Test
    fun `저장했다가 읽으면 모든 값이 그대로다`() {
        val state = AppState(
            screen = Screen.Nest,
            hatched = true,
            pet = PetState("red", eyeStage = 1, loadStage = 2, bodyStage = 3, bumps = 3, itemId = "ribbon", mood = 4, bandage = true),
            petName = "도깨비",
            stars = 120,
            owned = setOf("toy_duck", "ribbon"),
        )
        assertEquals(state, state.toPreferences().toAppState())
    }

    @Test
    fun `저장된 값이 없으면 시작 장면부터다`() {
        assertEquals(AppState(), emptyPreferences().toAppState())
    }

    @Test
    fun `처음으로 돌아가면 시작 장면부터다`() {
        assertEquals(AppState(), AppState().toPreferences().toAppState())
    }
}
