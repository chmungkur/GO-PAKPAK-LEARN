package com.gopakpak.learn.encyclopedia.data

import android.content.Context
import com.gopakpak.learn.encyclopedia.model.EncyclopediaManifest
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSongsCatalog
import com.gopakpak.learn.encyclopedia.model.EncyclopediaStoriesCatalog
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSupportingContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

object EncyclopediaContentLoader {

    private const val MANIFEST_ASSET_PATH = "encyclopedia/encyclopedia_manifest.json"
    private const val SUPPORTING_ASSET_PATH = "encyclopedia/encyclopedia_supporting.json"
    private const val STORIES_ASSET_PATH = "encyclopedia/encyclopedia_stories.json"
    private const val SONGS_ASSET_PATH = "encyclopedia/encyclopedia_songs.json"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    @Volatile
    private var cachedManifest: EncyclopediaManifest? = null

    @Volatile
    private var cachedSupporting: EncyclopediaSupportingContent? = null

    @Volatile
    private var cachedStories: EncyclopediaStoriesCatalog? = null

    @Volatile
    private var cachedSongs: EncyclopediaSongsCatalog? = null

    fun loadManifestSync(context: Context): EncyclopediaManifest {
        cachedManifest?.let { return it }
        synchronized(this) {
            cachedManifest?.let { return it }
            val raw = context.applicationContext.assets
                .open(MANIFEST_ASSET_PATH)
                .bufferedReader()
                .use { it.readText() }
            return json.decodeFromString<EncyclopediaManifest>(raw).also {
                cachedManifest = it
            }
        }
    }

    fun loadSupportingSync(context: Context): EncyclopediaSupportingContent {
        cachedSupporting?.let { return it }
        synchronized(this) {
            cachedSupporting?.let { return it }
            val raw = context.applicationContext.assets
                .open(SUPPORTING_ASSET_PATH)
                .bufferedReader()
                .use { it.readText() }
            return json.decodeFromString<EncyclopediaSupportingContent>(raw).also {
                cachedSupporting = it
            }
        }
    }

    fun loadStoriesSync(context: Context): EncyclopediaStoriesCatalog {
        cachedStories?.let { return it }
        synchronized(this) {
            cachedStories?.let { return it }
            val raw = context.applicationContext.assets
                .open(STORIES_ASSET_PATH)
                .bufferedReader()
                .use { it.readText() }
            return json.decodeFromString<EncyclopediaStoriesCatalog>(raw).also {
                cachedStories = it
            }
        }
    }

    fun loadSongsSync(context: Context): EncyclopediaSongsCatalog {
        cachedSongs?.let { return it }
        synchronized(this) {
            cachedSongs?.let { return it }
            val raw = context.applicationContext.assets
                .open(SONGS_ASSET_PATH)
                .bufferedReader()
                .use { it.readText() }
            return json.decodeFromString<EncyclopediaSongsCatalog>(raw).also {
                cachedSongs = it
            }
        }
    }

    suspend fun loadManifest(context: Context): EncyclopediaManifest = withContext(Dispatchers.IO) {
        loadManifestSync(context)
    }

    suspend fun loadSupporting(context: Context): EncyclopediaSupportingContent = withContext(Dispatchers.IO) {
        loadSupportingSync(context)
    }

    suspend fun loadStories(context: Context): EncyclopediaStoriesCatalog = withContext(Dispatchers.IO) {
        loadStoriesSync(context)
    }

    suspend fun loadSongs(context: Context): EncyclopediaSongsCatalog = withContext(Dispatchers.IO) {
        loadSongsSync(context)
    }
}
