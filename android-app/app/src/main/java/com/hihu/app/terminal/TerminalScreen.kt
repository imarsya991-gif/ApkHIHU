package com.hihu.app.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class TermLine(val text: String, val isCommand: Boolean = false, val isError: Boolean = false)

@Composable
fun TerminalScreen() {
    val lines = remember {
        mutableStateListOf(
            TermLine("Hihu Terminal", false),
            TermLine("Terminal biasa (sh). Bisa pakai: su, su -c <perintah>", false),
            TermLine("Contoh: ls, pwd, id, su -c id", false)
        )
    }
    var input by remember { mutableStateOf("") }
    var workingDir by remember { mutableStateOf("/sdcard") }
    var running by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    fun append(line: TermLine) { lines.add(line) }

    fun runCommand(cmd: String) {
        val command = cmd.trim()
        if (command.isEmpty() || running) return
        if (command == "clear") { lines.clear(); input = ""; return }
        if (command.startsWith("cd ")) {
            val target = command.removePrefix("cd ").trim()
            val newDir = when {
                target.startsWith("/") -> File(target)
                target == "~" -> File("/sdcard")
                else -> File(workingDir, target)
            }
            append(TermLine("$ $command", isCommand = true))
            if (newDir.exists() && newDir.isDirectory) {
                workingDir = newDir.canonicalPath
                append(TermLine(workingDir))
            } else {
                append(TermLine("cd: tidak ada direktori: $target", isError = true))
            }
            input = ""
            return
        }

        append(TermLine("$ $command", isCommand = true))
        input = ""
        running = true
        scope.launch {
            val output = withContext(Dispatchers.IO) { execShell(command, workingDir) }
            output.forEach { append(it) }
            running = false
            if (lines.isNotEmpty()) listState.animateScrollToItem((lines.size - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(workingDir, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(8.dp))

        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = Color(0xFF06080F).copy(alpha = 0.96f),
            tonalElevation = 1.dp
        ) {
            SelectionContainer(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(lines) { line ->
                        Text(
                            text = line.text,
                            color = when {
                                line.isError -> com.hihu.app.ui.theme.ErrorNeon
                                line.isCommand -> com.hihu.app.ui.theme.SpiritCyan
                                else -> Color(0xFFE5E7EB)
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        )
                    }
                    if (running) {
                        item { Text("...", color = Color(0xFFFBBF24), fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
                    }
                }
            }
        }

        LaunchedEffect(lines.size, running) {
            if (lines.isNotEmpty()) listState.scrollToItem((lines.size - 1).coerceAtLeast(0))
        }

        Spacer(Modifier.height(8.dp))

        // Quick keys bar
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val keys = listOf("TAB","CTRL","ESC","↑","↓","ls -la","pwd","clear","su")
            keys.forEach { key ->
                AssistChip(
                    onClick = {
                        when (key) {
                            "TAB" -> input += "  "
                            "CTRL" -> { /* no-op in non-PTY shell */ }
                            "ESC" -> { /* no-op */ }
                            "↑" -> { /* no history */ }
                            "↓" -> { /* no history */ }
                            "ls -la", "pwd", "clear", "su" -> runCommand(key)
                            else -> input = key
                        }
                    },
                    label = { Text(key, fontFamily = FontFamily.Monospace) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Ketik perintah...") },
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { runCommand(input) })
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = { runCommand(input) },
                enabled = !running,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Send, contentDescription = "Run")
            }
        }
    }
}

private fun execShell(command: String, workDir: String): List<TermLine> {
    return try {
        val pb = ProcessBuilder(listOf("sh", "-c", command))
            .directory(File(workDir).takeIf { it.exists() && it.isDirectory } ?: File("/"))
            .redirectErrorStream(false)
        val env = pb.environment()
        env["PATH"] = listOf("/system/bin", "/system/xbin", "/vendor/bin", "/sbin", env["PATH"] ?: "")
            .filter { it.isNotBlank() }.joinToString(":")
        env["HOME"] = env["HOME"] ?: "/sdcard"
        env["TMPDIR"] = env["TMPDIR"] ?: "/data/local/tmp"

        val process = pb.start()
        val stdout = BufferedReader(InputStreamReader(process.inputStream)).readText()
        val stderr = BufferedReader(InputStreamReader(process.errorStream)).readText()
        val finished = process.waitFor(60, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            return listOf(TermLine("Proses dihentikan (timeout 60s)", isError = true))
        }
        val out = mutableListOf<TermLine>()
        stdout.lines().filter { it.isNotEmpty() }.forEach { out.add(TermLine(it)) }
        stderr.lines().filter { it.isNotEmpty() }.forEach { out.add(TermLine(it, isError = true)) }
        if (out.isEmpty()) out.add(TermLine("(exit ${process.exitValue()})"))
        out
    } catch (e: Exception) {
        listOf(TermLine("Error: ${e.message}", isError = true))
    }
}
