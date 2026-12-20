package com.nuvio.app.features.music

import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.addons.fetchAddonResponseText
import com.nuvio.app.features.downloads.DownloadEnqueueResult
import com.nuvio.app.features.downloads.DownloadsRepository
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class MusicCatalogEntry(
    val id: String,
    val name: String,
    val description: String? = null,
    val poster: String? = null,
    val background: String? = null,
    val addonName: String,
    val addonId: String,
    val addonManifestUrl: String,
    val catalogName: String,
)

data class MusicCatalogState(
    val entries: List<MusicCatalogEntry> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val hasCatalogs: Boolean = false,
)

object MusicCatalogRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutableState = MutableStateFlow(MusicCatalogState())
    val state: StateFlow<MusicCatalogState> = mutableState.asStateFlow()

    suspend fun load(search: String = "") = withContext(Dispatchers.Default) {
        AddonRepository.initialize()
        AddonRepository.uiState.first { state -> state.addons.none { it.enabled && it.isRefreshing } }
        val addons = AddonRepository.uiState.value.addons
            .filter { it.enabled && it.manifest != null }
        val catalogs = addons.flatMap { addon ->
            addon.manifest!!.catalogs
                .filter { it.type.equals("music", ignoreCase = true) }
                .map { addon to it }
        }
        mutableState.value = MusicCatalogState(
            loading = true,
            hasCatalogs = catalogs.isNotEmpty(),
        )
        val results = mutableListOf<MusicCatalogEntry>()
        val errors = mutableListOf<String>()

        catalogs.forEach { (addon, catalog) ->
            val requiredExtras = catalog.extra.filter { it.isRequired }
            if (requiredExtras.any { it.name != "search" }) return@forEach
            if (requiredExtras.any { it.name == "search" } && search.isBlank()) return@forEach

            val extraValues = buildList {
                if (catalog.extra.any { it.name == "search" } && search.isNotBlank()) {
                    add("search=${search.encodeURLParameter()}")
                }
            }
            val base = addon.manifestUrl.substringBeforeLast('/') + "/"
            val path = buildString {
                append(base)
                append("catalog/music/")
                append(catalog.id.encodeURLParameter())
                if (extraValues.isNotEmpty()) {
                    append("/")
                    append(extraValues.joinToString("&"))
                }
                append(".json")
            }

            runCatching {
                val payload = fetchAddonResponseText(path)
                val metas = json.parseToJsonElement(payload).jsonObject["metas"]?.jsonArray.orEmpty()
                metas.forEach { element ->
                    val meta = element.jsonObject
                    fun value(key: String): String? = meta[key]?.jsonPrimitive?.content
                        ?.takeIf { it.isNotBlank() && it != "null" }
                    val id = value("id") ?: return@forEach
                    val name = value("name") ?: return@forEach
                    results += MusicCatalogEntry(
                        id = id,
                        name = name,
                        description = value("description"),
                        poster = value("poster"),
                        background = value("background"),
                        addonName = addon.manifest?.name ?: addon.displayTitle,
                        addonId = addon.manifest?.id ?: addon.manifestUrl,
                        addonManifestUrl = addon.manifestUrl,
                        catalogName = catalog.name,
                    )
                }
            }.onFailure { error ->
                errors += "${catalog.name}: ${error.message ?: "Catalog request failed"}"
            }
        }

        mutableState.value = MusicCatalogState(
            entries = results.distinctBy { "${it.addonId}|${it.id}" },
            loading = false,
            error = errors.firstOrNull(),
            hasCatalogs = catalogs.isNotEmpty(),
        )
    }
    private suspend fun resolveStreams(entry: MusicCatalogEntry): List<kotlinx.serialization.json.JsonObject> =
        withContext(Dispatchers.Default) {
            val addon = AddonRepository.uiState.value.addons
                .firstOrNull { it.manifestUrl == entry.addonManifestUrl && it.enabled }
                ?: return@withContext emptyList()
            val base = addon.manifestUrl.substringBeforeLast('/') + "/"
            val requestUrl = base + "stream/music/" + entry.id.encodeURLParameter() + ".json"
            val payload = runCatching { fetchAddonResponseText(requestUrl) }.getOrNull()
                ?: return@withContext emptyList()
            runCatching {
                json.parseToJsonElement(payload).jsonObject["streams"]?.jsonArray
                    ?.mapNotNull { it as? kotlinx.serialization.json.JsonObject }
                    .orEmpty()
            }.getOrDefault(emptyList())
        }

    suspend fun tracks(entry: MusicCatalogEntry): List<MusicQueueTrack> =
        resolveStreams(entry).mapNotNull { stream ->
            val url = stream["url"]?.jsonPrimitive?.content
                ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                ?: return@mapNotNull null
            val title = stream["title"]?.jsonPrimitive?.content
                ?: stream["name"]?.jsonPrimitive?.content ?: entry.name
            MusicQueueTrack(
                title = title,
                artist = entry.name,
                artwork = entry.poster,
                url = url,
            )
        }

    suspend fun play(entry: MusicCatalogEntry): Boolean {
        val tracks = tracks(entry)
        if (tracks.isEmpty()) return false
        MusicPlaybackRepository.playQueue(tracks)
        return MusicPlaybackRepository.state.value.sourceUrl == tracks.first().url
    }

    suspend fun playTrackList(tracks: List<MusicQueueTrack>, startIndex: Int = 0): Boolean {
        if (tracks.isEmpty()) return false
        MusicPlaybackRepository.playQueue(tracks)
        if (startIndex > 0) MusicPlaybackRepository.playAt(startIndex.coerceIn(0, tracks.lastIndex))
        return true
    }

    suspend fun download(entry: MusicCatalogEntry): DownloadEnqueueResult = withContext(Dispatchers.Default) {
        val streams = resolveStreams(entry)
        if (streams.isEmpty()) return@withContext DownloadEnqueueResult.MissingUrl
        var firstResult: DownloadEnqueueResult? = null
        streams.forEachIndexed { index, stream ->
            val url = stream["url"]?.jsonPrimitive?.content
                ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                ?: return@forEachIndexed
            val title = stream["title"]?.jsonPrimitive?.content
                ?: stream["name"]?.jsonPrimitive?.content ?: entry.name
            val result = DownloadsRepository.enqueueMusic(
                trackId = "${entry.addonId}:${entry.id}:$index",
                title = title,
                artist = entry.name,
                addonName = entry.addonName,
                sourceUrl = url,
                poster = entry.poster,
            )
            if (firstResult == null) firstResult = result
        }
        firstResult ?: DownloadEnqueueResult.MissingUrl
    }

}
