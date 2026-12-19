package com.gzone.luckyno7

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.gzone.luckyno7.ui.theme.LuckyNo7Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            LuckyNo7Theme {
                var launching by remember { mutableStateOf(savedInstanceState == null) }
                Box {
                    Box(if (launching) Modifier.clearAndSetSemantics {} else Modifier) {
                        CardGameScreen()
                    }
                    if (launching) LaunchScreen { launching = false }
                }
            }
        }
    }
}
