package com.daingai.studio.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.daingai.studio.di.AppContainer
import com.daingai.studio.domain.model.DesignProject
import com.daingai.studio.ui.theme.CyanAccent
import com.daingai.studio.ui.theme.PurpleAccent
import java.io.File

data class Preset(val name: String, val w: Int, val h: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private val presets = listOf(
    Preset("Instagram Post", 1080, 1080, Icons.Default.CropSquare),
    Preset("Story / Reels", 1080, 1920, Icons.Default.PhoneAndroid),
    Preset("YouTube Thumb", 1280, 720, Icons.Default.Slideshow),
    Preset("Poster", 1080, 1350, Icons.Default.Image),
    Preset("Custom", 1080, 1080, Icons.Default.Tune)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenEditor: (projectId: String?, w: Int, h: Int, name: String, prompt: String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val vm: HomeViewModel = viewModel(factory = simpleFactory { HomeViewModel(container.projectRepository) })
    val projects by vm.projects.collectAsState()
    var prompt by remember { mutableStateOf("") }
    var showCustom by remember { mutableStateOf(false) }
    var customW by remember { mutableStateOf("1080") }
    var customH by remember { mutableStateOf("1080") }
    var renameTarget by remember { mutableStateOf<DesignProject?>(null) }
    var renameText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(listOf(PurpleAccent, CyanAccent))))
                        Spacer(Modifier.width(10.dp))
                        Text("Daing AI", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, "Settings") }
                }
            )
        }
    ) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("Create something amazing", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(12.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Describe a design to generate with Daing AI", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = prompt, onValueChange = { prompt = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("e.g. Coffee shop 50% off poster") },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        if (prompt.isNotBlank()) onOpenEditor(null, 1080, 1350, "AI Design", prompt)
                                    }) { Icon(Icons.Default.AutoAwesome, "Generate", tint = PurpleAccent) }
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Quick Create", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                }
            }
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(presets) { p ->
                        ElevatedCard(
                            onClick = {
                                if (p.name == "Custom") showCustom = true
                                else onOpenEditor(null, p.w, p.h, p.name, "")
                            },
                            modifier = Modifier.width(140.dp)
                        ) {
                            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(p.icon, null, tint = CyanAccent)
                                Spacer(Modifier.height(8.dp))
                                Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("${p.w}x${p.h}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.height(8.dp))
                Text("Templates", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
            }
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                TemplateRow(onOpenEditor)
            }
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.height(8.dp))
                Text("My Projects", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
            }
            if (projects.isEmpty()) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No projects yet. Create your first design!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(projects, key = { it.id }) { project ->
                ProjectCard(
                    project = project,
                    onOpen = { onOpenEditor(project.id, project.width, project.height, project.name, "") },
                    onRename = { renameTarget = project; renameText = project.name },
                    onDuplicate = { vm.duplicateProject(project.id) },
                    onDelete = { vm.deleteProject(project.id) }
                )
            }
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showCustom) {
        AlertDialog(
            onDismissRequest = { showCustom = false },
            title = { Text("Custom Size") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = customW, onValueChange = { customW = it.filter(Char::isDigit) }, label = { Text("Width") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = customH, onValueChange = { customH = it.filter(Char::isDigit) }, label = { Text("Height") }, modifier = Modifier.weight(1f))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val w = customW.toIntOrNull()?.coerceIn(128, 4096) ?: 1080
                    val h = customH.toIntOrNull()?.coerceIn(128, 4096) ?: 1080
                    showCustom = false
                    onOpenEditor(null, w, h, "Custom Design", "")
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCustom = false }) { Text("Cancel") } }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Project") },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.renameProject(target, renameText.ifBlank { target.name }); renameTarget = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TemplateRow(onOpen: (String?, Int, Int, String, String) -> Unit) {
    val templates = listOf(
        Triple("Social Sale", "Vibrant promo for social media", "sale promo poster vibrant"),
        Triple("Quote Card", "Inspirational quote design", "inspirational quote elegant poster"),
        Triple("Business Card", "Clean professional card", "modern business card minimal"),
        Triple("Arabic Poster", "Arabic calligraphy style poster", "ملصق عربي أنيق بخط عربي")
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(templates) { (name, desc, prompt) ->
            ElevatedCard(onClick = { onOpen(null, 1080, 1080, name, prompt) }, modifier = Modifier.width(200.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(PurpleAccent.copy(.5f), CyanAccent.copy(.4f)))))
                    Spacer(Modifier.height(8.dp))
                    Text(name, fontWeight = FontWeight.SemiBold)
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ProjectCard(project: DesignProject, onOpen: () -> Unit, onRename: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    ElevatedCard(onClick = onOpen) {
        Column {
            Box(Modifier.fillMaxWidth().height(120.dp).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                val thumb = project.thumbnailPath?.let { File(it) }?.takeIf { it.exists() }
                if (thumb != null) {
                    AsyncImage(model = thumb, contentDescription = project.name, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Default.Brush, null, tint = PurpleAccent, modifier = Modifier.size(36.dp))
                }
            }
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(project.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    Text("${project.width}x${project.height}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; onRename() })
                        DropdownMenuItem(text = { Text("Duplicate") }, onClick = { menu = false; onDuplicate() })
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; onDelete() })
                    }
                }
            }
        }
    }
}

fun <VM : androidx.lifecycle.ViewModel> simpleFactory(create: () -> VM): androidx.lifecycle.ViewModelProvider.Factory =
    object : androidx.lifecycle.ViewModelProvider.Factory {
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return create() as T
        }
    }
