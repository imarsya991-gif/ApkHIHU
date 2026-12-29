package com.hihu.app.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MusicUiState(
    val query: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val results: List<Song> = emptyList(),
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val resolvingId: String? = null,
    val status: String = "Cari lagu (YT Music / NewPipe)",
    val lyrics: String = "",
    val lyricsLoading: Boolean = false,
    val showNowPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = 0,
    val favorites: Set<String> = emptySet()
)

class MusicViewModel : ViewModel() {
    private val _ui = MutableStateFlow(MusicUiState())
    val ui: StateFlow<MusicUiState> = _ui
    private var lyricsJob: Job? = null

    private var endedHandledForId: String? = null

    init {
        viewModelScope.launch { PlayerManager.currentSong.collect { song -> _ui.value = _ui.value.copy(currentSong = song); endedHandledForId = null } }
        viewModelScope.launch { PlayerManager.isPlaying.collect { playing -> _ui.value = _ui.value.copy(isPlaying = playing) } }
        viewModelScope.launch { PlayerManager.shuffle.collect { s -> _ui.value = _ui.value.copy(shuffle = s) } }
        viewModelScope.launch { PlayerManager.repeatMode.collect { m -> _ui.value = _ui.value.copy(repeatMode = m) } }
        viewModelScope.launch {
            while (true) {
                PlayerManager.updateProgress()
                val pos = PlayerManager.positionMs.value
                val dur = PlayerManager.durationMs.value
                val cur = _ui.value.currentSong
                _ui.value = _ui.value.copy(positionMs = pos, durationMs = dur)
                // auto-next when ended
                if (cur != null && dur > 0 && pos >= dur - 800 && !PlayerManager.isPlaying.value && endedHandledForId != cur.id) {
                    endedHandledForId = cur.id
                    when (PlayerManager.repeatMode.value) {
                        1 -> play(cur) // repeat one
                        else -> playNext(auto = true)
                    }
                }
                delay(500)
            }
        }
    }

    fun onQueryChange(v: String) { _ui.value = _ui.value.copy(query = v) }

    fun search() {
        val q = _ui.value.query.trim()
        if (q.isEmpty()) return
        // if looks like playlist link/id, load as playlist
        if (q.contains("list=") || q.startsWith("PL") || q.startsWith("VL") || q.startsWith("OL") || q.startsWith("RD") || q.startsWith("UU") || q.startsWith("LL")) {
            loadPlaylist(q)
            return
        }
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, error = null, status = "Mencari \"$q\"...")
            try {
                val results = withContext(Dispatchers.IO) { ArchiveTuneApi.search(q) }
                _ui.value = _ui.value.copy(
                    loading = false,
                    results = results,
                    status = if (results.isEmpty()) "Tidak ada hasil" else "${results.size} lagu ditemukan"
                )
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(
                    loading = false,
                    error = e.message ?: "Gagal mencari",
                    status = "Gagal mencari"
                )
            }
        }
    }

    fun loadPlaylist(input: String) {
        val q = input.trim()
        if (q.isEmpty()) return
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, error = null, status = "Memuat playlist...")
            try {
                val (name, results) = withContext(Dispatchers.IO) { ArchiveTuneApi.loadPlaylist(q) }
                _ui.value = _ui.value.copy(
                    loading = false,
                    results = results,
                    status = if (results.isEmpty()) "Playlist kosong: $name" else "Playlist: $name (${results.size} lagu)"
                )
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(
                    loading = false,
                    error = e.message ?: "Gagal memuat playlist",
                    status = "Gagal memuat playlist"
                )
            }
        }
    }

    fun play(song: Song) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(resolvingId = song.id, error = null, status = "Menyiapkan ${song.title}...")
            try {
                val url = withContext(Dispatchers.IO) { ArchiveTuneApi.getStreamUrl(song.id) }
                if (url.isNullOrBlank()) {
                    _ui.value = _ui.value.copy(
                        resolvingId = null,
                        error = "Tidak bisa mendapatkan stream URL untuk lagu ini",
                        status = "Gagal memutar"
                    )
                    return@launch
                }
                PlayerManager.play(song, url, _ui.value.results)
                _ui.value = _ui.value.copy(resolvingId = null, status = "Memutar: ${song.title}")
                loadLyrics(song)
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(
                    resolvingId = null,
                    error = e.message ?: "Gagal memutar",
                    status = "Gagal memutar"
                )
            }
        }
    }

    fun playNext(auto: Boolean = false) {
        val q = _ui.value.results
        val cur = _ui.value.currentSong ?: return
        if (q.isEmpty()) return
        val idx = q.indexOfFirst { it.id == cur.id }
        val nextIndex = when {
            _ui.value.shuffle -> (q.indices - idx).randomOrNull() ?: ((idx + 1) % q.size)
            idx >= 0 && idx + 1 < q.size -> idx + 1
            _ui.value.repeatMode == 2 /* ALL */ || auto -> 0
            else -> return
        }
        if (nextIndex in q.indices) play(q[nextIndex])
    }

    fun playPrev() {
        val pos = PlayerManager.positionMs.value
        if (pos > 3000) {
            PlayerManager.seekTo(0)
            return
        }
        val q = _ui.value.results
        val cur = _ui.value.currentSong ?: return
        val idx = q.indexOfFirst { it.id == cur.id }
        if (idx > 0) play(q[idx - 1]) else PlayerManager.seekTo(0)
    }

    fun togglePlayPause() { PlayerManager.toggle() }
    fun seekTo(ms: Long) { PlayerManager.seekTo(ms) }
    fun openNowPlaying() { _ui.value = _ui.value.copy(showNowPlaying = true) }
    fun closeNowPlaying() { _ui.value = _ui.value.copy(showNowPlaying = false) }
    fun toggleShuffle() { PlayerManager.toggleShuffle() }
    fun cycleRepeat() { PlayerManager.cycleRepeat() }
    fun toggleFavorite(song: Song) {
        val fav = _ui.value.favorites.toMutableSet()
        if (fav.contains(song.id)) fav.remove(song.id) else fav.add(song.id)
        _ui.value = _ui.value.copy(favorites = fav)
    }

    private fun loadLyrics(song: Song) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            _ui.value = _ui.value.copy(lyrics = "", lyricsLoading = true)
            try {
                val lyrics = withContext(Dispatchers.IO) { LyricsApi.fetch(song.title, song.artist) }
                _ui.value = _ui.value.copy(
                    lyrics = lyrics ?: "Lirik tidak ditemukan.",
                    lyricsLoading = false
                )
            } catch (_: Exception) {
                _ui.value = _ui.value.copy(lyrics = "Lirik tidak ditemukan.", lyricsLoading = false)
            }
        }
    }
}
