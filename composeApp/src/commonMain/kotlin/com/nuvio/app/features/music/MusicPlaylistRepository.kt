package com.nuvio.app.features.music

import com.nuvio.app.features.library.LibraryDisplaySettingsStorage
import com.nuvio.app.features.profiles.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

@Serializable
data class MusicPlaylistTrack(
    val id: String,
    val title: String,
    val artist: String,
    val poster: String? = null,
)

@Serializable
data class MusicPlaylist(
    val id: String,
    val name: String,
    val tracks: List<MusicPlaylistTrack> = emptyList(),
)

object MusicPlaylistRepository {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mutablePlaylists = MutableStateFlow<List<MusicPlaylist>>(emptyList())
    val playlists: StateFlow<List<MusicPlaylist>> = mutablePlaylists.asStateFlow()
    private var loadedProfileId: Int? = null

    fun load() {
        val profileId = ProfileRepository.activeProfileId
        if (loadedProfileId == profileId) return
        loadedProfileId = profileId
        mutablePlaylists.value = runCatching {
            json.decodeFromString<List<MusicPlaylist>>(
                LibraryDisplaySettingsStorage.loadMusicPlaylists().orEmpty(),
            )
        }.getOrDefault(emptyList())
    }

    fun create(name: String): MusicPlaylist? {
        load()
        val normalized = name.trim().take(64)
        if (normalized.isBlank()) return null
        val id = "playlist_${normalized.hashCode().toUInt().toString(16)}_${mutablePlaylists.value.size}"
        val playlist = MusicPlaylist(id = id, name = normalized)
        mutablePlaylists.value = mutablePlaylists.value + playlist
        persist()
        return playlist
    }

    fun remove(playlistId: String) {
        load()
        mutablePlaylists.value = mutablePlaylists.value.filterNot { it.id == playlistId }
        persist()
    }

    fun addTrack(playlistId: String, track: MusicPlaylistTrack) {
        load()
        mutablePlaylists.value = mutablePlaylists.value.map { playlist ->
            if (playlist.id != playlistId || playlist.tracks.any { it.id == track.id }) playlist
            else playlist.copy(tracks = playlist.tracks + track)
        }
        persist()
    }

    fun removeTrack(playlistId: String, trackId: String) {
        load()
        mutablePlaylists.value = mutablePlaylists.value.map { playlist ->
            if (playlist.id == playlistId) playlist.copy(tracks = playlist.tracks.filterNot { it.id == trackId })
            else playlist
        }
        persist()
    }

    private fun persist() {
        LibraryDisplaySettingsStorage.saveMusicPlaylists(
            json.encodeToString(mutablePlaylists.value),
        )
    }
}
