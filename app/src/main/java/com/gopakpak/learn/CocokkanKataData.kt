package com.gopakpak.learn

/**
 * Sumber khusus Game 2 - Cocokkan Kata.
 * Data asli tetap disimpan di PakpakVocabulary.
 * Frasa panjang dialokasikan untuk pengembangan Game 3.
 */
object CocokkanKataData {

    private val excludedPhrases = setOf(
        "i tengkes ari",
        "sapo i tengah sabah"
    )

    val pairs: List<QuizPair> by lazy {
        PakpakVocabulary.kosakataDasar
            .filterNot {
                it.pakpak.trim().lowercase() in excludedPhrases
            }
            .map {
                QuizPair(
                    it.pakpak.trim(),
                    it.indonesia.trim()
                )
            }
    }
}
