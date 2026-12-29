package com.hihu.app.settings

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LogStore {
    private fun file(context: Context): File = File(context.filesDir, "hihu-error.log")

    fun install(context: Context) {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                append(context, "UNCAUGHT", e.stackTraceToString())
            } catch (_: Exception) {}
            prev?.uncaughtException(t, e)
        }
    }

    fun append(context: Context, tag: String, message: String) {
        try {
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            file(context).appendText("[$ts][$tag]\n$message\n\n")
        } catch (_: Exception) {}
    }

    fun read(context: Context): String {
        return try {
            val f = file(context)
            if (!f.exists()) "(belum ada log)" else f.readText().ifBlank { "(belum ada log)" }
        } catch (e: Exception) {
            "Gagal baca log: ${e.message}"
        }
    }

    fun clear(context: Context) {
        try { file(context).delete() } catch (_: Exception) {}
    }

    fun readLogcat(): String {
        return try {
            val proc = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-v", "time", "*:W"))
            val out = proc.inputStream.bufferedReader().readText()
            proc.destroy()
            out.takeLast(12000).ifBlank { "(logcat kosong / tidak tersedia)" }
        } catch (e: Exception) {
            "Gagal ambil logcat: ${e.message}"
        }
    }
}
