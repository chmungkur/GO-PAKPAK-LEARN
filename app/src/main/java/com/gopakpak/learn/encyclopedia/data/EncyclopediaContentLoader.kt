package com.gopakpak.learn.encyclopedia.data

import android.content.Context
import com.gopakpak.learn.encyclopedia.model.EncyclopediaManifest
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSupportingContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

object EncyclopediaContentLoader {

    private const val MANIFEST_ASSET_PATH = "encyclopedia/encyclopedia_manifest.json"
    private const val SUPPORTING_ASSET_PATH = "encyclopedia/encyclopedia_supporting.json"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    @Volatile
    private var cachedManifest: EncyclopediaManifest? = null

    @Volatile
    private var cachedSupporting: EncyclopediaSupportingContent? = null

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

    suspend fun loadManifest(context: Context): EncyclopediaManifest = withContext(Dispatchers.IO) {
        loadManifestSync(context)
    }

    suspend fun loadSupporting(context: Context): EncyclopediaSupportingContent = withContext(Dispatchers.IO) {
        loadSupportingSync(context)
    }
}
