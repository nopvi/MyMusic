package com.nopvi.mymusic.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.nopvi.mymusic.R
import com.nopvi.mymusic.data.MusicPlaylist
import com.nopvi.mymusic.data.MusicTrack
import com.nopvi.mymusic.data.TrackLyrics
import com.nopvi.mymusic.ui.theme.MyMusicTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigation(viewModel: MusicViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.importFiles(uris)
    }
    val snackbarHost = remember { SnackbarHostState() }
    val addedFileCount = state.message?.takeIf { it.startsWith("files_added:") }
        ?.substringAfter(':')?.toIntOrNull() ?: 0
    val filesAddedMessage = pluralStringResource(R.plurals.files_added, addedFileCount, addedFileCount)
    val favoriteAddedMessage = stringResource(R.string.favorite_added)
    val favoriteRemovedMessage = stringResource(R.string.favorite_removed)
    val playlistCreatedMessage = stringResource(R.string.playlist_created)
    val playlistDeletedMessage = stringResource(R.string.playlist_deleted)
    val playlistTrackAddedMessage = stringResource(R.string.playlist_track_added)
    val playlistTrackExistsMessage = stringResource(R.string.playlist_track_exists)
    val playlistNameRequiredMessage = stringResource(R.string.playlist_name_required)
    val trackRemovedMessage = stringResource(R.string.track_removed)
    val importErrorMessage = stringResource(R.string.import_error)
    val playerErrorMessage = stringResource(R.string.player_error)

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        val text = when {
            message.startsWith("files_added:") -> filesAddedMessage
            message == "favorite_added" -> favoriteAddedMessage
            message == "favorite_removed" -> favoriteRemovedMessage
            message == "playlist_created" -> playlistCreatedMessage
            message == "playlist_deleted" -> playlistDeletedMessage
            message == "playlist_track_added" -> playlistTrackAddedMessage
            message == "playlist_track_exists" -> playlistTrackExistsMessage
            message == "playlist_name_required" -> playlistNameRequiredMessage
            message == "track_removed" -> trackRemovedMessage
            message == "import_error" -> importErrorMessage
            else -> playerErrorMessage
        }
        snackbarHost.showSnackbar(text)
        viewModel.consumeMessage()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHost) },
        bottomBar = {
            Column {
                state.nowPlaying?.let { track ->
                    MiniPlayer(
                        track = track,
                        isPlaying = state.isPlaying,
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        onOpen = { viewModel.expandPlayer(true) },
                        onTogglePlayback = viewModel::togglePlayback,
                    )
                }
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = state.tab == MusicTab.HOME,
                        onClick = { viewModel.selectTab(MusicTab.HOME) },
                        icon = { Icon(Icons.Default.Home, contentDescription = stringResource(R.string.tab_home)) },
                        label = { Text(stringResource(R.string.tab_home), maxLines = 1) },
                    )
                    NavigationBarItem(
                        selected = state.tab == MusicTab.PLAYLISTS,
                        onClick = { viewModel.selectTab(MusicTab.PLAYLISTS) },
                        icon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = stringResource(R.string.tab_playlists)) },
                        label = { Text(stringResource(R.string.tab_playlists), maxLines = 1) },
                    )
                    NavigationBarItem(
                        selected = state.tab == MusicTab.LIBRARY,
                        onClick = { viewModel.selectTab(MusicTab.LIBRARY) },
                        icon = { Icon(Icons.Default.LibraryMusic, contentDescription = stringResource(R.string.tab_library)) },
                        label = { Text(stringResource(R.string.tab_library), maxLines = 1) },
                    )
                    NavigationBarItem(
                        selected = state.tab == MusicTab.SEARCH,
                        onClick = { viewModel.selectTab(MusicTab.SEARCH) },
                        icon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.tab_search)) },
                        label = { Text(stringResource(R.string.tab_search), maxLines = 1) },
                    )
                }
            }
        },
    ) { contentPadding ->
        when (state.tab) {
            MusicTab.HOME -> HomeScreen(
                state = state,
                contentPadding = contentPadding,
                onOpenLibrary = { viewModel.selectTab(MusicTab.LIBRARY) },
                onOpenPlaylists = { viewModel.selectTab(MusicTab.PLAYLISTS) },
                onPlay = viewModel::play,
                onFavorite = viewModel::toggleFavorite,
            )
            MusicTab.PLAYLISTS -> PlaylistScreen(
                state = state,
                contentPadding = contentPadding,
                onCreate = viewModel::openCreatePlaylistDialog,
                onSelect = viewModel::selectPlaylist,
                onDelete = viewModel::deletePlaylist,
                onRemoveTrack = viewModel::removeTrackFromPlaylist,
                onPlay = viewModel::play,
                onFavorite = viewModel::toggleFavorite,
            )
            MusicTab.LIBRARY -> LibraryScreen(
                state = state,
                contentPadding = contentPadding,
                onAddMusic = { picker.launch(arrayOf("audio/*")) },
                onPlay = viewModel::play,
                onFavorite = viewModel::toggleFavorite,
                onRemoveTrack = viewModel::requestRemoveTrack,
            )
            MusicTab.SEARCH -> SearchScreen(
                state = state,
                contentPadding = contentPadding,
                onQueryChange = viewModel::updateSearchQuery,
                onPlay = viewModel::play,
                onFavorite = viewModel::toggleFavorite,
            )
        }
    }

    if (state.playerExpanded && state.nowPlaying != null) {
        Dialog(
            onDismissRequest = { viewModel.expandPlayer(false) },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            NowPlayingScreen(
                state = state,
                onClose = { viewModel.expandPlayer(false) },
                onTogglePlayback = viewModel::togglePlayback,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onSeek = viewModel::seekTo,
                onFavorite = viewModel::toggleFavorite,
                onLyrics = viewModel::showLyrics,
                onHideLyrics = viewModel::hideLyrics,
                onEqualizer = { viewModel.setEqualizerVisible(true) },
                onAddToPlaylist = { track -> viewModel.openPlaylistPicker(track) },
                onShuffle = viewModel::toggleShuffle,
                onRepeat = viewModel::cycleRepeatMode,
                isFavorite = state.nowPlaying?.id?.let { it in state.favoriteIds } == true,
            )
        }
    }

    if (state.equalizerVisible) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setEqualizerVisible(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            EqualizerSheet(
                state = state,
                onEnabledChange = { viewModel.toggleEqualizer() },
                onBandChange = viewModel::setEqualizerBand,
                onPreset = viewModel::setEqualizerPreset,
            )
        }
    }

    if (state.showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = viewModel::closeCreatePlaylistDialog,
            onCreate = viewModel::createPlaylist,
        )
    }

    val trackToRemove = state.trackToRemoveId?.let { id -> state.localTracks.firstOrNull { it.id == id } }
    if (trackToRemove != null) {
        RemoveTrackDialog(
            track = trackToRemove,
            onDismiss = viewModel::cancelRemoveTrack,
            onConfirm = viewModel::confirmRemoveTrack,
        )
    }

    val pickedTrack = state.playlistPickerTrackId?.let { id -> state.localTracks.firstOrNull { it.id == id } }
    if (pickedTrack != null) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closePlaylistPicker,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            PlaylistPickerSheet(
                track = pickedTrack,
                playlists = state.playlists,
                onSelect = viewModel::addTrackToPlaylist,
                onCreate = {
                    viewModel.closePlaylistPicker()
                    viewModel.openCreatePlaylistDialog()
                },
            )
        }
    }
}

