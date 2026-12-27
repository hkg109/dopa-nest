package com.dopanest.app.nest

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dopanest.app.R
import com.dopanest.app.core.Background
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Fireflies
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PopUp
import com.dopanest.app.core.SubInk
import com.dopanest.app.core.Title
import com.dopanest.app.core.growthName
import com.dopanest.app.core.look
import com.dopanest.app.core.painted
import com.dopanest.app.core.press
import com.dopanest.app.pet.PetView
import com.dopanest.app.talk.Cue
import com.dopanest.app.talk.SpeechBubble
import com.dopanest.app.talk.says

/** 친구 목록과 초대. [onAdd]는 못 넣은 이유를 돌려주고, 성공하면 null이다. */
@Composable
fun FriendsScreen(me: Member, friends: List<Member>, onVisit: (Member) -> Unit, onAdd: (message: String) -> String?) {
    val context = LocalContext.current
    var notice by remember { mutableStateOf<Pair<String, String>?>(null) }
    Box(Modifier.fillMaxSize()) {
        Page("이웃 둥지", tabs = true) {
            if (friends.isEmpty()) Label("아직 이웃이 없습니다", 18, Modifier.padding(vertical = 34.dp).fillMaxWidth(), Cream)
            friends.forEach { friend ->
                Row(
                    Modifier.fillMaxWidth().press("둥지 방문") { onVisit(friend) }.painted(corner = 20.dp).height(96.dp).padding(horizontal = 14.dp),
                    Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
                ) {
                    PetView(friend.pet, Modifier.size(92.dp))
                    Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                        Label(friend.name, 22, align = TextAlign.Start)
                        Label(friend.pet.look, 15, color = SubInk, align = TextAlign.Start)
                    }
                    Label("방문", 18, color = Blue)
                }
            }
            Column(
                Modifier.fillMaxWidth().dashed().padding(20.dp, 20.dp),
                Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
            ) {
                Label("초대 코드를 주고받아 이웃을 추가하세요", 17, color = Cream)
                PaintButton("초대 코드 보내기", { share(context, me) }, Modifier.fillMaxWidth())
                PaintButton("받은 코드 붙여넣기", {
                    val copied = context.getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }
                    val message = copied?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                    val problem = onAdd(message)
                    notice = if (problem == null) "이웃 추가 완료" to "${readCode(message)?.name} 둥지를 방문할 수 있습니다"
                    else "이웃 추가 실패" to if (problem.startsWith("올바른")) "초대 코드를 복사한 뒤 다시 시도하세요" else problem
                }, Modifier.fillMaxWidth(), main = false)
            }
        }
        notice?.let { (title, text) ->
            PopUp({ notice = null }, { PaintButton("확인", { notice = null }, Modifier.weight(1f)) }) {
                Label(title, 25)
                Label(text, 17, color = SubInk)
            }
        }
    }
}

private fun Modifier.dashed() = drawBehind {
    drawRoundRect(
        Color(0xFFC2935A), cornerRadius = CornerRadius(20.dp.toPx()),
        style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(13.dp.toPx(), 10.dp.toPx()))),
    )
}

/** 메신저를 고르는 창을 연다. 코드는 클립보드에도 복사해 둔다. */
private fun share(context: Context, me: Member) {
    val message = "[도파몬] ${me.name} 둥지에 초대합니다.\n이 메시지를 복사한 뒤 이웃 탭에서 '받은 코드 붙여넣기'를 누르세요.\n${me.toCode()}"
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("초대 코드", message))
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message), "초대 코드 보내기"))
}

/** 친구 둥지 방문 */
@Composable
fun VisitScreen(friend: Member, onRemove: () -> Unit, onClose: () -> Unit) {
    var asking by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Background(R.drawable.nest_bg)
        Fireflies()
        Title("${friend.name} 둥지", onBack = onClose)
        Label("${friend.pet.growthName}, ${friend.pet.look}", 18, Modifier.align(Alignment.TopCenter).padding(top = 116.dp), Cream)
        NestPet(friend.pet, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 150.dp).requiredWidth(400.dp), branch = true)
        SpeechBubble(friend.pet.says(Cue.Visit), Modifier.align(Alignment.TopCenter).padding(top = 150.dp).width(300.dp))
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp, 14.dp).fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            PaintButton("내 둥지로 이동", onClose, Modifier.fillMaxWidth())
            PaintButton("이웃 삭제", { asking = true }, Modifier.fillMaxWidth(), main = false, size = 17)
        }
        if (asking) PopUp({ asking = false }, {
            PaintButton("취소", { asking = false }, Modifier.weight(1f), main = false)
            PaintButton("삭제", onRemove, Modifier.weight(1f))
        }) {
            Label("이웃 삭제", 25)
            Label("${friend.name} 둥지를 목록에서 삭제합니다", 17, color = SubInk)
        }
    }
}
