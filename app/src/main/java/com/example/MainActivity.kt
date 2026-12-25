package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.device.FloatingOrbService
import com.example.ui.MainScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class FloatingLaunchAction {
    START_VOICE,
    OPEN_CHAT,
    READ_SCREEN
}

class MainActivity : ComponentActivity() {
    private val _launchAction = MutableStateFlow<FloatingLaunchAction?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        handleIncomingIntent(intent)
        setContent {
            MyApplicationTheme {
                MainScreen(
                    floatingLaunchActionFlow = _launchAction.asStateFlow(),
                    onConsumeFloatingLaunchAction = { _launchAction.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when {
            intent.getBooleanExtra(FloatingOrbService.EXTRA_START_VOICE, false) -> {
                intent.removeExtra(FloatingOrbService.EXTRA_START_VOICE)
                _launchAction.value = FloatingLaunchAction.START_VOICE
            }
            intent.getBooleanExtra(FloatingOrbService.EXTRA_OPEN_CHAT, false) -> {
                intent.removeExtra(FloatingOrbService.EXTRA_OPEN_CHAT)
                _launchAction.value = FloatingLaunchAction.OPEN_CHAT
            }
            intent.getBooleanExtra(FloatingOrbService.EXTRA_READ_SCREEN, false) -> {
                intent.removeExtra(FloatingOrbService.EXTRA_READ_SCREEN)
                _launchAction.value = FloatingLaunchAction.READ_SCREEN
            }
        }
    }
}
