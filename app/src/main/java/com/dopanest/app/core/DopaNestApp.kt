package com.dopanest.app.core

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dopanest.app.hit.HitScene
import com.dopanest.app.intro.IntroScreen
import com.dopanest.app.nest.FriendsScreen
import com.dopanest.app.nest.IslandScreen
import com.dopanest.app.nest.Member
import com.dopanest.app.nest.hitters
import com.dopanest.app.nest.NestScreen
import com.dopanest.app.nest.VisitScreen
import com.dopanest.app.nest.WeekResultScreen
import com.dopanest.app.shop.ClosetScreen
import com.dopanest.app.share.ShareOverlay
import com.dopanest.app.shop.ShopScreen
import com.dopanest.app.talk.ChatScreen
import com.dopanest.app.talk.Cue
import com.dopanest.app.tracking.DemoScreen
import com.dopanest.app.tracking.GoalScreen
import com.dopanest.app.tracking.MyScreen
import com.dopanest.app.tracking.PaymentPopUp
import com.dopanest.app.tracking.RecordsScreen
import com.dopanest.app.tracking.ReportScreen
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** 시안은 가로 390칸으로 그렸다. 어떤 폰에서도 화면 가로가 390.dp가 되게 맞춰서 시안과 똑같이 보이게 한다. */
@Composable
fun DopaNestApp() {
    val context = LocalContext.current
    val letters by produceState<Letters?>(null) { value = withContext(Dispatchers.Default) { Letters.load(context.resources) } }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF262D5C)), Alignment.Center) {
        val unit = minOf(constraints.maxWidth / 390f, constraints.maxHeight / 800f)
        val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.15f)
        CompositionLocalProvider(LocalDensity provides Density(unit, fontScale), LocalLetters provides (letters ?: return@BoxWithConstraints)) {
            Box(Modifier.width(390.dp).fillMaxHeight().clipToBounds()) { Screens() }
        }
    }
}

