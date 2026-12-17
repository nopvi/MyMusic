package com.nopvi.mymusic.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.nopvi.mymusic.data.FreeMusicMetadata
import com.nopvi.mymusic.data.MusicLibraryStore
import com.nopvi.mymusic.data.MusicPlaylist
import com.nopvi.mymusic.data.MusicTrack
import com.nopvi.mymusic.data.TrackLyrics
import com.nopvi.mymusic.playback.EqualizerController
import com.nopvi.mymusic.playback.MusicPlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MusicTab { HOME, PLAYLISTS, LIBRARY, SEARCH }

data class MusicUiState(
    val tab: MusicTab = MusicTab.HOME,
    val localTracks: List<MusicTrack> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val favoriteTracks: List<MusicTrack> = emptyList(),
    val playlists: List<MusicPlaylist> = emptyList(),
    val selectedPlaylistId: String? = null,
    val searchQuery: String = "",
    val nowPlaying: MusicTrack? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playerExpanded: Boolean = false,
    val lyricsVisible: Boolean = false,
    val lyricsLoading: Boolean = false,
    val lyrics: TrackLyrics? = null,
    val showCreatePlaylistDialog: Boolean = false,
    val playlistPickerTrackId: String? = null,
    val trackToRemoveId: String? = null,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val equalizerVisible: Boolean = false,
    val equalizerEnabled: Boolean = false,
    val equalizerAvailable: Boolean = false,
    val equalizerFrequencies: List<Int> = emptyList(),
    val equalizerLevels: List<Int> = emptyList(),
    val equalizerMinimum: Int = -1_500,
    val equalizerMaximum: Int = 1_500,
    val message: String? = null,
)

