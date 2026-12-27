package com.dopanest.app.core

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dopanest.app.hit.DuckId
import com.dopanest.app.nest.MaxFriends
import com.dopanest.app.nest.TrialDays
import com.dopanest.app.nest.Member
import com.dopanest.app.nest.adding
import com.dopanest.app.nest.exampleFriends
import com.dopanest.app.nest.readCode
import com.dopanest.app.nest.weekResult
import com.dopanest.app.share.titleOf
import com.dopanest.app.shop.BestHatId
import com.dopanest.app.shop.UndoId
import com.dopanest.app.shop.goods
import com.dopanest.app.shop.toggled
import com.dopanest.app.talk.Chat
import com.dopanest.app.talk.Claude
import com.dopanest.app.talk.Cue
import com.dopanest.app.talk.Talk
import com.dopanest.app.talk.TalkDays
import com.dopanest.app.talk.TalkFailed
import com.dopanest.app.talk.brief
import com.dopanest.app.talk.petLines
import com.dopanest.app.tracking.DayLog
import com.dopanest.app.tracking.Goals
import com.dopanest.app.tracking.KeptDays
import com.dopanest.app.tracking.Notice
import com.dopanest.app.tracking.NoticeKind
import com.dopanest.app.tracking.Notices
import com.dopanest.app.tracking.Usage
import com.dopanest.app.tracking.calculateDay
import com.dopanest.app.tracking.met
import com.dopanest.app.tracking.strongSpot
import com.dopanest.app.tracking.weakSpot
import com.dopanest.app.tracking.with
import java.time.DayOfWeek.MONDAY
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters.previousOrSame
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { Intro, Goal, Shop, Friends, Nest, Chat, Island, My, Records, Closet, Report, WeekResult, Hit, Demo }

/** [screen], [AppState.guilty], [AppState.today], [AppState.greet]를 뺀 나머지 값은 폰에 저장된다. 값을 추가하면 AppStorage.kt에도 추가한다. */
data class AppState(
    val screen: Screen = Screen.Intro,
    val hatched: Boolean = false,
    val pet: PetState = PetState(species = "blue"),
    val petName: String = "",
    /** 내가 적은 도파몬의 성격. 비어 있으면 종족의 기본 성격을 쓴다. */
    val persona: String = "",
    /** Claude AI에 기록을 보내도 된다고 했는지. 끄면 아무것도 보내지 않는다. */
    val ai: Boolean = false,
    /** AI가 오늘 모습을 보고 지은 말. 없으면 정해 둔 말을 쓴다. */
    val petLine: String = "",
    /** AI가 오늘 기록을 보고 써 둔 상황별 대사. 비어 있으면 정해 둔 말을 쓴다. */
    val lines: Map<Cue, String> = emptyMap(),
    /** 초대 코드에서 나를 알아보는 번호. 부화할 때 만든다. */
    val myId: String = "",
    val friends: List<Member> = emptyList(),
    /** 벌칙을 받을 이웃. 내가 받으면 비어 있다. 벌칙 화면에서만 쓰므로 저장하지 않는다. */
    val guilty: Member? = null,
    val stars: Int = 500,
    val owned: Set<String> = setOf(DuckId),
    /** 내부 점수. 화면에 숫자로 보여주지 않는다. */
    val score: Int = 50,
    val weekChange: Int = 0,
    /** 마지막으로 하루를 계산한 날짜(LocalDate.toEpochDay). 하루에 두 번 계산하지 않게 한다. */
    val lastDay: Long = 0,
    /** 부화한 날(LocalDate.toEpochDay) */
    val bornDay: Long = 0,
    val goals: Goals = Goals(),
    val history: List<DayLog> = emptyList(),
    /** 이번 주에 계산한 날 수. 주간 리포트가 며칠을 볼지 정한다. */
    val weekDays: Int = 0,
    /** 오늘 직접 기록한 충동 소비 */
    val impulses: Int = 0,
    /** 오늘 지금까지의 기록. 앱을 열 때마다 새로 재므로 저장하지 않는다. */
    val today: DailyRecord? = null,
    /** 마지막으로 둥지를 연 날(LocalDate.toEpochDay). 오랜만에 왔는지 알아본다. */
    val lastOpen: Long = 0,
    /** 둥지에서 가장 먼저 건넬 말의 상황. 잠깐만 쓰므로 저장하지 않는다. */
    val greet: Cue? = null,
) {
    val me: Member get() {
        val week = history.takeLast(weekDays)
        val monday = LocalDate.ofEpochDay(week.lastOrNull()?.day ?: LocalDate.now().toEpochDay()).with(previousOrSame(MONDAY)).toEpochDay()
        return Member(
            myId, petName, pet, weekChange, isMe = true, week = monday, days = weekDays,
            weak = weakSpot(week), strong = strongSpot(week), madeAt = System.currentTimeMillis() / 60_000,
        )
    }

    /** 재판에 필요한 기록 날수. 시연에서는 하루면 열린다. */
    val trialDays get() = if (demo(LocalDate.now())) 1 else TrialDays
}

