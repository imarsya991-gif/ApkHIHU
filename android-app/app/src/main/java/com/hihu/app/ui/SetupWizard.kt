package com.hihu.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hihu.app.settings.SettingsStore

@Composable
fun SetupWizard(onDone: () -> Unit) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            SettingsStore.setBackground(context, uri.toString())
        }
    }
    val accents = listOf("Sakura Neon", "Coral", "Emerald", "Sakura", "Sky", "Violet", "Sunset", "Pink")

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Setup Hihu", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Atur preferensi awal kamu.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))

                when (step) {
                    0 -> {
                        Text("1. Tema", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Dark mode", modifier = Modifier.weight(1f))
                            Switch(checked = SettingsStore.darkMode, onCheckedChange = { SettingsStore.setDark(context, it) })
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("AMOLED Black", modifier = Modifier.weight(1f))
                            Switch(checked = SettingsStore.amoled, onCheckedChange = { SettingsStore.setAmoled(context, it) })
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Glass effect", modifier = Modifier.weight(1f))
                            Switch(checked = SettingsStore.glassEnabled, onCheckedChange = { SettingsStore.setGlass(context, it) })
                        }
                    }
                    1 -> {
                        Text("2. Warna Aksen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            accents.forEach { name ->
                                val color = when (name) {
                                    "Sakura Neon" -> Color(0xFFFF4D8D)
                                    "Coral" -> Color(0xFFFC7C6C)
                                    "Emerald" -> Color(0xFF10B981)
                                    "Sakura" -> Color(0xFFF48FB1)
                                    "Sky" -> Color(0xFF38BDF8)
                                    "Violet" -> Color(0xFFA78BFA)
                                    "Sunset" -> Color(0xFFFF8A65)
                                    "Pink" -> Color(0xFFFF5FA2)
                                    else -> Color(0xFF10B981)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(CircleShape).background(color).clickable { SettingsStore.setAccent(context, name) }
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(name, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("Rounded corner: ${SettingsStore.cornerRadius.toInt()}dp")
                        Slider(value = SettingsStore.cornerRadius, onValueChange = { SettingsStore.setCornerRadius(context, it) }, valueRange = 8f..32f)
                    }
                    2 -> {
                        Text("3. Background / Wallpaper", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(12.dp))
                        Row {
                            Button(onClick = { imagePicker.launch(arrayOf("image/*")) }) { Text("Pilih wallpaper") }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(onClick = { SettingsStore.setBackground(context, null) }) { Text("Lewati / Hapus") }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Wallpaper Dim (Scrim): ${(SettingsStore.wallpaperDim * 100).toInt()}%  (0% terang → 92% gelap)")
                        Slider(value = SettingsStore.wallpaperDim, onValueChange = { SettingsStore.setWallpaperDim(context, it) }, valueRange = 0f..0.92f)
                        Text("Blur: ${SettingsStore.bgBlur.toInt()}dp")
                        Slider(value = SettingsStore.bgBlur, onValueChange = { SettingsStore.setBgBlur(context, it) }, valueRange = 0f..24f)
                    }
                    else -> {
                        Text("Siap!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(12.dp))
                        Text("Setup selesai. Kamu bisa ubah semua preferensi nanti di tab Settings.")
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                if (step > 0) OutlinedButton(onClick = { step-- }) { Text("Kembali") } else Spacer(Modifier.width(1.dp))
                Button(onClick = {
                    if (step < 3) step++ else {
                        SettingsStore.setSetupDone(context, true)
                        onDone()
                    }
                }) { Text(if (step < 3) "Lanjut" else "Mulai") }
            }
        }
    }
}
