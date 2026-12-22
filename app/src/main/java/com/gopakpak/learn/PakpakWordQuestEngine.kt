package com.gopakpak.learn

import android.content.Context
import org.json.JSONObject

import kotlin.random.Random

/**
 * Mesin inti Pakpak Word Quest.
 *
 * Menggunakan sumber kosakata GPL yang sudah ada.
 * Tidak mengubah data atau terjemahan aslinya.
 */
data class QuestWord(
    val pakpak: String,
    val indonesia: String,
    val category: String? = null,
    val id: String? = null
)

data class QuestLetterTile(
    val id: Int,
    val letter: Char,
    val wordIndex: Int = 0,
    val answerIndex: Int = -1
)

enum class QuestDirection {
    STANDARD,
    PAKPAK_TO_INDONESIA,
    INDONESIA_TO_PAKPAK
}

data class QuestRound(
    val word: QuestWord,
    val tiles: List<QuestLetterTile>,
    val questionLabel: String = "APA BAHASA PAKPAK DARI?",
    val promptText: String = word.indonesia,
    val answerText: String = word.pakpak,
    val direction: QuestDirection = QuestDirection.STANDARD
)

data class QuestMasterRound(
    val left: QuestRound,
    val right: QuestRound
)


data class QuestMasterChoiceQuestion(
    val id: String,
    val word: QuestWord,
    val direction: QuestDirection,
    val promptText: String,
    val answerText: String,
    val options: List<String>
)

object PakpakWordQuestEngine {

    /**
     * Normalisasi hanya untuk membandingkan data,
     * bukan untuk mengubah ejaan sumber.
     */
    private fun normalize(value: String): String =
        value.trim().lowercase()

    /**
     * Mengambil kata satu bagian dari sumber GPL.
     *
     * - Entri kosong dilewati.
     * - Entri multikata dilewati.
     * - Duplikasi pasangan persis disaring.
     * - Kata dengan arti Indonesia berbeda dikecualikan
     *   agar soal tidak ambigu.
     */
    val availableWords: List<QuestWord> by lazy {
        val source = PakpakVocabulary.kosakataDasar
            .filter {
                it.pakpak.isNotBlank() &&
                it.indonesia.isNotBlank() &&
                it.pakpak.trim().split(Regex("\\s+")).size == 1
            }
            .distinctBy {
                "${normalize(it.pakpak)}|${normalize(it.indonesia)}"
            }

        source
            .groupBy { normalize(it.pakpak) }
            .values
            .filter { entries ->
                entries.map {
                    normalize(it.indonesia)
                }.distinct().size == 1
            }
            .map { entries ->
                QuestWord(
                    pakpak = entries.first().pakpak.trim(),
                    indonesia = entries.first().indonesia.trim()
                )
            }
    }


    /**
     * Kosakata yang aman dipakai untuk soal dua arah:
     * - Pakpak satu kata.
     * - Indonesia satu kata.
     * - Tidak ada pasangan ambigu pada kedua arah.
     * Data sumber tidak diubah.
     */
    private fun uniqueBidirectionalWords(
        words: List<QuestWord>
    ): List<QuestWord> {
        val clean = words
            .filter {
                it.pakpak.isNotBlank() &&
                    it.indonesia.isNotBlank() &&
                    it.pakpak.trim().split(Regex("\\s+")).size == 1 &&
                    it.indonesia.trim().split(Regex("\\s+")).size == 1
            }
            .distinctBy {
                "${normalize(it.pakpak)}|${normalize(it.indonesia)}"
            }

        val pakpakUnique = clean
            .groupBy { normalize(it.pakpak) }
            .values
            .filter { group ->
                group.map { normalize(it.indonesia) }.distinct().size == 1
            }
            .map { it.first() }

        return pakpakUnique
            .groupBy { normalize(it.indonesia) }
            .values
            .filter { group ->
                group.map { normalize(it.pakpak) }.distinct().size == 1
            }
            .map { it.first() }
    }

