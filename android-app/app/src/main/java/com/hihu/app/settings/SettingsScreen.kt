package com.hihu.app.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.hihu.app.ui.theme.iconShapeFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var showLogin by remember { mutableStateOf(false) }
    var loggedIn by remember {
        mutableStateOf(
            (CookieManager.getInstance().getCookie("https://accounts.google.com")?.contains("SAPISID") == true) ||
            (CookieManager.getInstance().getCookie("https://www.google.com")?.contains("SAPISID") == true)
        )
    }
    var importText by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }
    var exportText by remember { mutableStateOf("") }
    var showExport by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            SettingsStore.setBackground(context, uri.toString())
        }
    }

    val accentOptions = listOf("Sakura Neon","Coral","Emerald","Sakura","Sky","Violet","Sunset","Pink","Cyan","Mint","Ocean","Mono")
    val presets = listOf("Sakura Neo","Emerald Obsidian","Cyber Violet","Solar Amber","Arctic Frost","Ghost Mono")
    val shapes = listOf("SQUIRCLE","ROUNDED","CIRCLE","CUT_CORNER","HEXAGON")

    if (showLogin) {
        AlertDialog(
            onDismissRequest = {
                showLogin = false
                loggedIn = (CookieManager.getInstance().getCookie("https://accounts.google.com")?.contains("SAPISID") == true) ||
                        (CookieManager.getInstance().getCookie("https://www.google.com")?.contains("SAPISID") == true)
            },
            confirmButton = {
                TextButton(onClick = {
                    showLogin = false
                    loggedIn = (CookieManager.getInstance().getCookie("https://accounts.google.com")?.contains("SAPISID") == true) ||
                            (CookieManager.getInstance().getCookie("https://www.google.com")?.contains("SAPISID") == true)
                }) { Text("Selesai") }
            },
            title = { Text("Login Google") },
            text = {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) { CookieManager.getInstance().flush() }
                            }
                            loadUrl("https://accounts.google.com/ServiceLogin?continue=https://myaccount.google.com/")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(420.dp)
                )
            }
        )
    }

    if (showExport) {
        AlertDialog(
            onDismissRequest = { showExport = false },
            confirmButton = {
                TextButton(onClick = {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("hihu-theme", exportText))
                    statusMsg = "Theme JSON disalin"
                    showExport = false
                }) { Text("Copy") }
            },
            dismissButton = { TextButton(onClick = { showExport = false }) { Text("Tutup") } },
            title = { Text("Export Theme JSON") },
            text = { OutlinedTextField(value = exportText, onValueChange = {}, modifier = Modifier.fillMaxWidth().height(220.dp), readOnly = true) }
        )
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            confirmButton = {
                TextButton(onClick = {
                    val ok = SettingsStore.importJson(context, importText)
                    statusMsg = if (ok) "Theme di-import" else "JSON tidak valid"
                    if (ok) showImport = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text("Batal") } },
            title = { Text("Import Theme JSON") },
            text = { OutlinedTextField(value = importText, onValueChange = { importText = it }, modifier = Modifier.fillMaxWidth().height(220.dp), placeholder = { Text("Paste JSON di sini") }) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Theme & Customization Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text("Preset cepat + kustom bebas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (statusMsg != null) {
            Spacer(Modifier.height(6.dp))
            Text(statusMsg!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(12.dp))

        // Live preview
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(14.dp)) {
                Text("Live Preview", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = iconShapeFor(SettingsStore.iconShape, SettingsStore.cornerRadius),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.size(54.dp)
                    ) {}
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("HIHU Preview", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Radius ${SettingsStore.cornerRadius.toInt()}dp • Opacity ${(SettingsStore.cardOpacity*100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Dim ${(SettingsStore.wallpaperDim*100).toInt()}% • Blur ${SettingsStore.bgBlur.toInt()}dp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Presets
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("Preset", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                // simple flow using rows
                var row = mutableListOf<String>()
                val rows = mutableListOf<List<String>>()
                presets.forEach { p ->
                    row.add(p); if (row.size == 2) { rows.add(row.toList()); row = mutableListOf() }
                }
                if (row.isNotEmpty()) rows.add(row.toList())
                rows.forEach { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        r.forEach { p ->
                            val selected = SettingsStore.presetName == p
                            FilterChip(
                                selected = selected,
                                onClick = { SettingsStore.applyPreset(context, p) },
                                label = { Text(p, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (r.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Account
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("Akun Google", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Text(if (loggedIn) "Sudah login" else "Belum login", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row {
                    Button(onClick = { showLogin = true }) { Text(if (loggedIn) "Kelola Akun" else "Login Google") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = {
                        loggedIn = (CookieManager.getInstance().getCookie("https://accounts.google.com")?.contains("SAPISID") == true) ||
                                (CookieManager.getInstance().getCookie("https://www.google.com")?.contains("SAPISID") == true)
                    }) { Text("Refresh") }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Colors
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("Warna Aksen", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Text("Primary", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                AccentRow(options = accentOptions, selected = SettingsStore.accentName) { SettingsStore.setAccent(context, it) }
                Spacer(Modifier.height(12.dp))
                Text("Secondary", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                AccentRow(options = accentOptions, selected = SettingsStore.accent2Name) { SettingsStore.setAccent2(context, it) }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Wallpaper & material
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("Wallpaper & Glass", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Row {
                    Button(onClick = { imagePicker.launch(arrayOf("image/*")) }) { Text("Pilih wallpaper") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { SettingsStore.setBackground(context, null) }) { Text("Hapus") }
                }
                Spacer(Modifier.height(12.dp))
                Text("Wallpaper Dim (Scrim): ${(SettingsStore.wallpaperDim * 100).toInt()}%  (0% terang → 92% gelap)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = SettingsStore.wallpaperDim, onValueChange = { SettingsStore.setWallpaperDim(context, it) }, valueRange = 0f..0.92f)
                Text("Wallpaper Blur: ${SettingsStore.bgBlur.toInt()}dp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = SettingsStore.bgBlur, onValueChange = { SettingsStore.setBgBlur(context, it) }, valueRange = 0f..24f)
                Text("Card Opacity: ${(SettingsStore.cardOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = SettingsStore.cardOpacity, onValueChange = { SettingsStore.setCardOpacity(context, it) }, valueRange = 0.15f..1f)
                Text("Border Glow Intensity: ${(SettingsStore.borderAlpha * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = SettingsStore.borderAlpha, onValueChange = { SettingsStore.setBorderAlpha(context, it) }, valueRange = 0f..0.6f)

                Spacer(Modifier.height(6.dp))
                ToggleRow("Dark mode", SettingsStore.darkMode) { SettingsStore.setDark(context, it) }
                ToggleRow("AMOLED Black", SettingsStore.amoled) { SettingsStore.setAmoled(context, it) }
                ToggleRow("Glass effect", SettingsStore.glassEnabled) { SettingsStore.setGlass(context, it) }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Layout
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("Layout & Bentuk", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Text("Corner Radius: ${SettingsStore.cornerRadius.toInt()}dp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = SettingsStore.cornerRadius, onValueChange = { SettingsStore.setCornerRadius(context, it) }, valueRange = 0f..28f)

                Text("Icon Shape", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    shapes.forEach { s ->
                        FilterChip(selected = SettingsStore.iconShape == s, onClick = { SettingsStore.setIconShape(context, s) }, label = { Text(s.take(4)) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Grid Home: ${SettingsStore.gridColumns} kolom", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3,4,5).forEach { c ->
                        FilterChip(selected = SettingsStore.gridColumns == c, onClick = { SettingsStore.setGridColumns(context, c) }, label = { Text("$c") })
                    }
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow("Tampilkan label app", SettingsStore.showLabels) { SettingsStore.setShowLabels(context, it) }
                ToggleRow("Tampilkan Recent", SettingsStore.showRecent) { SettingsStore.setShowRecent(context, it) }
                ToggleRow("Tampilkan Quick Settings", SettingsStore.showQuickSettings) { SettingsStore.setShowQuickSettings(context, it) }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Backup
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("Backup Tema", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Row {
                    Button(onClick = { exportText = SettingsStore.exportJson(); showExport = true }) { Text("Export JSON") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { showImport = true }) { Text("Import JSON") }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { SettingsStore.applyPreset(context, "Sakura Neo"); statusMsg = "Reset ke Sakura Neo" }) { Text("Reset Default") }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Logs
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("Log / Error", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text("Ambil log error aplikasi untuk debugging.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                var logText by remember { mutableStateOf("") }
                Row {
                    Button(onClick = { logText = LogStore.read(context) }) { Text("Lihat Log App") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { logText = LogStore.readLogcat() }) { Text("Logcat") }
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("hihu-log", logText.ifBlank { LogStore.read(context) }))
                    }) { Text("Copy") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = {
                        val text = logText.ifBlank { LogStore.read(context) }
                        val share = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                        context.startActivity(Intent.createChooser(share, "Bagikan log"))
                    }) { Text("Share") }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { LogStore.clear(context); logText = "(log dibersihkan)" }) { Text("Clear") }
                }
                if (logText.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                        Text(logText.takeLast(8000), modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AccentRow(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    // wrap into rows of 6
    val rows = options.chunked(6)
    Column {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { name ->
                    val color = SettingsStore.parseAccent(name)
                    val isSel = selected == name
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(44.dp)) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(if (isSel) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { onSelect(name) }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(name.take(6), style = MaterialTheme.typography.labelSmall, color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
