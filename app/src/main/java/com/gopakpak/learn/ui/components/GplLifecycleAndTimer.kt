package com.gopakpak.learn.ui.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

class MutableLongBookmark(var value: Long)

fun longBookmarkSaver(): Saver<MutableLongBookmark, Long> = Saver(
    save = { it.value },
    restore = { MutableLongBookmark(it) }
)

fun interface MonotonicClock {
    fun elapsedRealtimeMs(): Long
}

object SystemMonotonicClock : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
}

/**
 * Akumulator stopwatch berbasis monotonic clock yang mempertahankan pecahan milidetik
 * saat timer dijeda (pause/dialog/background) dan dilanjutkan kembali.
 */
class ElapsedTimerAccumulator(
    initialAccumulatedMs: Long = 0L,
    private val clock: MonotonicClock = SystemMonotonicClock
) {
    var accumulatedMs: Long = initialAccumulatedMs.coerceAtLeast(0L)
        private set

    var isRunning: Boolean = false
        private set

    private var activeStartMs: Long = 0L

    fun setRunning(running: Boolean) {
        if (running == isRunning) return
        val now = clock.elapsedRealtimeMs()
        if (running) {
            activeStartMs = now
            isRunning = true
        } else {
            accumulatedMs += (now - activeStartMs).coerceAtLeast(0L)
            isRunning = false
        }
    }

    fun currentElapsedMs(): Long {
        if (!isRunning) return accumulatedMs
        val delta = (clock.elapsedRealtimeMs() - activeStartMs).coerceAtLeast(0L)
        return accumulatedMs + delta
    }

    fun currentElapsedSeconds(): Int = (currentElapsedMs() / 1000L).toInt().coerceAtLeast(0)

    fun reset(newAccumulatedMs: Long = 0L) {
        accumulatedMs = newAccumulatedMs.coerceAtLeast(0L)
        if (isRunning) {
            activeStartMs = clock.elapsedRealtimeMs()
        }
    }
}

/**
 * Akumulator hitung mundur berbasis monotonic clock yang dapat dijeda dengan aman
 * tanpa kehilangan sisa milidetik ketika lifecycle berpindah ke background.
 */
class CountdownTimerAccumulator(
    private val totalDurationMs: Long,
    initialRemainingMs: Long = totalDurationMs,
    private val clock: MonotonicClock = SystemMonotonicClock
) {
    var remainingMs: Long = initialRemainingMs.coerceIn(0L, totalDurationMs.coerceAtLeast(0L))
        private set

    var isRunning: Boolean = false
        private set

    private var activeStartMs: Long = 0L

    fun setRunning(running: Boolean) {
        if (running == isRunning) return
        val now = clock.elapsedRealtimeMs()
        if (running) {
            if (remainingMs <= 0L) return
            activeStartMs = now
            isRunning = true
        } else {
            val delta = (now - activeStartMs).coerceAtLeast(0L)
            remainingMs = (remainingMs - delta).coerceAtLeast(0L)
            isRunning = false
        }
    }

    fun currentRemainingMs(): Long {
        if (!isRunning) return remainingMs
        val delta = (clock.elapsedRealtimeMs() - activeStartMs).coerceAtLeast(0L)
        return (remainingMs - delta).coerceAtLeast(0L)
    }

    fun currentRemainingSeconds(): Int {
        val rem = currentRemainingMs()
        return if (rem <= 0L) 0 else ((rem + 999L) / 1000L).toInt()
    }

    fun isExpired(): Boolean = currentRemainingMs() <= 0L

    fun reset(newDurationMs: Long = totalDurationMs) {
        remainingMs = newDurationMs.coerceAtLeast(0L)
        if (isRunning) {
            if (remainingMs <= 0L) {
                isRunning = false
            } else {
                activeStartMs = clock.elapsedRealtimeMs()
            }
        }
    }
}

/**
 * Mengamati status foreground lifecycle secara konsisten di seluruh layar game.
 */
@Composable
fun rememberIsForeground(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START,
                Lifecycle.Event.ON_RESUME -> isForeground = true
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return isForeground
}
