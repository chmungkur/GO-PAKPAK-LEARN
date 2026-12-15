package com.gopakpak.learn

import android.content.Context
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GPLRewardLimitManager {

    const val DAILY_LIMIT = 10
    const val COOLDOWN_MS = 80_000L

    private const val PREFS_NAME = "gpl_reward_limits_v1"
    private const val KEY_DATE = "date"
    private const val KEY_COUNT = "count"
    private const val KEY_LAST_REWARD = "last_reward_at"

    private val lock = Any()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    private fun today(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())

    private fun countForToday(p: android.content.SharedPreferences): Int {
        val currentDate = today()

        if (p.getString(KEY_DATE, "") != currentDate) {
            p.edit {
                putString(KEY_DATE, currentDate)
                putInt(KEY_COUNT, 0)
            }
            return 0
        }

        return p.getInt(KEY_COUNT, 0).coerceAtLeast(0)
    }

    fun rewardCount(context: Context): Int = synchronized(lock) {
        countForToday(prefs(context))
    }

    fun cooldownRemaining(context: Context): Long = synchronized(lock) {
        val last = prefs(context).getLong(KEY_LAST_REWARD, 0L)
        if (last <= 0L) return@synchronized 0L

        val elapsed = System.currentTimeMillis() - last
        if (elapsed < 0L) COOLDOWN_MS
        else (COOLDOWN_MS - elapsed).coerceAtLeast(0L)
    }

    fun canReceiveReward(context: Context): Boolean = synchronized(lock) {
        val p = prefs(context)
        countForToday(p) < DAILY_LIMIT &&
            cooldownRemaining(context) == 0L
    }

    fun recordSuccessfulReward(context: Context): Boolean =
        synchronized(lock) {
            val p = prefs(context)
            val count = countForToday(p)
            val now = System.currentTimeMillis()
            val last = p.getLong(KEY_LAST_REWARD, 0L)

            val elapsed = now - last
            val coolingDown = last > 0L &&
                (elapsed < 0L || elapsed < COOLDOWN_MS)

            if (count >= DAILY_LIMIT || coolingDown) {
                return@synchronized false
            }

            p.edit {
                putString(KEY_DATE, today())
                putInt(KEY_COUNT, count + 1)
                putLong(KEY_LAST_REWARD, now)
            }
            true
        }
}
