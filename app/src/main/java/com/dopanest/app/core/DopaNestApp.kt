package com.dopanest.app.core

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dopanest.app.hit.HitScene
import com.dopanest.app.intro.IntroScreen
import com.dopanest.app.nest.NestScreen
import com.dopanest.app.nest.WeekResultScreen
import com.dopanest.app.shop.ShopScreen
import com.dopanest.app.tracking.DemoScreen

@Composable
fun DopaNestApp(viewModel: AppViewModel = viewModel()) {
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val state = loaded ?: return // 저장된 값을 읽는 아주 짧은 동안에는 아무것도 그리지 않는다.
    val goToNest = { viewModel.goTo(Screen.Nest) }

    BackHandler(enabled = state.screen != Screen.Intro && state.screen != Screen.Nest, onBack = goToNest)

    when (state.screen) {
        Screen.Intro -> IntroScreen(onDone = viewModel::hatch)
        Screen.Nest -> NestScreen(
            myPet = state.pet,
            myName = state.petName,
            onOpenShop = { viewModel.goTo(Screen.Shop) },
            onOpenDemo = { viewModel.goTo(Screen.Demo) },
        )
        Screen.WeekResult -> WeekResultScreen(
            myPet = state.pet,
            myWeekChange = 0, // DP-11에서 7일 점수 변화의 합으로 바꾼다.
            onHitWorst = { viewModel.goTo(Screen.Hit) },
            onDone = goToNest,
        )
        Screen.Hit -> HitScene(
            pet = state.pet,
            ownedToys = state.owned,
            onHit = viewModel::hit,
            onDone = goToNest,
        )
        Screen.Shop -> ShopScreen(
            stars = state.stars,
            owned = state.owned,
            onBuy = {}, // DP-11에서 별을 줄이고 아이템을 저장한다.
        )
        Screen.Demo -> DemoScreen(
            onDay = { goToNest() }, // DP-11에서 DP-5의 점수 계산을 연결한다.
            onWeek = { viewModel.goTo(Screen.WeekResult) },
            onReset = viewModel::reset,
        )
    }
}
