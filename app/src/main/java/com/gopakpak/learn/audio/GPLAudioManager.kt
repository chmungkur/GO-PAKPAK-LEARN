package com.gopakpak.learn.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import com.gopakpak.learn.R

enum class GplSfx {
    TAP,
    CORRECT,
    WRONG,
    COMBO,
    COIN,
    LEVEL_WIN
}

class GPLAudioManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var soundPool: SoundPool? = null
    private val sfxIds = mutableMapOf<GplSfx, Int>()
    private var bgmPlayer: MediaPlayer? = null
    private val bgmAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private var focusRequest: AudioFocusRequest? = null
    private var voFocusRequest: AudioFocusRequest? = null
    @Volatile private var hasAudioFocus: Boolean = false
    @Volatile private var hasVoAudioFocus: Boolean = false
    @Volatile private var duckedByFocus: Boolean = false
    @Volatile private var duckedByVoiceOver: Boolean = false

    private val voSpeechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                duckedByFocus = false
                syncBgmState()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                duckedByFocus = true
                applyEffectiveBgmVolume()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                duckedByFocus = false
                runCatching { bgmPlayer?.takeIf { it.isPlaying }?.pause() }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                duckedByFocus = false
                abandonBgmFocus()
                runCatching { bgmPlayer?.takeIf { it.isPlaying }?.pause() }
            }
        }
    }

    private val voFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS || focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            hasVoAudioFocus = false
        }
    }

    @Volatile var soundEnabled: Boolean = true
        private set
    @Volatile var bgmEnabled: Boolean = false
        private set
    @Volatile var sfxVolume: Float = 0.85f
        private set
    @Volatile var bgmVolume: Float = 0.35f
        private set
    @Volatile var voiceOverEnabled: Boolean = true
        private set
    @Volatile var voiceOverVolume: Float = 0.90f
        private set
    @Volatile private var isForeground: Boolean = false

    val voiceOverCoordinator: GplVoiceOverCoordinator = GplVoiceOverCoordinator(
        assetResolver = AndroidVoiceOverAssetResolver(appContext),
        playbackBackend = AndroidMediaVoiceOverBackend(appContext),
        onActiveStateChanged = { active -> onVoiceOverActiveChanged(active) }
    )

    @androidx.annotation.VisibleForTesting
    val isBgmDuckedByVoiceOverForTest: Boolean
        get() = duckedByVoiceOver

    @androidx.annotation.VisibleForTesting
    val effectiveBgmVolumeForTest: Float
        get() = calculateEffectiveBgmVolume()

    init {
        initSoundPool()
        voiceOverCoordinator.updateSettings(voiceOverEnabled, voiceOverVolume)
    }

    private fun initSoundPool() {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
            sfxIds[GplSfx.TAP] = pool.load(appContext, R.raw.sfx_tap, 1)
            sfxIds[GplSfx.CORRECT] = pool.load(appContext, R.raw.sfx_correct, 1)
            sfxIds[GplSfx.WRONG] = pool.load(appContext, R.raw.sfx_wrong, 1)
            sfxIds[GplSfx.COMBO] = pool.load(appContext, R.raw.sfx_combo, 1)
            sfxIds[GplSfx.COIN] = pool.load(appContext, R.raw.sfx_coin, 1)
            sfxIds[GplSfx.LEVEL_WIN] = pool.load(appContext, R.raw.sfx_level_win, 1)
            soundPool = pool
        } catch (_: Throwable) {
            soundPool = null
        }
    }

    @androidx.annotation.VisibleForTesting
    @Volatile
    var bgmSyncCountForTest: Int = 0
        private set

    fun applySettings(
        soundEnabled: Boolean,
        bgmEnabled: Boolean,
        sfxVolume: Float,
        bgmVolume: Float
    ) {
        val normalizedSfx = sfxVolume.coerceIn(0f, 1f)
        val normalizedBgm = bgmVolume.coerceIn(0f, 1f)
        val shouldBePlaying = isForeground && soundEnabled && bgmEnabled && normalizedBgm > 0.01f
        val needsStartRecovery = shouldBePlaying && bgmPlayer?.isPlaying != true
        if (
            this.soundEnabled == soundEnabled &&
            this.bgmEnabled == bgmEnabled &&
            this.sfxVolume == normalizedSfx &&
            this.bgmVolume == normalizedBgm &&
            !needsStartRecovery
        ) {
            return
        }
        this.soundEnabled = soundEnabled
        this.bgmEnabled = bgmEnabled
        this.sfxVolume = normalizedSfx
        this.bgmVolume = normalizedBgm
        syncBgmState()
    }

    fun applyVoiceOverSettings(enabled: Boolean, volume: Float) {
        val normalized = volume.coerceIn(0f, 1f)
        this.voiceOverEnabled = enabled
        this.voiceOverVolume = normalized
        voiceOverCoordinator.updateSettings(enabled, normalized)
    }

    fun play(sfx: GplSfx) {
        if (!soundEnabled || sfxVolume <= 0.01f) return
        val id = sfxIds[sfx] ?: return
        try {
            soundPool?.play(id, sfxVolume, sfxVolume, 1, 0, 1.0f)
        } catch (_: Throwable) {
            // Safely ignore on devices without audio sink (e.g. headless test runners)
        }
    }

    fun onForegroundChanged(foreground: Boolean, fromConfigChange: Boolean = false) {
        if (!foreground) {
            voiceOverCoordinator.onAppForegroundChanged(false, fromConfigChange = fromConfigChange)
        }
        if (isForeground != foreground) {
            isForeground = foreground
            syncBgmState()
        }
        if (foreground) {
            voiceOverCoordinator.onAppForegroundChanged(true, fromConfigChange = fromConfigChange)
        }
    }

    private fun onVoiceOverActiveChanged(active: Boolean) {
        duckedByVoiceOver = active
        applyEffectiveBgmVolume()
        if (active) {
            if (!hasAudioFocus) {
                requestVoTransientFocus()
            }
        } else {
            abandonVoFocus()
        }
    }

    private fun calculateEffectiveBgmVolume(): Float {
        return when {
            duckedByFocus && duckedByVoiceOver -> bgmVolume * 0.18f
            duckedByVoiceOver -> bgmVolume * 0.22f
            duckedByFocus -> bgmVolume * 0.25f
            else -> bgmVolume
        }
    }

    private fun applyEffectiveBgmVolume() {
        val vol = calculateEffectiveBgmVolume()
        runCatching { bgmPlayer?.setVolume(vol, vol) }
    }

    private fun requestVoTransientFocus() {
        if (hasVoAudioFocus || hasAudioFocus) return
        val am = audioManager ?: return
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = voFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(voSpeechAttributes)
                .setAcceptsDelayedFocusGain(false)
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener(voFocusChangeListener)
                .build()
                .also { voFocusRequest = it }
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                voFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
        hasVoAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonVoFocus() {
        if (!hasVoAudioFocus) return
        val am = audioManager ?: run {
            hasVoAudioFocus = false
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            voFocusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(voFocusChangeListener) }
        }
        hasVoAudioFocus = false
    }

    private fun requestBgmFocus(): Boolean {
        if (hasAudioFocus) return true
        val am = audioManager ?: return true
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(bgmAttributes)
                .setAcceptsDelayedFocusGain(false)
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { focusRequest = it }
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasAudioFocus
    }

    private fun abandonBgmFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(focusChangeListener) }
        }
        hasAudioFocus = false
        duckedByFocus = false
    }

    private fun syncBgmState() {
        bgmSyncCountForTest++
        val bgmActive = soundEnabled && bgmEnabled
        val shouldPlay = isForeground && bgmActive && bgmVolume > 0.01f
        try {
            if (!bgmActive) {
                releaseBgmPlayer()
                return
            }
            if (shouldPlay && requestBgmFocus()) {
                val player = bgmPlayer ?: MediaPlayer.create(
                    appContext,
                    R.raw.bgm_pakpak_calm,
                    bgmAttributes,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )?.apply {
                    isLooping = true
                    setOnErrorListener { mp, _, _ ->
                        runCatching { mp.release() }
                        if (bgmPlayer === mp) bgmPlayer = null
                        true
                    }
                }?.also { bgmPlayer = it }
                val targetVol = calculateEffectiveBgmVolume()
                player?.setVolume(targetVol, targetVol)
                if (player != null && !player.isPlaying) {
                    player.start()
                }
            } else {
                bgmPlayer?.let {
                    if (it.isPlaying) it.pause()
                }
                if (!shouldPlay) {
                    abandonBgmFocus()
                }
            }
        } catch (_: Throwable) {
            releaseBgmPlayer()
        }
    }

    private fun releaseBgmPlayer() {
        abandonBgmFocus()
        try {
            bgmPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.release()
            }
        } catch (_: Throwable) {
        } finally {
            bgmPlayer = null
        }
    }

    fun release() {
        voiceOverCoordinator.release()
        abandonVoFocus()
        releaseBgmPlayer()
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        } finally {
            soundPool = null
            sfxIds.clear()
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: GPLAudioManager? = null

        fun getInstance(context: Context): GPLAudioManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GPLAudioManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
