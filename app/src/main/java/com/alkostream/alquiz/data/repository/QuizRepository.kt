package com.alkostream.alquiz.data.repository

import android.content.Context
import com.alkostream.alquiz.data.local.ProgressDataStore
import com.alkostream.alquiz.data.model.Category
import com.alkostream.alquiz.data.model.CategoryProgress
import com.alkostream.alquiz.data.model.QuizData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import com.alkostream.alquiz.data.model.LevelResult

class QuizRepository(
    private val context: Context,
    private val store: ProgressDataStore
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var cached: List<Category>? = null

    /** Rezultati i lojës së fundit, i lexuar nga ekrani i përmbledhjes. */
    var lastResult: LevelResult? = null

    /** Ngarkon kategoritë nga assets/questions.json (vetëm herën e parë). */
    suspend fun getCategories(): List<Category> {
        cached?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            context.assets.open("questions.json").bufferedReader().use {
                json.decodeFromString<QuizData>(it.readText()).categories
            }
        }
        cached = loaded
        return loaded
    }

    suspend fun getCategory(id: String): Category? =
        getCategories().firstOrNull { it.id == id }

    /** Progresi i të gjitha kategorive si Flow. */
    fun observeProgress(): Flow<Map<String, CategoryProgress>> = flow {
        val ids = getCategories().map { it.id }
        emitAll(store.observeProgress(ids))
    }

    /** Ruan rezultatin e nivelit dhe zhbllokon nivelin tjetër nëse është kaluar. */
    /** Ruan rezultatin e nivelit dhe kthen XP-në që u shtua vërtet te totali. */
    suspend fun completeLevel(categoryId: String, level: Int, xpEarned: Int, passed: Boolean): Int {
        val category = getCategory(categoryId) ?: return 0
        val maxLevel = category.levelNumbers.maxOrNull() ?: 1
        return store.saveLevelResult(categoryId, level, xpEarned, passed, maxLevel)
    }

    suspend fun resetProgress() = store.resetAll()

    companion object {
        /** Përqindja e progresit: pyetjet e niveleve të përfunduara / të gjitha pyetjet. */
        fun progressPercent(category: Category, progress: CategoryProgress?): Int {
            if (category.totalQuestions == 0 || progress == null) return 0
            val done = progress.completedLevels.sumOf { category.questionsForLevel(it).size }
            return (done * 100) / category.totalQuestions
        }
    }
}