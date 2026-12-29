package com.hihu.app.music

import android.content.Context
import android.os.Environment
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object DownloadHelper {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun download(context: Context, song: Song, onProgress: (String) -> Unit): File {
        val url = song.streamUrl ?: throw IllegalStateException("URL stream tidak tersedia")
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Hihu")
        dir.mkdirs()
        val safe = song.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80)
        val out = File(dir, "$safe.m4a")
        onProgress("Mengunduh ${song.title}...")
        val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body ?: error("Body kosong")
            FileOutputStream(out).use { fos ->
                body.byteStream().use { ins -> ins.copyTo(fos) }
            }
        }
        onProgress("Tersimpan: ${out.absolutePath}")
        return out
    }
}