/** 함께 지낸 날수. 시연으로 날짜를 넘기면 그만큼 더 지난 것으로 친다. */
fun AppState.daysTogether(today: LocalDate): Int = (maxOf(today.toEpochDay(), (history.lastOrNull()?.day ?: 0) + 1) - bornDay).toInt().coerceAtLeast(0)

/** 지낸 날수에 맞게 자란 모습으로 바꾼다. */
internal fun AppState.grown(today: LocalDate): AppState = if (!hatched) this else copy(pet = pet.copy(growth = growthOf(daysTogether(today)).ordinal))

/** 하루 기록으로 점수와 모습을 바꾼다. 하루 목표를 모두 지키면 혹이 사라진다. */
internal fun AppState.afterDay(record: DailyRecord, date: Long): AppState {
    val day = calculateDay(score, record, goals)
    val perfect = day.eyeStage + day.loadStage + day.bodyStage == 0
    val next = pet.copy(
        eyeStage = day.eyeStage, loadStage = day.loadStage, bodyStage = day.bodyStage,
        mood = day.mood, bumps = if (perfect) 0 else pet.bumps,
    ).withQuirks(emptyList(), Random(date))
    val log = DayLog(date, record, goals, next, day.score - score)
    return copy(
        score = day.score,
        weekChange = weekChange + day.change,
        weekDays = weekDays + 1,
        history = history.with(log.copy(title = titleOf(log, history.filter { it.day < date }))),
        pet = next,
        petLine = "",
        lines = emptyMap(),
    )
}

/**
 * 앱을 열 때 [records]에서 아직 계산하지 않은 날을 하나씩 계산한다. 며칠 만에 열어도 빠진 날이 채워진다.
 * 월요일을 만나면 멈추고 주간 리포트를 연다. 나머지 날은 리포트를 닫은 뒤에 이어서 계산한다.
 */
internal fun AppState.afterOpening(today: LocalDate, records: Map<LocalDate, DailyRecord>): AppState {
    if (!hatched || screen != Screen.Nest) return this
    // 리포트를 보기 전에 앱이 꺼졌으면 다시 연다.
    val monday = LocalDate.ofEpochDay(lastDay).with(previousOrSame(MONDAY)).toEpochDay()
    if (weekDays > 0 && history.isNotEmpty() && history.last().day < monday) return copy(screen = Screen.Report)
    if (records.isEmpty()) return this
    val end = today.toEpochDay()
    val start = if (lastDay == 0L) end else lastDay
    // 요괴를 만나기 전의 기록은 비교에만 쓰고, 요괴 모습에는 영향을 주지 않는다.
    val past = records.filterKeys { it.toEpochDay() < start && history.none { log -> log.day == it.toEpochDay() } }
    var next = copy(lastDay = maxOf(start, end), history = past.entries.fold(history) { logs, (day, record) -> logs.with(DayLog(day.toEpochDay(), record)) })
    for (day in maxOf(start, end - 7) until end) {
        val record = records[LocalDate.ofEpochDay(day)]
        if (record != null) next = next.afterDay(record.copy(impulseCount = if (day == end - 1) impulses else 0), day)
        if (day == end - 1) next = next.copy(impulses = 0)
        if (LocalDate.ofEpochDay(day + 1).dayOfWeek == MONDAY && next.weekDays > 0) return next.copy(lastDay = day + 1, screen = Screen.Report)
    }
    return next
}

