package com.alkostream.alquiz.data.model


/** Progresi i përdoruesit në një kategori */
data class CategoryProgress(
    val categoryId: String,
    val xp: Int = 0,
    val unlockedLevel: Int = 1,                 // niveli më i lartë i hapur
    val completedLevels: Set<Int> = emptySet()
) {
    fun isLevelUnlocked(level: Int) = level <= unlockedLevel
    fun isLevelCompleted(level: Int) = level in completedLevels
}

/** Rezultati i një loje (për ekranin e përmbledhjes, Hapi 5) */
data class LevelResult(
    val categoryId: String,
    val level: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val xpEarned: Int,
    val livesLeft: Int,
    val passed: Boolean,
    val wrongQuestionIds: List<String>,
    val xpAwarded: Int = xpEarned
)