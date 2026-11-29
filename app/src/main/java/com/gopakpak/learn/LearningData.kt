package com.gopakpak.learn

/** Shared learning pool used by lessons, quizzes and word games. */
object LearningData {
    val pairs: List<QuizPair> by lazy {
        (QuizData.pairs + PakpakVocabulary.kosakataDasar.map {
            QuizPair(it.pakpak.trim(), it.indonesia.trim())
        })
            .filter { it.pakpak.isNotBlank() && it.indonesia.isNotBlank() }
            .distinctBy { "${it.pakpak.lowercase()}|${it.indonesia.lowercase()}" }
    }
}