private data class LibrarySnapshot(
    val localTracks: List<MusicTrack>,
    val favoriteIds: Set<String>,
    val favoriteTracks: List<MusicTrack>,
    val playlists: List<MusicPlaylist>,
    val equalizerEnabled: Boolean,
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val store = MusicLibraryStore(application)
    private val metadata = FreeMusicMetadata()
    private val equalizer = EqualizerController()
    private val mutableUiState = MutableStateFlow(MusicUiState())
    val uiState = mutableUiState.asStateFlow()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var currentAudioSessionId = 0
    private val lyricCache = mutableMapOf<String, TrackLyrics?>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            mutableUiState.update { it.copy(isPlaying = isPlaying, isBuffering = false) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = controller ?: return
            mutableUiState.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = player.duration.takeIf { duration -> duration > 0 } ?: it.nowPlaying?.durationMs ?: 0L,
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val player = controller ?: return
            val track = allKnownTracks().firstOrNull { it.id == mediaItem?.mediaId }
            mutableUiState.update {
                it.copy(
                    nowPlaying = track ?: it.nowPlaying,
                    positionMs = 0L,
                    durationMs = player.duration.takeIf { duration -> duration > 0 } ?: track?.durationMs ?: 0L,
                    isBuffering = player.playbackState == Player.STATE_BUFFERING,
                    lyrics = null,
                    lyricsVisible = false,
                )
            }
            track?.let { current ->
                loadLyrics(current)
                if (current.artworkUrl.isNullOrBlank()) loadArtwork(current)
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            mutableUiState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            mutableUiState.update { it.copy(repeatMode = repeatMode) }
        }

        override fun onPlayerError(error: PlaybackException) {
            mutableUiState.update { it.copy(isPlaying = false, isBuffering = false, message = "player_error") }
        }
    }

    init {
        viewModelScope.launch {
            combine(
                store.localTracks,
                store.favoriteIds,
                store.favoriteTracks,
                store.playlists,
                store.equalizerEnabled,
            ) { tracks, favorites, favoriteTracks, playlists, eqEnabled ->
                LibrarySnapshot(tracks, favorites, favoriteTracks, playlists, eqEnabled)
            }.collect { snapshot ->
                mutableUiState.update {
                    it.copy(
                        localTracks = snapshot.localTracks,
                        favoriteIds = snapshot.favoriteIds,
                        favoriteTracks = snapshot.favoriteTracks,
                        playlists = snapshot.playlists,
                        equalizerEnabled = snapshot.equalizerEnabled,
                    )
                }
                equalizer.setEnabled(snapshot.equalizerEnabled)
            }
        }
        viewModelScope.launch {
            MusicPlaybackService.audioSessionIds.collect { audioSessionId ->
                currentAudioSessionId = audioSessionId
                if (audioSessionId > 0) attachEqualizer(audioSessionId)
            }
        }
        connectPlaybackService()
        viewModelScope.launch {
            while (true) {
                val player = controller
                if (player != null) {
                    mutableUiState.update { state ->
                        state.copy(
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = player.duration.takeIf { duration -> duration > 0L }
                                ?: state.nowPlaying?.durationMs ?: 0L,
                        )
                    }
                }
                delay(if (mutableUiState.value.isPlaying) 400L else 1_000L)
            }
        }
    }

    fun selectTab(tab: MusicTab) {
        mutableUiState.update { it.copy(tab = tab, selectedPlaylistId = null, message = null) }
    }

    fun updateSearchQuery(query: String) {
        mutableUiState.update { it.copy(searchQuery = query) }
    }

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val imported = runCatching { store.addLocalFiles(uris) }.getOrDefault(emptyList())
            mutableUiState.update {
                it.copy(message = if (imported.isEmpty()) "import_error" else "files_added:${imported.size}")
            }
        }
    }

    fun toggleFavorite(track: MusicTrack) {
        viewModelScope.launch {
            val added = store.toggleFavorite(track)
            mutableUiState.update { it.copy(message = if (added) "favorite_added" else "favorite_removed") }
        }
    }

    fun play(track: MusicTrack, queue: List<MusicTrack> = listOf(track)) {
        val player = controller
        if (player == null) {
            mutableUiState.update { it.copy(message = "player_error") }
            return
        }
        val playableQueue = queue.filter { it.playbackUri.isNotBlank() }
        if (playableQueue.isEmpty()) {
            mutableUiState.update { it.copy(message = "player_error") }
            return
        }
        val selectedIndex = playableQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        mutableUiState.update {
            it.copy(
                nowPlaying = track,
                playerExpanded = true,
                lyricsVisible = false,
                lyrics = null,
                isBuffering = true,
                positionMs = 0L,
                durationMs = track.durationMs,
            )
        }
        runCatching {
            player.setMediaItems(playableQueue.map(::toMediaItem), selectedIndex, 0L)
            player.prepare()
            player.play()
        }.onFailure {
            mutableUiState.update { state -> state.copy(isBuffering = false, message = "player_error") }
        }
    }

    fun togglePlayback() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun skipNext() {
        controller?.let { player -> if (player.hasNextMediaItem()) player.seekToNextMediaItem() }
    }

    fun skipPrevious() {
        controller?.let { player ->
            if (player.currentPosition > 3_000L) player.seekTo(0L)
            else if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        mutableUiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun expandPlayer(expanded: Boolean) {
        mutableUiState.update { it.copy(playerExpanded = expanded, lyricsVisible = false) }
    }

    fun showLyrics() {
        val track = mutableUiState.value.nowPlaying ?: return
        mutableUiState.update { it.copy(lyricsVisible = true) }
        loadLyrics(track)
    }

    fun hideLyrics() {
        mutableUiState.update { it.copy(lyricsVisible = false) }
    }

    fun openCreatePlaylistDialog() {
        mutableUiState.update { it.copy(showCreatePlaylistDialog = true) }
    }

    fun closeCreatePlaylistDialog() {
        mutableUiState.update { it.copy(showCreatePlaylistDialog = false) }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            val playlist = store.createPlaylist(name)
            mutableUiState.update {
                if (playlist == null) it.copy(message = "playlist_name_required")
                else it.copy(showCreatePlaylistDialog = false, selectedPlaylistId = playlist.id, message = "playlist_created")
            }
        }
    }

    fun selectPlaylist(playlistId: String?) {
        mutableUiState.update { it.copy(selectedPlaylistId = playlistId) }
    }

    fun openPlaylistPicker(track: MusicTrack) {
        mutableUiState.update { it.copy(playlistPickerTrackId = track.id) }
    }

    fun closePlaylistPicker() {
        mutableUiState.update { it.copy(playlistPickerTrackId = null) }
    }

    fun addTrackToPlaylist(playlistId: String) {
        val trackId = mutableUiState.value.playlistPickerTrackId ?: return
        viewModelScope.launch {
            val added = store.addTrackToPlaylist(playlistId, trackId)
            mutableUiState.update {
                it.copy(
                    playlistPickerTrackId = null,
                    message = if (added) "playlist_track_added" else "playlist_track_exists",
                )
            }
        }
    }

    fun requestRemoveTrack(trackId: String) {
        mutableUiState.update { it.copy(trackToRemoveId = trackId) }
    }

    fun cancelRemoveTrack() {
        mutableUiState.update { it.copy(trackToRemoveId = null) }
    }

    fun confirmRemoveTrack() {
        val trackId = mutableUiState.value.trackToRemoveId ?: return
        viewModelScope.launch {
            store.removeLocalTrack(trackId)
            mutableUiState.update { it.copy(trackToRemoveId = null, message = "track_removed") }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch { store.removeTrackFromPlaylist(playlistId, trackId) }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            store.deletePlaylist(playlistId)
            mutableUiState.update { it.copy(selectedPlaylistId = null, message = "playlist_deleted") }
        }
    }

    private fun loadLyrics(track: MusicTrack) {
        if (lyricCache.containsKey(track.id)) {
            mutableUiState.update { it.copy(lyrics = lyricCache[track.id], lyricsLoading = false) }
            return
        }
        mutableUiState.update { it.copy(lyricsLoading = true) }
        viewModelScope.launch {
            val cached = store.cachedLyrics(track.id)
            if (cached != null) {
                lyricCache[track.id] = cached
                mutableUiState.update { state ->
                    if (state.nowPlaying?.id == track.id) state.copy(lyrics = cached, lyricsLoading = false)
                    else state
                }
                return@launch
            }
            val lyrics = runCatching { metadata.lyricsFor(track) }.getOrNull()
            if (lyrics != null) store.saveLyrics(track.id, lyrics)
            lyricCache[track.id] = lyrics
            mutableUiState.update { state ->
                if (state.nowPlaying?.id == track.id) state.copy(lyrics = lyrics, lyricsLoading = false)
                else state
            }
        }
    }

    private fun loadArtwork(track: MusicTrack) {
        viewModelScope.launch {
            val artworkUrl = runCatching { metadata.artworkFor(track) }.getOrNull() ?: return@launch
            store.updateArtwork(track.id, artworkUrl)
            mutableUiState.update { state ->
                if (state.nowPlaying?.id == track.id) state.copy(nowPlaying = track.copy(artworkUrl = artworkUrl)) else state
            }
        }
    }

    fun toggleEqualizer() {
        val enabled = !mutableUiState.value.equalizerEnabled
        viewModelScope.launch { store.setEqualizerEnabled(enabled) }
        equalizer.setEnabled(enabled)
        mutableUiState.update { it.copy(equalizerEnabled = enabled) }
    }

    fun setEqualizerVisible(visible: Boolean) {
        mutableUiState.update { it.copy(equalizerVisible = visible) }
        if (visible && currentAudioSessionId > 0) attachEqualizer(currentAudioSessionId)
    }

    fun setEqualizerBand(index: Int, levelMb: Int) {
        equalizer.setBandLevel(index, levelMb)
        mutableUiState.update { state ->
            state.copy(equalizerLevels = state.equalizerLevels.mapIndexed { i, level -> if (i == index) levelMb else level })
        }
    }

    fun setEqualizerPreset(preset: String) {
        val state = mutableUiState.value
        val levels = state.equalizerFrequencies.mapIndexed { index, _ ->
            val normalized = if (state.equalizerFrequencies.size <= 1) 0f
            else index.toFloat() / state.equalizerFrequencies.lastIndex.toFloat()
            val target = when (preset) {
                "bass" -> when {
                    normalized < 0.3f -> 700
                    normalized < 0.55f -> 350
                    normalized > 0.8f -> -250
                    else -> 0
                }
                "vocal" -> when {
                    normalized < 0.2f -> -250
                    normalized < 0.45f -> 0
                    normalized < 0.8f -> 500
                    else -> 250
                }
                else -> 0
            }
            target.coerceIn(state.equalizerMinimum, state.equalizerMaximum)
        }
        levels.forEachIndexed(::setEqualizerBand)
    }

    fun consumeMessage() {
        mutableUiState.update { it.copy(message = null) }
    }

    private fun connectPlaybackService() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching { future.get() }.onSuccess { mediaController ->
                controller = mediaController
                mediaController.addListener(playerListener)
                mutableUiState.update {
                    it.copy(
                        isPlaying = mediaController.isPlaying,
                        isBuffering = mediaController.playbackState == Player.STATE_BUFFERING,
                        shuffleEnabled = mediaController.shuffleModeEnabled,
                        repeatMode = mediaController.repeatMode,
                    )
                }
            }.onFailure {
                mutableUiState.update { state -> state.copy(message = "player_error") }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun attachEqualizer(audioSessionId: Int) {
        val snapshot = equalizer.attach(audioSessionId)
        if (snapshot == null) {
            mutableUiState.update { it.copy(equalizerAvailable = false) }
            return
        }
        equalizer.setEnabled(mutableUiState.value.equalizerEnabled)
        mutableUiState.update {
            it.copy(
                equalizerAvailable = true,
                equalizerFrequencies = snapshot.frequenciesHz,
                equalizerLevels = snapshot.levelsMb,
                equalizerMinimum = snapshot.minimumMb,
                equalizerMaximum = snapshot.maximumMb,
            )
        }
    }

    private fun toMediaItem(track: MusicTrack): MediaItem = MediaItem.Builder()
        .setMediaId(track.id)
        .setUri(track.playbackUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .setArtworkUri(track.artworkUrl?.let(Uri::parse))
                .build(),
        )
        .build()

    private fun allKnownTracks(): List<MusicTrack> = with(mutableUiState.value) {
        (localTracks + favoriteTracks + listOfNotNull(nowPlaying)).distinctBy(MusicTrack::id)
    }

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controllerFuture?.let(MediaController::releaseFuture)
        equalizer.release()
        super.onCleared()
    }
}
