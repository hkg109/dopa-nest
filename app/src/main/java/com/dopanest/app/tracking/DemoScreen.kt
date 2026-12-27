package com.dopanest.app.tracking

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import com.dopanest.app.core.Growth
import com.dopanest.app.core.PetState
import com.dopanest.app.core.press
import com.dopanest.app.pet.PetView
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.Blue
import com.dopanest.app.core.Cream
import com.dopanest.app.core.DailyRecord
import com.dopanest.app.core.Label
import com.dopanest.app.core.Page
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.Plate
import com.dopanest.app.core.painted
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** DP-5 시연용 입력. 둥지의 시연 버튼을 누르거나 내 도파몬을 3초 누르면 열린다. */
@Composable
fun DemoScreen(
    friendCount: Int, notices: List<Notice>, ai: Boolean,
    onDay: (DailyRecord) -> Unit, onExamples: () -> Unit, onWeek: () -> Unit, onReset: () -> Unit, onDone: () -> Unit,
    pet: PetState, onGrowth: (stage: Int) -> Unit,
) {
    var phone by rememberSaveable { mutableFloatStateOf(7f) }
    var impulse by rememberSaveable { mutableFloatStateOf(3f) }
    var sleep by rememberSaveable { mutableFloatStateOf(5f) }

    val context = LocalContext.current
    val usage = remember { Usage(context) }
    val scope = rememberCoroutineScope()
    var example by remember { mutableStateOf<Example?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { example = sendExample(context) }
    var note by remember { mutableStateOf<String?>(null) }

    Page("시연 설정", onDone) {
        Column(Modifier.fillMaxWidth().painted().padding(18.dp, 14.dp), Arrangement.spacedBy(8.dp)) {
            Amount("스마트폰", "${phone.roundToInt()}시간", phone, 12) { phone = it }
            Amount("충동 소비", "${impulse.roundToInt()}건", impulse, 5) { impulse = it }
            Amount("수면", "${sleep.roundToInt()}시간", sleep, 12) { sleep = it }
            PaintButton("어제 기록 불러오기", {
                if (!usage.allowed()) {
                    note = "사용 기록 접근을 허용한 뒤 다시 시도하세요"
                    usage.openSettings()
                } else scope.launch {
                    val record = withContext(Dispatchers.Default) { usage.read(LocalDate.now().minusDays(1)) }
                    note = if (record == null) "불러올 기록이 없습니다" else "어제 기록을 불러왔습니다"
                    if (record != null) {
                        phone = (record.phoneMinutes / 60f).coerceAtMost(12f)
                        sleep = (record.sleepMinutes / 60f).coerceAtMost(12f)
                    }
                }
            }, Modifier.fillMaxWidth(), main = false)
            note?.let { Label(it, 14, Modifier.fillMaxWidth()) }
        }
        PaintButton("하루 적용", {
            onDay(DailyRecord(phone.roundToInt() * 60, impulse.roundToInt(), sleep.roundToInt() * 60))
        }, Modifier.fillMaxWidth())
        PaintButton("약속을 모두 지킨 하루 적용", { onDay(DailyRecord(3 * 60, 0, 8 * 60)) }, Modifier.fillMaxWidth(), main = false)
        PaintButton("예시 알림 보내기", {
            if (Build.VERSION.SDK_INT >= 33 && NoticeListener.allowed(context)) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else example = sendExample(context)
        }, Modifier.fillMaxWidth(), main = false)
        PaintButton("주간 일지 열기", onWeek, Modifier.fillMaxWidth(), main = false)
        Label(if (friendCount > 0) "현재 이웃 ${friendCount}명" else "이웃이 있으면 주간 일지 뒤에 도깨비 재판이 열립니다", 15, Modifier.fillMaxWidth(), Cream)
        Column(Modifier.fillMaxWidth().painted().padding(12.dp, 14.dp), Arrangement.spacedBy(8.dp)) {
            Label("성장 단계 비교 (눌러서 적용)", 16, Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth()) {
                Growth.entries.forEachIndexed { stage, growth ->
                    Column(Modifier.weight(1f).press("${growth.label} 적용") { onGrowth(stage) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        PetView(pet.copy(growth = stage), Modifier.size(84.dp))
                        Label(growth.label, 14)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            PaintButton("예시 이웃", onExamples, Modifier.weight(1f), main = false)
            PaintButton("초기화", onReset, Modifier.weight(1f), main = false)
        }
    }
    example?.let { ReadingPopUp(it, notices, ai, onNest = onDone, onClose = { example = null }) }
}

@Composable
private fun Amount(name: String, text: String, value: Float, max: Int, onChange: (Float) -> Unit) = Column {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Label(name, 18)
        Label(text, 20, color = Blue)
    }
    Slider(
        value, onChange, Modifier.semantics { contentDescription = "$name $text" }, valueRange = 0f..max.toFloat(), steps = max - 1,
        colors = SliderDefaults.colors(thumbColor = Blue, activeTrackColor = Blue, inactiveTrackColor = Plate.Sky.fill),
    )
}
