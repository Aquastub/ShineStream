package com.nuvio.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.music.MusicCatalogRepository
import com.nuvio.app.features.music.MusicCatalogEntry
import com.nuvio.app.features.downloads.DownloadEnqueueResult
import com.nuvio.app.features.downloads.DownloadsRepository
import com.nuvio.app.features.music.MusicPlaylistRepository
import com.nuvio.app.features.music.MusicPlaylistTrack
import com.nuvio.app.features.music.MusicPlaybackRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ShineStream's adaptation of the BloomeeTunes Shinestream UI:
// warm gold accents, a deep plum-black canvas, compact rows and an artwork-led player.
private val MusicBackground = Color(0xFF0D080E)
private val MusicSurface = Color(0xFF19111B)
private val MusicSurfaceRaised = Color(0xFF241927)
private val MusicMuted = Color(0xFFB8AEBB)
private val MusicAccent = Color(0xFFFFD43B)
private val MusicText = Color(0xFFF8F3F8)
private val MusicBorder = Color(0x24FFFFFF)

@Composable
internal fun MusicHomeScreen(onOpenNowPlaying: () -> Unit, modifier: Modifier = Modifier) {
    var search by remember { mutableStateOf("") }
    var selectedAlbum by remember { mutableStateOf<MusicCatalogEntry?>(null) }
    val catalogState by MusicCatalogRepository.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var downloadFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        MusicPlaylistRepository.load()
        MusicCatalogRepository.load()
    }

    val albumToOpen = selectedAlbum
    AnimatedContent(
        targetState = albumToOpen,
        transitionSpec = {
            (fadeIn(tween(220)) + slideInVertically(
                animationSpec = tween(240),
                initialOffsetY = { it / 14 },
            )) togetherWith fadeOut(tween(160))
        },
        label = "music-discover-album-transition",
    ) { visibleAlbum ->
        if (visibleAlbum != null) {
            MusicAlbumContentsScreen(
                entry = visibleAlbum,
                onBack = { selectedAlbum = null },
                onOpenNowPlaying = onOpenNowPlaying,
                modifier = modifier,
            )
        } else {
            LazyColumn(
        modifier = modifier.fillMaxSize().background(MusicBackground),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp, end = 20.dp, top = 24.dp, bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("GOOD MUSIC, NO DISTRACTIONS", color = MusicMuted, fontSize = 10.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                    Spacer(Modifier.height(5.dp))
                    Text("Discover", color = MusicText, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(MusicSurfaceRaised),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("♫", color = MusicAccent, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF493047), Color(0xFF211521))))
                    .padding(18.dp)
            ) {
                Text("YOUR SOUND. YOUR WAY.", color = MusicAccent, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(8.dp))
                Text("Find something\nworth replaying.", color = MusicText,
                    fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text("Explore music from your installed add-ons.", color = MusicMuted, fontSize = 12.sp)
                Spacer(Modifier.height(15.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    placeholder = { Text("Search albums and soundtracks", color = MusicMuted) },
                    trailingIcon = {
                        Text("⌕", color = MusicAccent, fontSize = 23.sp,
                            modifier = Modifier.clickable { scope.launch { MusicCatalogRepository.load(search.trim()) } }
                                .padding(horizontal = 12.dp))
                    },
                )
            }
        }
        item {
            MusicSectionHeading("Recently discovered", "FROM YOUR ADD-ONS")
        }
        when {
            catalogState.loading -> item {
                Text("Finding music…", color = MusicMuted, fontSize = 13.sp)
            }
            !catalogState.hasCatalogs -> item {
                MusicEmptyState(
                    title = "No music sources yet",
                    detail = "Install a music add-on from Settings → Music Add-ons to start exploring."
                )
            }
            catalogState.entries.isEmpty() -> item {
                MusicEmptyState(
                    title = if (search.isBlank()) "Ready when you are" else "No matches found",
                    detail = if (search.isBlank()) "Search above to browse catalogs that need a search term."
                    else "Try another title or soundtrack."
                )
            }
            else -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        items(catalogState.entries.take(12), key = { "${it.addonId}|${it.id}" }) { entry ->
                            Column(
                                Modifier.width(142.dp).clickable { selectedAlbum = entry }
                            ) {
                                MusicArtwork(Modifier.fillMaxWidth().height(142.dp), large = true, artworkUrl = entry.poster)
                                Spacer(Modifier.height(8.dp))
                                Text(entry.name, color = MusicText, fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold, maxLines = 2,
                                    overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(3.dp))
                                Text(entry.addonName, color = MusicMuted, fontSize = 10.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                item { MusicSectionHeading("All results", "${catalogState.entries.size} ITEMS") }
                items(catalogState.entries, key = { "${it.addonId}|${it.id}" }) { entry ->
                    MusicCatalogRow(
                        title = entry.name,
                        subtitle = entry.addonName + " · " + entry.catalogName,
                        description = entry.description,
                        onClick = { selectedAlbum = entry },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("↓", color = MusicAccent, fontSize = 20.sp,
                                    modifier = Modifier.clickable {
                                        scope.launch {
                                            downloadFeedback = when (MusicCatalogRepository.download(entry)) {
                                                DownloadEnqueueResult.Started -> "Download started: ${entry.name}"
                                                DownloadEnqueueResult.Replaced -> "Download restarted: ${entry.name}"
                                                DownloadEnqueueResult.MissingUrl -> "This add-on did not provide a direct audio file."
                                                DownloadEnqueueResult.UnsupportedFormat -> "This audio format cannot be downloaded."
                                            }
                                        }
                                    }.padding(10.dp))
                                Text("+", color = MusicAccent, fontSize = 22.sp,
                                    modifier = Modifier.clickable {
                                        MusicPlaylistRepository.load()
                                        val playlist = MusicPlaylistRepository.playlists.value.firstOrNull()
                                            ?: MusicPlaylistRepository.create("Favorites")
                                        playlist?.let {
                                            MusicPlaylistRepository.addTrack(
                                                it.id,
                                                MusicPlaylistTrack("${entry.addonId}:${entry.id}", entry.name, entry.addonName, entry.poster),
                                            )
                                            downloadFeedback = "Added to ${it.name}"
                                        }
                                    }.padding(8.dp))
                            }
                        },
                    )
                }
            }
        }
        downloadFeedback?.let { message -> item { Text(message, color = MusicAccent, fontSize = 11.sp) } }
        catalogState.error?.let { message -> item { Text(message, color = Color(0xFFE6A09A), fontSize = 11.sp) } }
            }
        }
    }
}

