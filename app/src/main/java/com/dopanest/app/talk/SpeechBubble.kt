package com.dopanest.app.talk

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dopanest.app.core.Ink
import com.dopanest.app.core.Label
import com.dopanest.app.core.LocalLetters
import com.dopanest.app.core.painted

/** DP-9 요괴 말풍선. */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier) = Box(
    modifier.painted().heightIn(min = 54.dp).padding(horizontal = 18.dp, vertical = 9.dp).semantics { liveRegion = LiveRegionMode.Polite },
    contentAlignment = Alignment.Center,
) { Words(text, 18, Modifier.fillMaxWidth()) }

/** AI가 쓴 말처럼 어떤 글자가 올지 모르는 글. 글자 그림에 없는 글자가 섞이면 폰 글꼴로 보여준다. */
@Composable
fun Words(text: String, size: Int, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Center) =
    if (LocalLetters.current.small.has(text)) Label(text, size, modifier, align = align)
    else Text(text, modifier, color = Ink, fontSize = (size - 1).sp, textAlign = align)
