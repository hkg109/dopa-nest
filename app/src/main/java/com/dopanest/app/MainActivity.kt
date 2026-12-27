package com.dopanest.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import com.dopanest.app.core.DopaNestApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 배경이 어두운 숲이라 상태 표시줄 글자를 밝게 한다.
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            MaterialTheme { DopaNestApp() }
        }
    }
}
