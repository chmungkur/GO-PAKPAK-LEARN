package com.gopakpak.learn

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

data class GPLCoinTransaction(
    val amount: Int,
    val type: String,
    val description: String,
    val timestamp: Long
)

object GPLCoinManager {

    private const val PREFS_NAME = "gpl_global_coins_v1"
    private const val LEGACY_PREFS = "gpl_cocokkan_kata_v1"

    private const val KEY_BALANCE = "balance"
    private const val KEY_MIGRATED = "cocokkan_migration_v1"
    private const val KEY_TRANSACTIONS = "transactions"
    private const val MAX_TRANSACTIONS = 50

    private val lock = Any()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    private fun migrateIfNeeded(context: Context) {
        synchronized(lock) {
            val target = prefs(context)

            if (target.getBoolean(KEY_MIGRATED, false)) return

            val legacy = context.applicationContext.getSharedPreferences(
                LEGACY_PREFS,
                Context.MODE_PRIVATE
            )

            target.edit {
                if (!target.contains(KEY_BALANCE)) {
                    val oldBalance = legacy.getInt("coins", 0).coerceAtLeast(0)

                    putInt(KEY_BALANCE, oldBalance)

                    if (oldBalance > 0) {
                        val history = JSONArray()
                        history.put(
                            JSONObject().apply {
                                put("amount", oldBalance)
                                put("type", "MIGRATION")
                                put("description", "Migrasi saldo Cocokkan Kata")
                                put("timestamp", System.currentTimeMillis())
                            }
                        )
                        putString(KEY_TRANSACTIONS, trimHistory(history).toString())
                    }
                }

                putBoolean(KEY_MIGRATED, true)
            }
        }
    }

    fun getBalance(context: Context): Int {
        migrateIfNeeded(context)
        return prefs(context).getInt(KEY_BALANCE, 0)
    }

    fun addCoins(
        context: Context,
        amount: Int,
        description: String
    ): Int {
        if (amount <= 0) return getBalance(context)

        synchronized(lock) {
            migrateIfNeeded(context)

            val p = prefs(context)
            val oldBalance = p.getInt(KEY_BALANCE, 0)
            val newBalance = (oldBalance.toLong() + amount)
                .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

            if (newBalance == oldBalance) return oldBalance

            val history = readHistory(p.getString(KEY_TRANSACTIONS, null))
            history.put(
                JSONObject().apply {
                    put("amount", newBalance - oldBalance)
                    put("type", "EARN")
                    put("description", description)
                    put("timestamp", System.currentTimeMillis())
                }
            )

            p.edit {
                putInt(KEY_BALANCE, newBalance)
                putString(KEY_TRANSACTIONS, trimHistory(history).toString())
            }

            return newBalance
        }
    }

    fun spendCoins(
        context: Context,
        amount: Int,
        description: String
    ): Boolean {
        if (amount <= 0) return false

        synchronized(lock) {
            migrateIfNeeded(context)

            val p = prefs(context)
            val oldBalance = p.getInt(KEY_BALANCE, 0)

            if (oldBalance < amount) return false

            val newBalance = oldBalance - amount
            val history = readHistory(p.getString(KEY_TRANSACTIONS, null))

            history.put(
                JSONObject().apply {
                    put("amount", -amount)
                    put("type", "SPEND")
                    put("description", description)
                    put("timestamp", System.currentTimeMillis())
                }
            )

            p.edit {
                putInt(KEY_BALANCE, newBalance)
                putString(KEY_TRANSACTIONS, trimHistory(history).toString())
            }

            return true
        }
    }

    fun getTransactions(
        context: Context,
        limit: Int = 50
    ): List<GPLCoinTransaction> {
        synchronized(lock) {
            migrateIfNeeded(context)

            val p = prefs(context)
            val rawHistory = readHistory(p.getString(KEY_TRANSACTIONS, null))
            val history = trimHistory(rawHistory)

            if (history.length() != rawHistory.length()) {
                p.edit { putString(KEY_TRANSACTIONS, history.toString()) }
            }

            val result = mutableListOf<GPLCoinTransaction>()

            for (i in history.length() - 1 downTo 0) {
                if (result.size >= limit.coerceAtLeast(0)) break

                val item = history.optJSONObject(i) ?: continue

                result.add(
                    GPLCoinTransaction(
                        amount = item.optInt("amount"),
                        type = item.optString("type"),
                        description = item.optString("description"),
                        timestamp = item.optLong("timestamp")
                    )
                )
            }

            return result
        }
    }

    fun clearTransactions(context: Context): Boolean {
        synchronized(lock) {
            migrateIfNeeded(context)
            prefs(context).edit {
                putString(KEY_TRANSACTIONS, JSONArray().toString())
            }
            return true
        }
    }

    private fun trimHistory(history: JSONArray): JSONArray {
        val trimmed = JSONArray()
        val start = (history.length() - MAX_TRANSACTIONS).coerceAtLeast(0)

        for (i in start until history.length()) {
            history.optJSONObject(i)?.let { trimmed.put(it) }
        }

        return trimmed
    }

    private fun readHistory(value: String?): JSONArray {
        return try {
            if (value.isNullOrBlank()) JSONArray() else JSONArray(value)
        } catch (_: Exception) {
            JSONArray()
        }
    }
}