/** 새날에 둥지를 열었을 때 어떤 상황인지 고른다. [wasGrowth]는 지난번에 본 성장 단계, [gap]은 그 뒤로 지난 날수다. */
internal fun AppState.greeting(before: AppState, wasGrowth: Int, gap: Long): Cue {
    val days = history.filter { it.day >= bornDay }.takeLast(3)
    val met = days.isNotEmpty() && history.last() != before.history.lastOrNull() && goals.met(days.last().record)
    return when {
        pet.growth > wasGrowth -> Cue.Grown
        gap >= MissedDays -> Cue.Missed
        met && before.pet.run { eyeStage + loadStage + bodyStage + bumps } > 0 -> Cue.Recovered
        met && days.size == 3 && days.all { goals.met(it.record) } -> Cue.Streak
        else -> Cue.Morning
    }
}

private const val MissedDays = 3

/** 한 주를 끝낸다. 내가 베스트면 한정 아이템을 받아 바로 입는다. */
internal fun AppState.afterWeek(): AppState {
    val best = friends.isNotEmpty() && weekResult(me, friends, trialDays).best?.isMe == true
    val fresh = pet.copy(bandage = false)
    return copy(
        weekChange = 0,
        weekDays = 0,
        owned = if (best) owned + BestHatId else owned,
        pet = if (best && BestHatId !in pet.worn) fresh.toggled(BestHatId) else fresh,
    )
}

/** 별이 모자라거나 이미 가졌으면 아무 일도 없다. 되돌리기는 모습만 바꾸고 점수는 그대로 둔다. */
internal fun AppState.afterBuying(itemId: String): AppState {
    val item = goods.first { it.id == itemId }
    if (stars < item.price || itemId in owned) return this
    if (itemId == UndoId) {
        if (pet.bandage) return this
        return copy(stars = stars - item.price, pet = PetState(pet.species, itemId = pet.itemId, bandage = true))
    }
    return copy(stars = stars - item.price, owned = owned + itemId)
}

/** 시연으로 날짜를 넘겨서 실제 날짜보다 기록이 앞서 있는지 */
internal fun AppState.demo(today: LocalDate) = (history.lastOrNull()?.day ?: 0) >= today.toEpochDay()

private const val FreshMillis = 24 * 3_600_000L