@Composable
private fun MusicAlbumContentsScreen(
    entry: MusicCatalogEntry,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tracks by remember(entry.id, entry.addonId) {
        mutableStateOf<List<com.nuvio.app.features.music.MusicQueueTrack>>(emptyList())
    }
    var loading by remember(entry.id, entry.addonId) { mutableStateOf(true) }
    var error by remember(entry.id, entry.addonId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(entry.id, entry.addonId) {
        loading = true
        error = null
        runCatching { MusicCatalogRepository.tracks(entry) }
            .onSuccess { tracks = it }
            .onFailure { error = it.message ?: "Could not load this album." }
        loading = false
        if (tracks.isEmpty() && error == null) {
            error = "This album did not provide any playable tracks."
        }
    }

    Column(
        modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF342035), MusicBackground, MusicBackground)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(Color(0x22FFFFFF))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Text("‹", color = MusicText, fontSize = 29.sp) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("YOUR MUSIC", color = MusicMuted, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("ALBUM", color = MusicText, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("•••", color = MusicMuted, fontSize = 18.sp)
        }

        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MusicArtwork(Modifier.size(174.dp), large = true, artworkUrl = entry.poster)
            Spacer(Modifier.width(17.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.name, color = MusicText, fontSize = 25.sp, lineHeight = 29.sp,
                    fontWeight = FontWeight.ExtraBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(9.dp))
                Text(entry.addonName, color = MusicMuted, fontSize = 13.sp)
                Spacer(Modifier.height(7.dp))
                Text(if (loading) "Loading tracklist…" else "\${tracks.size} tracks",
                    color = MusicAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        entry.description?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(17.dp))
            Text(it, color = MusicMuted, fontSize = 12.sp, lineHeight = 17.sp,
                maxLines = 3, overflow = TextOverflow.Ellipsis)
        }

        Spacer(Modifier.height(22.dp))
        AnimatedVisibility(
            visible = !loading && tracks.isNotEmpty(),
            enter = fadeIn(tween(220)) + slideInVertically(
                animationSpec = tween(260), initialOffsetY = { it / 8 },
            ),
        ) {
            Surface(
                color = MusicAccent, shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).clickable {
                    scope.launch {
                        if (MusicCatalogRepository.playTrackList(tracks)) onOpenNowPlaying()
                    }
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Text("▶", color = MusicBackground, fontSize = 14.sp)
                    Spacer(Modifier.width(10.dp))
                    Text("PLAY ALBUM", color = MusicBackground, fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                }
            }
        }

        Spacer(Modifier.height(27.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("TRACKLIST", color = MusicMuted, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(4.dp))
                Text("Album tracks", color = MusicText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            if (!loading && tracks.isNotEmpty()) {
                Text("\${tracks.size} SONGS", color = MusicMuted, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
        Spacer(Modifier.height(11.dp))

        when {
            loading -> MusicEmptyState("Loading album", "Fetching the tracklist from \${entry.addonName}.")
            tracks.isEmpty() -> MusicEmptyState(
                "Tracklist unavailable", error ?: "The add-on returned no tracks for this album."
            )
            else -> tracks.forEachIndexed { index, track ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                        .background(if (index % 2 == 0) MusicSurface else Color.Transparent)
                        .clickable {
                            scope.launch {
                                if (MusicCatalogRepository.playTrackList(tracks, index)) onOpenNowPlaying()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text((index + 1).toString().padStart(2, '0'), color = MusicMuted,
                        fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = MusicText, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(track.artist, color = MusicMuted, fontSize = 10.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("▶", color = MusicAccent, fontSize = 12.sp)
                }
                Spacer(Modifier.height(5.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
internal fun MusicLibraryScreen(onOpenNowPlaying: () -> Unit, modifier: Modifier = Modifier) {
    var selectedFilter by remember { mutableIntStateOf(0) }
    var newPlaylistName by remember { mutableStateOf("") }
    val filters = listOf("PLAYLISTS", "ALBUMS", "DOWNLOADS")
    val playlists by MusicPlaylistRepository.playlists.collectAsStateWithLifecycle()
    val downloads by DownloadsRepository.uiState.collectAsStateWithLifecycle()
    val sampleAlbums = listOf(
        "Your saved albums" to "Albums added from music sources",
        "Soundtrack collection" to "Music you want to revisit",
    )

    LaunchedEffect(Unit) {
        MusicPlaylistRepository.load()
        DownloadsRepository.ensureLoaded()
    }

    Column(modifier.fillMaxSize().background(MusicBackground).padding(horizontal = 20.dp, vertical = 24.dp)) {
        Text("YOUR COLLECTION", color = MusicMuted, fontSize = 10.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        Spacer(Modifier.height(5.dp))
        Text("Library", color = MusicText, fontSize = 29.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEachIndexed { index, label ->
                MusicFilterPill(label, selectedFilter == index) { selectedFilter = index }
            }
        }
        Spacer(Modifier.height(20.dp))
        when (selectedFilter) {
            0 -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text("New playlist name") },
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = MusicAccent, shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable {
                            if (MusicPlaylistRepository.create(newPlaylistName) != null) newPlaylistName = ""
                        }
                    ) {
                        Text("Create", color = MusicBackground, fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                .background(MusicSurface).padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MusicArtwork(Modifier.size(52.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(playlist.name, color = MusicText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${playlist.tracks.size} tracks", color = MusicMuted, fontSize = 11.sp)
                                }
                                Text("×", color = MusicMuted, fontSize = 20.sp,
                                    modifier = Modifier.clickable { MusicPlaylistRepository.remove(playlist.id) }.padding(6.dp))
                            }
                            playlist.tracks.forEach { track ->
                                Row(
                                    Modifier.fillMaxWidth().clickable(onClick = onOpenNowPlaying).padding(vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    MusicArtwork(Modifier.size(42.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(track.title, color = MusicText, fontSize = 13.sp,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(track.artist, color = MusicMuted, fontSize = 10.sp, maxLines = 1)
                                    }
                                    Text("−", color = MusicMuted, fontSize = 18.sp,
                                        modifier = Modifier.clickable { MusicPlaylistRepository.removeTrack(playlist.id, track.id) }.padding(7.dp))
                                }
                            }
                        }
                    }
                    if (playlists.isEmpty()) item {
                        MusicEmptyState("Your library starts here", "Create a playlist, then use + on a catalog item to add music.")
                    }
                }
            }
            1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(sampleAlbums) { (title, subtitle) ->
                    MusicCatalogRow(title, subtitle, onClick = onOpenNowPlaying)
                }
            }
            else -> {
                val musicDownloads = downloads.items.filter { it.contentType == "music" }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(musicDownloads, key = { it.id }) { item ->
                        MusicCatalogRow(
                            title = item.title,
                            subtitle = item.streamSubtitle ?: item.providerName,
                            description = item.status.name,
                            onClick = onOpenNowPlaying,
                        )
                    }
                    if (musicDownloads.isEmpty()) item {
                        MusicEmptyState("Nothing downloaded yet", "Music saved for offline listening will appear here.")
                    }
                }
            }
        }
    }
}

@Composable
internal fun MusicMiniPlayer(onClick: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(Unit) {
        while (true) {
            MusicPlaybackRepository.refreshProgress()
            delay(500)
        }
    }
    val playbackState by MusicPlaybackRepository.state.collectAsStateWithLifecycle()
    val progress = if (playbackState.durationMs > 0L)
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    else 0f

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF2B1D2F), MusicSurfaceRaised)))
            .pointerInput(onClick) {
                var upwardDrag = 0f
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        if (dragAmount < 0f) upwardDrag += dragAmount else upwardDrag = 0f
                        if (upwardDrag < -12f) change.consume()
                    },
                    onDragEnd = {
                        if (upwardDrag < -34f) onClick()
                        upwardDrag = 0f
                    },
                    onDragCancel = { upwardDrag = 0f },
                )
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MusicArtwork(Modifier.size(46.dp), artworkUrl = playbackState.artwork)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(playbackState.title, color = MusicText, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(playbackState.artist, color = MusicMuted, fontSize = 10.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("↶", color = MusicMuted, fontSize = 17.sp,
                modifier = Modifier.clickable { MusicPlaybackRepository.previous() }
                    .padding(horizontal = 5.dp, vertical = 8.dp))
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(MusicAccent)
                    .clickable { MusicPlaybackRepository.togglePlayback() },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (playbackState.isPlaying) "Ⅱ" else "▶", color = MusicBackground,
                    fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text("↷", color = MusicMuted, fontSize = 17.sp,
                modifier = Modifier.clickable { MusicPlaybackRepository.next() }
                    .padding(horizontal = 5.dp, vertical = 8.dp))
        }
        Spacer(Modifier.height(9.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color(0xFF554957))) {
            Box(Modifier.fillMaxWidth(progress).height(3.dp).clip(CircleShape).background(MusicAccent))
        }
    }
}

@Composable
internal fun MusicNowPlayingScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(Unit) {
        while (true) {
            MusicPlaybackRepository.refreshProgress()
            delay(500)
        }
    }
    val playbackState by MusicPlaybackRepository.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var downloadFeedback by remember { mutableStateOf<String?>(null) }
    var showQueue by remember { mutableStateOf(true) }
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF281827), MusicBackground, MusicBackground)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("⌄", color = MusicText, fontSize = 30.sp,
                modifier = Modifier.clickable(onClick = onBack).padding(end = 10.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("NOW PLAYING", color = MusicMuted, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(
                    when {
                        playbackState.isBuffering -> "LOADING TRACK"
                        playbackState.queue.isEmpty() -> "QUEUE EMPTY"
                        else -> "TRACK ${playbackState.currentIndex + 1} OF ${playbackState.queue.size}"
                    },
                    color = MusicAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.weight(1f))
            Text("☷", color = if (showQueue) MusicAccent else MusicText, fontSize = 21.sp,
                modifier = Modifier.clickable { showQueue = !showQueue }.padding(8.dp))
        }

        Spacer(Modifier.height(18.dp))
        MusicArtwork(
            Modifier.fillMaxWidth().aspectRatio(1f),
            large = true,
            artworkUrl = playbackState.artwork,
        )
        Spacer(Modifier.height(22.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    playbackState.title, color = MusicText, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    playbackState.artist, color = MusicMuted, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "↓",
                color = MusicAccent,
                fontSize = 23.sp,
                modifier = Modifier.clickable {
                    playbackState.sourceUrl?.let { url ->
                        scope.launch {
                            downloadFeedback = when (DownloadsRepository.enqueueMusic(
                                trackId = "music:now-playing:" + url.hashCode(),
                                title = playbackState.title,
                                artist = playbackState.artist,
                                addonName = "Music Add-on",
                                sourceUrl = url,
                                poster = playbackState.artwork,
                            )) {
                                DownloadEnqueueResult.Started -> "Download started"
                                DownloadEnqueueResult.Replaced -> "Download restarted"
                                DownloadEnqueueResult.MissingUrl -> "No downloadable audio URL"
                                DownloadEnqueueResult.UnsupportedFormat -> "Unsupported audio format"
                            }
                        }
                    }
                }.padding(start = 12.dp),
            )
            Text(
                when {
                    playbackState.isBuffering -> "LOADING AUDIO…"
                    playbackState.isPlaying -> "PLAYING"
                    playbackState.sourceUrl != null -> "PAUSED"
                    else -> "NOTHING PLAYING"
                },
                color = if (playbackState.isPlaying) MusicAccent else MusicMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.height(18.dp))
        Slider(
            value = progress,
            onValueChange = { fraction ->
                if (playbackState.durationMs > 0L) {
                    MusicPlaybackRepository.seekTo((fraction * playbackState.durationMs).toLong())
                }
            },
            enabled = playbackState.durationMs > 0L,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMusicTime(playbackState.positionMs), color = MusicMuted, fontSize = 11.sp)
            Text(formatMusicTime(playbackState.durationMs), color = MusicMuted, fontSize = 11.sp)
        }

        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (playbackState.shuffleEnabled) "⇄" else "⇄",
                color = if (playbackState.shuffleEnabled) MusicAccent else MusicMuted,
                fontSize = 23.sp,
                modifier = Modifier.clickable { MusicPlaybackRepository.toggleShuffle() }.padding(8.dp),
            )
            Text("|◀", color = MusicText, fontSize = 27.sp,
                modifier = Modifier.clickable { MusicPlaybackRepository.previous() }.padding(8.dp))
            Box(
                Modifier.size(68.dp).clip(CircleShape).background(MusicAccent)
                    .clickable { MusicPlaybackRepository.togglePlayback() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when {
                        playbackState.isBuffering -> "…"
                        playbackState.isPlaying -> "Ⅱ"
                        else -> "▶"
                    },
                    color = MusicBackground, fontSize = 29.sp, fontWeight = FontWeight.Bold,
                )
            }
            Text("▶|", color = MusicText, fontSize = 27.sp,
                modifier = Modifier.clickable { MusicPlaybackRepository.next() }.padding(8.dp))
            Text(
                when (playbackState.repeatMode) { 1 -> "↻¹"; 2 -> "↻"; else -> "↻" },
                color = if (playbackState.repeatMode == 0) MusicMuted else MusicAccent,
                fontSize = 23.sp,
                modifier = Modifier.clickable { MusicPlaybackRepository.cycleRepeatMode() }.padding(8.dp),
            )
        }

        downloadFeedback?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MusicAccent, fontSize = 11.sp)
        }
        playbackState.error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = Color(0xFFE6A09A), fontSize = 11.sp)
        }

        if (showQueue) {
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("UP NEXT", color = MusicMuted, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                Spacer(Modifier.weight(1f))
                Text("${playbackState.queue.size} TRACKS", color = MusicMuted, fontSize = 10.sp)
            }
            Spacer(Modifier.height(8.dp))
            if (playbackState.queue.isEmpty()) {
                MusicEmptyState("Queue is empty", "Choose a track from a music source to start listening.")
            } else {
                playbackState.queue.forEachIndexed { index, track ->
                    val isCurrent = index == playbackState.currentIndex
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent) MusicSurfaceRaised else Color.Transparent)
                            .clickable { MusicPlaybackRepository.playAt(index) }
                            .padding(horizontal = 9.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MusicArtwork(Modifier.size(42.dp), artworkUrl = track.artwork)
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(track.title, color = if (isCurrent) MusicAccent else MusicText,
                                fontSize = 12.sp, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, color = MusicMuted, fontSize = 10.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (isCurrent) Text(if (playbackState.isPlaying) "♫" else "Ⅱ",
                            color = MusicAccent, fontSize = 17.sp)
                        else Text("▶", color = MusicMuted, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(22.dp))
    }
}

private fun formatMusicTime(milliseconds: Long): String {
    if (milliseconds <= 0L) return "0:00"
    val totalSeconds = milliseconds / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:" + seconds.toString().padStart(2, '0')
}

@Composable
private fun MusicSectionHeading(title: String, eyebrow: String) {
    Column {
        Text(eyebrow, color = MusicMuted, fontSize = 9.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(3.dp))
        Text(title, color = MusicText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MusicFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) MusicAccent else MusicSurface,
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.clip(RoundedCornerShape(30.dp)).clickable(onClick = onClick),
    ) {
        Text(label, color = if (selected) MusicBackground else MusicMuted, fontSize = 9.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp))
    }
}

@Composable
private fun MusicCatalogRow(
    title: String,
    subtitle: String,
    description: String? = null,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
            .background(MusicSurface).clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusicArtwork(Modifier.size(51.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = MusicText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = MusicMuted, fontSize = 10.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(3.dp))
                Text(it, color = MusicMuted, fontSize = 10.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun MusicEmptyState(title: String, detail: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
            .background(MusicSurface).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("♫", color = MusicAccent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(title, color = MusicText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(detail, color = MusicMuted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun MusicArtwork(modifier: Modifier = Modifier, large: Boolean = false, artworkUrl: String? = null) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(if (large) 24.dp else 12.dp)).background(
            Brush.linearGradient(
                listOf(Color(0xFF8A4C6D), Color(0xFF4B2C4D), Color(0xFF211A2B))
            )
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = "Album artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                Modifier.fillMaxSize().padding(if (large) 22.dp else 7.dp)
                    .clip(RoundedCornerShape(if (large) 20.dp else 9.dp))
                    .background(Color(0x16FFFFFF)),
                contentAlignment = Alignment.Center,
            ) {
                Text("♫", color = MusicAccent, fontSize = if (large) 100.sp else 28.sp,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}