@Composable
private fun HomeScreen(
    state: MusicUiState,
    contentPadding: PaddingValues,
    onOpenLibrary: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onPlay: (MusicTrack, List<MusicTrack>) -> Unit,
    onFavorite: (MusicTrack) -> Unit,
) {
    val recentTracks = state.localTracks.takeLast(8).asReversed()
    val favoriteTracks = state.favoriteTracks
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(key = "home-header") {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(stringResource(R.string.greeting), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            }
        }
        item(key = "hero") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                onClick = onOpenLibrary,
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF812742), Color(0xFF482344), Color(0xFF252C49))))
                        .padding(22.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.home_hero_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(stringResource(R.string.home_hero_body), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.84f))
                        TextButton(onClick = onOpenLibrary) { Text(stringResource(R.string.open_library), color = Color.White, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
        item(key = "offline-cards") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading(stringResource(R.string.listen_offline), stringResource(R.string.offline_library_description))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FeatureCard(
                        modifier = Modifier.weight(1f),
                        title = stringResource(R.string.local_tracks),
                        body = pluralStringResource(R.plurals.tracks_count, state.localTracks.size, state.localTracks.size),
                        colors = listOf(Color(0xFF315B65), Color(0xFF20344A)),
                        icon = Icons.Default.LibraryMusic,
                        onClick = onOpenLibrary,
                    )
                    FeatureCard(
                        modifier = Modifier.weight(1f),
                        title = stringResource(R.string.tab_playlists),
                        body = pluralStringResource(R.plurals.playlists_count, state.playlists.size, state.playlists.size),
                        colors = listOf(Color(0xFF744258), Color(0xFF352D51)),
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        onClick = onOpenPlaylists,
                    )
                }
            }
        }
        if (recentTracks.isNotEmpty()) {
            item(key = "recent-heading") { SectionHeading(stringResource(R.string.recently_added), stringResource(R.string.offline_badge)) }
            items(recentTracks, key = { "recent-${it.id}" }) { track ->
                TrackRow(
                    track = track,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlay(track, recentTracks) },
                    onFavorite = { onFavorite(track) },
                )
            }
        }
        if (favoriteTracks.isNotEmpty()) {
            item(key = "favorite-heading") { SectionHeading(stringResource(R.string.favorite_tracks), stringResource(R.string.offline_badge)) }
            item(key = "favorites-row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(favoriteTracks.take(12), key = { "favorite-${it.id}" }) { track ->
                        TrackArtworkCard(track = track, onClick = { onPlay(track, favoriteTracks) })
                    }
                }
            }
        }
        if (state.localTracks.isEmpty()) {
            item(key = "home-empty") {
                EmptyLibraryCard(onAddMusic = onOpenLibrary)
            }
        }
    }
}

