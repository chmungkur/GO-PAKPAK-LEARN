package com.gopakpak.learn.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import com.gopakpak.learn.ui.components.MonotonicClock
import com.gopakpak.learn.ui.components.SystemMonotonicClock

sealed interface ResolvedVoiceAsset {
    data class RawResource(val resId: Int, val name: String) : ResolvedVoiceAsset
    data class AssetFile(val assetPath: String) : ResolvedVoiceAsset
    data class Missing(val clipId: String, val searchedPaths: List<String>) : ResolvedVoiceAsset
}

fun interface VoiceOverAssetResolver {
    fun resolve(clip: GplVoiceClip): ResolvedVoiceAsset
}

class AndroidVoiceOverAssetResolver(context: Context) : VoiceOverAssetResolver {
    private val appContext = context.applicationContext
    private val cache = mutableMapOf<GplVoiceClip, ResolvedVoiceAsset>()

    override fun resolve(clip: GplVoiceClip): ResolvedVoiceAsset {
        cache[clip]?.let { return it }
        val resId = appContext.resources.getIdentifier(clip.rawResName, "raw", appContext.packageName)
        if (resId != 0) {
            return ResolvedVoiceAsset.RawResource(resId, clip.rawResName).also { cache[clip] = it }
        }
        val assetCandidates = listOf(
            clip.assetOggPath,
            clip.assetWavPath,
            "voice_over/${clip.clipId}.mp3"
        )
        for (path in assetCandidates) {
            val exists = runCatching {
                appContext.assets.openFd(path).use { true }
            }.getOrElse {
                runCatching {
                    appContext.assets.open(path).use { true }
                }.getOrDefault(false)
            }
            if (exists) {
                return ResolvedVoiceAsset.AssetFile(path).also { cache[clip] = it }
            }
        }
        return ResolvedVoiceAsset.Missing(
            clipId = clip.clipId,
            searchedPaths = listOf("res/raw/${clip.rawResName}") + assetCandidates
        ).also { cache[clip] = it }
    }
}

interface VoiceOverPlaybackBackend {
    fun play(
        asset: ResolvedVoiceAsset,
        volume: Float,
        onCompleted: () -> Unit,
        onError: () -> Unit
    ): Boolean

    fun updateVolume(volume: Float)
    fun stop()
    fun release()
}

/**
 * Backend offline berbasis MediaPlayer yang memakai AudioAttributes(USAGE_GAME, CONTENT_TYPE_SPEECH)
 * dan prepareAsync agar tidak memblokir UI thread maupun bertabrakan callback saat berhenti/rotasi.
 */
class AndroidMediaVoiceOverBackend(context: Context) : VoiceOverPlaybackBackend {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private var playbackGen: Long = 0L

