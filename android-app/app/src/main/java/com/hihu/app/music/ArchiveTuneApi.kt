package com.hihu.app.music

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import java.util.concurrent.TimeUnit

/**
 * Music API client (mengikuti pendekatan BitChord: NewPipeExtractor/YouTube).
 * Search + resolve stream lewat NewPipeExtractor (YouTube).
 */
object ArchiveTuneApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var initialized = false

    private fun ensureInit() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            NewPipe.init(OkHttpDownloader(client))
            initialized = true
        }
    }

    fun search(query: String): List<Song> {
        ensureInit()
        val yt = ServiceList.YouTube
        val extractor = yt.getSearchExtractor(query)
        extractor.fetchPage()
        val items = extractor.initialPage.items
        val out = mutableListOf<Song>()
        for (item in items) {
            if (item is StreamInfoItem) {
                val videoId = extractVideoId(item.url) ?: continue
                val title = item.name ?: "Unknown"
                val artist = item.uploaderName ?: "Unknown Artist"
                val thumb = item.thumbnails?.lastOrNull()?.url
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                val duration = formatDuration(item.duration)
                out.add(
                    Song(
                        id = videoId,
                        title = title,
                        artist = artist,
                        thumbnail = thumb,
                        duration = duration
                    )
                )
            }
        }
        return out.distinctBy { it.id }
    }

    fun loadPlaylist(urlOrId: String): Pair<String, List<Song>> {
        ensureInit()
        val input = urlOrId.trim()
        val url = when {
            input.startsWith("http://") || input.startsWith("https://") -> input
            input.startsWith("PL") || input.startsWith("VL") || input.startsWith("OL") || input.startsWith("RD") || input.startsWith("UU") || input.startsWith("LL") -> "https://www.youtube.com/playlist?list=$input"
            else -> "https://www.youtube.com/playlist?list=$input"
        }
        val info = PlaylistInfo.getInfo(ServiceList.YouTube, url)
        val name = info.name ?: "Playlist"
        val out = mutableListOf<Song>()
        for (item in info.relatedItems.orEmpty()) {
            if (item is StreamInfoItem) {
                val videoId = extractVideoId(item.url) ?: continue
                val title = item.name ?: "Unknown"
                val artist = item.uploaderName ?: "Unknown Artist"
                val thumb = item.thumbnails?.lastOrNull()?.url ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                val duration = formatDuration(item.duration)
                out.add(Song(id = videoId, title = title, artist = artist, thumbnail = thumb, duration = duration))
            }
        }
        return name to out.distinctBy { it.id }
    }

    fun getStreamUrl(videoId: String): String? {
        ensureInit()
        val url = "https://www.youtube.com/watch?v=$videoId"
        val info = StreamInfo.getInfo(ServiceList.YouTube, url)

        // Prefer best audio-only stream
        val audio = info.audioStreams.orEmpty()
            .sortedByDescending { it.averageBitrate }

        val bestAudio = audio.firstOrNull { !it.content.isNullOrBlank() }
        if (bestAudio != null) return bestAudio.content

        // Fallback: any stream with content
        val any = (info.audioStreams.orEmpty() + info.videoOnlyStreams.orEmpty() + info.videoStreams.orEmpty())
            .firstOrNull { !it.content.isNullOrBlank() }
        return any?.content
    }

    private fun extractVideoId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        // common forms: https://www.youtube.com/watch?v=ID, /watch?v=ID
        val m = Regex("[?&]v=([a-zA-Z0-9_-]{11})").find(url)
        if (m != null) return m.groupValues[1]
        val m2 = Regex("youtu\\.be/([a-zA-Z0-9_-]{11})").find(url)
        if (m2 != null) return m2.groupValues[1]
        // sometimes url is just the id-ish path
        val last = url.substringAfterLast("/").substringBefore("?")
        if (Regex("^[a-zA-Z0-9_-]{11}$").matches(last)) return last
        return null
    }

    private fun formatDuration(seconds: Long): String {
        if (seconds <= 0) return ""
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}

private class OkHttpDownloader(private val client: OkHttpClient) : Downloader() {
    override fun execute(request: Request): Response {
        val url = request.url()
        val method = request.httpMethod()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val reqBuilder = okhttp3.Request.Builder().url(url)
        // headers
        for ((name, values) in headers) {
            for (value in values) {
                reqBuilder.addHeader(name, value)
            }
        }

        // Attach WebView cookies (helps for user-specific playlist pages when logged in)
        try {
            val cookie = android.webkit.CookieManager.getInstance().getCookie(url)
            if (!cookie.isNullOrBlank()) reqBuilder.addHeader("Cookie", cookie)
        } catch (_: Exception) {}

        val body = if (dataToSend != null) {
            val mediaType = "application/octet-stream".toMediaType()
            dataToSend.toRequestBody(mediaType)
        } else null

        when (method) {
            "GET", "HEAD" -> reqBuilder.method(method, null)
            "POST" -> reqBuilder.post(body ?: ByteArray(0).toRequestBody(null))
            else -> reqBuilder.method(method, body)
        }

        client.newCall(reqBuilder.build()).execute().use { resp ->
            val respBody = resp.body?.string() ?: ""
            val respHeaders = resp.headers.toMultimap()
            val latestUrl = resp.request.url.toString()
            return Response(
                resp.code,
                resp.message,
                respHeaders,
                respBody,
                latestUrl
            )
        }
    }
}
