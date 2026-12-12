package com.alkostream.alquiz.data.model

import kotlinx.serialization.Serializable

/** Rrënja e skedarit questions.json */
@Serializable
data class QuizData(
    val categories: List<Category>
)

/** Një lëmi (kategori), p.sh. Teknologji */
@Serializable
data class Category(
    val id: String,
    val title: String,
    val emoji: String,
    val description: String = "",
    val colorHex: String = "#7C4DFF",
    val questions: List<Question>
) {
    /** Numrat e niveleve që ekzistojnë në këtë kategori, p.sh. [1, 2, 3] */
    val levelNumbers: List<Int>
        get() = questions.map { it.level }.distinct().sorted()

    /** Pyetjet e një niveli të caktuar */
    fun questionsForLevel(level: Int): List<Question> =
        questions.filter { it.level == level }

    val totalQuestions: Int get() = questions.size
}

/** Një pyetje me 4 alternativa */
@Serializable
data class Question(
    val id: String,
    val level: Int,
    val text: String,
    val options: List<String>,      // saktësisht 4 alternativa
    val correctIndex: Int,          // 0..3, indeksi i përgjigjes së saktë
    val explanation: String         // teksti për kartën "Pse është kështu?"
)