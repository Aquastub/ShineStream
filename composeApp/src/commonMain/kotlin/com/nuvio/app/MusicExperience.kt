package com.nuvio.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.music.MusicCatalogRepository
import com.nuvio.app.features.downloads.DownloadEnqueueResult
import com.nuvio.app.features.downloads.DownloadsRepository
import com.nuvio.app.features.music.MusicPlaylistRepository
import com.nuvio.app.features.music.MusicPlaylistTrack
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MusicBackground = Color(0xFF101311)
private val MusicSurface = Color(0xFF1A211D)
private val MusicMuted = Color(0xFF9AA69D)
private val MusicAccent = Color(0xFFB8E986)

@Composable
internal fun MusicHomeScreen(onOpenNowPlaying: () -> Unit, modifier: Modifier = Modifier) {
    var search by remember { mutableStateOf("") }
    val catalogState by MusicCatalogRepository.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var downloadFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        MusicPlaylistRepository.load()
        MusicCatalogRepository.load()
    }

    Column(
        modifier = modifier.fillMaxSize().background(MusicBackground).padding(horizontal = 22.dp, vertical = 24.dp),
    ) {
        Text("HOME", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Search music catalogs") },
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { scope.launch { MusicCatalogRepository.load(search.trim()) } }) {
                Text("Search")
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("ADD-ON CATALOGS", color = MusicMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(12.dp))
        when {
            catalogState.loading -> Text("Loading catalogs…", color = MusicMuted, fontSize = 13.sp)
            !catalogState.hasCatalogs -> Text(
                "No music catalogs yet. Install a music add-on in Settings → Add-ons.",
                color = MusicMuted,
                fontSize = 13.sp,
            )
            catalogState.entries.isEmpty() -> Text(
                if (search.isBlank()) "Search to load catalogs that require a query." else "No results found.",
                color = MusicMuted,
                fontSize = 13.sp,
            )
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(catalogState.entries, key = { "${it.addonId}|${it.id}" }) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MusicSurface)
                            .clickable(onClick = onOpenNowPlaying)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumArtwork(Modifier.size(54.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text(entry.addonName + " · " + entry.catalogName, color = MusicMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            entry.description?.let {
                                Spacer(Modifier.height(3.dp))
                                Text(it, color = MusicMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Button(onClick = {
                                scope.launch {
                                    downloadFeedback = when (MusicCatalogRepository.download(entry)) {
                                        DownloadEnqueueResult.Started -> "Download started: ${entry.name}"
                                        DownloadEnqueueResult.Replaced -> "Download restarted: ${entry.name}"
                                        DownloadEnqueueResult.MissingUrl -> "This add-on did not provide a direct audio file."
                                        DownloadEnqueueResult.UnsupportedFormat -> "This audio format cannot be downloaded."
                                    }
                                }
                            }) {
                                Text("↓")
                            }
                            Button(onClick = {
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
                            }) {
                                Text("+")
                            }
                        }
                    }
                }
            }
        }
        downloadFeedback?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MusicMuted, fontSize = 11.sp)
        }
        catalogState.error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = Color(0xFFE6A09A), fontSize = 11.sp)
        }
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
        "Knuckles' Chaotix" to "Sega · Original Soundtrack",
        "Stardust Speedway" to "Sonic CD · Soundtrack",
        "Quartz Quadrant" to "Sonic CD · Soundtrack",
        "Palmtree Panic" to "Sonic CD · Soundtrack",
    )

    LaunchedEffect(Unit) {
        MusicPlaylistRepository.load()
        DownloadsRepository.ensureLoaded()
    }

    Column(modifier.fillMaxSize().background(MusicBackground).padding(horizontal = 22.dp, vertical = 26.dp)) {
        Text("LIBRARY", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEachIndexed { index, label ->
                val selected = selectedFilter == index
                Surface(
                    color = if (selected) MusicAccent else MusicSurface,
                    shape = RoundedCornerShape(30.dp),
                    modifier = Modifier.clip(RoundedCornerShape(30.dp)).clickable { selectedFilter = index },
                ) {
                    Text(label, color = if (selected) MusicBackground else MusicMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            if (selectedFilter == 0) "YOUR PLAYLISTS" else if (selectedFilter == 1) "YOUR ALBUMS" else "OFFLINE MUSIC",
            color = MusicMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
        )
        Spacer(Modifier.height(12.dp))
        if (selectedFilter == 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Playlist name") },
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    if (MusicPlaylistRepository.create(newPlaylistName) != null) newPlaylistName = ""
                }) { Text("Create") }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(playlists, key = { it.id }) { playlist ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(MusicSurface).padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(playlist.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("${playlist.tracks.size} tracks", color = MusicMuted, fontSize = 11.sp)
                            }
                            Text("×", color = MusicMuted, fontSize = 20.sp, modifier = Modifier.clickable {
                                MusicPlaylistRepository.remove(playlist.id)
                            }.padding(horizontal = 8.dp))
                        }
                        playlist.tracks.forEach { track ->
                            Row(
                                Modifier.fillMaxWidth().clickable(onClick = onOpenNowPlaying).padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AlbumArtwork(Modifier.size(38.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artist, color = MusicMuted, fontSize = 10.sp, maxLines = 1)
                                }
                                Text("−", color = MusicMuted, modifier = Modifier.clickable {
                                    MusicPlaylistRepository.removeTrack(playlist.id, track.id)
                                }.padding(8.dp))
                            }
                        }
                    }
                }
                if (playlists.isEmpty()) item {
                    Text("Create a playlist, then use + on a catalog item to add it.", color = MusicMuted, fontSize = 13.sp)
                }
            }
        } else if (selectedFilter == 1) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(sampleAlbums) { (title, subtitle) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenNowPlaying).padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumArtwork(Modifier.size(48.dp))
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(subtitle, color = MusicMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        } else {
            val musicDownloads = downloads.items.filter { it.contentType == "music" }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(musicDownloads, key = { it.id }) { item ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumArtwork(Modifier.size(48.dp))
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.streamSubtitle ?: item.providerName, color = MusicMuted, fontSize = 11.sp, maxLines = 1)
                        }
                        Text(item.status.name, color = MusicAccent, fontSize = 10.sp)
                    }
                }
                if (musicDownloads.isEmpty()) item {
                    Text("Downloaded music will appear here.", color = MusicMuted, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(100.dp))
    }
}

