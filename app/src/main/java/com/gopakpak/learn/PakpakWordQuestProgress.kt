package com.gopakpak.learn

import android.content.Context

enum class QuestWorld(
    val id: Int,
    val title: String,
    val description: String,
    val levelCount: Int
) {
    INTRODUCTION(1, "Pengenalan Kata", "Mulai petualangan mengenal kosakata Pakpak.", 10),
    DAILY_LIFE(2, "Kehidupan Sehari-hari", "Temukan kata-kata untuk kehidupan sehari-hari.", 10),
    NATURE_ANIMALS(3, "Alam dan Hewan", "Jelajahi kosakata alam dan hewan.", 10),
    PAKPAK_CULTURE(4, "Budaya Pakpak", "Kenali kosakata yang berkaitan dengan budaya Pakpak.", 10),
    WORD_MASTER(5, "Master Kata", "Uji kosakata Pakpak melalui tantangan cepat.", 10)
}

data class QuestLevelProgress(
    val unlocked: Boolean,
    val completed: Boolean,
    val bestStars: Int,
    val bestScore: Int
)

object PakpakWordQuestProgress {

    private const val PREFS_NAME = "gpl_word_quest_progress_v1"
    private const val KEY_COMPLETED = "completed"
    private const val KEY_STARS = "stars"
    private const val KEY_SCORE = "score"
    private const val KEY_CULTURE_USED_IDS = "w4_used_question_ids"
    private const val KEY_MASTER_USED_IDS = "w5_used_question_ids"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    /**
     * Riwayat ID soal World 4 yang sudah digunakan pada siklus berjalan.
     */
    fun getUsedCultureQuestionIds(context: Context): MutableSet<String> =
        prefs(context)
            .getStringSet(KEY_CULTURE_USED_IDS, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()

    /** Riwayat pasangan kata yang sudah dipakai World 5 dalam siklus aktif. */
    fun getUsedMasterQuestionIds(context: Context): MutableSet<String> =
        prefs(context)
            .getStringSet(KEY_MASTER_USED_IDS, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()

    fun saveUsedMasterQuestionIds(context: Context, ids: Set<String>) {
        prefs(context).edit()
            .putStringSet(KEY_MASTER_USED_IDS, ids.toSet())
            .apply()
    }

    fun saveUsedCultureQuestionIds(
        context: Context,
        ids: Set<String>
    ) {
        prefs(context).edit()
            .putStringSet(KEY_CULTURE_USED_IDS, ids.toSet())
            .apply()
    }


    private fun levelKey(worldId: Int, level: Int, field: String) =
        "w${worldId}_l${level}_$field"

    fun worlds(): List<QuestWorld> = QuestWorld.entries

    fun levelCount(world: QuestWorld): Int = world.levelCount

    fun isWorldUnlocked(context: Context, world: QuestWorld): Boolean {
        if (world == QuestWorld.INTRODUCTION) return true

        val previous = QuestWorld.entries[world.id - 2]

        return isLevelCompleted(
            context,
            previous,
            previous.levelCount
        )
    }

    fun isLevelUnlocked(
        context: Context,
        world: QuestWorld,
        level: Int
    ): Boolean {
        if (level !in 1..world.levelCount) return false
        if (!isWorldUnlocked(context, world)) return false

        if (level == 1) return true

        return isLevelCompleted(context, world, level - 1)
    }

    fun isLevelCompleted(
        context: Context,
        world: QuestWorld,
        level: Int
    ): Boolean =
        prefs(context).getBoolean(
            levelKey(world.id, level, KEY_COMPLETED),
            false
        )

    fun getLevelProgress(
        context: Context,
        world: QuestWorld,
        level: Int
    ): QuestLevelProgress {
        val p = prefs(context)

        val completed = p.getBoolean(
            levelKey(world.id, level, KEY_COMPLETED),
            false
        )

        val stars = p.getInt(
            levelKey(world.id, level, KEY_STARS),
            0
        ).coerceIn(0, 3)

        val score = p.getInt(
            levelKey(world.id, level, KEY_SCORE),
            0
        ).coerceAtLeast(0)

        return QuestLevelProgress(
            unlocked = isLevelUnlocked(context, world, level),
            completed = completed,
            bestStars = stars,
            bestScore = score
        )
    }

    /**
     * Simpan hasil level dan pertahankan pencapaian terbaik.
     */
    fun recordLevelResult(
        context: Context,
        world: QuestWorld,
        level: Int,
        stars: Int,
        score: Int,
        enforceUnlockCheck: Boolean = true
    ): Boolean {
        require(level in 1..world.levelCount) {
            "Level tidak valid."
        }

        require(stars in 0..3) {
            "Bintang harus antara 0 dan 3."
        }

        require(score >= 0) {
            "Skor tidak boleh negatif."
        }

        if (enforceUnlockCheck && !isLevelUnlocked(context, world, level)) {
            return false
        }

        val p = prefs(context)

        val completedKey =
            levelKey(world.id, level, KEY_COMPLETED)

        val starsKey =
            levelKey(world.id, level, KEY_STARS)

        val scoreKey =
            levelKey(world.id, level, KEY_SCORE)

        p.edit()
            .putBoolean(completedKey, true)
            .putInt(
                starsKey,
                maxOf(p.getInt(starsKey, 0), stars)
            )
            .putInt(
                scoreKey,
                maxOf(p.getInt(scoreKey, 0), score)
            )
            .apply()

        return true
    }

    fun completedLevels(
        context: Context,
        world: QuestWorld
    ): Int =
        (1..world.levelCount).count {
            isLevelCompleted(context, world, it)
        }

    fun totalCompletedLevels(context: Context): Int =
        QuestWorld.entries.sumOf {
            completedLevels(context, it)
        }

    fun totalStars(context: Context): Int =
        QuestWorld.entries.sumOf { world ->
            (1..world.levelCount).sumOf {
                getLevelProgress(context, world, it).bestStars
            }
        }

    fun worldProgress(
        context: Context,
        world: QuestWorld
    ): Float =
        completedLevels(context, world).toFloat() /
            world.levelCount
}
