package com.hihu.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hihu.app.browser.BrowserScreen
import com.hihu.app.files.FileManagerScreen
import com.hihu.app.music.MusicScreen
import com.hihu.app.settings.SettingsScreen
import com.hihu.app.settings.SettingsStore
import com.hihu.app.terminal.TerminalScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HihuRoot() {
    val bg = SettingsStore.backgroundUri
    var setupDone by remember { mutableStateOf(SettingsStore.setupDone) }
    var currentScreen by rememberSaveable { mutableStateOf<String?>(null) }
    val recents = remember { mutableStateListOf<String>() }

    if (!setupDone) {
        SetupWizard(onDone = { setupDone = true })
        return
    }

    fun open(id: String) {
        currentScreen = id
        recents.remove(id)
        recents.add(0, id)
        if (recents.size > 8) recents.removeAt(recents.lastIndex)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!bg.isNullOrBlank()) {
            AsyncImage(
                model = bg,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (SettingsStore.bgBlur > 0f) Modifier.blur(SettingsStore.bgBlur.dp) else Modifier),
                contentScale = ContentScale.Crop
            )
            // Wallpaper dim scrim: 0 = bright, 1 = dark
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = SettingsStore.wallpaperDim.coerceIn(0f, 0.92f)))
            )
        }

        Scaffold(
            containerColor = if (bg.isNullOrBlank()) MaterialTheme.colorScheme.background else Color.Transparent,
            topBar = {
                if (currentScreen != null) {
                    TopAppBar(
                        title = {
                            Text(
                                when (currentScreen) {
                                    "browser" -> "Browser"
                                    "music" -> "Musik"
                                    "terminal" -> "Terminal"
                                    "files" -> "File Manager"
                                    "settings" -> "Preferensi"
                                    else -> "HIHU"
                                },
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { currentScreen = null }) {
                                Icon(Icons.Filled.ArrowBack, contentDescription = "Home", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (bg.isNullOrBlank()) MaterialTheme.colorScheme.background else Color.Transparent,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                AnimatedVisibility(
                    visible = currentScreen == null,
                    enter = fadeIn() + slideInHorizontally(animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)) { -it / 6 },
                    exit = fadeOut() + slideOutHorizontally(animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)) { -it / 6 }
                ) {
                    HomeScreen(recents = recents, onOpen = { open(it) })
                }

                KeepAliveScreen(visible = currentScreen == "browser") { BrowserScreen() }
                KeepAliveScreen(visible = currentScreen == "music") { MusicScreen() }
                KeepAliveScreen(visible = currentScreen == "terminal") { TerminalScreen() }
                KeepAliveScreen(visible = currentScreen == "files") { FileManagerScreen() }
                KeepAliveScreen(visible = currentScreen == "settings") { SettingsScreen() }
            }
        }
    }
}

@Composable
private fun KeepAliveScreen(visible: Boolean, content: @Composable () -> Unit) {
    // Keep composed to preserve state; when hidden shrink to 0 so it doesn't block touches.
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
        label = "screenAlpha"
    )
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0.96f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        label = "screenScale"
    )
    val slide by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 0f else 40f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "screenSlide"
    )
    if (!visible) {
        // hidden: take no space / no touch (keeps state composed)
        Box(modifier = Modifier.size(0.dp).graphicsLayer { this.alpha = 0f }) { content() }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                    translationY = slide
                }
        ) {
            content()
        }
    }
}
