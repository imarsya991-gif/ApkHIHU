package com.hihu.app.music

import android.content.Context
import android.content.Intent
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object PlayerManager {
    private var _player: ExoPlayer? = null
    val player: ExoPlayer? get() = _player

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs

    private val _shuffle = MutableStateFlow(false)
    val shuffle: StateFlow<Boolean> = _shuffle

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        if (_player != null) return
        val p = ExoPlayer.Builder(context.applicationContext).build()
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { _isPlaying.value = isPlaying }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) _durationMs.value = p.duration.coerceAtLeast(0L)
                if (playbackState == Player.STATE_ENDED) _isPlaying.value = false
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val id = mediaItem?.mediaId ?: return
                _queue.value.find { it.id == id }?.let { _currentSong.value = it }
                _durationMs.value = p.duration.coerceAtLeast(0L)
            }
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { _shuffle.value = shuffleModeEnabled }
            override fun onRepeatModeChanged(repeatMode: Int) { _repeatMode.value = repeatMode }
        })
        _player = p
    }

    fun getPlayer(context: Context): ExoPlayer {
        if (_player == null) init(context)
        return _player!!
    }

    fun play(song: Song, streamUrl: String, queue: List<Song> = emptyList()) {
        val ctx = appContext ?: return
        val p = _player ?: return
        _currentSong.value = song.copy(streamUrl = streamUrl)
        if (queue.isNotEmpty()) _queue.value = queue
        val item = MediaItem.Builder()
            .setUri(streamUrl)
            .setMediaId(song.id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setArtworkUri(android.net.Uri.parse(song.thumbnail))
                    .build()
            ).build()
        p.setMediaItem(item)
        p.prepare()
        p.playWhenReady = true
        startService(ctx)
    }

    fun playResolvedQueue(songs: List<Song>, startIndex: Int, resolved: Map<String, String>) {
        val ctx = appContext ?: return
        val p = _player ?: return
        if (songs.isEmpty()) return
        _queue.value = songs
        val items = songs.mapNotNull { s ->
            val url = resolved[s.id] ?: return@mapNotNull null
            MediaItem.Builder()
                .setUri(url)
                .setMediaId(s.id)
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle(s.title).setArtist(s.artist)
                        .setArtworkUri(android.net.Uri.parse(s.thumbnail)).build()
                ).build()
        }
        if (items.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        p.setMediaItems(items, safeIndex, 0L)
        p.prepare()
        p.playWhenReady = true
        _currentSong.value = songs.getOrNull(safeIndex)
        startService(ctx)
    }

    private fun startService(ctx: Context) {
        try {
            val intent = Intent(ctx, PlaybackService::class.java)
            androidx.core.content.ContextCompat.startForegroundService(ctx, intent)
        } catch (_: Exception) {
            try { ctx.startService(Intent(ctx, PlaybackService::class.java)) } catch (_: Exception) {}
        }
    }

    fun toggle() { val p = _player ?: return; if (p.isPlaying) p.pause() else p.play() }
    fun seekTo(ms: Long) { _player?.seekTo(ms); _positionMs.value = ms }
    fun updateProgress() {
        val p = _player ?: return
        _positionMs.value = p.currentPosition.coerceAtLeast(0L)
        val d = p.duration
        if (d > 0) _durationMs.value = d
    }
    fun next() { _player?.seekToNextMediaItem() }
    fun prev() {
        val p = _player ?: return
        if (p.currentPosition > 3000) p.seekTo(0) else p.seekToPreviousMediaItem()
    }
    fun toggleShuffle() { val p = _player ?: return; p.shuffleModeEnabled = !p.shuffleModeEnabled }
    fun cycleRepeat() {
        val p = _player ?: return
        p.repeatMode = when (p.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }
    fun stop() {
        _player?.stop(); _isPlaying.value = false
        val ctx = appContext ?: return
        try { ctx.stopService(Intent(ctx, PlaybackService::class.java)) } catch (_: Exception) {}
    }
    fun release() { _player?.release(); _player = null }
}
