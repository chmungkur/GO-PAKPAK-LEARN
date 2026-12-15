package com.gopakpak.learn.ui.components

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Guard sinkron dan thread-safe untuk aksi transaksi koin / auto-solve.
 * Menjamin proteksi pada level logika transaksi (tidak hanya mengandalkan disable tombol UI)
 * agar double-tap atau eksekusi konkuren tidak pernah memproses transaksi atau skor ganda.
 */
class CoinActionTransactionGuard {
    private val active = AtomicBoolean(false)
    private val _isInFlight = MutableStateFlow(false)
    val isInFlight: StateFlow<Boolean> = _isInFlight.asStateFlow()

    val isBusyNow: Boolean
        get() = active.get()

    fun tryAcquire(): Boolean {
        if (!active.compareAndSet(false, true)) return false
        _isInFlight.value = true
        return true
    }

    fun release() {
        _isInFlight.value = false
        active.set(false)
    }

    suspend fun <T> runExclusive(block: suspend () -> T): T? {
        if (!tryAcquire()) return null
        return try {
            block()
        } finally {
            release()
        }
    }

    fun launchExclusive(
        scope: CoroutineScope,
        onFailure: (Throwable) -> Unit = {},
        block: suspend () -> Unit
    ): Job? {
        if (!tryAcquire()) return null
        return scope.launch {
            try {
                block()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                onFailure(t)
            } finally {
                release()
            }
        }
    }
}
