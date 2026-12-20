package com.gopakpak.learn.puzzle

import android.util.LruCache
import androidx.annotation.VisibleForTesting
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Cache memori LRU bersama untuk thumbnail gambar puzzle (Tahap budaya & Foto pribadi).
 * Tidak melakukan recycle pada entry yang keluar agar referensi Composable aktif tetap aman.
 */
object PuzzleThumbnailCache {

    private const val MIN_CACHE_BYTES = 2L * 1024L * 1024L
    private const val MAX_CACHE_BYTES = 12L * 1024L * 1024L

    private fun computeMaxSizeKb(): Int {
        val maxMemBytes = Runtime.getRuntime().maxMemory().coerceAtLeast(MIN_CACHE_BYTES)
        val budgetBytes = (maxMemBytes / 16L).coerceIn(MIN_CACHE_BYTES, MAX_CACHE_BYTES)
        return (budgetBytes / 1024L).toInt().coerceAtLeast(1024)
    }

    private val lock = Any()
    private var cache: LruCache<String, ImageBitmap> = createCache(computeMaxSizeKb())

    private fun createCache(maxSizeKb: Int): LruCache<String, ImageBitmap> =
        object : LruCache<String, ImageBitmap>(maxSizeKb.coerceAtLeast(1)) {
            override fun sizeOf(key: String, value: ImageBitmap): Int {
                val bytes = value.width.toLong().coerceAtLeast(1L) *
                    value.height.toLong().coerceAtLeast(1L) * 4L
                return (bytes / 1024L).toInt().coerceAtLeast(1)
            }
        }

    fun get(key: String): ImageBitmap? = synchronized(lock) {
        cache.get(key)
    }

    fun put(key: String, bitmap: ImageBitmap) {
        synchronized(lock) {
            cache.put(key, bitmap)
        }
    }

    fun invalidate(key: String) {
        synchronized(lock) {
            cache.remove(key)
        }
    }

    fun invalidatePrefix(prefix: String) {
        synchronized(lock) {
            val keys = cache.snapshot().keys.filter { it.startsWith(prefix) }
            keys.forEach { cache.remove(it) }
        }
    }

    fun clear() {
        synchronized(lock) {
            cache.evictAll()
        }
    }

    fun sizeKb(): Int = synchronized(lock) { cache.size() }

    fun maxSizeKb(): Int = synchronized(lock) { cache.maxSize() }

    @VisibleForTesting
    internal fun resetWithMaxSizeKbForTest(maxSizeKb: Int) {
        synchronized(lock) {
            cache.evictAll()
            cache = createCache(maxSizeKb)
        }
    }

    @VisibleForTesting
    internal fun restoreDefaultCapacityForTest() {
        synchronized(lock) {
            cache.evictAll()
            cache = createCache(computeMaxSizeKb())
        }
    }
}
