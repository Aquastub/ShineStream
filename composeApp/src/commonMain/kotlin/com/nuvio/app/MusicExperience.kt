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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    Column(
        modifier = modifier.fillMaxSize().background(MusicBackground).padding(horizontal = 22.dp, vertical = 26.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SHINESTREAM", color = MusicAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
            Text("♫", color = MusicMuted, fontSize = 24.sp)
        }
        Spacer(Modifier.height(36.dp))
        Text("Your music starts here.", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Add catalogs to fill your listening space.", color = MusicMuted, fontSize = 14.sp)
        Spacer(Modifier.height(28.dp))
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF25352A), Color(0xFF18231D), Color(0xFF141916))),
                ).clickable(onClick = onOpenNowPlaying),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("♫", color = MusicAccent, fontSize = 54.sp)
                Spacer(Modifier.height(14.dp))
                Text("THIS IS WHERE CATALOGS GO", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(7.dp))
                Text("Connect a music catalog to get started", color = MusicMuted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("RECENTLY PLAYED", color = MusicMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        Spacer(Modifier.height(8.dp))
        Text("Your recent albums and tracks will appear here.", color = MusicMuted, fontSize = 13.sp)
        Spacer(Modifier.height(104.dp))
    }
}

@Composable
internal fun MusicLibraryScreen(onOpenNowPlaying: () -> Unit, modifier: Modifier = Modifier) {
    var selectedFilter by remember { mutableIntStateOf(0) }
    val filters = listOf("PLAYLISTS", "ALBUMS", "DOWNLOADS")
    val tracks = listOf(
        "Knuckles' Chaotix" to "Sega · Original Soundtrack",
        "Stardust Speedway" to "Sonic CD · Soundtrack",
        "Quartz Quadrant" to "Sonic CD · Soundtrack",
        "Palmtree Panic" to "Sonic CD · Soundtrack",
    )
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
        Text(if (selectedFilter == 0) "YOUR PLAYLISTS" else if (selectedFilter == 1) "YOUR ALBUMS" else "OFFLINE MUSIC", color = MusicMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(tracks) { (title, subtitle) ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MusicSurface)
                        .clickable(onClick = onOpenNowPlaying).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtwork(Modifier.size(54.dp))
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(subtitle, color = MusicMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("•••", color = MusicMuted, fontSize = 18.sp)
                }
            }
        }
        Spacer(Modifier.height(100.dp))
    }
}

@Composable
internal fun MusicMiniPlayer(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF222B25))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AlbumArtwork(Modifier.size(42.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Knuckles' Chaotix", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("Sega · Sega 32X", color = MusicMuted, fontSize = 10.sp, maxLines = 1)
            }
            Text("◀", color = Color.White, fontSize = 17.sp, modifier = Modifier.padding(horizontal = 9.dp))
            Text("Ⅱ", color = MusicAccent, fontSize = 19.sp, modifier = Modifier.padding(horizontal = 9.dp))
            Text("▶", color = Color.White, fontSize = 17.sp, modifier = Modifier.padding(horizontal = 9.dp))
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
        modifier = modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF29392D), MusicBackground, MusicBackground)),
        ).padding(horizontal = 24.dp, vertical = 18.dp),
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
