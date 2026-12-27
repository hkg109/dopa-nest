package com.dopanest.app.talk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.Background
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Fireflies
import com.dopanest.app.core.Label
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PaintField
import com.dopanest.app.core.PetState
import com.dopanest.app.core.Plate
import com.dopanest.app.core.PopUp
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.Title
import com.dopanest.app.core.painted
import com.dopanest.app.pet.PetView

private const val MaxTalk = 200

/** 대화의 지금 상태. [error]가 있으면 마지막 말에 아직 답을 받지 못했다. */
data class Chat(val talks: List<Talk> = emptyList(), val waiting: Boolean = false, val error: String? = null)

/** 도파몬과 이야기하는 화면. [onSend]에 null을 주면 마지막 말을 다시 보낸다. */
@Composable
fun ChatScreen(pet: PetState, name: String, ai: Boolean, chat: Chat, onAi: () -> Unit, onSend: (String?) -> Unit, onDone: () -> Unit) {
    var draft by rememberSaveable { mutableStateOf("") }
    Box(Modifier.fillMaxSize()) {
        Background(R.drawable.friends_bg)
        Fireflies()
        Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Title(name, onBack = onDone)
            PetView(pet, Modifier.size(150.dp), talk = chat.talks.lastOrNull())
            // 새 말이 늘 아래에 보이도록 거꾸로 쌓는다.
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp), reverseLayout = true,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
            ) {
                item { Box(Modifier.size(2.dp)) }
                if (chat.error != null) item {
                    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                        Label(chat.error, 16, color = Cream)
                        PaintButton("다시 보내기", { onSend(null) }, main = false, size = 16)
                    }
                }
                if (chat.waiting) item { Bubble(Talk("생각하는 중…", mine = false)) }
                items(chat.talks.asReversed()) { Bubble(it) }
            }
            Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp, 16.dp, 14.dp), Arrangement.spacedBy(10.dp), Alignment.Bottom) {
                PaintField(draft, { draft = it }, "${name}에게 할 말", MaxTalk, Modifier.weight(1f))
                PaintButton("보내기", {
                    onSend(draft.trim())
                    draft = ""
                }, enabled = draft.isNotBlank() && !chat.waiting)
            }
        }
        if (!ai) AiPopUp(onDone, onAi)
    }
}

@Composable
private fun Bubble(talk: Talk) = Row(Modifier.fillMaxWidth(), if (talk.mine) Arrangement.End else Arrangement.Start) {
    Box(
        Modifier.widthIn(max = 290.dp).painted(if (talk.mine) Plate.Sky else Plate.White).padding(16.dp, 11.dp)
            .semantics { if (!talk.mine) liveRegion = LiveRegionMode.Polite },
    ) { Words(talk.text, 17, align = TextAlign.Start) }
}

/** 기록을 밖으로 보내기 전에 한 번 묻는다. */
@Composable
fun AiPopUp(onClose: () -> Unit, onAi: () -> Unit) = PopUp(onClose, buttons = {
    PaintButton("닫기", onClose, Modifier.weight(1f), main = false)
    PaintButton("켜기", onAi, Modifier.weight(1f))
}) {
    Label("Claude AI를 켤까요?", 22)
    Label("켜면 도파몬이 기록을 읽고 말합니다\n아래 내용이 Claude AI로 전송됩니다", 16, color = SubInk)
    Label("최근 7일의 앱별 사용 시간과 수면 시각\n결제, 배달, 배송 알림의 종류와 가게 이름\n도파몬과 나눈 대화", 16)
}

@Composable
fun PersonaPopUp(persona: String, onClose: () -> Unit, onSave: (String) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(persona) }
    Box(Modifier.imePadding()) {
        PopUp(onClose, buttons = {
            PaintButton("닫기", onClose, Modifier.weight(1f), main = false)
            PaintButton("저장", { onSave(draft.trim()) }, Modifier.weight(1f))
        }) {
            Label("도파몬의 성격", 22)
            PaintField(draft, { draft = it }, "예: ${remember { personaExamples.random() }}", MaxPersona, Modifier.fillMaxWidth())
            Label("저장하면 새로운 대화를 시작합니다", 14, color = SubInk)
        }
    }
}