@Composable
private fun SearchScreen(
    state: MusicUiState,
    contentPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onPlay: (MusicTrack, List<MusicTrack>) -> Unit,
    onFavorite: (MusicTrack) -> Unit,
) {
    val query = state.searchQuery.trim()
    val results = remember(state.localTracks, query) {
        if (query.isBlank()) state.localTracks
        else state.localTracks.filter { track ->
            track.title.contains(query, ignoreCase = true) ||
                track.artist.contains(query, ignoreCase = true) ||
                track.album.contains(query, ignoreCase = true)
        }
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.tab_search), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {}),
            shape = RoundedCornerShape(18.dp),
        )
        Text(
            if (query.isBlank()) stringResource(R.string.search_library_prompt) else stringResource(R.string.local_search_results, query),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (results.isEmpty()) {
            Text(
                stringResource(if (state.localTracks.isEmpty()) R.string.library_empty_body else R.string.no_local_results),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(results, key = MusicTrack::id) { track ->
                    TrackRow(
                        track = track,
                        isFavorite = track.id in state.favoriteIds,
                        onPlay = { onPlay(track, results) },
                        onFavorite = { onFavorite(track) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    state: MusicUiState,
    contentPadding: PaddingValues,
    onAddMusic: () -> Unit,
    onPlay: (MusicTrack, List<MusicTrack>) -> Unit,
    onFavorite: (MusicTrack) -> Unit,
    onRemoveTrack: (String) -> Unit,
) {
    val favorites = state.favoriteTracks
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "library-title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.library_title), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(pluralStringResource(R.plurals.tracks_count, state.localTracks.size, state.localTracks.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onAddMusic) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_music), tint = MaterialTheme.colorScheme.primary) }
            }
        }
        item(key = "library-add") {
            Button(onClick = onAddMusic, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.add_music))
            }
        }
        if (favorites.isNotEmpty()) {
            item(key = "favorites-title") { SectionHeading(stringResource(R.string.favorite_tracks), pluralStringResource(R.plurals.tracks_count, favorites.size, favorites.size)) }
            items(favorites, key = { "favorite-${it.id}" }) { track ->
                TrackRow(track, true, { onPlay(track, favorites) }, { onFavorite(track) })
            }
        }
        item(key = "local-title") { SectionHeading(stringResource(R.string.local_tracks), stringResource(R.string.offline_badge)) }
        if (state.localTracks.isEmpty()) {
            item(key = "library-empty") { EmptyLibraryCard(onAddMusic) }
        } else {
            items(state.localTracks, key = MusicTrack::id) { track ->
                TrackRow(
                    track = track,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlay(track, state.localTracks) },
                    onFavorite = { onFavorite(track) },
                    trailingIcon = Icons.Default.Delete,
                    trailingDescription = stringResource(R.string.remove_track_from_library),
                    onTrailingClick = { onRemoveTrack(track.id) },
                )
            }
        }
    }
}

