package com.dopanest.app.talk

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dopanest.app.core.Label
import com.dopanest.app.core.painted

/** DP-9 요괴 말풍선. */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier) = Box(
    modifier.painted().heightIn(min = 54.dp).padding(horizontal = 18.dp, vertical = 9.dp).semantics { liveRegion = LiveRegionMode.Polite },
    contentAlignment = Alignment.Center,
) { Label(text, 18, Modifier.fillMaxWidth()) }
