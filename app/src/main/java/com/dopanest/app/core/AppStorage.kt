package com.dopanest.app.core

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

// 저장 파일이 깨지면 앱이 안 켜지는 대신 처음부터 시작한다.
private val Context.dataStore by preferencesDataStore(
    name = "dopa_nest",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class AppStorage(private val context: Context) {
    suspend fun load(): AppState = context.dataStore.data.first().toAppState()

    suspend fun save(state: AppState) {
        context.dataStore.updateData { state.toPreferences() }
    }
}

private val Hatched = booleanPreferencesKey("hatched")
private val PetName = stringPreferencesKey("pet_name")
private val Stars = intPreferencesKey("stars")
private val Owned = stringSetPreferencesKey("owned")
private val Species = stringPreferencesKey("species")
private val EyeStage = intPreferencesKey("eye_stage")
private val LoadStage = intPreferencesKey("load_stage")
private val BodyStage = intPreferencesKey("body_stage")
private val Bumps = intPreferencesKey("bumps")
private val ItemId = stringPreferencesKey("item_id")
private val Mood = intPreferencesKey("mood")
private val Bandage = booleanPreferencesKey("bandage")

internal fun AppState.toPreferences(): Preferences = mutablePreferencesOf(
    Hatched to hatched,
    PetName to petName,
    Stars to stars,
    Owned to owned,
    Species to pet.species,
    EyeStage to pet.eyeStage,
    LoadStage to pet.loadStage,
    BodyStage to pet.bodyStage,
    Bumps to pet.bumps,
    Mood to pet.mood,
    Bandage to pet.bandage,
).apply { pet.itemId?.let { this[ItemId] = it } }

internal fun Preferences.toAppState(): AppState {
    val default = AppState()
    val hatched = this[Hatched] ?: default.hatched
    return AppState(
        screen = if (hatched) Screen.Nest else Screen.Intro,
        hatched = hatched,
        petName = this[PetName] ?: default.petName,
        stars = this[Stars] ?: default.stars,
        owned = this[Owned] ?: default.owned,
        pet = PetState(
            species = this[Species] ?: default.pet.species,
            eyeStage = this[EyeStage] ?: default.pet.eyeStage,
            loadStage = this[LoadStage] ?: default.pet.loadStage,
            bodyStage = this[BodyStage] ?: default.pet.bodyStage,
            bumps = this[Bumps] ?: default.pet.bumps,
            itemId = this[ItemId],
            mood = this[Mood] ?: default.pet.mood,
            bandage = this[Bandage] ?: default.pet.bandage,
        ),
    )
}