@Composable
private fun PlaylistScreen(
    state: MusicUiState,
    contentPadding: PaddingValues,
    onCreate: () -> Unit,
    onSelect: (String?) -> Unit,
    onDelete: (String) -> Unit,
    onRemoveTrack: (String, String) -> Unit,
    onPlay: (MusicTrack, List<MusicTrack>) -> Unit,
    onFavorite: (MusicTrack) -> Unit,
) {
    val selected = state.playlists.firstOrNull { it.id == state.selectedPlaylistId }
    val playlistTracks = selected?.trackIds.orEmpty().mapNotNull { id -> state.localTracks.firstOrNull { it.id == id } }
    if (selected == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
            contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "playlist-heading") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.playlists_title), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.playlists_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onCreate) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.create_playlist)) }
                }
            }
            item(key = "create-playlist") {
                Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.create_playlist))
                }
            }
            if (state.playlists.isEmpty()) {
                item(key = "playlists-empty") {
                    Text(stringResource(R.string.playlists_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(state.playlists, key = MusicPlaylist::id) { playlist ->
                    PlaylistCard(playlist = playlist, onClick = { onSelect(playlist.id) })
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
            contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "playlist-detail-heading") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onSelect(null) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                    Column(Modifier.weight(1f)) {
                        Text(selected.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(pluralStringResource(R.plurals.tracks_count, playlistTracks.size, playlistTracks.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDelete(selected.id) }) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_playlist)) }
                }
            }
            if (playlistTracks.isEmpty()) {
                item(key = "playlist-detail-empty") { Text(stringResource(R.string.playlist_empty_detail), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                item(key = "play-playlist") {
                    Button(onClick = { onPlay(playlistTracks.first(), playlistTracks) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.play_playlist))
                    }
                }
                items(playlistTracks, key = MusicTrack::id) { track ->
                    TrackRow(
                        track = track,
                        isFavorite = track.id in state.favoriteIds,
                        onPlay = { onPlay(track, playlistTracks) },
                        onFavorite = { onFavorite(track) },
                        trailingIcon = Icons.Default.Delete,
                        trailingDescription = stringResource(R.string.remove_from_playlist),
                        onTrailingClick = { onRemoveTrack(selected.id, track.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingScreen(
    state: MusicUiState,
    onClose: () -> Unit,
    onTogglePlayback: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onFavorite: (MusicTrack) -> Unit,
    onLyrics: () -> Unit,
    onHideLyrics: () -> Unit,
    onEqualizer: () -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    isFavorite: Boolean,
) {
    val track = state.nowPlaying ?: return
    val duration = state.durationMs.coerceAtLeast(track.durationMs)
    var sliderValue by remember(track.id) { mutableFloatStateOf(0f) }
    var isScrubbing by remember(track.id) { mutableStateOf(false) }
    LaunchedEffect(state.positionMs, duration, isScrubbing) {
        if (!isScrubbing && duration > 0) sliderValue = (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(440.dp).background(Brush.verticalGradient(listOf(Color(0xFF783749).copy(alpha = 0.65f), MaterialTheme.colorScheme.background))))
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.close)) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.now_playing), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.offline_badge), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onEqualizer) { Icon(Icons.Default.Equalizer, contentDescription = stringResource(R.string.equalizer)) }
                }
                Artwork(track, Modifier.fillMaxWidth().aspectRatio(1f).padding(vertical = 8.dp), 24.dp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(track.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(if (track.hasHighSampleRateSource) R.string.hi_res_audio else R.string.standard_audio), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onFavorite(track) }) {
                        Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = stringResource(if (isFavorite) R.string.unfavorite else R.string.favorite), tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = { onAddToPlaylist(track) }) {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = stringResource(R.string.add_to_playlist))
                    }
                }
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it; isScrubbing = true },
                    onValueChangeFinished = { if (duration > 0) onSeek((sliderValue * duration).toLong()); isScrubbing = false },
                    valueRange = 0f..1f,
                    enabled = duration > 0,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDuration(state.positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatDuration(duration), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShuffle, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Shuffle, contentDescription = stringResource(R.string.shuffle), tint = if (state.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onSkipPrevious, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(R.string.previous_track), modifier = Modifier.size(34.dp))
                    }
                    Surface(modifier = Modifier.size(70.dp).clip(CircleShape).clickable(onClick = onTogglePlayback), color = MaterialTheme.colorScheme.primary, shape = CircleShape) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isBuffering) androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(28.dp), color = MaterialTheme.colorScheme.onPrimary)
                            else Icon(if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = stringResource(if (state.isPlaying) R.string.pause else R.string.play), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
                        }
                    }
                    IconButton(onClick = onSkipNext, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.SkipNext, contentDescription = stringResource(R.string.next_track), modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = onRepeat, modifier = Modifier.size(48.dp)) {
                        Icon(if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat, contentDescription = stringResource(R.string.repeat), tint = if (state.repeatMode != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = if (state.lyricsVisible) onHideLyrics else onLyrics) {
                        Icon(Icons.Default.Lyrics, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.lyrics))
                    }
                    TextButton(onClick = onEqualizer) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.equalizer))
                    }
                }
                if (state.lyricsVisible) LyricsPanel(state.lyrics, state.lyricsLoading, state.positionMs)
                if (track.hasHighSampleRateSource) Text(stringResource(R.string.hi_res_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LyricsPanel(lyrics: TrackLyrics?, isLoading: Boolean, currentPositionMs: Long) {
    val lyricsListState = rememberLazyListState()
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.lyrics), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.lyrics_attribution), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when {
            isLoading -> Text(stringResource(R.string.lyrics_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
            lyrics == null -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.lyrics_unavailable), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.lyrics_offline), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> {
                val lines = lyrics.lines
                val activeIndex = lines.indexOfLast { it.timeMs != null && it.timeMs <= currentPositionMs }
                LaunchedEffect(activeIndex) { if (activeIndex >= 0) lyricsListState.animateScrollToItem(activeIndex) }
                LazyColumn(state = lyricsListState, modifier = Modifier.fillMaxWidth().height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(lines, key = { index, line -> "$index-${line.timeMs}-${line.text}" }) { index, line ->
                        Text(
                            text = line.text,
                            style = if (index == activeIndex) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                            fontWeight = if (index == activeIndex) FontWeight.Bold else FontWeight.Medium,
                            color = if (index == activeIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualizerSheet(state: MusicUiState, onEnabledChange: () -> Unit, onBandChange: (Int, Int) -> Unit, onPreset: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 34.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.equalizer), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.audio_quality), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = state.equalizerEnabled, onCheckedChange = { onEnabledChange() }, enabled = state.equalizerAvailable)
        }
        if (!state.equalizerAvailable) Text(stringResource(R.string.equalizer_unavailable), color = MaterialTheme.colorScheme.onSurfaceVariant)
        else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PresetButton(stringResource(R.string.flat), Modifier.weight(1f)) { onPreset("flat") }
                PresetButton(stringResource(R.string.bass_boost), Modifier.weight(1f)) { onPreset("bass") }
                PresetButton(stringResource(R.string.vocal), Modifier.weight(1f)) { onPreset("vocal") }
            }
            state.equalizerFrequencies.forEachIndexed { index, frequency ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(frequencyLabel(frequency), style = MaterialTheme.typography.labelLarge)
                        Text(stringResource(R.string.eq_gain, state.equalizerLevels.getOrElse(index) { 0 } / 100), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Slider(value = state.equalizerLevels.getOrElse(index) { 0 }.toFloat(), onValueChange = { onBandChange(index, it.toInt()) }, valueRange = state.equalizerMinimum.toFloat()..state.equalizerMaximum.toFloat(), enabled = state.equalizerEnabled)
                }
            }
        }
        Text(stringResource(R.string.hi_res_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CreatePlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.create_playlist)) },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.playlist_name_hint)) }, singleLine = true)
        },
        confirmButton = { TextButton(onClick = { onCreate(name) }) { Text(stringResource(R.string.create)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun RemoveTrackDialog(track: MusicTrack, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.remove_track_from_library)) },
        text = { Text(stringResource(R.string.remove_track_confirmation, track.title)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.remove)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun PlaylistPickerSheet(track: MusicTrack, playlists: List<MusicPlaylist>, onSelect: (String) -> Unit, onCreate: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.add_to_playlist_title, track.title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        TextButton(onClick = onCreate) { Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.create_playlist)) }
        if (playlists.isEmpty()) Text(stringResource(R.string.playlists_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        else LazyColumn(modifier = Modifier.heightIn(max = 350.dp)) {
            items(playlists, key = MusicPlaylist::id) { playlist ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelect(playlist.id) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(playlist.name, modifier = Modifier.weight(1f).padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_to_playlist))
                }
            }
        }
    }
}