@Composable
internal fun MusicMiniPlayer(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().background(MusicSurface)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AlbumArtwork(Modifier.size(42.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Knuckles' Chaotix", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("Sega · Sega 32X", color = MusicMuted, fontSize = 10.sp, maxLines = 1)
            }
            Text("↻", color = MusicMuted, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 5.dp))
            Text("◀", color = Color.White, fontSize = 17.sp, modifier = Modifier.padding(horizontal = 5.dp))
            Text("Ⅱ", color = MusicAccent, fontSize = 19.sp, modifier = Modifier.padding(horizontal = 5.dp))
            Text("▶", color = Color.White, fontSize = 17.sp, modifier = Modifier.padding(horizontal = 5.dp))
            Text("♪", color = MusicMuted, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 5.dp))
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).clip(CircleShape).background(Color(0xFF47534A))) {
            Box(Modifier.fillMaxWidth(0.36f).height(2.dp).background(MusicAccent))
        }
    }
}

@Composable
internal fun MusicNowPlayingScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    var progress by remember { mutableFloatStateOf(0.36f) }
    var volume by remember { mutableFloatStateOf(0.72f) }
    var playing by remember { mutableIntStateOf(1) }
    var loop by remember { mutableIntStateOf(0) }
    Column(
        modifier = modifier.fillMaxSize().background(MusicBackground)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("⌄", color = Color.White, fontSize = 30.sp, modifier = Modifier.clickable(onClick = onBack))
            Spacer(Modifier.weight(1f))
            Text("NOW PLAYING", color = MusicMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
            Text("•••", color = Color.White, fontSize = 20.sp)
        }
        Spacer(Modifier.weight(1f))
        AlbumArtwork(Modifier.fillMaxWidth().padding(horizontal = 16.dp).weight(4f))
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Knuckles' Chaotix", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Text("Sega · Knuckles' Chaotix Original Soundtrack", color = MusicMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("♡", color = MusicAccent, fontSize = 28.sp)
        }
        Spacer(Modifier.height(18.dp))
        Slider(value = progress, onValueChange = { progress = it })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("00:00", color = MusicMuted, fontSize = 10.sp)
            Text("03:42", color = MusicMuted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Text("↻", color = if (loop == 1) MusicAccent else MusicMuted, fontSize = 22.sp, modifier = Modifier.clickable { loop = 1 - loop })
            Text("◀|", color = Color.White, fontSize = 25.sp)
            Text(if (playing == 1) "Ⅱ" else "▶", color = MusicAccent, fontSize = 38.sp, modifier = Modifier.clickable { playing = 1 - playing })
            Text("|▶", color = Color.White, fontSize = 25.sp)
            Text("⇄", color = MusicMuted, fontSize = 22.sp)
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("♪", color = MusicMuted, fontSize = 17.sp)
            Slider(value = volume, onValueChange = { volume = it }, modifier = Modifier.weight(1f))
            Text("100%", color = MusicMuted, fontSize = 10.sp)
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun AlbumArtwork(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(18.dp)).background(
            Brush.linearGradient(listOf(Color(0xFFB6D77E), Color(0xFF375C43), Color(0xFF1C2921))),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Text("♫", color = Color(0xFF102017), fontSize = 76.sp, fontWeight = FontWeight.Bold)
    }
}