    private val speechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    override fun play(
        asset: ResolvedVoiceAsset,
        volume: Float,
        onCompleted: () -> Unit,
        onError: () -> Unit
    ): Boolean {
        if (asset is ResolvedVoiceAsset.Missing) return false
        stopInternal()
        val myGen = ++playbackGen
        val safeVol = volume.coerceIn(0f, 1f)
        return try {
            val player = MediaPlayer().apply {
                setAudioAttributes(speechAttributes)
                when (asset) {
                    is ResolvedVoiceAsset.RawResource -> {
                        appContext.resources.openRawResourceFd(asset.resId).use { afd ->
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        }
                    }
                    is ResolvedVoiceAsset.AssetFile -> {
                        appContext.assets.openFd(asset.assetPath).use { afd ->
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        }
                    }
                    is ResolvedVoiceAsset.Missing -> return false
                }
                setVolume(safeVol, safeVol)
                setOnPreparedListener { mp ->
                    if (myGen != playbackGen || mediaPlayer !== mp) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    runCatching { mp.start() }.onFailure {
                        releaseIfCurrent(myGen, mp)
                        onError()
                    }
                }
                setOnCompletionListener { mp ->
                    val stillValid = releaseIfCurrent(myGen, mp)
                    if (stillValid) onCompleted()
                }
                setOnErrorListener { mp, _, _ ->
                    val stillValid = releaseIfCurrent(myGen, mp)
                    if (stillValid) onError()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
            true
        } catch (_: Throwable) {
            stopInternal()
            false
        }
    }

    override fun updateVolume(volume: Float) {
        val safeVol = volume.coerceIn(0f, 1f)
        runCatching {
            mediaPlayer?.setVolume(safeVol, safeVol)
        }
    }

    override fun stop() {
        stopInternal()
    }

    override fun release() {
        stopInternal()
    }

    private fun releaseIfCurrent(gen: Long, mp: MediaPlayer): Boolean {
        val matches = (gen == playbackGen && mediaPlayer === mp)
        if (matches) {
            mediaPlayer = null
        }
        runCatching { mp.release() }
        return matches
    }

    private fun stopInternal() {
        playbackGen++
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
    }
}

data class VoiceOverRequestItem(
    val clip: GplVoiceClip,
    val dedupKey: String? = null
)

data class VoiceOverEventRecord(
    val arenaKey: String,
    val clip: GplVoiceClip,
    val dedupKey: String?,
    val assetResolved: Boolean,
    val playedNow: Boolean
)

enum class VoiceOverTriggerStatus {
    PLAYING,
    QUEUED,
    ASSET_MISSING_SKIPPED,
    DISABLED,
    OUTSIDE_ARENA,
    ARENA_MISMATCH,
    DEDUP_SKIPPED,
    COOLDOWN_SKIPPED,
    DROPPED_BY_PRIORITY
}

/**
 * Mesin Voice Over terpusat untuk seluruh 7 arena game GO PAKPAK LEARN:
 * - Single-stream (tanpa tabrakan suara) + antrean berprioritas.
 * - Arena session token + deduplication key (tahan recomposition & rotasi layar).
 * - Pengaturan aktif/nonaktif & volume terpisah dari SFX/BGM.
 * - Koordinasi BGM ducking dan Audio Focus melalui callback ke GPLAudioManager.
 * - Penanganan jujur jika file rekaman offline belum tersedia di res/raw atau assets/voice_over.
 */
class GplVoiceOverCoordinator(
    private val assetResolver: VoiceOverAssetResolver,
    private val playbackBackend: VoiceOverPlaybackBackend,
    private val onActiveStateChanged: (Boolean) -> Unit = {},
    private val clock: MonotonicClock = SystemMonotonicClock
) {
    @Volatile var enabled: Boolean = true
        private set
    @Volatile var volume: Float = 0.90f
        private set

    private val lock = Any()
    private var currentArenaKey: String? = null
    private var arenaActive: Boolean = false
    private var arenaFinished: Boolean = false
    private var activeSessionToken: Long = 0L
    private var currentClip: GplVoiceClip? = null
    private var isAudioActive: Boolean = false

    private val pendingQueue = ArrayDeque<Pair<GplVoiceClip, String?>>()
    private val dedupKeysByArena = mutableMapOf<String, MutableSet<String>>()
    private val lastClipPlayedMs = mutableMapOf<GplVoiceClip, Long>()

    private var backgroundedAtMs: Long? = null
    private var pausedInUnfinishedArena: Boolean = false

    private val _eventHistory = mutableListOf<VoiceOverEventRecord>()
    val eventHistory: List<VoiceOverEventRecord>
        get() = synchronized(lock) { _eventHistory.toList() }

    val currentActiveArenaKey: String?
        get() = synchronized(lock) { if (arenaActive) currentArenaKey else null }

    val isSpeaking: Boolean
        get() = synchronized(lock) { isAudioActive }

    fun updateSettings(enabled: Boolean, volume: Float) {
        val normVol = volume.coerceIn(0f, 1f)
        val shouldStop: Boolean
        synchronized(lock) {
            this.enabled = enabled
            this.volume = normVol
            shouldStop = !enabled || normVol <= 0.01f
            if (!shouldStop) {
                playbackBackend.updateVolume(normVol)
            }
        }
        if (shouldStop) {
            stopPlaybackInternal(clearArenaHistory = false)
        }
    }

    /**
     * Daftarkan arena aktif. Jika arenaKey sama (mis. setelah rotasi layar),
     * riwayat dedupKey tetap dipertahankan agar VO mulai / threshold / hasil tidak berulang.
     */
    fun enterArena(arenaKey: String, finished: Boolean = false) {
        require(arenaKey.isNotBlank()) { "arenaKey tidak boleh kosong" }
        val changedArena: Boolean
        synchronized(lock) {
            changedArena = currentArenaKey != arenaKey
            currentArenaKey = arenaKey
            arenaActive = true
            arenaFinished = finished
            dedupKeysByArena.getOrPut(arenaKey) { mutableSetOf() }
            if (changedArena) {
                pausedInUnfinishedArena = false
            }
        }
        if (changedArena) {
            stopPlaybackInternal(clearArenaHistory = false)
        }
    }

    fun updateArenaFinished(arenaKey: String, finished: Boolean) {
        synchronized(lock) {
            if (currentArenaKey == arenaKey) {
                arenaFinished = finished
                if (finished) {
                    pausedInUnfinishedArena = false
                }
            }
        }
    }

    /**
     * Hentikan pemutaran sementara ketika Composable terlepas (mis. rotasi layar)
     * tanpa menghapus dedupKey milik arenaKey tersebut.
     */
    fun suspendArena(arenaKey: String) {
        synchronized(lock) {
            if (currentArenaKey != arenaKey) return
            arenaActive = false
        }
        stopPlaybackInternal(clearArenaHistory = false)
    }

    /**
     * Keluar dari arena (kembali ke daftar level/hub/layar non-game):
     * menghentikan audio segera, membatalkan antrean & callback lama, serta membersihkan dedup arena ini.
     */
    fun exitArena(arenaKey: String) {
        synchronized(lock) {
            if (currentArenaKey == arenaKey) {
                arenaActive = false
                arenaFinished = false
                currentArenaKey = null
                pausedInUnfinishedArena = false
                backgroundedAtMs = null
            }
            dedupKeysByArena.remove(arenaKey)
        }
        stopPlaybackInternal(clearArenaHistory = false)
    }

    /**
     * Digunakan ketika berpindah ke rute non-game (Home, Learn, Hub, Profile, Ensiklopedia, Settings)
     * atau saat tombol back keluar dari arena.
     */
    fun exitAllArenas() {
        synchronized(lock) {
            arenaActive = false
            arenaFinished = false
            currentArenaKey = null
            pausedInUnfinishedArena = false
            backgroundedAtMs = null
            dedupKeysByArena.clear()
        }
        stopPlaybackInternal(clearArenaHistory = true)
    }

    fun onAppForegroundChanged(foreground: Boolean, fromConfigChange: Boolean = false) {
        if (!foreground) {
            synchronized(lock) {
                if (!fromConfigChange && arenaActive && !arenaFinished) {
                    pausedInUnfinishedArena = true
                    backgroundedAtMs = clock.elapsedRealtimeMs()
                }
            }
            stopPlaybackInternal(clearArenaHistory = false)
            return
        }

        val resumeTargetArena: String? = synchronized(lock) {
            val leftAt = backgroundedAtMs
            val shouldResume = arenaActive &&
                !arenaFinished &&
                pausedInUnfinishedArena &&
                leftAt != null &&
                (clock.elapsedRealtimeMs() - leftAt) >= RESUME_MIN_BACKGROUND_MS
            pausedInUnfinishedArena = false
            backgroundedAtMs = null
            if (shouldResume) currentArenaKey else null
        }

        if (resumeTargetArena != null) {
            trigger(
                arenaKey = resumeTargetArena,
                clip = GplVoiceClip.COMMON_RESUME,
                dedupKey = null
            )
        }
    }

    fun trigger(
        arenaKey: String,
        clip: GplVoiceClip,
        dedupKey: String? = null
    ): VoiceOverTriggerStatus {
        return enqueueSequence(
            arenaKey = arenaKey,
            items = listOf(VoiceOverRequestItem(clip, dedupKey))
        ).firstOrNull() ?: VoiceOverTriggerStatus.DISABLED
    }

    fun enqueueSequence(
        arenaKey: String,
        items: List<VoiceOverRequestItem>
    ): List<VoiceOverTriggerStatus> {
        if (items.isEmpty()) return emptyList()
        val results = MutableList(items.size) { VoiceOverTriggerStatus.DISABLED }
        val accepted = mutableListOf<Pair<Int, VoiceOverRequestItem>>()
        val now = clock.elapsedRealtimeMs()

        synchronized(lock) {
            if (!enabled || volume <= 0.01f) {
                return results
            }
            if (!arenaActive || currentArenaKey == null) {
                return List(items.size) { VoiceOverTriggerStatus.OUTSIDE_ARENA }
            }
            if (currentArenaKey != arenaKey) {
                return List(items.size) { VoiceOverTriggerStatus.ARENA_MISMATCH }
            }

            val arenaDedup = dedupKeysByArena.getOrPut(arenaKey) { mutableSetOf() }

            items.forEachIndexed { idx, req ->
                if (req.dedupKey != null && req.dedupKey in arenaDedup) {
                    results[idx] = VoiceOverTriggerStatus.DEDUP_SKIPPED
                    return@forEachIndexed
                }
                val cooldown = req.clip.cooldownMs
                if (cooldown > 0L) {
                    val prevMs = lastClipPlayedMs[req.clip]
                    if (prevMs != null && (now - prevMs) < cooldown) {
                        results[idx] = VoiceOverTriggerStatus.COOLDOWN_SKIPPED
                        return@forEachIndexed
                    }
                }
                val activeClip = currentClip
                if (isAudioActive && activeClip != null && req.clip.priority.rank < activeClip.priority.rank) {
                    results[idx] = VoiceOverTriggerStatus.DROPPED_BY_PRIORITY
                    return@forEachIndexed
                }
                accepted.add(idx to req)
            }

            if (accepted.isEmpty()) return results

            // Reserve dedup & cooldown before releasing lock
            accepted.forEach { (_, req) ->
                req.dedupKey?.let { arenaDedup.add(it) }
                lastClipPlayedMs[req.clip] = now
            }

            // Preempt current lower-or-equal priority sequence cleanly
            pendingQueue.clear()
            accepted.drop(1).take(MAX_QUEUE_SIZE).forEach { (idx, req) ->
                pendingQueue.addLast(req.clip to req.dedupKey)
                results[idx] = VoiceOverTriggerStatus.QUEUED
            }
        }

        val (firstIdx, firstReq) = accepted.first()
        results[firstIdx] = startItemNow(arenaKey, firstReq.clip, firstReq.dedupKey)
        return results
    }

    fun hasRecordedClip(arenaKey: String, dedupKey: String): Boolean = synchronized(lock) {
        dedupKeysByArena[arenaKey]?.contains(dedupKey) == true
    }

    fun clearEventHistoryForTest() {
        synchronized(lock) { _eventHistory.clear() }
    }

    private fun startItemNow(
        arenaKey: String,
        clip: GplVoiceClip,
        dedupKey: String?
    ): VoiceOverTriggerStatus {
        val asset = assetResolver.resolve(clip)
        val token: Long
        val playVol: Float
        var recordedIdx = -1
        synchronized(lock) {
            if (!enabled || volume <= 0.01f) {
                return VoiceOverTriggerStatus.DISABLED
            }
            if (!arenaActive || currentArenaKey != arenaKey) {
                return VoiceOverTriggerStatus.ARENA_MISMATCH
            }
            activeSessionToken++
            token = activeSessionToken
            playVol = volume
            currentClip = clip
            if (asset is ResolvedVoiceAsset.Missing) {
                _eventHistory.add(
                    VoiceOverEventRecord(
                        arenaKey = arenaKey,
                        clip = clip,
                        dedupKey = dedupKey,
                        assetResolved = false,
                        playedNow = false
                    )
                )
            } else {
                recordedIdx = _eventHistory.size
                _eventHistory.add(
                    VoiceOverEventRecord(
                        arenaKey = arenaKey,
                        clip = clip,
                        dedupKey = dedupKey,
                        assetResolved = true,
                        playedNow = true
                    )
                )
            }
        }

        if (asset is ResolvedVoiceAsset.Missing) {
            advanceOrCompleteOnMissing(expectedToken = token, expectedArenaKey = arenaKey)
            return VoiceOverTriggerStatus.ASSET_MISSING_SKIPPED
        }

        notifyActiveChanged(true)
        val started = playbackBackend.play(
            asset = asset,
            volume = playVol,
            onCompleted = { handlePlaybackFinished(token, arenaKey) },
            onError = { handlePlaybackFinished(token, arenaKey) }
        )

        if (!started) {
            synchronized(lock) {
                if (recordedIdx in _eventHistory.indices && token == activeSessionToken) {
                    _eventHistory[recordedIdx] = _eventHistory[recordedIdx].copy(playedNow = false)
                }
            }
            handlePlaybackFinished(token, arenaKey)
            return VoiceOverTriggerStatus.ASSET_MISSING_SKIPPED
        }

        return VoiceOverTriggerStatus.PLAYING
    }

    private fun advanceOrCompleteOnMissing(expectedToken: Long, expectedArenaKey: String) {
        val nextItem: Pair<GplVoiceClip, String?>? = synchronized(lock) {
            if (expectedToken != activeSessionToken || !arenaActive || currentArenaKey != expectedArenaKey) {
                null
            } else {
                pendingQueue.removeFirstOrNull()
            }
        }
        if (nextItem != null) {
            startItemNow(expectedArenaKey, nextItem.first, nextItem.second)
        } else {
            val shouldNotifyInactive = synchronized(lock) {
                if (expectedToken == activeSessionToken) {
                    currentClip = null
                    isAudioActive
                } else {
                    false
                }
            }
            if (shouldNotifyInactive) {
                notifyActiveChanged(false)
            }
        }
    }

    private fun handlePlaybackFinished(token: Long, arenaKey: String) {
        val nextItem: Pair<GplVoiceClip, String?>? = synchronized(lock) {
            if (token != activeSessionToken || !arenaActive || currentArenaKey != arenaKey) {
                null
            } else {
                pendingQueue.removeFirstOrNull()
            }
        }
        if (nextItem != null) {
            startItemNow(arenaKey, nextItem.first, nextItem.second)
        } else {
            val shouldClear = synchronized(lock) {
                if (token == activeSessionToken) {
                    currentClip = null
                    true
                } else {
                    false
                }
            }
            if (shouldClear) {
                notifyActiveChanged(false)
            }
        }
    }

    private fun stopPlaybackInternal(clearArenaHistory: Boolean) {
        val wasActive: Boolean
        synchronized(lock) {
            activeSessionToken++
            pendingQueue.clear()
            currentClip = null
            wasActive = isAudioActive
            if (clearArenaHistory) {
                dedupKeysByArena.clear()
            }
        }
        runCatching { playbackBackend.stop() }
        if (wasActive) {
            notifyActiveChanged(false)
        }
    }

    private fun notifyActiveChanged(active: Boolean) {
        val changed = synchronized(lock) {
            if (isAudioActive == active) false
            else {
                isAudioActive = active
                true
            }
        }
        if (changed) {
            onActiveStateChanged(active)
        }
    }

    fun release() {
        exitAllArenas()
        runCatching { playbackBackend.release() }
    }

    companion object {
        const val RESUME_MIN_BACKGROUND_MS: Long = 1_500L
        private const val MAX_QUEUE_SIZE = 4
    }
}