@Composable
private fun MiniPlayer(track: MusicTrack, isPlaying: Boolean, positionMs: Long, durationMs: Long, onOpen: () -> Unit, onTogglePlayback: () -> Unit) {
    val openPlayerLabel = stringResource(R.string.open_player)
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f))) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)
                .semantics { contentDescription = openPlayerLabel; role = Role.Button }
                .padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Artwork(track, Modifier.size(42.dp), 8.dp)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onTogglePlayback) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play))
            }
        }
        if (durationMs > 0L) LinearProgressIndicator(progress = { (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(2.dp), color = MaterialTheme.colorScheme.primary, trackColor = Color.Transparent)
    }
}

@Composable
private fun TrackRow(
    track: MusicTrack,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    trailingIcon: ImageVector? = null,
    trailingDescription: String? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    val playLabel = stringResource(R.string.play_track, track.title)
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onPlay)
            .semantics { contentDescription = playLabel; role = Role.Button }.padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(track, Modifier.size(54.dp), 10.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.offline_badge), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        }
        if (trailingIcon != null && onTrailingClick != null) {
            IconButton(onClick = onTrailingClick) { Icon(trailingIcon, contentDescription = trailingDescription) }
        }
        IconButton(onClick = onFavorite) {
            Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = stringResource(if (isFavorite) R.string.unfavorite else R.string.favorite), tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TrackArtworkCard(track: MusicTrack, onClick: () -> Unit) {
    Column(Modifier.width(150.dp).clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Artwork(track, Modifier.fillMaxWidth().aspectRatio(1f), 17.dp)
        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PlaylistCard(playlist: MusicPlaylist, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFF744258), Color(0xFF352D51)))), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = Color.White)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(playlist.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(pluralStringResource(R.plurals.tracks_count, playlist.trackIds.size, playlist.trackIds.size), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Artwork(track: MusicTrack?, modifier: Modifier = Modifier, cornerRadius: Dp = 14.dp) {
    val title = track?.title ?: stringResource(R.string.no_artwork)
    Box(modifier = modifier.clip(RoundedCornerShape(cornerRadius)).background(Brush.linearGradient(listOf(Color(0xFF4A375C), Color(0xFF28384A), Color(0xFF7D3848)))), contentAlignment = Alignment.Center) {
        if (!track?.artworkUrl.isNullOrBlank()) {
            AsyncImage(model = track.artworkUrl, contentDescription = stringResource(R.string.artwork_description, title), modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.82f), modifier = Modifier.size(42.dp))
    }
}

@Composable
private fun FeatureCard(modifier: Modifier = Modifier, title: String, body: String, colors: List<Color>, icon: ImageVector, onClick: () -> Unit) {
    Card(modifier = modifier.height(150.dp), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.Transparent), onClick = onClick) {
        Column(Modifier.fillMaxSize().background(Brush.linearGradient(colors)).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(body, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.82f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(onAddMusic: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.library_empty_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.library_empty_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onAddMusic) { Text(stringResource(R.string.add_music)) }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun PresetButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun formatDuration(durationMs: Long): String {
    val seconds = durationMs.coerceAtLeast(0L) / 1_000L
    return stringResource(R.string.minutes_seconds, seconds / 60, seconds % 60)
}

@Composable
private fun frequencyLabel(frequencyHz: Int): String = if (frequencyHz >= 1_000) stringResource(R.string.khz_format, frequencyHz / 1_000f) else stringResource(R.string.hz_format, frequencyHz)

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeScreenPreview() {
    MyMusicTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen(state = MusicUiState(), contentPadding = PaddingValues(), onOpenLibrary = {}, onOpenPlaylists = {}, onPlay = { _, _ -> }, onFavorite = {})
        }
    }
}
