package com.daingai.studio.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daingai.studio.di.AppContainer
import com.daingai.studio.domain.model.AiProviderType
import com.daingai.studio.domain.model.AppSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val settings by container.settingsRepository.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
    var openAi by remember(settings.openAiApiKey) { mutableStateOf(settings.openAiApiKey) }
    var gemini by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var openRouter by remember(settings.openRouterApiKey) { mutableStateOf(settings.openRouterApiKey) }
    var imageModel by remember(settings.imageModel) { mutableStateOf(settings.imageModel) }
    var textModel by remember(settings.textModel) { mutableStateOf(settings.textModel) }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Settings") }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        })
    }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Dark mode")
                Switch(checked = settings.darkMode, onCheckedChange = { v -> scope.launch { container.settingsRepository.update { it.copy(darkMode = v) } } })
            }
            HorizontalDivider()
            Text("AI Provider", style = MaterialTheme.typography.titleMedium)
            AiProviderType.entries.forEach { p ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(p.name)
                    RadioButton(selected = settings.aiProvider == p, onClick = { scope.launch { container.settingsRepository.update { it.copy(aiProvider = p) } } })
                }
            }
            Text("Demo mode works offline with fallback generation. Add a key to use live providers.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = openAi, onValueChange = { openAi = it }, label = { Text("OpenAI API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = gemini, onValueChange = { gemini = it }, label = { Text("Gemini API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = openRouter, onValueChange = { openRouter = it }, label = { Text("OpenRouter API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = imageModel, onValueChange = { imageModel = it }, label = { Text("Image model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = textModel, onValueChange = { textModel = it }, label = { Text("Text model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = {
                scope.launch {
                    container.settingsRepository.update {
                        it.copy(openAiApiKey = openAi.trim(), geminiApiKey = gemini.trim(), openRouterApiKey = openRouter.trim(), imageModel = imageModel.trim().ifBlank { "gpt-image-1" }, textModel = textModel.trim().ifBlank { "gpt-4o-mini" })
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Save API Settings") }
        }
    }
}