    /** Kandidat Dunia 2: kosakata dasar yang tidak ambigu dua arah. */
    internal val dailyLifeWords: List<QuestWord> by lazy {
        uniqueBidirectionalWords(availableWords)
    }

    /** Kandidat Dunia 3: langsung menggunakan data hewan GPL. */
    internal val animalWords: List<QuestWord> by lazy {
        uniqueBidirectionalWords(
            PakpakAnimalVocabulary.data.map {
                QuestWord(
                    pakpak = it.pakpak.trim(),
                    indonesia = it.indonesia.trim()
                )
            }
        )
    }

    private fun createRandomDirectionRound(
        word: QuestWord,
        random: Random
    ): QuestRound {
        return if (random.nextBoolean()) {
            createRound(
                word = word,
                questionLabel = "APA ARTI KATA PAKPAK INI?",
                promptText = word.pakpak,
                answerText = word.indonesia,
                direction = QuestDirection.PAKPAK_TO_INDONESIA,
                random = random
            )
        } else {
            createRound(
                word = word,
                questionLabel = "APA BAHASA PAKPAK DARI?",
                promptText = word.indonesia,
                answerText = word.pakpak,
                direction = QuestDirection.INDONESIA_TO_PAKPAK,
                random = random
            )
        }
    }

    /**
     * Sesi reguler berdasarkan dunia.
     * Dunia 2 dan 3 menggunakan arah terjemahan acak.
     * Dunia lainnya tetap menggunakan mekanisme standar.
     */

    @Volatile
    private var cachedCultureWords: List<QuestWord>? = null