@Composable
private fun Screens(viewModel: AppViewModel = viewModel()) {
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val chat by viewModel.chat.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    var later by remember { mutableStateOf(emptySet<Long>()) }
    val state = loaded ?: return // 저장된 값을 읽는 아주 짧은 동안에는 아무것도 그리지 않는다.
    val goToNest = { viewModel.goTo(Screen.Nest) }
    val nestPet = rememberSteppedPet(state.pet, visible = state.screen == Screen.Nest)
    var visiting by remember { mutableStateOf<Member?>(null) }
    var sharing by remember { mutableStateOf(false) }

    // 아래 탭이 있는 화면은 바닥이 밝아서 내비게이션 버튼을 어둡게 한다.
    val activity = LocalActivity.current
    val lightBottom = state.screen.hasTabs && visiting == null && !sharing
    LaunchedEffect(lightBottom) {
        activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }?.run {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = lightBottom
        }
    }

    LifecycleStartEffect(Unit) {
        viewModel.open()
        onStopOrDispose { }
    }

    val closeReport = { if (state.friends.isEmpty()) viewModel.finishWeek(Screen.Nest) else viewModel.goTo(Screen.WeekResult) }
    BackHandler(enabled = state.screen != Screen.Intro && state.screen != Screen.Nest) {
        when (state.screen) {
            Screen.Report -> closeReport()
            Screen.WeekResult -> viewModel.finishWeek(Screen.Nest)
            else -> goToNest()
        }
    }
    BackHandler(enabled = visiting != null) { visiting = null }

    AnimatedContent(
        state.screen,
        transitionSpec = { fadeIn(tween(350)) + scaleIn(tween(350), 1.06f) togetherWith fadeOut(tween(200)) },
        label = "화면",
    ) { screen ->
        when (screen) {
            Screen.Intro -> IntroScreen(onDone = viewModel::hatch)
            Screen.Nest -> NestScreen(
                myPet = nestPet,
                myName = state.petName,
                petLine = state.petLine,
                lines = state.lines,
                greet = state.greet,
                today = state.today,
                goals = state.goals,
                impulses = state.impulses,
                onGo = viewModel::goTo,
                onTalk = viewModel::openChat,
                onShare = { sharing = true },
                history = state.history,
            )
            Screen.Chat -> ChatScreen(state.pet, state.petName, state.ai, chat, { viewModel.setAi(true) }, viewModel::send, goToNest)
            Screen.Friends -> FriendsScreen(state.me, state.friends, onVisit = { visiting = it }, onAdd = viewModel::addFriend)
            Screen.Island -> IslandScreen(
                me = state.me,
                friends = state.friends,
                onVisit = { visiting = it },
                onHome = goToNest,
                onInvite = { viewModel.goTo(Screen.Friends) },
            )
            Screen.My -> MyScreen(state.pet, state.petName, state.daysTogether(LocalDate.now()), state.goals, state.persona, viewModel::setPersona, state.ai, viewModel::setAi, { viewModel.goTo(Screen.Goal) }, { viewModel.goTo(Screen.Records) })
            Screen.Goal -> GoalScreen(state.goals, onSave = viewModel::setGoals)
            Screen.Records -> RecordsScreen(
                today = state.today,
                goals = state.goals,
                history = state.history,
                impulses = state.impulses,
                notices = notices.filter { it.day > LocalDate.now().minusDays(7) },
                onImpulse = viewModel::addImpulse,
                onGoal = { viewModel.goTo(Screen.Goal) },
                onLink = { viewModel.goTo(Screen.My) },
                onDone = goToNest,
            )
            Screen.Report -> ReportScreen(state.pet, state.history, state.weekDays, state.goals, state.friends.isNotEmpty(), closeReport)
            Screen.WeekResult -> WeekResultScreen(
                me = state.me,
                friends = state.friends,
                bestLine = state.lines[Cue.Best],
                onHitWorst = { worst -> viewModel.finishWeek(Screen.Hit, worst.takeUnless { it.isMe }) },
                onDone = { viewModel.finishWeek(Screen.Nest) },
                minDays = state.trialDays,
            )
            Screen.Hit -> HitScene(
                guilty = state.guilty ?: state.me,
                hitters = hitters(state.guilty ?: state.me, state.me, state.friends),
                ownedToys = state.owned,
                lines = state.lines,
                onHit = viewModel::hit,
                onDone = goToNest,
            )
            Screen.Shop -> ShopScreen(
                stars = state.stars,
                owned = state.owned,
                undoUsed = state.pet.bandage,
                onBuy = viewModel::buy,
                onWear = viewModel::toggle,
                onStars = viewModel::addStars,
            )
            Screen.Closet -> ClosetScreen(
                pet = state.pet,
                owned = state.owned,
                onToggle = viewModel::toggle,
                onDone = goToNest,
            )
            Screen.Demo -> DemoScreen(
                friendCount = state.friends.size, notices = notices, ai = state.ai,
                onDay = viewModel::passDay,
                onExamples = viewModel::toggleExamples,
                onWeek = { viewModel.goTo(Screen.Report) },
                onReset = viewModel::reset,
                pet = state.pet,
                onGrowth = viewModel::showGrowth,
                onDone = goToNest,
            )
        }
    }
    if (state.screen.hasTabs) Box(Modifier.fillMaxSize(), Alignment.BottomCenter) { TabBar(state.screen, onSelect = viewModel::goTo) }
    val asking = notices.lastOrNull { it.asking && it.time !in later && it.day > LocalDate.now().minusDays(2) }
    if (asking != null && state.screen == Screen.Nest && visiting == null) key(asking.time) {
        PaymentPopUp(asking, { viewModel.answer(asking, it) }, { later = later + asking.time })
    }
    AnimatedContent(visiting, transitionSpec = { fadeIn(tween(300)) + scaleIn(tween(300), 0.9f) togetherWith fadeOut(tween(200)) }, label = "방문") { friend ->
        if (friend != null) VisitScreen(
            friend,
            onRemove = {
                viewModel.removeFriend(friend.id)
                visiting = null
            },
            onClose = { visiting = null },
        )
    }
    // 아래 탭이 버튼을 가리지 않게 탭보다 나중에 그린다.
    if (sharing) ShareOverlay(nestPet, state.petName, state.history.lastOrNull { it.pet != null }) { sharing = false }
}

/** 하루가 지나면 눈, 짐, 몸이 한꺼번에 바뀌지 않고 둥지에서 하나씩 차례로 바뀐다. */
@Composable
private fun rememberSteppedPet(pet: PetState, visible: Boolean): PetState {
    var shown by remember { mutableStateOf(pet) }
    LaunchedEffect(pet, visible) {
        if (!visible) return@LaunchedEffect
        if (shown.species == pet.species) {
            for (step in listOf<(PetState) -> PetState>(
                { it.copy(eyeStage = pet.eyeStage) },
                { it.copy(loadStage = pet.loadStage) },
                { it.copy(bodyStage = pet.bodyStage) },
            )) {
                val next = step(shown)
                if (next != shown) {
                    delay(900)
                    shown = next
                }
            }
        }
        shown = pet
    }
    return if (shown.species == pet.species) shown else pet
}
