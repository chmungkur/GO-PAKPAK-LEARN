package com.gopakpak.learn.audio

enum class VoiceClipCategory {
    COMMON,
    WORD_QUEST,
    COCOKKAN_KATA,
    SUSUN_KALIMAT,
    TEBAK_GAMBAR,
    PUZZLE_GAMBAR,
    TEKA_TEKI,
    CUSTOM_PUZZLE
}

enum class VoicePriority(val rank: Int) {
    LOW(1),
    NORMAL(2),
    HIGH(3),
    URGENT(4)
}

/**
 * Katalog terpusat seluruh 42 klip Voice Over interaktif (narator laki-laki Bahasa Indonesia, offline).
 * Seluruh klip bersifat deterministik dan dipetakan ke arena 7 game saja.
 */
enum class GplVoiceClip(
    val clipId: String,
    val category: VoiceClipCategory,
    val priority: VoicePriority,
    val cooldownMs: Long,
    val scriptId: String
) {
    // ── Klip Umum (19 klip) ──────────────────────────────────────────────────────────
    COMMON_CORRECT_1(
        clipId = "vo_common_correct_1",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.NORMAL,
        cooldownMs = 0L,
        scriptId = "Bagus, jawabanmu benar."
    ),
    COMMON_CORRECT_2(
        clipId = "vo_common_correct_2",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.NORMAL,
        cooldownMs = 0L,
        scriptId = "Tepat sekali."
    ),
    COMMON_WRONG_1(
        clipId = "vo_common_wrong_1",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.NORMAL,
        cooldownMs = 0L,
        scriptId = "Kurang tepat, coba perhatikan lagi."
    ),
    COMMON_WRONG_2(
        clipId = "vo_common_wrong_2",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.NORMAL,
        cooldownMs = 0L,
        scriptId = "Belum benar, tetap semangat."
    ),
    COMMON_PRAISE_COMBO(
        clipId = "vo_common_praise_combo",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.NORMAL,
        cooldownMs = 3500L,
        scriptId = "Luar biasa, kombomu terus bertambah!"
    ),
    COMMON_ENCOURAGEMENT(
        clipId = "vo_common_encouragement",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.LOW,
        cooldownMs = 5000L,
        scriptId = "Ayo pelan-pelan, kamu pasti bisa."
    ),
    COMMON_NEXT_CHALLENGE(
        clipId = "vo_common_next_challenge",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.NORMAL,
        cooldownMs = 500L,
        scriptId = "Lanjut ke tantangan berikutnya."
    ),
    COMMON_HINT_USED(
        clipId = "vo_common_hint_used",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.NORMAL,
        cooldownMs = 500L,
        scriptId = "Petunjuk diaktifkan."
    ),
    COMMON_HINT_UNAVAILABLE(
        clipId = "vo_common_hint_unavailable",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.NORMAL,
        cooldownMs = 1500L,
        scriptId = "Petunjuk belum tersedia untuk langkah ini."
    ),
    COMMON_COINS_INSUFFICIENT(
        clipId = "vo_common_coins_insufficient",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.HIGH,
        cooldownMs = 1500L,
        scriptId = "Koinmu belum cukup untuk petunjuk ini."
    ),
    COMMON_LEVEL_COMPLETE(
        clipId = "vo_common_level_complete",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Selamat, level berhasil diselesaikan!"
    ),
    COMMON_LEVEL_FAILED(
        clipId = "vo_common_level_failed",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Level belum tuntas, yuk coba lagi!"
    ),
    COMMON_STARS_1(
        clipId = "vo_common_stars_1",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Satu bintang berhasil diraih."
    ),
    COMMON_STARS_2(
        clipId = "vo_common_stars_2",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Dua bintang untuk usahamu."
    ),
    COMMON_STARS_3(
        clipId = "vo_common_stars_3",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Sempurna, tiga bintang penuh!"
    ),
    COMMON_REWARD_EARNED(
        clipId = "vo_common_reward_earned",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Hadiah koin dan poin pengalaman sudah ditambahkan."
    ),
    COMMON_NEW_RECORD(
        clipId = "vo_common_new_record",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Hebat, kamu mencetak rekor baru!"
    ),
    COMMON_GAME_FINISHED(
        clipId = "vo_common_game_finished",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Permainan selesai, terima kasih sudah bermain."
    ),
    COMMON_RESUME(
        clipId = "vo_common_resume",
        category = VoiceClipCategory.COMMON,
        priority = VoicePriority.LOW,
        cooldownMs = 4000L,
        scriptId = "Selamat datang kembali, ayo lanjutkan permainanmu."
    ),

    // ── Game 1: Word Quest (5 klip) ──────────────────────────────────────────────────
    WQ_START_TILES(
        clipId = "vo_wq_start_tiles",
        category = VoiceClipCategory.WORD_QUEST,
        priority = VoicePriority.LOW,
        cooldownMs = 0L,
        scriptId = "Ayo susun huruf menjadi kata Pakpak yang tepat."
    ),
    WQ_START_MASTER(
        clipId = "vo_wq_start_master",
        category = VoiceClipCategory.WORD_QUEST,
        priority = VoicePriority.LOW,
        cooldownMs = 0L,
        scriptId = "Tantangan Master dimulai, jawab cepat sebelum waktu habis."
    ),
    WQ_TIME_LOW(
        clipId = "vo_wq_time_low",
        category = VoiceClipCategory.WORD_QUEST,
        priority = VoicePriority.URGENT,
        cooldownMs = 4000L,
        scriptId = "Waktumu hampir habis, ayo segera pilih!"
    ),
    WQ_TIMEOUT(
        clipId = "vo_wq_timeout",
        category = VoiceClipCategory.WORD_QUEST,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Waktu habis pada ronde ini."
    ),
    WQ_LIVES_EMPTY(
        clipId = "vo_wq_lives_empty",
        category = VoiceClipCategory.WORD_QUEST,
        priority = VoicePriority.URGENT,
        cooldownMs = 0L,
        scriptId = "Nyawamu sudah habis, level berakhir."
    ),

    // ── Game 2: Cocokkan Kata (4 klip) ───────────────────────────────────────────────
    CK_START_PREVIEW(
        clipId = "vo_ck_start_preview",
        category = VoiceClipCategory.COCOKKAN_KATA,
        priority = VoicePriority.LOW,
        cooldownMs = 0L,
        scriptId = "Perhatikan pasangan kata selama tiga detik."
    ),
    CK_PREVIEW_DONE(
        clipId = "vo_ck_preview_done",
        category = VoiceClipCategory.COCOKKAN_KATA,
        priority = VoicePriority.NORMAL,
        cooldownMs = 0L,
        scriptId = "Waktu hafalan selesai, sekarang cocokkan pasangannya."
    ),
    CK_AUTO_MATCH(
        clipId = "vo_ck_auto_match",
        category = VoiceClipCategory.COCOKKAN_KATA,
        priority = VoicePriority.NORMAL,
        cooldownMs = 500L,
        scriptId = "Satu pasangan dicocokkan otomatis."
    ),
    CK_FAIL_AUTOMATCH(
        clipId = "vo_ck_fail_automatch",
        category = VoiceClipCategory.COCOKKAN_KATA,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Terlalu banyak bantuan otomatis, yuk selesaikan secara mandiri."
    ),

    // ── Game 3: Susun Kalimat (2 klip) ───────────────────────────────────────────────
    SK_START(
        clipId = "vo_sk_start",
        category = VoiceClipCategory.SUSUN_KALIMAT,
        priority = VoicePriority.LOW,
        cooldownMs = 0L,
        scriptId = "Lengkapi kalimat bahasa Pakpak sesuai artinya."
    ),
    SK_AUTO_FILL(
        clipId = "vo_sk_auto_fill",
        category = VoiceClipCategory.SUSUN_KALIMAT,
        priority = VoicePriority.NORMAL,
        cooldownMs = 500L,
        scriptId = "Kata kunci telah diisikan secara otomatis."
    ),

    // ── Game 4: Tebak Gambar Budaya (2 klip) ─────────────────────────────────────────
    TG_START(
        clipId = "vo_tg_start",
        category = VoiceClipCategory.TEBAK_GAMBAR,
        priority = VoicePriority.LOW,
        cooldownMs = 0L,
        scriptId = "Amati gambar yang terbuka dan tebak warisan budaya Pakpak."
    ),
    TG_PEEK_USED(
        clipId = "vo_tg_peek_used",
        category = VoiceClipCategory.TEBAK_GAMBAR,
        priority = VoicePriority.NORMAL,
        cooldownMs = 500L,
        scriptId = "Sebagian kisi gambar telah dibuka."
    ),

    // ── Game 5 & Umum Puzzle: Puzzle Gambar (4 klip) ─────────────────────────────────
    PZ_START_SLIDING(
        clipId = "vo_pz_start_sliding",
        category = VoiceClipCategory.PUZZLE_GAMBAR,
        priority = VoicePriority.LOW,
        cooldownMs = 0L,
        scriptId = "Geser kepingan hingga gambar tersusun utuh."
    ),
    PZ_START_JIGSAW(
        clipId = "vo_pz_start_jigsaw",
        category = VoiceClipCategory.PUZZLE_GAMBAR,
        priority = VoicePriority.LOW,
        cooldownMs = 0L,
        scriptId = "Pasangkan setiap kepingan pada kotak yang tepat."
    ),
    PZ_JIGSAW_WRONG(
        clipId = "vo_pz_jigsaw_wrong",
        category = VoiceClipCategory.PUZZLE_GAMBAR,
        priority = VoicePriority.NORMAL,
        cooldownMs = 2500L,
        scriptId = "Posisi kepingan belum cocok, coba kotak lain."
    ),
    PZ_COMPLETE(
        clipId = "vo_pz_complete",
        category = VoiceClipCategory.PUZZLE_GAMBAR,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Hebat, puzzle budaya Pakpak tersusun sempurna!"
    ),

    // ── Game 6: Teka-Teki Pakpak (3 klip) ────────────────────────────────────────────
    TT_START(
        clipId = "vo_tt_start",
        category = VoiceClipCategory.TEKA_TEKI,
        priority = VoicePriority.LOW,
        cooldownMs = 0L,
        scriptId = "Baca petunjuk dengan saksama dan pecahkan teka-teki Pakpak."
    ),
    TT_CLUE_OPEN(
        clipId = "vo_tt_clue_open",
        category = VoiceClipCategory.TEKA_TEKI,
        priority = VoicePriority.NORMAL,
        cooldownMs = 500L,
        scriptId = "Petunjuk tambahan telah dibuka."
    ),
    TT_LIVES_EMPTY(
        clipId = "vo_tt_lives_empty",
        category = VoiceClipCategory.TEKA_TEKI,
        priority = VoicePriority.URGENT,
        cooldownMs = 0L,
        scriptId = "Nyawa lenteramu habis, coba ulangi lagi."
    ),

    // ── Game 7: Puzzle Gambar Sendiri (3 klip) ────────────────────────────────────────
    CP_COMPLETE(
        clipId = "vo_cp_complete",
        category = VoiceClipCategory.CUSTOM_PUZZLE,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Luar biasa, puzzle fotomu selesai disusun!"
    ),
    CP_NEW_BEST_TIME(
        clipId = "vo_cp_new_best_time",
        category = VoiceClipCategory.CUSTOM_PUZZLE,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Rekor waktu tercepat baru tercapai!"
    ),
    CP_NEW_BEST_MOVES(
        clipId = "vo_cp_new_best_moves",
        category = VoiceClipCategory.CUSTOM_PUZZLE,
        priority = VoicePriority.HIGH,
        cooldownMs = 0L,
        scriptId = "Rekor langkah tersedikit baru tercapai!"
    );

    val rawResName: String get() = clipId
    val assetOggPath: String get() = "voice_over/$clipId.ogg"
    val assetWavPath: String get() = "voice_over/$clipId.wav"

    companion object {
        fun findById(clipId: String): GplVoiceClip? = entries.firstOrNull { it.clipId == clipId }

        fun correctVariant(seed: Int): GplVoiceClip =
            if (seed % 2 == 0) COMMON_CORRECT_1 else COMMON_CORRECT_2

        fun wrongVariant(seed: Int): GplVoiceClip =
            if (seed % 2 == 0) COMMON_WRONG_1 else COMMON_WRONG_2

        fun starClip(stars: Int): GplVoiceClip? = when (stars) {
            1 -> COMMON_STARS_1
            2 -> COMMON_STARS_2
            3 -> COMMON_STARS_3
            else -> null
        }
    }
}
