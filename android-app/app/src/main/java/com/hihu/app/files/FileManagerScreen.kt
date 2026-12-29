package com.hihu.app.files

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private data class ClipboardItem(val file: File, val cut: Boolean)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FileManagerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val root = remember { Environment.getExternalStorageDirectory().absolutePath }
    var currentPath by remember { mutableStateOf(root) }
    var files by remember { mutableStateOf(listOf<File>()) }
    var selected by remember { mutableStateOf<File?>(null) }
    var clipboard by remember { mutableStateOf<ClipboardItem?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showNewFolder by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf<File?>(null) }
    var nameInput by remember { mutableStateOf("") }

    fun refresh() {
        val dir = File(currentPath)
        files = dir.listFiles()
            ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            ?: emptyList()
    }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val read = androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val write = androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            read && write
        }
    }

    LaunchedEffect(currentPath) { refresh() }

    fun storageRoots(): List<Pair<String, String>> {
        val roots = mutableListOf<Pair<String, String>>()
        roots.add("Internal" to Environment.getExternalStorageDirectory().absolutePath)
        try {
            val sm = context.getSystemService(android.os.storage.StorageManager::class.java)
            val volumes = sm.storageVolumes
            for (v in volumes) {
                val dir = try {
                    val m = v.javaClass.getMethod("getDirectory")
                    m.invoke(v) as? java.io.File
                } catch (_: Exception) { null }
                val label = try { v.getDescription(context) } catch (_: Exception) { null } ?: "Storage"
                if (dir != null && dir.exists()) {
                    val p = dir.absolutePath
                    if (roots.none { it.second == p }) roots.add(label to p)
                }
            }
        } catch (_: Exception) {}
        // common OTG/USB mount points
        listOf("/storage", "/mnt/media_rw").forEach { base ->
            val f = File(base)
            f.listFiles()?.forEach { child ->
                if (child.exists() && child.canRead()) {
                    val p = child.absolutePath
                    if (roots.none { it.second == p } && p != "/storage/emulated" && p != "/storage/self") {
                        roots.add((child.name) to p)
                    }
                }
            }
        }
        return roots
    }

    fun openFile(file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val mime = mimeType(file.name)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Buka dengan"))
        } catch (e: Exception) {
            Toast.makeText(context, "Tidak bisa membuka: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun doCopyOrMove(targetDir: File) {
        val clip = clipboard ?: return
        scope.launch {
            busy = true
            error = null
            try {
                withContext(Dispatchers.IO) {
                    val dest = File(targetDir, clip.file.name)
                    if (clip.cut) {
                        if (!clip.file.renameTo(dest)) {
                            copyRecursive(clip.file, dest)
                            deleteRecursive(clip.file)
                        }
                    } else {
                        copyRecursive(clip.file, dest)
                    }
                }
                if (clipboard?.cut == true) clipboard = null
                refresh()
            } catch (e: Exception) {
                error = e.message
            } finally {
                busy = false
            }
        }
    }

    fun doDelete(file: File) {
        scope.launch {
            busy = true
            error = null
            try {
                withContext(Dispatchers.IO) { deleteRecursive(file) }
                selected = null
                refresh()
            } catch (e: Exception) {
                error = e.message
            } finally {
                busy = false
            }
        }
    }

    fun doZip(file: File) {
        scope.launch {
            busy = true
            error = null
            try {
                withContext(Dispatchers.IO) {
                    val out = File(file.parentFile, file.name + ".zip")
                    zipFile(file, out)
                }
                refresh()
                Toast.makeText(context, "ZIP selesai", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                error = e.message
            } finally { busy = false }
        }
    }

    fun doUnzip(file: File) {
        scope.launch {
            busy = true
            error = null
            try {
                withContext(Dispatchers.IO) {
                    val outDir = File(file.parentFile, file.nameWithoutExtension)
                    unzip(file, outDir)
                }
                refresh()
                Toast.makeText(context, "Ekstrak selesai", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                error = e.message
            } finally { busy = false }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 1.dp, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        val parent = File(currentPath).parentFile
                        if (parent != null && currentPath != root) currentPath = parent.absolutePath
                    }) { Icon(Icons.Filled.ArrowBack, contentDescription = "Up") }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentPath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { refresh() }) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh") }
                    IconButton(onClick = { nameInput = ""; showNewFolder = true }) { Icon(Icons.Filled.CreateNewFolder, contentDescription = "Folder baru") }
                }

                // Storage summary
                val stat = android.os.StatFs(Environment.getExternalStorageDirectory().absolutePath)
                val total = stat.blockCountLong * stat.blockSizeLong
                val free = stat.availableBlocksLong * stat.blockSizeLong
                val used = (total - free).coerceAtLeast(0L)
                val usedFrac = if (total > 0) used.toFloat() / total.toFloat() else 0f
                Text("Internal: ${formatSize(used)} / ${formatSize(total)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(progress = { usedFrac }, modifier = Modifier.fillMaxWidth().height(5.dp), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant)

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    storageRoots().forEach { (label, path) ->
                        AssistChip(
                            onClick = { currentPath = path },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                    AssistChip(onClick = { currentPath = "/storage" }, label = { Text("/storage") })
                }
                Spacer(Modifier.height(6.dp))
                if (!hasAllFilesAccess()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Izin akses file belum aktif", fontWeight = FontWeight.SemiBold)
                            Text("Untuk file manager seperti ZArchiver, aktifkan izin \"Akses semua file\".", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            Row {
                                Button(onClick = {
                                    try {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                                            intent.data = Uri.parse("package:${context.packageName}")
                                            context.startActivity(intent)
                                        } else {
                                            val a = context as? android.app.Activity
                                            a?.requestPermissions(
                                                arrayOf(
                                                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                                                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                                                ), 101
                                            )
                                        }
                                    } catch (_: Exception) {
                                        try {
                                            val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                            context.startActivity(intent)
                                        } catch (_: Exception) {}
                                    }
                                }) { Text("Izinkan akses semua file") }
                                Spacer(Modifier.width(8.dp))
                                TextButton(onClick = { refresh() }) { Text("Refresh") }
                            }
                        }
                    }
                }
                if (clipboard != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${if (clipboard!!.cut) "Pindah" else "Salin"}: ${clipboard!!.file.name}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { doCopyOrMove(File(currentPath)) }) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = "Paste")
                        }
                    }
                }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        if (files.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Folder kosong / tidak bisa diakses")
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(files, key = { it.absolutePath }) { file ->
                    val isSelected = selected?.absolutePath == file.absolutePath
                    ListItem(
                        leadingContent = {
                            val (icon, tint) = when {
                                file.isDirectory -> Icons.Filled.Folder to MaterialTheme.colorScheme.secondary
                                file.name.endsWith(".apk", true) -> Icons.Filled.InsertDriveFile to Color(0xFF10B981)
                                file.name.endsWith(".zip", true) || file.name.endsWith(".rar", true) || file.name.endsWith(".7z", true) || file.name.endsWith(".tar", true) -> Icons.Filled.Archive to Color(0xFFF59E0B)
                                file.name.endsWith(".mp3", true) || file.name.endsWith(".wav", true) || file.name.endsWith(".flac", true) || file.name.endsWith(".m4a", true) -> Icons.Filled.InsertDriveFile to MaterialTheme.colorScheme.primary
                                file.name.endsWith(".mp4", true) || file.name.endsWith(".mkv", true) || file.name.endsWith(".webm", true) -> Icons.Filled.InsertDriveFile to Color(0xFFA855F7)
                                else -> Icons.Filled.InsertDriveFile to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Icon(icon, contentDescription = null, tint = tint)
                        },
                        headlineContent = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = {
                            val info = buildString {
                                if (file.isFile) append(formatSize(file.length())).append(" • ")
                                append(SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(file.lastModified())))
                            }
                            Text(info, style = MaterialTheme.typography.bodySmall)
                        },
                        tonalElevation = if (isSelected) 4.dp else 0.dp,
                        modifier = Modifier.combinedClickable(
                            onClick = {
                                if (file.isDirectory) currentPath = file.absolutePath
                                else openFile(file)
                            },
                            onLongClick = { selected = if (isSelected) null else file }
                        )
                    )
                    if (isSelected) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(onClick = { clipboard = ClipboardItem(file, false); selected = null }, label = { Text("Salin") }, leadingIcon = { Icon(Icons.Filled.ContentCopy, null) })
                            AssistChip(onClick = { clipboard = ClipboardItem(file, true); selected = null }, label = { Text("Potong") }, leadingIcon = { Icon(Icons.Filled.DriveFileMove, null) })
                            AssistChip(onClick = { nameInput = file.name; showRename = file }, label = { Text("Rename") }, leadingIcon = { Icon(Icons.Filled.Edit, null) })
                            AssistChip(onClick = { doDelete(file) }, label = { Text("Hapus") }, leadingIcon = { Icon(Icons.Filled.Delete, null) })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(onClick = { doZip(file) }, label = { Text("ZIP") }, leadingIcon = { Icon(Icons.Filled.Archive, null) })
                            if (file.isFile && file.name.endsWith(".zip", true)) {
                                AssistChip(onClick = { doUnzip(file) }, label = { Text("Extract") }, leadingIcon = { Icon(Icons.Filled.Unarchive, null) })
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    if (showNewFolder) {
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text("Folder baru") },
            text = { OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, singleLine = true, label = { Text("Nama folder") }) },
            confirmButton = {
                TextButton(onClick = {
                    val name = nameInput.trim()
                    if (name.isNotEmpty()) {
                        File(currentPath, name).mkdirs()
                        refresh()
                    }
                    showNewFolder = false
                }) { Text("Buat") }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Batal") } }
        )
    }

    val renameTarget = showRename
    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { showRename = null },
            title = { Text("Rename") },
            text = { OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, singleLine = true, label = { Text("Nama baru") }) },
            confirmButton = {
                TextButton(onClick = {
                    val name = nameInput.trim()
                    if (name.isNotEmpty()) renameTarget.renameTo(File(renameTarget.parentFile, name))
                    showRename = null
                    refresh()
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showRename = null }) { Text("Batal") } }
        )
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    val gb = mb / 1024.0
    return "%.2f GB".format(gb)
}

