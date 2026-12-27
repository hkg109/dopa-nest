package com.dopanest.app.share

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.dopanest.app.R
import com.dopanest.app.core.Background
import com.dopanest.app.core.Cream
import com.dopanest.app.core.Label
import com.dopanest.app.core.Lettering
import com.dopanest.app.core.PaintButton
import com.dopanest.app.core.PetState
import com.dopanest.app.nest.NestPet
import com.dopanest.app.tracking.DayLog
import java.io.File
import kotlinx.coroutines.launch

/** 오늘의 도파몬을 9:16 그림으로 만들어 저장하거나 보낸다. 기록 숫자와 대화는 넣지 않고, 이름은 고른 때만 넣는다. */
@Composable
fun ShareOverlay(pet: PetState, name: String, log: DayLog?, onClose: () -> Unit) {
    val context = LocalContext.current
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var named by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    fun render(use: (Bitmap) -> Unit) {
        scope.launch {
            runCatching { use(layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)) }
                .onFailure { note = "이미지를 만들지 못했습니다" }
        }
    }
    BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().background(Color(0xEE12182E)).clickable(remember { MutableInteractionSource() }, null) {}) {
        Box(
            Modifier.align(Alignment.TopCenter).requiredSize(390.dp, 693.dp).clipToBounds().drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            },
        ) {
            Background(R.drawable.nest_bg)
            Column(Modifier.fillMaxWidth().padding(20.dp, 40.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Label("오늘의 도파몬", 20, color = Cream)
                Lettering(log?.title?.ifEmpty { null } ?: "갓 태어난 도파몬", 32)
                if (named) Label(name, 22, color = Cream)
            }
            NestPet(pet, Modifier.align(Alignment.Center).padding(top = 40.dp).requiredWidth(390.dp))
            Column(Modifier.align(Alignment.BottomCenter).padding(20.dp, 30.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Label(log?.let(::phraseOf) ?: "잘한 날은 자랑으로, 망한 날은 웃음으로.", 19, color = Cream)
                Label("내 하루가 얼굴에 다 쓰인 몬스터, 도파몬", 14, color = Cream)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
            if (note.isNotEmpty()) Label(note, 14, color = Cream)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                PaintButton("닫기", onClose, Modifier.weight(1f), main = false, size = 15)
                PaintButton(if (named) "이름 빼기" else "이름 넣기", { named = !named }, Modifier.weight(1.3f), main = false, size = 15)
                if (Build.VERSION.SDK_INT >= 29) PaintButton("저장", { render { save(context, it); note = "사진첩에 저장했습니다" } }, Modifier.weight(1f), main = false, size = 15)
                PaintButton("공유", { render { send(context, it) } }, Modifier.weight(1f), size = 15)
            }
        }
    }
}

private fun Bitmap.writeTo(out: java.io.OutputStream) = out.use { compress(Bitmap.CompressFormat.PNG, 100, it) }

private fun save(context: Context, image: Bitmap) {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "dopamon_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/DopaMon")
    }
    val uri = checkNotNull(context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
    image.writeTo(checkNotNull(context.contentResolver.openOutputStream(uri)))
}

private fun send(context: Context, image: Bitmap) {
    val file = File(context.cacheDir, "share").apply { mkdirs() }.resolve("dopamon.png")
    image.writeTo(file.outputStream())
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    val intent = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    intent.clipData = ClipData.newRawUri(null, uri)
    context.startActivity(Intent.createChooser(intent, "도파몬 공유"))
}