    /**
     * Memuat sumber soal khusus Budaya Pakpak dari asset JSON.
     * Isi istilah dan pertanyaan dipertahankan sesuai dataset.
     */
    private fun loadCultureWords(context: Context): List<QuestWord> {
        cachedCultureWords?.let { return it }

        val jsonText = context.assets
            .open("wordquest/world4_budaya_pakpak.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val entries = JSONObject(jsonText).getJSONArray("entries")

        val loaded = (0 until entries.length()).mapNotNull { index ->
            val item = entries.optJSONObject(index)
                ?: return@mapNotNull null

            val id = item.optString("id").trim()
            val pakpak = item.optString("pakpak").trim()
            val indonesia = item.optString("indonesia").trim()
            val category = item.optString("category").trim()

            if (id.isBlank() || pakpak.isBlank() || indonesia.isBlank()) {
                null
            } else {
                QuestWord(
                    pakpak = pakpak,
                    indonesia = indonesia,
                    category = category.takeIf { it.isNotBlank() },
                    id = id
                )
            }
        }.distinctBy {
            "${normalize(it.pakpak)}|${normalize(it.indonesia)}"
        }
        cachedCultureWords = loaded
        return loaded
    }

    /**
     * Memilih soal World 4 tanpa pengulangan selama satu siklus dataset.
     * Jika seluruh ID sudah digunakan, riwayat direset.
     * Soal yang sudah dipilih dalam sesi yang sama tetap dikecualikan.
     */
    private fun selectCultureWordsWithoutRepeat(
        context: Context,
        source: List<QuestWord>,
        preferredPool: List<QuestWord>,
        roundCount: Int,
        random: Random,
        range: IntRange
    ): List<QuestWord> {
        require(source.all { !it.id.isNullOrBlank() }) {
            "Ada soal World 4 yang belum memiliki ID."
        }

        val usedIds =
            PakpakWordQuestProgress.getUsedCultureQuestionIds(context)

        val selected = mutableListOf<QuestWord>()
        val selectedIds = mutableSetOf<String>()
        val preferredIds = preferredPool.mapNotNull { it.id }.toSet()

        fun distance(word: QuestWord): Int {
            val length = word.pakpak.count { !it.isWhitespace() }
            return when {
                length in range -> 0
                length < range.first -> range.first - length
                else -> length - range.last
            }
        }

        while (selected.size < roundCount) {
            var available = source.filter { word ->
                val id = word.id ?: return@filter false
                id !in usedIds && id !in selectedIds
            }

            // Seluruh dataset pada siklus ini sudah digunakan.
            // Mulai siklus baru, tetapi jangan gandakan soal dalam sesi aktif.
            if (available.isEmpty()) {
                usedIds.clear()
                available = source.filter {
                    it.id !in selectedIds
                }
            }

            check(available.isNotEmpty()) {
                "Soal World 4 tidak mencukupi untuk membuat sesi."
            }

            // Dahulukan pool sesuai tingkat kesulitan level.
            val preferred = available.filter {
                it.id in preferredIds
            }

            // Jika pool utama sudah habis, ambil soal terdekat
            // dari seluruh soal yang belum digunakan.
            val candidates = if (preferred.isNotEmpty()) {
                preferred
            } else {
                val nearestDistance = available.minOf(::distance)
                available.filter {
                    distance(it) == nearestDistance
                }
            }

            val chosen = candidates.shuffled(random).first()
            val chosenId = chosen.id ?: continue
            selected.add(chosen)
            selectedIds.add(chosenId)
            usedIds.add(chosenId)
        }

        PakpakWordQuestProgress.saveUsedCultureQuestionIds(
            context,
            usedIds
        )

        return selected
    }

    /**
     * Master Kata: pilihan ganda dari kosakata GPL yang sudah tersedia.
     * Pasangan kata tidak diulang dalam satu siklus, termasuk jika arah berubah.
     */
    fun createMasterChoiceSession(
        context: Context,
        level: Int,
        roundCount: Int = 5,
        random: Random = Random.Default
    ): List<QuestMasterChoiceQuestion> {
        require(level in 1..10)
        require(roundCount > 0)

        val source = (availableWords + animalWords + loadCultureWords(context))
            .distinctBy { "${normalize(it.pakpak)}|${normalize(it.indonesia)}" }
        val safeWords = uniqueBidirectionalWords(source)
        require(safeWords.size >= maxOf(roundCount, 4)) {
            "Kosakata unik dua arah belum cukup untuk $roundCount soal Master Kata."
        }

        val used = PakpakWordQuestProgress.getUsedMasterQuestionIds(context)
        val selectedIds = mutableSetOf<String>()
        val directionPlan = buildList {
            repeat(roundCount / 2) {
                add(QuestDirection.PAKPAK_TO_INDONESIA)
                add(QuestDirection.INDONESIA_TO_PAKPAK)
            }
            if (roundCount % 2 == 1) {
                add(if (random.nextBoolean()) QuestDirection.PAKPAK_TO_INDONESIA
                    else QuestDirection.INDONESIA_TO_PAKPAK)
            }
        }.shuffled(random)

        val selected = mutableListOf<Pair<QuestWord, QuestDirection>>()
        directionPlan.forEach { direction ->
            var candidates = safeWords.filter {
                masterQuestionId(it) !in used &&
                    masterQuestionId(it) !in selectedIds
            }
            if (candidates.isEmpty()) {
                // Mulai siklus baru hanya setelah semua pasangan sumber terpakai.
                used.clear()
                candidates = safeWords.filter { masterQuestionId(it) !in selectedIds }
            }
            check(candidates.isNotEmpty()) {
                "Data Master Kata tidak mencukupi untuk sesi ini."
            }
            val word = candidates.random(random)
            val id = masterQuestionId(word)
            selectedIds.add(id)
            used.add(id)
            selected.add(word to direction)
        }

        PakpakWordQuestProgress.saveUsedMasterQuestionIds(context, used)

        return selected.map { (word, direction) ->
            val prompt = if (direction == QuestDirection.PAKPAK_TO_INDONESIA)
                word.pakpak else word.indonesia
            val correct = if (direction == QuestDirection.PAKPAK_TO_INDONESIA)
                word.indonesia else word.pakpak
            val targetOptions = safeWords.map {
                if (direction == QuestDirection.PAKPAK_TO_INDONESIA) it.indonesia
                else it.pakpak
            }.distinctBy(::normalize).filter { normalize(it) != normalize(correct) }
            val distractors = targetOptions.shuffled(random).take(3)
            check(distractors.size == 3) {
                "Pilihan jawaban Master Kata tidak mencukupi."
            }
            QuestMasterChoiceQuestion(
                id = masterQuestionId(word),
                word = word,
                direction = direction,
                promptText = prompt,
                answerText = correct,
                options = (distractors + correct).shuffled(random)
            )
        }
    }

    private fun masterQuestionId(word: QuestWord): String =
        "${normalize(word.pakpak)}|${normalize(word.indonesia)}"

    fun createWorldLevelSession(
        context: Context,
        level: Int,
        world: QuestWorld,
        roundCount: Int = 5,
        random: Random = Random.Default
    ): List<QuestRound> {
        require(level in 1..9) {
            "Level reguler harus berada pada rentang 1–9."
        }
        require(roundCount > 0) {
            "Jumlah ronde harus lebih dari nol."
        }

        val source = when (world) {
            QuestWorld.DAILY_LIFE -> dailyLifeWords
            QuestWorld.NATURE_ANIMALS -> animalWords
            QuestWorld.PAKPAK_CULTURE -> loadCultureWords(context)
            else -> availableWords
        }

        require(source.size >= roundCount) {
            "Kosakata ${world.title} tidak mencukupi: ${source.size} kata."
        }

        val range = when (level) {
            1 -> 3..4
            2 -> 4..5
            3 -> 5..6
            4 -> 6..7
            5 -> 7..8
            6 -> 8..9
            7 -> 9..9
            8 -> 10..10
            else -> 11..13
        }

        // Dunia 4 menghitung panjang huruf tanpa spasi.
        // Dunia lain tetap memakai perhitungan sebelumnya.
        fun difficultyLength(word: QuestWord): Int =
            if (world == QuestWorld.PAKPAK_CULTURE) {
                word.pakpak.count { !it.isWhitespace() }
            } else {
                word.pakpak.length
            }

        val candidates = source.filter {
            difficultyLength(it) in range
        }

        val pool = if (candidates.size >= roundCount) {
            candidates
        } else {
            val ranked = source.sortedBy { word ->
                val length = difficultyLength(word)
                when {
                    length in range -> 0
                    length < range.first -> range.first - length
                    else -> length - range.last
                }
            }

            val cutoff = ranked.take(roundCount).last().let { word ->
                val length = difficultyLength(word)
                when {
                    length in range -> 0
                    length < range.first -> range.first - length
                    else -> length - range.last
                }
            }

            ranked.filter { word ->
                val length = difficultyLength(word)
                when {
                    length in range -> 0
                    length < range.first -> range.first - length
                    else -> length - range.last
                } <= cutoff
            }
        }

        val selected = if (world == QuestWorld.PAKPAK_CULTURE) {
            selectCultureWordsWithoutRepeat(
                context = context,
                source = source,
                preferredPool = pool,
                roundCount = roundCount,
                random = random,
                range = range
            )
        } else {
            pool.shuffled(random).take(roundCount)
        }

        return selected.map { word ->
            if (
                world == QuestWorld.DAILY_LIFE ||
                world == QuestWorld.NATURE_ANIMALS
            ) {
                createRandomDirectionRound(word, random)
            } else {
                createRound(word, random)
            }
        }
    }

    /**
     * Sesi level dengan rentang panjang kata Pakpak yang bertahap.
     * Panjang dihitung dari String.length, termasuk tanda hubung.
     */
    fun createLevelSession(
        level: Int,
        roundCount: Int = 5,
        random: Random = Random.Default
    ): List<QuestRound> {
        require(level in 1..9) { "Level reguler harus berada pada rentang 1–9." }
        require(roundCount > 0) { "Jumlah ronde harus lebih dari nol." }

        val range = when (level) {
            1 -> 3..4
            2 -> 4..5
            3 -> 5..6
            4 -> 6..7
            5 -> 7..8
            6 -> 8..9
            7 -> 9..9
            8 -> 10..10
            else -> 11..13
        }
        val candidates = availableWords.filter { it.pakpak.length in range }
        require(candidates.size >= roundCount) {
            "Kosakata untuk Level $level tidak mencukupi: ${candidates.size} kata."
        }
        return candidates.shuffled(random).take(roundCount).map { createRound(it, random) }
    }

    /**
     * Master Challenge: lima ronde, masing-masing dua soal dengan arah tetap.
     * Sepuluh kata dipilih tanpa pengulangan dalam satu sesi.
     */
    fun createMasterPairs(
        roundCount: Int = 5,
        random: Random = Random.Default
    ): List<QuestMasterRound> {
        require(roundCount > 0) { "Jumlah ronde Master harus lebih dari nol." }

        val candidates = availableWords
            .filter {
                it.pakpak.length >= 8 &&
                    it.indonesia.trim().split(Regex("\\s+")).size == 1
            }
            .groupBy { normalize(it.indonesia) }
            .values
            .filter { group ->
                group.map { normalize(it.pakpak) }.distinct().size == 1
            }
            .map { it.first() }

        require(candidates.size >= roundCount * 2) {
            "Kosakata Master Challenge tidak mencukupi untuk ${roundCount * 2} soal."
        }

        val selected = candidates.shuffled(random).take(roundCount * 2)
        return List(roundCount) { index ->
            val indonesiaToPakpak = selected[index * 2]
            val pakpakToIndonesia = selected[index * 2 + 1]
            QuestMasterRound(
                left = createRound(
                    word = indonesiaToPakpak,
                    questionLabel = "INDONESIA → PAKPAK",
                    promptText = indonesiaToPakpak.indonesia,
                    answerText = indonesiaToPakpak.pakpak,
                    direction = QuestDirection.INDONESIA_TO_PAKPAK,
                    random = random
                ),
                right = createRound(
                    word = pakpakToIndonesia,
                    questionLabel = "PAKPAK → INDONESIA",
                    promptText = pakpakToIndonesia.pakpak,
                    answerText = pakpakToIndonesia.indonesia,
                    direction = QuestDirection.PAKPAK_TO_INDONESIA,
                    random = random
                )
            )
        }
    }

    /**
     * Membuat sesi dengan kata yang tidak berulang.
     */
    fun createSession(
        roundCount: Int = 5,
        random: Random = Random.Default
    ): List<QuestRound> {
        require(roundCount > 0) {
            "Jumlah ronde harus lebih dari nol."
        }

        val selected = availableWords.shuffled(random)
            .take(roundCount)

        return selected.map { createRound(it, random) }
    }

    fun createWorldMasterSession(
        world: QuestWorld,
        roundCount: Int = 5,
        random: Random = Random.Default
    ): List<QuestRound> {
        require(roundCount >= 2) {
            "Master Challenge minimal membutuhkan dua ronde."
        }
        if (world == QuestWorld.INTRODUCTION) {
            return createMasterSession(roundCount = roundCount, random = random)
        }

        val source = when (world) {
            QuestWorld.DAILY_LIFE -> dailyLifeWords
            QuestWorld.NATURE_ANIMALS -> animalWords
            else -> error("World ${world.name} tidak menggunakan createWorldMasterSession sinkron.")
        }

        require(source.size >= roundCount) {
            "Kosakata Master Challenge ${world.title} tidak mencukupi: ${source.size} kata."
        }

        val preferred = source.filter { it.pakpak.length >= 8 }
        val selected = if (preferred.size >= roundCount) {
            preferred.shuffled(random).take(roundCount)
        } else {
            val remaining = source
                .filter { it !in preferred }
                .sortedByDescending { it.pakpak.length }
            (preferred.shuffled(random) + remaining.take(roundCount - preferred.size))
                .shuffled(random)
        }

        val directions = buildList {
            repeat(roundCount / 2) {
                add(QuestDirection.PAKPAK_TO_INDONESIA)
                add(QuestDirection.INDONESIA_TO_PAKPAK)
            }
            if (roundCount % 2 != 0) {
                add(
                    if (random.nextBoolean()) {
                        QuestDirection.PAKPAK_TO_INDONESIA
                    } else {
                        QuestDirection.INDONESIA_TO_PAKPAK
                    }
                )
            }
        }.shuffled(random)

        return selected.mapIndexed { index, word ->
            when (val direction = directions[index]) {
                QuestDirection.PAKPAK_TO_INDONESIA ->
                    createRound(
                        word = word,
                        questionLabel = "APA ARTI KATA PAKPAK INI?",
                        promptText = word.pakpak,
                        answerText = word.indonesia,
                        direction = direction,
                        random = random
                    )

                QuestDirection.INDONESIA_TO_PAKPAK ->
                    createRound(
                        word = word,
                        questionLabel = "APA BAHASA PAKPAK DARI?",
                        promptText = word.indonesia,
                        answerText = word.pakpak,
                        direction = direction,
                        random = random
                    )

                else -> error("Arah Master Challenge tidak valid.")
            }
        }
    }

    /**
     * Sesi Master Level 10 khusus Dunia 4 (Budaya Pakpak).
     * Mempertahankan arah standar (Indonesia -> istilah budaya Pakpak) tanpa mengulang ID budaya.
     */
    fun createCultureMasterSession(
        context: Context,
        roundCount: Int = 5,
        random: Random = Random.Default
    ): List<QuestRound> {
        require(roundCount >= 2) {
            "Master Challenge Budaya Pakpak minimal membutuhkan dua ronde."
        }
        val source = loadCultureWords(context)
        require(source.size >= roundCount) {
            "Kosakata Budaya Pakpak tidak mencukupi: ${source.size} kata."
        }
        val range = 12..30
        val preferred = source.filter { word ->
            word.pakpak.count { !it.isWhitespace() } in range
        }
        val selected = selectCultureWordsWithoutRepeat(
            context = context,
            source = source,
            preferredPool = preferred,
            roundCount = roundCount,
            random = random,
            range = range
        )
        return selected.map { word ->
            createRound(
                word = word,
                questionLabel = "TANTANGAN MASTER BUDAYA PAKPAK",
                promptText = word.indonesia,
                answerText = word.pakpak,
                direction = QuestDirection.STANDARD,
                random = random
            )
        }
    }

    /**
     * Membuat ubin huruf dengan ID unik.
     * Huruf yang sama tetap memiliki ID berbeda.
     */
    fun createMasterSession(
        roundCount: Int = 5,
        random: Random = Random.Default
    ): List<QuestRound> {
        require(roundCount >= 2) {
            "Master Challenge minimal membutuhkan dua ronde."
        }

        val candidates = availableWords
            .filter {
                it.pakpak.length >= 8 &&
                    it.indonesia.trim().split(Regex("\\s+")).size == 1
            }
            .groupBy { normalize(it.indonesia) }
            .values
            .filter { group ->
                group.map { normalize(it.pakpak) }.distinct().size == 1
            }
            .map { it.first() }
            .shuffled(random)

        require(candidates.size >= roundCount) {
            "Kosakata Master Challenge tidak mencukupi."
        }

        val directions = buildList {
            repeat(roundCount / 2) {
                add(QuestDirection.PAKPAK_TO_INDONESIA)
                add(QuestDirection.INDONESIA_TO_PAKPAK)
            }
            if (roundCount % 2 != 0) {
                add(
                    if (random.nextBoolean())
                        QuestDirection.PAKPAK_TO_INDONESIA
                    else
                        QuestDirection.INDONESIA_TO_PAKPAK
                )
            }
        }.shuffled(random)

        return candidates.take(roundCount).mapIndexed { index, word ->
            val direction = directions[index]

            when (direction) {
                QuestDirection.PAKPAK_TO_INDONESIA ->
                    createRound(
                        word = word,
                        questionLabel = "APA ARTI KATA PAKPAK INI?",
                        promptText = word.pakpak,
                        answerText = word.indonesia,
                        direction = direction,
                        random = random
                    )

                QuestDirection.INDONESIA_TO_PAKPAK ->
                    createRound(
                        word = word,
                        questionLabel = "APA BAHASA PAKPAK DARI?",
                        promptText = word.indonesia,
                        answerText = word.pakpak,
                        direction = direction,
                        random = random
                    )

                else -> error("Arah Master Challenge tidak valid.")
            }
        }
    }

    fun createRound(
        word: QuestWord,
        random: Random = Random.Default
    ): QuestRound = createRound(
        word = word,
        questionLabel = "APA BAHASA PAKPAK DARI?",
        promptText = word.indonesia,
        answerText = word.pakpak,
        direction = QuestDirection.STANDARD,
        random = random
    )

    private fun createRound(
        word: QuestWord,
        questionLabel: String,
        promptText: String,
        answerText: String,
        direction: QuestDirection,
        random: Random
    ): QuestRound {
        var tileId = 0
        var wordIndex = 0
        val tiles = answerText.mapIndexedNotNull { answerIndex, character ->
            when {
                character.isLetter() -> QuestLetterTile(
                    id = tileId++,
                    letter = character,
                    wordIndex = wordIndex,
                    answerIndex = answerIndex
                )
                character.isWhitespace() -> {
                    wordIndex++
                    null
                }
                else -> null
            }
        }.shuffled(random)

        return QuestRound(
            word = word,
            tiles = tiles,
            questionLabel = questionLabel,
            promptText = promptText,
            answerText = answerText,
            direction = direction
        )
    }

    /**
     * Memeriksa susunan jawaban tanpa mengubah
     * ejaan asli pada sumber kosakata.
     */
    fun isCorrect(
        expected: String,
        answer: String
    ): Boolean {
        return normalize(expected) == normalize(answer)
    }

    /**
     * Menyusun karakter dari ubin yang dipilih.
     */
    fun buildAnswer(
        tiles: List<QuestLetterTile>,
        selectedIds: List<Int>
    ): String {
        val tileMap = tiles.associateBy { it.id }
        val selectedTiles = selectedIds.mapNotNull { tileMap[it] }

        return buildString {
            selectedTiles.forEachIndexed { index, tile ->
                if (
                    index > 0 &&
                    tile.wordIndex != selectedTiles[index - 1].wordIndex
                ) {
                    append(' ')
                }
                append(tile.letter)
            }
        }.uppercase()
    }

    /**
     * Membentuk jawaban dengan huruf hint tetap pada posisi aslinya.
     * Pilihan pemain mengisi slot huruf yang tidak terkunci secara berurutan.
     */
    fun buildAnswerWithHints(
        answerText: String,
        tiles: List<QuestLetterTile>,
        selectedIds: List<Int>,
        hintedAnswerIndices: Set<Int>
    ): String {
        val hintedTiles = tiles
            .filter { it.answerIndex in hintedAnswerIndices }
            .associateBy { it.answerIndex }
        val tileMap = tiles.associateBy { it.id }
        val selectedTiles = selectedIds.mapNotNull { tileMap[it] }
        var selectedCursor = 0

        return buildString {
            answerText.forEachIndexed { answerIndex, character ->
                if (character.isLetter()) {
                    val tile = if (answerIndex in hintedAnswerIndices) {
                        hintedTiles[answerIndex]
                    } else {
                        selectedTiles.getOrNull(selectedCursor++)
                    }
                    append(tile?.letter ?: ' ')
                } else {
                    append(character)
                }
            }
        }.uppercase()
    }
}
