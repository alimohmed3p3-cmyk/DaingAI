package com.daingai.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daingai.studio.ui.DaingAiRoot
import com.daingai.studio.ui.theme.DaingAITheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as DaingAiApp
        setContent {
            val settings by app.container.settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = com.daingai.studio.domain.model.AppSettings()
            )
            DaingAITheme(darkTheme = settings.darkMode) {
                DaingAiRoot(appContainer = app.container)
            }
        }
    }
}
