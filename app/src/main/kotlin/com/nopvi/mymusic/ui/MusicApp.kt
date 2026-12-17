package com.nopvi.mymusic.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.nopvi.mymusic.R
import com.nopvi.mymusic.data.MusicTrack
import com.nopvi.mymusic.data.TrackLyrics
import com.nopvi.mymusic.ui.theme.MyMusicTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigation(viewModel: MusicViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.importFiles(uris)
    }
    val snackbarHost = remember { SnackbarHostState() }
    val addedFileCount = state.message
        ?.takeIf { it.startsWith("files_added:") }
        ?.substringAfter(':')
        ?.toIntOrNull() ?: 0
    val filesAddedMessage = pluralStringResource(R.plurals.files_added, addedFileCount, addedFileCount)
    val favoriteAddedMessage = stringResource(R.string.favorite_added)
    val favoriteRemovedMessage = stringResource(R.string.favorite_removed)
    val importErrorMessage = stringResource(R.string.import_error)
    val playerErrorMessage = stringResource(R.string.player_error)

    LaunchedEffect(state.message, filesAddedMessage, favoriteAddedMessage, favoriteRemovedMessage, importErrorMessage, playerErrorMessage) {
        val message = state.message ?: return@LaunchedEffect
        val text = when {
            message.startsWith("files_added:") -> filesAddedMessage
            message == "favorite_added" -> favoriteAddedMessage
            message == "favorite_removed" -> favoriteRemovedMessage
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
                        selected = state.tab == MusicTab.RADIO,
                        onClick = { viewModel.selectTab(MusicTab.RADIO) },
                        icon = { Icon(Icons.Default.Radio, contentDescription = stringResource(R.string.tab_radio)) },
                        label = { Text(stringResource(R.string.tab_radio), maxLines = 1) },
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
                onSearch = { viewModel.selectTab(MusicTab.SEARCH) },
                onPlay = viewModel::play,
                onFavorite = viewModel::toggleFavorite,
                onLibrary = { viewModel.selectTab(MusicTab.LIBRARY) },
            )
            MusicTab.RADIO -> RadioScreen(
                state = state,
                contentPadding = contentPadding,
                onStartStation = viewModel::startStation,
                onPlay = viewModel::play,
                onFavorite = viewModel::toggleFavorite,
            )
            MusicTab.LIBRARY -> LibraryScreen(
                state = state,
                contentPadding = contentPadding,
                onAddMusic = { picker.launch(arrayOf("audio/*")) },
                onPlay = viewModel::play,
                onFavorite = viewModel::toggleFavorite,
            )
            MusicTab.SEARCH -> SearchScreen(
                state = state,
                contentPadding = contentPadding,
                onQueryChange = viewModel::updateSearchQuery,
                onSearch = viewModel::search,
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
}

@Composable
private fun HomeScreen(
    state: MusicUiState,
    contentPadding: PaddingValues,
    onSearch: () -> Unit,
    onPlay: (MusicTrack, List<MusicTrack>) -> Unit,
    onFavorite: (MusicTrack) -> Unit,
    onLibrary: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(key = "home-header") {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    stringResource(R.string.greeting),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        item(key = "hero") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                onClick = onSearch,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF812742), Color(0xFF482344), Color(0xFF252C49))))
                        .padding(22.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            stringResource(R.string.home_hero_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            stringResource(R.string.home_hero_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                        TextButton(onClick = onSearch) {
                            Text(stringResource(R.string.discover_music), color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item(key = "daily-mix") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading(stringResource(R.string.made_for_you), stringResource(R.string.made_for_you_body))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MoodCard(
                        modifier = Modifier.weight(1f),
                        title = stringResource(R.string.station_chill),
                        body = stringResource(R.string.station_chill_body),
                        colors = listOf(Color(0xFF315B65), Color(0xFF20344A)),
                        onClick = onSearch,
                    )
                    MoodCard(
                        modifier = Modifier.weight(1f),
                        title = stringResource(R.string.station_indie),
                        body = stringResource(R.string.station_indie_body),
                        colors = listOf(Color(0xFF744258), Color(0xFF352D51)),
                        onClick = onSearch,
                    )
                }
            }
        }
        if (state.localTracks.isNotEmpty()) {
            item(key = "recent-local") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeading(stringResource(R.string.recently_added), stringResource(R.string.offline_badge))
                    TrackRow(
                        track = state.localTracks.first(),
                        isFavorite = state.localTracks.first().id in state.favoriteIds,
                        onPlay = { onPlay(state.localTracks.first(), state.localTracks) },
                        onFavorite = { onFavorite(state.localTracks.first()) },
                    )
                    TextButton(onClick = onLibrary) { Text(stringResource(R.string.see_all)) }
                }
            }
        }
        item(key = "featured-header") {
            SectionHeading(stringResource(R.string.trending_now), stringResource(R.string.online_preview_badge))
        }
        if (state.featuredTracks.isNotEmpty()) {
            item(key = "featured-tracks") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(state.featuredTracks.take(12), key = MusicTrack::id) { track ->
                        TrackArtworkCard(
                            track = track,
                            onClick = { onPlay(track, state.featuredTracks) },
                            isFavorite = track.id in state.favoriteIds,
                            onFavorite = { onFavorite(track) },
                        )
                    }
                }
            }
        } else {
            item(key = "featured-empty") {
                Text(
                    stringResource(R.string.search_offline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "attribution") {
            Text(
                stringResource(R.string.artwork_attribution),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchScreen(
    state: MusicUiState,
    contentPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onPlay: (MusicTrack, List<MusicTrack>) -> Unit,
    onFavorite: (MusicTrack) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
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
            keyboardActions = KeyboardActions(onSearch = { onSearch(state.searchQuery) }),
            shape = RoundedCornerShape(18.dp),
        )
        if (state.searchSubmitted) {
            Text(
                stringResource(R.string.search_results, state.searchQuery),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            when {
                state.isSearching -> Column(
                    modifier = Modifier.fillMaxWidth().padding(36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                    Text(stringResource(R.string.loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.onlineResults.isEmpty() -> Text(
                    if (state.searchQuery.isNotBlank()) stringResource(R.string.search_offline) else stringResource(R.string.search_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    items(state.onlineResults, key = MusicTrack::id) { track ->
                        TrackRow(
                            track = track,
                            isFavorite = track.id in state.favoriteIds,
                            onPlay = { onPlay(track, state.onlineResults) },
                            onFavorite = { onFavorite(track) },
                        )
                    }
                }
            }
        } else {
            Text(stringResource(R.string.search_prompt_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.search_prompt_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MoodPill(stringResource(R.string.station_indie), onClick = { onQueryChange("indie"); onSearch("indie") })
                MoodPill(stringResource(R.string.station_pop), onClick = { onQueryChange("pop"); onSearch("pop") })
                MoodPill(stringResource(R.string.station_chill), onClick = { onQueryChange("acoustic"); onSearch("acoustic") })
                MoodPill(stringResource(R.string.station_rock), onClick = { onQueryChange("alternative rock"); onSearch("alternative rock") })
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun RadioScreen(
    state: MusicUiState,
    contentPadding: PaddingValues,
    onStartStation: (String) -> Unit,
    onPlay: (MusicTrack, List<MusicTrack>) -> Unit,
    onFavorite: (MusicTrack) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "radio-heading") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.radio_title), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.radio_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item(key = "stations") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StationCard(
                    title = stringResource(R.string.station_indie),
                    body = stringResource(R.string.station_indie_body),
                    colors = listOf(Color(0xFF813858), Color(0xFF392C57)),
                    onStart = { onStartStation("indie alternative") },
                )
                StationCard(
                    title = stringResource(R.string.station_pop),
                    body = stringResource(R.string.station_pop_body),
                    colors = listOf(Color(0xFFB63D58), Color(0xFF57365D)),
                    onStart = { onStartStation("pop hits") },
                )
                StationCard(
                    title = stringResource(R.string.station_chill),
                    body = stringResource(R.string.station_chill_body),
                    colors = listOf(Color(0xFF316978), Color(0xFF28394E)),
                    onStart = { onStartStation("acoustic chill") },
                )
                StationCard(
                    title = stringResource(R.string.station_rock),
                    body = stringResource(R.string.station_rock_body),
                    colors = listOf(Color(0xFF82442C), Color(0xFF432C3D)),
                    onStart = { onStartStation("alternative rock") },
                )
            }
        }
        item(key = "radio-note") {
            Text(stringResource(R.string.online_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.isSearching) item(key = "radio-loading") {
            androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        if (state.stationLoaded && state.stationTracks.isEmpty()) item(key = "station-empty") {
            Text(stringResource(R.string.station_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.stationTracks.isNotEmpty()) {
            item(key = "station-results-title") { SectionHeading(stringResource(R.string.trending_now), stringResource(R.string.online_preview_badge)) }
            items(state.stationTracks, key = MusicTrack::id) { track ->
                TrackRow(
                    track = track,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlay(track, state.stationTracks) },
                    onFavorite = { onFavorite(track) },
                )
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
) {
    val favorites = state.favoriteTracks
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "library-title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.library_title), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(pluralStringResource(R.plurals.tracks_count, state.localTracks.size, state.localTracks.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onAddMusic) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_music), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (favorites.isNotEmpty()) {
            item(key = "favorites-title") { SectionHeading(stringResource(R.string.favorite_tracks), pluralStringResource(R.plurals.tracks_count, favorites.size, favorites.size)) }
            items(favorites, key = { "favorite-${it.id}" }) { track ->
                TrackRow(
                    track = track,
                    isFavorite = true,
                    onPlay = { onPlay(track, favorites) },
                    onFavorite = { onFavorite(track) },
                )
            }
        }
        item(key = "local-title") { SectionHeading(stringResource(R.string.local_tracks), stringResource(R.string.offline_badge)) }
        if (state.localTracks.isEmpty()) {
            item(key = "library-empty") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.library_empty_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.library_empty_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = onAddMusic) { Text(stringResource(R.string.add_music)) }
                    }
                }
            }
        } else {
            items(state.localTracks, key = MusicTrack::id) { track ->
                TrackRow(
                    track = track,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlay(track, state.localTracks) },
                    onFavorite = { onFavorite(track) },
                )
            }
        }
        item(key = "library-note") {
            Text(stringResource(R.string.online_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Box(
                Modifier.fillMaxWidth().height(440.dp).background(
                    Brush.verticalGradient(listOf(Color(0xFF783749).copy(alpha = 0.65f), MaterialTheme.colorScheme.background)),
                ),
            )
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.close)) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.now_playing), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (track.isOnlinePreview) stringResource(R.string.online_preview_badge) else stringResource(R.string.offline_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onEqualizer) { Icon(Icons.Default.Equalizer, contentDescription = stringResource(R.string.equalizer)) }
                }

                Artwork(track, Modifier.fillMaxWidth().aspectRatio(1f).padding(vertical = 8.dp), 24.dp)

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(track.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(if (track.hasHighSampleRateSource) R.string.hi_res_audio else R.string.standard_audio),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = { onFavorite(track) }) {
                        Icon(
                            if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(if (isFavorite) R.string.unfavorite else R.string.favorite),
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it; isScrubbing = true },
                    onValueChangeFinished = {
                        if (duration > 0) onSeek((sliderValue * duration).toLong())
                        isScrubbing = false
                    },
                    valueRange = 0f..1f,
                    enabled = duration > 0,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDuration(state.positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatDuration(duration), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onSkipPrevious, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(R.string.previous_track), modifier = Modifier.size(34.dp))
                    }
                    Surface(
                        modifier = Modifier.size(70.dp).clip(CircleShape).clickable(onClick = onTogglePlayback),
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isBuffering) androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(28.dp), color = MaterialTheme.colorScheme.onPrimary)
                            else Icon(
                                if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(if (state.isPlaying) R.string.pause else R.string.play),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                    IconButton(onClick = onSkipNext, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.SkipNext, contentDescription = stringResource(R.string.next_track), modifier = Modifier.size(34.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = if (state.lyricsVisible) onHideLyrics else onLyrics) {
                        Icon(Icons.Default.Lyrics, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.lyrics))
                    }
                    TextButton(onClick = onEqualizer) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.equalizer))
                    }
                }
                if (state.lyricsVisible) {
                    LyricsPanel(
                        lyrics = state.lyrics,
                        isLoading = state.lyricsLoading,
                        currentPositionMs = state.positionMs,
                    )
                }
                if (track.hasHighSampleRateSource) {
                    Text(stringResource(R.string.hi_res_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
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
                LaunchedEffect(activeIndex) {
                    if (activeIndex >= 0) lyricsListState.animateScrollToItem(activeIndex)
                }
                LazyColumn(
                    state = lyricsListState,
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
private fun EqualizerSheet(
    state: MusicUiState,
    onEnabledChange: () -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onPreset: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 34.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.equalizer), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.audio_quality), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = state.equalizerEnabled, onCheckedChange = { onEnabledChange() }, enabled = state.equalizerAvailable)
        }
        if (!state.equalizerAvailable) {
            Text(stringResource(R.string.equalizer_unavailable), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PresetButton(stringResource(R.string.flat), Modifier.weight(1f)) { onPreset("flat") }
                PresetButton(stringResource(R.string.bass_boost), Modifier.weight(1f)) { onPreset("bass") }
                PresetButton(stringResource(R.string.vocal), Modifier.weight(1f)) { onPreset("vocal") }
            }
            state.equalizerFrequencies.forEachIndexed { index, frequency ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(frequencyLabel(frequency), style = MaterialTheme.typography.labelLarge)
                        Text(
                            stringResource(R.string.eq_gain, state.equalizerLevels.getOrElse(index) { 0 } / 100),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Slider(
                        value = state.equalizerLevels.getOrElse(index) { 0 }.toFloat(),
                        onValueChange = { onBandChange(index, it.toInt()) },
                        valueRange = state.equalizerMinimum.toFloat()..state.equalizerMaximum.toFloat(),
                        enabled = state.equalizerEnabled,
                    )
                }
            }
        }
        Text(stringResource(R.string.hi_res_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PresetButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun MiniPlayer(
    track: MusicTrack,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onOpen: () -> Unit,
    onTogglePlayback: () -> Unit,
) {
    val openPlayerLabel = stringResource(R.string.open_player)
    Column(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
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
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                )
            }
        }
        if (durationMs > 0L) {
            LinearProgressIndicator(
                progress = { (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent,
            )
        }
    }
}

@Composable
private fun TrackRow(
    track: MusicTrack,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
) {
    val playLabel = stringResource(R.string.play_track, track.title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .semantics { contentDescription = playLabel; role = Role.Button }
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(track, Modifier.size(54.dp), 10.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(if (track.isOnlinePreview) R.string.online_preview_badge else R.string.offline_badge),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = stringResource(if (isFavorite) R.string.unfavorite else R.string.favorite),
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrackArtworkCard(
    track: MusicTrack,
    onClick: () -> Unit,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
) {
    Column(modifier = Modifier.width(150.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Box {
            Artwork(track, Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = onClick), 17.dp)
            IconButton(
                onClick = onFavorite,
                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(34.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape),
            ) {
                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.unfavorite else R.string.favorite),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Artwork(track: MusicTrack?, modifier: Modifier = Modifier, cornerRadius: Dp = 14.dp) {
    val title = track?.title ?: stringResource(R.string.no_artwork)
    Box(
        modifier = modifier.clip(RoundedCornerShape(cornerRadius)).background(
            Brush.linearGradient(listOf(Color(0xFF4A375C), Color(0xFF28384A), Color(0xFF7D3848))),
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (!track?.artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = track.artworkUrl,
                contentDescription = stringResource(R.string.artwork_description, title),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.82f), modifier = Modifier.size(42.dp))
        }
    }
}

@Composable
private fun MoodCard(
    modifier: Modifier = Modifier,
    title: String,
    body: String,
    colors: List<Color>,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.height(150.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(Brush.linearGradient(colors)).padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(body, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.82f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun StationCard(title: String, body: String, colors: List<Color>, onStart: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().height(142.dp),
        onClick = onStart,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().background(Brush.linearGradient(colors)).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(body, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.start_station), style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Icon(Icons.Default.Radio, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(44.dp))
        }
    }
}

@Composable
private fun MoodPill(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = CircleShape,
    ) {
        Text(label, modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp), style = MaterialTheme.typography.labelLarge)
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
private fun formatDuration(durationMs: Long): String {
    val seconds = durationMs.coerceAtLeast(0L) / 1_000L
    return stringResource(R.string.minutes_seconds, seconds / 60, seconds % 60)
}

@Composable
private fun frequencyLabel(frequencyHz: Int): String = if (frequencyHz >= 1_000) {
    stringResource(R.string.khz_format, frequencyHz / 1_000f)
} else {
    stringResource(R.string.hz_format, frequencyHz)
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeScreenPreview() {
    MyMusicTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen(
                state = MusicUiState(),
                contentPadding = PaddingValues(),
                onSearch = {},
                onPlay = { _, _ -> },
                onFavorite = {},
                onLibrary = {},
            )
        }
    }
}
