package com.dopanest.app.core

import androidx.datastore.preferences.core.emptyPreferences
import com.dopanest.app.nest.exampleFriends
import com.dopanest.app.talk.Cue
import com.dopanest.app.tracking.DayLog
import com.dopanest.app.tracking.Goals
import org.junit.Assert.assertEquals
import org.junit.Test

class AppStorageTest {
    @Test
    fun `저장했다가 읽으면 모든 값이 그대로다`() {
        val state = AppState(
            screen = Screen.Nest,
            hatched = true,
            pet = PetState("red", eyeStage = 1, loadStage = 2, bodyStage = 3, bumps = 3, itemId = "ribbon", mood = 4, bandage = true, quirks = setOf(Quirk.Cable, Quirk.Snot)),
            petName = "도깨비",
            persona = "매사 긍정적인 성격",
            ai = true,
            petLine = "또 새벽이야?",
            lines = mapOf(Cue.Tap1 to "유튜브 또 봤지?", Cue.Best to "나 상 받았어"),
            stars = 120,
            owned = setOf("toy_duck", "ribbon"),
            score = 20,
            weekChange = -30,
            lastDay = 20814,
            lastOpen = 20813,
            myId = "abcd2345",
            bornDay = 20800,
            goals = Goals(180, 480),
            history = listOf(DayLog(20812, DailyRecord(200, 1, 400)), DayLog(20813, DailyRecord(420, 0, 300))),
            weekDays = 2,
            impulses = 1,
            friends = exampleFriends,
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
