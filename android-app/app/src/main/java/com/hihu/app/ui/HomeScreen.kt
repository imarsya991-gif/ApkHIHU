package com.hihu.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hihu.app.settings.SettingsStore
import com.hihu.app.ui.theme.iconShapeFor

data class HomeApp(val id: String, val label: String, val icon: ImageVector)

fun homeApps(): Map<String, HomeApp> = listOf(
    HomeApp("browser", "Browser", Icons.Filled.Language),
    HomeApp("music", "Musik", Icons.Filled.MusicNote),
    HomeApp("terminal", "Terminal", Icons.Filled.Terminal),
    HomeApp("files", "File Manager", Icons.Filled.Folder),
    HomeApp("settings", "Settings", Icons.Filled.Settings),
).associateBy { it.id }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    recents: List<String>,
    onOpen: (String) -> Unit
) {
    val context = LocalContext.current
    var editMode by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    val apps = homeApps()
    val order = SettingsStore.iconOrder
    val cols = SettingsStore.gridColumns.coerceIn(3, 5)
    val iconShape = iconShapeFor(SettingsStore.iconShape, SettingsStore.cornerRadius)

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Tutup") } },
            title = { Text("About Hihu") },
            text = {
                Column {
                    Text("Hihu v2", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("Package: com.hihu.x", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text("All-in-one app: Browser, Music, Terminal, File Manager, Settings.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text("Dibuat dengan Kotlin + Jetpack Compose.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text("SYS // HOME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("HIHU", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
        Text("Neo-Tokyo HUD • All-in-One", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))

        if (SettingsStore.showQuickSettings) {
            Text("Quick Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AssistChip(onClick = { SettingsStore.setDark(context, !SettingsStore.darkMode) }, label = { Text(if (SettingsStore.darkMode) "Dark" else "Light") })
                        AssistChip(onClick = { SettingsStore.setGlass(context, !SettingsStore.glassEnabled) }, label = { Text(if (SettingsStore.glassEnabled) "Glass ON" else "Glass OFF") })
                        AssistChip(onClick = { SettingsStore.setAmoled(context, !SettingsStore.amoled) }, label = { Text(if (SettingsStore.amoled) "AMOLED" else "Normal") })
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AssistChip(onClick = {
                            try { context.startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) } catch (_: Exception) {}
                        }, label = { Text("WiFi") }, leadingIcon = { Icon(Icons.Filled.Wifi, null) })
                        AssistChip(onClick = { showAbout = true }, label = { Text("About") }, leadingIcon = { Icon(Icons.Filled.Info, null) })
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Apps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground)
            TextButton(onClick = { editMode = !editMode }) { Text(if (editMode) "Selesai" else "Edit posisi") }
        }
        Spacer(Modifier.height(8.dp))

        val chunked = order.chunked(cols)
        chunked.forEachIndexed { rowIndex, rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowItems.forEachIndexed { col, id ->
                    val app = apps[id] ?: return@forEachIndexed
                    val index = rowIndex * cols + col
                    Column(
                        modifier = Modifier.weight(1f).clickable(enabled = !editMode) { onOpen(id) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = iconShape,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            shadowElevation = 4.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                                Icon(app.icon, contentDescription = app.label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                            }
                        }
                        if (SettingsStore.showLabels) {
                            Spacer(Modifier.height(8.dp))
                            Text(app.label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onBackground)
                        }
                        if (editMode) {
                            Row {
                                IconButton(onClick = { if (index > 0) SettingsStore.moveIcon(context, index, index - 1) }, enabled = index > 0) {
                                    Icon(Icons.Filled.ArrowBack, contentDescription = "Kiri", tint = MaterialTheme.colorScheme.onBackground)
                                }
                                IconButton(onClick = { if (index < order.lastIndex) SettingsStore.moveIcon(context, index, index + 1) }, enabled = index < order.lastIndex) {
                                    Icon(Icons.Filled.ArrowForward, contentDescription = "Kanan", tint = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                        }
                    }
                }
                repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (SettingsStore.showRecent) {
            Spacer(Modifier.height(8.dp))
            Text("Recent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.fillMaxWidth().padding(6.dp)) {
                    if (recents.isEmpty()) {
                        Text("Belum ada recent.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
                    } else {
                        recents.take(6).forEach { id ->
                            val app = apps[id] ?: return@forEach
                            ListItem(
                                headlineContent = { Text(app.label, color = MaterialTheme.colorScheme.onSurface) },
                                leadingContent = { Icon(app.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier.clickable { onOpen(id) }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(100.dp))
    }
}
