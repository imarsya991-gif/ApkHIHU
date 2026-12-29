package com.hihu.app.terminal

import android.content.Context
import android.os.Build
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

object TermuxBootstrap {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun prefixDir(context: Context): File = File(context.filesDir, "usr")
    fun homeDir(context: Context): File = File(context.filesDir, "home")
    fun tmpDir(context: Context): File = File(context.filesDir, "usr/tmp")

    fun isInstalled(context: Context): Boolean {
        val prefix = prefixDir(context)
        return File(prefix, "bin/bash").exists() || File(prefix, "bin/sh").exists()
    }

    fun bootstrapUrl(): String {
        val arch = archName()
        // Known bootstrap release (apt, android-7+)
        return "https://github.com/termux/termux-packages/releases/download/bootstrap-2026.12.27-r1%2Bapt.android-7/bootstrap-$arch.zip"
    }

    fun archName(): String {
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        return when {
            abis.any { it == "arm64-v8a" } -> "aarch64"
            abis.any { it == "armeabi-v7a" || it == "armeabi" } -> "arm"
            abis.any { it == "x86_64" } -> "x86_64"
            abis.any { it == "x86" } -> "i686"
            else -> "aarch64"
        }
    }

    fun install(context: Context, onProgress: (String) -> Unit) {
        val prefix = prefixDir(context)
        val staging = File(context.filesDir, "usr-staging")
        val home = homeDir(context)
        val tmp = tmpDir(context)

        if (staging.exists()) staging.deleteRecursively()
        staging.mkdirs()
        home.mkdirs()

        val zipFile = File(context.cacheDir, "bootstrap-${archName()}.zip")
        val url = bootstrapUrl()
        onProgress("Mengunduh bootstrap (${archName()})...\n$url")
        download(url, zipFile) { downloaded, total ->
            if (total > 0) {
                val pct = (downloaded * 100 / total).toInt()
                onProgress("Mengunduh bootstrap: $pct% (${downloaded / 1024 / 1024}MB / ${total / 1024 / 1024}MB)")
            } else {
                onProgress("Mengunduh bootstrap: ${downloaded / 1024 / 1024}MB")
            }
        }

        onProgress("Mengekstrak bootstrap...")
        val symlinks = mutableListOf<Pair<String, String>>() // linkPath -> target
        ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zis ->
            var entry = zis.nextEntry
            val buffer = ByteArray(8192)
            while (entry != null) {
                val name = entry.name
                if (name == "SYMLINKS.txt") {
                    val text = zis.readBytes().toString(Charsets.UTF_8)
                    text.lines().forEach { line ->
                        val trimmed = line.trim()
                        if (trimmed.isEmpty()) return@forEach
                        val parts = trimmed.split("←")
                        if (parts.size == 2) {
                            val target = parts[0]
                            val linkPath = parts[1]
                            symlinks.add(linkPath to target)
                        }
                    }
                } else if (entry.isDirectory) {
                    File(staging, name).mkdirs()
                } else {
                    val outFile = File(staging, name)
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { out ->
                        while (true) {
                            val n = zis.read(buffer)
                            if (n <= 0) break
                            out.write(buffer, 0, n)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        onProgress("Membuat symlink (${symlinks.size})...")
        for ((linkPath, target) in symlinks) {
            val linkFile = File(staging, linkPath)
            linkFile.parentFile?.mkdirs()
            try {
                if (linkFile.exists()) linkFile.delete()
                java.nio.file.Files.createSymbolicLink(linkFile.toPath(), File(target).toPath())
            } catch (_: Exception) {
                try {
                    val targetFile = File(linkFile.parentFile, target)
                    if (targetFile.exists() && targetFile.isFile) {
                        targetFile.copyTo(linkFile, overwrite = true)
                    }
                } catch (_: Exception) { }
            }
        }

        // Patch prefix: bootstrap is built for com.termux, we patch to our app id (same length)
        val oldPrefix = "/data/data/com.termux/files/usr"
        val newPrefix = prefix.absolutePath
        val oldHome = "/data/data/com.termux/files/home"
        val newHome = home.absolutePath
        val oldBase = "/data/data/com.termux/files"
        val newBase = File(context.filesDir, "").absolutePath.trimEnd('/')
        val oldPkg = "com.termux"
        val newPkg = context.packageName
        onProgress("Patching prefix ke ${context.packageName}...")
        if (oldPrefix.length == newPrefix.length && oldBase.length == newBase.length && oldPkg.length == newPkg.length) {
            // Patch most specific first
            patchPrefixRecursive(staging, oldPrefix.toByteArray(), newPrefix.toByteArray())
            patchPrefixRecursive(staging, oldHome.toByteArray(), newHome.toByteArray())
            patchPrefixRecursive(staging, oldBase.toByteArray(), newBase.toByteArray())
            patchPrefixRecursive(staging, oldPkg.toByteArray(), newPkg.toByteArray())
        } else {
            onProgress("Peringatan: panjang prefix tidak sama, patch mode teks saja")
            patchTextFilesOnly(staging, oldPrefix, newPrefix, oldHome, newHome)
        }

        onProgress("Mengatur permission...")
        chmodRecursive(staging)

        // Ensure tmp exists
        File(staging, "tmp").mkdirs()

        // Move into place
        if (prefix.exists()) prefix.deleteRecursively()
        if (!staging.renameTo(prefix)) {
            staging.copyRecursively(prefix, overwrite = true)
            staging.deleteRecursively()
        }
        tmp.mkdirs()
        home.mkdirs()
        File(prefix, "tmp").mkdirs()

        try { zipFile.delete() } catch (_: Exception) {}

        File(context.filesDir, ".bootstrap_installed").writeText("ok\nprefix=${prefix.absolutePath}\n")

        onProgress("Selesai. Bootstrap terpasang di ${prefix.absolutePath}")
    }

    private fun download(url: String, out: File, onProgress: (Long, Long) -> Unit) {
        val req = Request.Builder().url(url).header("User-Agent", "HihuApp/1.0").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Download gagal: HTTP ${resp.code}")
            val body = resp.body ?: error("Body kosong")
            val total = body.contentLength()
            val tmp = File(out.parentFile, out.name + ".tmp")
            FileOutputStream(tmp).use { fos ->
                val buf = ByteArray(8192)
                var readTotal = 0L
                var last = 0L
                body.byteStream().use { ins ->
                    while (true) {
                        val n = ins.read(buf)
                        if (n <= 0) break
                        fos.write(buf, 0, n)
                        readTotal += n
                        val now = System.currentTimeMillis()
                        if (now - last > 500) {
                            last = now
                            onProgress(readTotal, total)
                        }
                    }
                }
                onProgress(readTotal, total)
            }
            if (out.exists()) out.delete()
            tmp.renameTo(out)
        }
    }

    private fun chmodRecursive(dir: File) {
        dir.walkTopDown().forEach { f ->
            try {
                f.setReadable(true, false)
                f.setWritable(true, f.isDirectory) // dirs writable, files writable by owner
                if (f.isDirectory) {
                    f.setExecutable(true, false)
                    chmodOs(f, 0b111101101) // 0755
                } else {
                    val p = f.path
                    val head = try { f.inputStream().use { ins -> ByteArray(4).also { it.fill(0); ins.read(it) } } } catch (_: Exception) { ByteArray(0) }
                    val isElf = head.size >= 4 && head[0] == 0x7F.toByte() && head[1] == 'E'.code.toByte() && head[2] == 'L'.code.toByte() && head[3] == 'F'.code.toByte()
                    val isScript = head.size >= 2 && head[0] == '#'.code.toByte() && head[1] == '!'.code.toByte()
                    val shouldExec = p.contains("/bin/") || p.contains("/libexec") || p.endsWith(".so") ||
                        p.contains("/lib/") || isElf || isScript
                    if (shouldExec) {
                        f.setExecutable(true, false)
                        chmodOs(f, 0b111101101) // 0755
                    } else {
                        chmodOs(f, 0b110100100) // 0644
                    }
                }
            } catch (_: Exception) { }
        }
    }

    private fun chmodOs(file: File, mode: Int) {
        try {
            android.system.Os.chmod(file.absolutePath, mode)
        } catch (_: Throwable) {
            // fallback already done via java.io.File
        }
    }

    private fun patchPrefixRecursive(root: File, oldBytes: ByteArray, newBytes: ByteArray) {
        if (oldBytes.isEmpty() || oldBytes.size != newBytes.size) return
        root.walkTopDown().forEach { f ->
            if (!f.isFile) return@forEach
            try {
                val bytes = f.readBytes()
                val patched = replaceBytes(bytes, oldBytes, newBytes) ?: return@forEach
                f.writeBytes(patched)
            } catch (_: Exception) { }
        }
    }

    private fun replaceBytes(src: ByteArray, oldBytes: ByteArray, newBytes: ByteArray): ByteArray? {
        // quick scan
        var found = false
        outer@ for (i in 0..(src.size - oldBytes.size)) {
            for (j in oldBytes.indices) {
                if (src[i + j] != oldBytes[j]) continue@outer
            }
            found = true
            break
        }
        if (!found) return null
        val out = src.copyOf()
        var i = 0
        while (i <= out.size - oldBytes.size) {
            var match = true
            for (j in oldBytes.indices) {
                if (out[i + j] != oldBytes[j]) { match = false; break }
            }
            if (match) {
                System.arraycopy(newBytes, 0, out, i, newBytes.size)
                i += oldBytes.size
            } else {
                i++
            }
        }
        return out
    }

    private fun patchTextFilesOnly(root: File, oldPrefix: String, newPrefix: String, oldHome: String, newHome: String) {
        root.walkTopDown().forEach { f ->
            if (!f.isFile) return@forEach
            try {
                val bytes = f.readBytes()
                // Skip likely-binary large ELF files; patch small text-ish files
                val isElf = bytes.size >= 4 && bytes[0] == 0x7F.toByte() && bytes[1] == 'E'.code.toByte() && bytes[2] == 'L'.code.toByte() && bytes[3] == 'F'.code.toByte()
                if (isElf) return@forEach
                val text = bytes.toString(Charsets.UTF_8)
                if (!text.contains(oldPrefix) && !text.contains(oldHome)) return@forEach
                val patched = text.replace(oldPrefix, newPrefix).replace(oldHome, newHome)
                f.writeText(patched, Charsets.UTF_8)
            } catch (_: Exception) { }
        }
    }
}
