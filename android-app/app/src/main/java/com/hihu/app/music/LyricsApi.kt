package com.hihu.app.music

import com.google.gson.Gson
import com.google.gson.JsonArray
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object LyricsApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    fun fetch(title: String, artist: String): String? {
        // Try exact get first
        val byGet = getLyrics(title, artist)
        if (!byGet.isNullOrBlank()) return byGet
        // Fallback search
        return searchLyrics("$title $artist")
    }

    private fun getLyrics(title: String, artist: String): String? {
        val url = "https://lrclib.net/api/get?artist_name=" +
            URLEncoder.encode(artist, "UTF-8") +
            "&track_name=" + URLEncoder.encode(title, "UTF-8")
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "HihuApp/1.0 (https://github.com/example)")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val obj = gson.fromJson(body, com.google.gson.JsonObject::class.java)
            val plain = obj.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString
            val synced = obj.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString
            return (plain ?: synced)?.trim()?.takeIf { it.isNotBlank() }
        }
    }

    private fun searchLyrics(q: String): String? {
        val url = "https://lrclib.net/api/search?q=" + URLEncoder.encode(q, "UTF-8")
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "HihuApp/1.0 (https://github.com/example)")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val arr = gson.fromJson(body, JsonArray::class.java) ?: return null
            if (arr.size() == 0) return null
            val obj = arr[0].asJsonObject
            val plain = obj.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString
            val synced = obj.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString
            return (plain ?: synced)?.trim()?.takeIf { it.isNotBlank() }
        }
    }
}
