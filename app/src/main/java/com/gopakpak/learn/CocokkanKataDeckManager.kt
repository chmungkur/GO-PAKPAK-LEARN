package com.gopakpak.learn

import android.content.Context
import java.util.Locale
import kotlin.random.Random

/**
 * Deck manager Game 2.
 *
 * - Semua pasangan valid dipertahankan.
 * - Tidak mengulang pasangan sampai siklus pasangan habis.
 * - Tidak mengulang arti Indonesia dalam satu ronde.
 * - Jumlah kartu menyesuaikan kandidat yang tersedia.
 * - Riwayat tersimpan lokal dan bertahan setelah aplikasi ditutup.
 */
internal object CocokkanKataDeckManager {

    private const val PREFS = "gpl_cocokkan_kata_v1"
    private const val KEY_USED_PAIRS = "used_pair_keys_v2"

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT)

    private fun key(pair: QuizPair): String =
        "${normalize(pair.pakpak)}\u001F${normalize(pair.indonesia)}"

    private fun meaningKey(pair: QuizPair): String =
        normalize(pair.indonesia)

    private fun validPairs(source: List<QuizPair>): List<QuizPair> =
        source
            .filter {
                it.pakpak.isNotBlank() &&
                    it.indonesia.isNotBlank() &&
                    !it.pakpak.trim().equals(
                        it.indonesia.trim(),
                        ignoreCase = true
                    )
            }
            .distinctBy { key(it) }

    /**
     * Memilih kartu dengan rotasi anti-repeat.
     *
     * Bila jumlah arti unik yang belum terpakai tidak mencukupi,
     * jumlah kartu ronde dikurangi secara adaptif.
     *
     * Siklus baru dimulai hanya jika semua pasangan dalam siklus
     * sebelumnya sudah pernah digunakan.
     */
    fun select(
        context: Context,
        source: List<QuizPair>,
        requestedCount: Int,
        random: Random = Random.Default
    ): List<QuizPair> {

        if (requestedCount <= 0) return emptyList()

        val candidates = validPairs(source)
        if (candidates.isEmpty()) return emptyList()

        val prefs = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )

        val used = prefs.getStringSet(
            KEY_USED_PAIRS,
            emptySet()
        )?.toMutableSet() ?: mutableSetOf()

        // Bersihkan riwayat pasangan yang tidak lagi terdapat
        // pada sumber data saat ini.
        val validKeys = candidates.mapTo(mutableSetOf()) { key(it) }
        used.retainAll(validKeys)

        // Siklus baru hanya dimulai ketika semua pasangan telah
        // digunakan, bukan hanya karena jumlah kartu kurang.
        if (candidates.all { key(it) in used }) {
            used.clear()
        }

        val unused = candidates
            .filter { key(it) !in used }
            .shuffled(random)

        // Satu arti Indonesia hanya boleh muncul sekali per ronde.
        val picked = mutableListOf<QuizPair>()
        val pickedKeys = mutableSetOf<String>()
        val meaningsThisRound = mutableSetOf<String>()

        for (pair in unused) {
            if (picked.size >= requestedCount) break

            val meaning = meaningKey(pair)
            val pairKey = key(pair)
            if (meaningsThisRound.add(meaning)) {
                picked.add(pair)
                pickedKeys.add(pairKey)
            }
        }

        // Jika sisa pasangan pada siklus berjalan tidak memiliki arti unik yang cukup,
        // mulai siklus baru sambil tetap menghindari duplikasi kartu dan arti di ronde aktif.
        if (picked.size < requestedCount) {
            used.clear()
            val refreshed = candidates
                .filter { key(it) !in pickedKeys }
                .shuffled(random)
            for (pair in refreshed) {
                if (picked.size >= requestedCount) break

                val meaning = meaningKey(pair)
                val pairKey = key(pair)
                if (meaningsThisRound.add(meaning)) {
                    picked.add(pair)
                    pickedKeys.add(pairKey)
                }
            }
        }

        if (picked.size < requestedCount) return emptyList()

        used.addAll(pickedKeys)

        prefs.edit()
            .putStringSet(KEY_USED_PAIRS, used)
            .apply()

        return picked
    }

    /** Menghapus riwayat anti-repeat Game 2 saja. */
    fun clearHistory(context: Context) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )
            .edit()
            .remove(KEY_USED_PAIRS)
            .apply()
    }
}
