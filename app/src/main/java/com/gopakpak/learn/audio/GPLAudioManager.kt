package com.gopakpak.learn.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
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
    private var soundPool: SoundPool? = null
    private val sfxIds = mutableMapOf<GplSfx, Int>()
    private var bgmPlayer: MediaPlayer? = null

    @Volatile var soundEnabled: Boolean = true
        private set
    @Volatile var bgmEnabled: Boolean = false
        private set
    @Volatile var sfxVolume: Float = 0.85f
        private set
    @Volatile var bgmVolume: Float = 0.35f
        private set
    @Volatile private var isForeground: Boolean = false

    init {
        initSoundPool()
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

    fun applySettings(
        soundEnabled: Boolean,
        bgmEnabled: Boolean,
        sfxVolume: Float,
        bgmVolume: Float
    ) {
        this.soundEnabled = soundEnabled
        this.bgmEnabled = bgmEnabled
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        this.bgmVolume = bgmVolume.coerceIn(0f, 1f)
        syncBgmState()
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

    fun onForegroundChanged(foreground: Boolean) {
        isForeground = foreground
        syncBgmState()
    }

    private fun syncBgmState() {
        val shouldPlay = isForeground && soundEnabled && bgmEnabled && bgmVolume > 0.01f
        try {
            if (shouldPlay) {
                val player = bgmPlayer ?: MediaPlayer.create(appContext, R.raw.bgm_pakpak_calm)?.apply {
                    isLooping = true
                }?.also { bgmPlayer = it }
                player?.setVolume(bgmVolume, bgmVolume)
                if (player != null && !player.isPlaying) {
                    player.start()
                }
            } else {
                bgmPlayer?.let {
                    if (it.isPlaying) it.pause()
                }
            }
        } catch (_: Throwable) {
            // Safe fallback
        }
    }

    fun release() {
        try {
            bgmPlayer?.stop()
            bgmPlayer?.release()
        } catch (_: Throwable) {
        } finally {
            bgmPlayer = null
        }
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