private fun mimeType(name: String): String = when {
    name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) -> "image/jpeg"
    name.endsWith(".png", true) -> "image/png"
    name.endsWith(".gif", true) -> "image/gif"
    name.endsWith(".mp4", true) -> "video/mp4"
    name.endsWith(".mp3", true) -> "audio/mpeg"
    name.endsWith(".wav", true) -> "audio/wav"
    name.endsWith(".pdf", true) -> "application/pdf"
    name.endsWith(".txt", true) || name.endsWith(".log", true) -> "text/plain"
    name.endsWith(".zip", true) -> "application/zip"
    name.endsWith(".apk", true) -> "application/vnd.android.package-archive"
    else -> "*/*"
}

private fun copyRecursive(src: File, dst: File) {
    if (src.isDirectory) {
        dst.mkdirs()
        src.listFiles()?.forEach { child -> copyRecursive(child, File(dst, child.name)) }
    } else {
        dst.parentFile?.mkdirs()
        FileInputStream(src).use { input ->
            FileOutputStream(dst).use { output -> input.copyTo(output) }
        }
    }
}

private fun deleteRecursive(file: File) {
    if (file.isDirectory) file.listFiles()?.forEach { deleteRecursive(it) }
    file.delete()
}

private fun zipFile(src: File, outZip: File) {
    ZipOutputStream(FileOutputStream(outZip)).use { zos ->
        fun add(file: File, base: String) {
            val entryName = if (base.isEmpty()) file.name else "$base/${file.name}"
            if (file.isDirectory) {
                val children = file.listFiles() ?: emptyArray()
                if (children.isEmpty()) {
                    zos.putNextEntry(ZipEntry("$entryName/"))
                    zos.closeEntry()
                } else {
                    children.forEach { add(it, entryName) }
                }
            } else {
                zos.putNextEntry(ZipEntry(entryName))
                FileInputStream(file).use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        add(src, "")
    }
}

private fun unzip(zipFile: File, outDir: File) {
    outDir.mkdirs()
    ZipInputStream(FileInputStream(zipFile)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            val outFile = File(outDir, entry.name)
            val canonicalOut = outDir.canonicalPath + File.separator
            if (!outFile.canonicalPath.startsWith(canonicalOut)) {
                throw SecurityException("Zip entry di luar target: ${entry.name}")
            }
            if (entry.isDirectory) {
                outFile.mkdirs()
            } else {
                outFile.parentFile?.mkdirs()
                FileOutputStream(outFile).use { zis.copyTo(it) }
            }
            zis.closeEntry()
            entry = zis.nextEntry
        }
    }
}
