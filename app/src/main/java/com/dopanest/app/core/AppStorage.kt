package com.dopanest.app.core

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dopanest.app.nest.readCode
import com.dopanest.app.nest.toCode
import com.dopanest.app.talk.Cue
import com.dopanest.app.tracking.DayLog
import com.dopanest.app.tracking.Goals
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
private val Persona = stringPreferencesKey("persona")
private val Ai = booleanPreferencesKey("ai")
private val PetLine = stringPreferencesKey("pet_line")
private val CueLines = stringPreferencesKey("lines")
private val Quirks = stringSetPreferencesKey("quirks")
private val MyId = stringPreferencesKey("my_id")
private val Friends = stringPreferencesKey("friends")
private val Stars = intPreferencesKey("stars")
private val Owned = stringSetPreferencesKey("owned")
private val Score = intPreferencesKey("score")
private val WeekChange = intPreferencesKey("week_change")
private val PhoneGoal = intPreferencesKey("phone_goal")
private val SleepGoal = intPreferencesKey("sleep_goal")
private val History = stringPreferencesKey("history")
private val WeekDays = intPreferencesKey("week_days")
private val Impulses = intPreferencesKey("impulses")
private val BornDay = longPreferencesKey("born_day")
private val LastOpen = longPreferencesKey("last_open")
private val LastDay = longPreferencesKey("last_day")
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
    Persona to persona,
    Ai to ai,
    PetLine to petLine,
    CueLines to lines.entries.joinToString("\n") { (cue, line) -> "${cue.name} $line" },
    Quirks to pet.quirks.map { it.name }.toSet(),
    MyId to myId,
    Friends to friends.joinToString("\n") { it.toCode() },
    Stars to stars,
    Owned to owned,
    Score to score,
    WeekChange to weekChange,
    LastDay to lastDay,
    LastOpen to lastOpen,
    BornDay to bornDay,
    PhoneGoal to goals.phoneMinutes,
    SleepGoal to goals.sleepMinutes,
    History to history.joinToString("\n") { it.toLine() },
    WeekDays to weekDays,
    Impulses to impulses,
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
        persona = this[Persona] ?: default.persona,
        ai = this[Ai] ?: default.ai,
        petLine = this[PetLine] ?: default.petLine,
        lines = this[CueLines].orEmpty().lines().mapNotNull { line ->
            Cue.entries.find { line.startsWith("${it.name} ") }?.let { it to line.substringAfter(" ") }
        }.toMap(),
        myId = this[MyId].orEmpty(),
        friends = this[Friends].orEmpty().lines().mapNotNull(::readCode),
        stars = this[Stars] ?: default.stars,
        owned = this[Owned] ?: default.owned,
        score = this[Score] ?: default.score,
        weekChange = this[WeekChange] ?: default.weekChange,
        lastDay = this[LastDay] ?: default.lastDay,
        lastOpen = this[LastOpen] ?: default.lastOpen,
        bornDay = this[BornDay] ?: default.bornDay,
        goals = Goals(this[PhoneGoal] ?: default.goals.phoneMinutes, this[SleepGoal] ?: default.goals.sleepMinutes),
        history = this[History].orEmpty().lines().filter { it.isNotEmpty() }.map(::readLog),
        weekDays = this[WeekDays] ?: default.weekDays,
        impulses = this[Impulses] ?: default.impulses,
        pet = PetState(
            species = this[Species] ?: default.pet.species,
            eyeStage = this[EyeStage] ?: default.pet.eyeStage,
            loadStage = this[LoadStage] ?: default.pet.loadStage,
            bodyStage = this[BodyStage] ?: default.pet.bodyStage,
            bumps = this[Bumps] ?: default.pet.bumps,
            itemId = this[ItemId],
            mood = this[Mood] ?: default.pet.mood,
            bandage = this[Bandage] ?: default.pet.bandage,
            quirks = Quirk.entries.filter { it.name in this[Quirks].orEmpty() }.toSet(),
        ),
    )
}

/** 한 줄에 "날짜 폰 충동 수면"을 적고, 탭 뒤에 그날의 약속, 점수 이동, 칭호, 모습을 덧붙인다. 옛 기록은 앞의 네 칸만 있다. */
private fun DayLog.toLine(): String {
    val base = "$day ${record.phoneMinutes} ${record.impulseCount} ${record.sleepMinutes}"
    val goal = goals?.let { "${it.phoneMinutes} ${it.sleepMinutes}" }.orEmpty()
    val look = pet?.run {
        listOf(species, eyeStage, loadStage, bodyStage, bumps, mood, growth, itemId.orEmpty(), quirks.joinToString(",") { it.name }).joinToString(";")
    }.orEmpty()
    return listOf(base, goal, moved, title, look).joinToString("\t")
}

private fun readLog(line: String): DayLog {
    val part = line.split("\t")
    val (day, phone, impulse, sleep) = part[0].split(" ")
    val goal = part.getOrNull(1)?.takeIf { it.isNotEmpty() }?.split(" ")
    val look = part.getOrNull(4)?.takeIf { it.isNotEmpty() }?.split(";")
    return DayLog(
        day.toLong(), DailyRecord(phone.toInt(), impulse.toInt(), sleep.toInt()),
        goal?.let { Goals(it[0].toInt(), it[1].toInt()) },
        look?.let { p ->
            PetState(
                p[0], p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toInt(), itemId = p[7].ifEmpty { null },
                mood = p[5].toInt(), growth = p[6].toInt(), quirks = Quirk.entries.filter { it.name in p[8].split(",") }.toSet(),
            )
        },
        part.getOrNull(2)?.toIntOrNull() ?: 0, part.getOrNull(3).orEmpty(),
    )
}