/** 헷갈리는 글자 없이 만든 여덟 자리 번호 */
internal fun newId() = List(8) { "abcdefghjkmnpqrstuvwxyz23456789".random() }.joinToString("")

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = AppStorage(application)
    private val _state = MutableStateFlow<AppState?>(null)

    /** 저장된 값을 다 읽기 전에는 null이다. */
    val state = _state.asStateFlow()

    /** 대화는 저장하지 않는다. 앱을 끄면 사라진다. */
    private val _chat = MutableStateFlow(Chat())
    val chat = _chat.asStateFlow()
    private var talking: Job? = null
    private var dressing: Job? = null

    private val noticeBook = Notices.of(application)
    val notices = noticeBook.list
    private val tried = mutableSetOf<Long>()

    init {
        viewModelScope.launch { state.filterNotNull().first(); readNotices() }
        viewModelScope.launch {
            val today = LocalDate.now()
            // 번호와 생일이 생기기 전에 만든 요괴에게도 붙여준다.
            _state.value = storage.load().let {
                it.copy(myId = if (it.hatched) it.myId.ifEmpty(::newId) else "", bornDay = if (it.hatched && it.bornDay == 0L) today.toEpochDay() else it.bornDay)
            }.grown(today)
            _state.filterNotNull().collect(storage::save)
        }
    }

    /** 앱이 화면에 나올 때마다 부른다. 사용 기록 권한이 없으면 아무 일도 없다. */
    fun open() {
        viewModelScope.launch {
            val now = state.filterNotNull().first()
            val today = LocalDate.now()
            val (measured, records) = withContext(Dispatchers.Default) {
                val usage = Usage(getApplication())
                val days = (1L until KeptDays).map(today::minusDays)
                    .filter { day -> day.toEpochDay() >= now.lastDay || now.history.none { it.day == day.toEpochDay() } }
                usage.read(today) to days.mapNotNull { day -> usage.read(day)?.let { day to it } }.toMap()
            }
            val before = now.history.lastOrNull()
            change {
                // 시연으로 날짜를 넘긴 뒤에는 입력한 기록을 그대로 보여준다.
                val next = it.afterOpening(today, records).copy(today = it.today?.takeIf { _ -> it.demo(today) } ?: measured).grown(today)
                val gap = today.toEpochDay() - it.lastOpen
                if (!it.hatched || it.screen != Screen.Nest || gap <= 0) next
                else next.copy(
                    lastOpen = today.toEpochDay(),
                    greet = if (it.lastOpen > 0) next.greeting(it, growthOf((it.lastOpen - it.bornDay).toInt()).ordinal, gap)
                    else if (next.daysTogether(today) == 0) Cue.First else Cue.Morning,
                )
            }
            // 인터넷이 없어서 대사를 못 받았으면 다음에 둥지를 열 때 다시 받는다.
            if (state.value?.history?.lastOrNull() != before || state.value?.lines.isNullOrEmpty() && dressing?.isActive != true) dress()
        }
    }

    fun setGoals(goals: Goals) {
        change { it.copy(goals = goals) }
        goTo(Screen.Nest)
    }

    /** 결제 알림으로 세지 못한 충동 소비를 직접 기록한다. */
    fun addImpulse(count: Int) = change { it.copy(impulses = (it.impulses + count).coerceIn(0, 99)) }

    fun goTo(screen: Screen) {
        // 둥지를 한 번 떠나면 인사는 끝난다.
        change { it.copy(screen = screen, greet = if (screen == Screen.Nest) it.greet else null) }
        if (screen == Screen.Nest) open() // 방금 연동했으면 바로 측정한다
    }

    fun hatch(species: String, name: String, persona: String) = change {
        it.copy(persona = persona, screen = Screen.Goal, hatched = true, pet = PetState(species = species), petName = name, myId = newId(), lastDay = LocalDate.now().toEpochDay(), bornDay = LocalDate.now().toEpochDay(), lastOpen = 0)
    }

    fun hit() = change {
        it.copy(pet = it.pet.copy(bumps = (it.pet.bumps + 1).coerceAtMost(3)), petLine = "")
    }

    /** 시연용. 마지막 기록의 다음 날이 지난 것으로 친다. */
    fun passDay(record: DailyRecord) {
        change {
            val date = maxOf(LocalDate.now().toEpochDay() - 1, it.history.lastOrNull()?.day ?: 0) + 1
            val next = it.afterDay(record, date).copy(screen = Screen.Nest, today = record, impulses = 0).grown(LocalDate.now())
            // 특별한 일이 없는 날에는 인사 대신 달라진 모습부터 말한다.
            next.copy(greet = next.greeting(it, it.pet.growth, gap = 1).takeIf { cue -> cue != Cue.Morning })
        }
        dress()
    }

    /** 마지막 하루의 기록에 어울리는 못생긴 모습과 상황별 대사를 AI가 정한다. AI를 못 쓰면 골라 둔 모습과 정해 둔 말 그대로다. */
    private fun dress() {
        val now = _state.value ?: return
        val log = now.history.lastOrNull()
        dressing?.cancel()
        if (!now.ai || !now.hatched) return
        dressing = viewModelScope.launch {
            val today = LocalDate.now()
            val day = log?.let { LocalDate.ofEpochDay(it.day) } ?: today
            val detail = if (now.demo(today)) null else withContext(Dispatchers.Default) { Usage(getApplication()).detail(day) }
            val spent = notices.value.filter { it.day == minOf(day, today) }
            val look = try {
                Claude.look(now.copy(history = listOfNotNull(log)), today, listOfNotNull(detail), spent)
            } catch (e: TalkFailed) {
                return@launch
            }
            change {
                if (it.history.lastOrNull() != log) return@change it
                val pet = it.pet.withQuirks(look.quirks, Random(day.toEpochDay()))
                val history = if (log?.pet == null) it.history else it.history.dropLast(1) + log.copy(pet = pet)
                it.copy(pet = pet, history = history, petLine = look.line, lines = look.lines)
            }
        }
    }

    fun setAi(on: Boolean) {
        // 동의를 거두면 아직 보내는 중인 요청도 멈춘다.
        if (!on) talking?.cancel()
        change { it.copy(ai = on, petLine = "", lines = emptyMap()) }
        dress()
    }

    /** 시연용. 실제 결제 없이 별만 늘어난다. */
    fun addStars(count: Int) = change { it.copy(stars = it.stars + count) }

    fun answer(notice: Notice, impulse: Boolean) {
        noticeBook.replace(notice) { it.copy(impulse = impulse) }
        // shortcut: 답한 날의 충동 소비로 센다. 어제 결제를 오늘 답하면 오늘 것이 된다.
        if (impulse) addImpulse(1)
    }

    /** 새 알림이 오면 AI가 종류를 나누고 한마디 한다. */
    private suspend fun readNotices(): Unit = notices.collect { list ->
        val now = _state.value ?: return@collect
        val fresh = list.lastOrNull()?.takeIf { it.sort.isEmpty() && System.currentTimeMillis() - it.time < FreshMillis } ?: return@collect
        if (!now.ai || !now.hatched || !tried.add(fresh.time)) return@collect
        viewModelScope.launch {
            val read = try {
                Claude.read(now, fresh, list - fresh)
            } catch (e: TalkFailed) {
                return@launch
            }
            noticeBook.replace(fresh) { it.copy(sort = read.sort, note = read.line) }
            if (fresh.kind != NoticeKind.Pay) change { it.copy(petLine = read.line) }
        }
    }

    fun finishWeek(next: Screen, guilty: Member? = null) {
        change { it.afterWeek().copy(screen = next, guilty = guilty) }
        // 리포트가 월요일에서 멈춰 두었던 나머지 날을 마저 계산한다.
        if (next == Screen.Nest) open()
    }

    fun buy(itemId: String) = change { before ->
        before.afterBuying(itemId).let { if (it.owned.size > before.owned.size) it.copy(greet = Cue.NewItem) else it }
    }

    fun toggle(itemId: String) = change { it.copy(pet = it.pet.toggled(itemId)) }

    /** 추가했으면 null, 못 했으면 이유를 돌려준다. */
    fun addFriend(message: String): String? {
        val friend = readCode(message) ?: return "올바른 초대 코드가 아닙니다"
        val now = _state.value ?: return null
        if (friend.id == now.myId) return "내 초대 코드입니다"
        val friends = now.friends.adding(friend) ?: return "이웃은 세 명까지 추가할 수 있습니다"
        change { it.copy(friends = friends) }
        return null
    }

    fun removeFriend(id: String) = change { state -> state.copy(friends = state.friends.filter { it.id != id }) }

    /** 발표용 예시 이웃을 부르거나 돌려보낸다. */
    fun toggleExamples() = change { state ->
        val real = state.friends.filter { friend -> exampleFriends.none { it.id == friend.id } }
        state.copy(friends = if (real.size < state.friends.size) real else (real + exampleFriends).take(MaxFriends))
    }

    /** 시연용. 그 성장 단계가 되는 날수만큼 함께 지낸 것으로 친다. */
    fun showGrowth(stage: Int) = change {
        val today = maxOf(LocalDate.now().toEpochDay(), (it.history.lastOrNull()?.day ?: 0) + 1)
        it.copy(bornDay = today - Growth.entries[stage].fromDay, screen = Screen.Nest, greet = Cue.Grown)
    }

    fun openChat() {
        val now = _state.value ?: return
        if (_chat.value.talks.isEmpty()) _chat.value = Chat(listOf(Talk(petLines(now.pet, now.petLine, now.lines).first(), mine = false)))
        goTo(Screen.Chat)
    }

    fun setPersona(persona: String) {
        change { it.copy(persona = persona, petLine = "", lines = emptyMap()) }
        clearChat()
        dress()
    }

    /** [text]가 null이면 답을 받지 못한 마지막 말을 다시 보낸다. */
    fun send(text: String?) {
        val now = _state.value ?: return
        val before = _chat.value
        if (before.waiting || !now.ai) return
        val talks = if (text == null) before.talks else before.talks + Talk(text, mine = true)
        _chat.value = Chat(talks, waiting = true)
        talking = viewModelScope.launch {
            _chat.value = try {
                val today = LocalDate.now()
                val details = withContext(Dispatchers.Default) {
                    val usage = Usage(getApplication())
                    (0L until TalkDays).mapNotNull { usage.detail(today.minusDays(it)) }
                }
                Chat(talks + Talk(Claude.reply(now.brief(today, details, notices.value, talks.first().text), talks), mine = false))
            } catch (e: TalkFailed) {
                Chat(talks, error = e.message)
            }
        }
    }

    private fun clearChat() {
        talking?.cancel()
        _chat.value = Chat()
    }

    fun reset() {
        clearChat()
        dressing?.cancel()
        noticeBook.clear()
        change { AppState() }
    }

    private fun change(transform: (AppState) -> AppState) = _state.update { it?.let(transform)?.grown(LocalDate.now()) }
}
