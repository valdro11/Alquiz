package com.alkostream.alquiz.ui.summary

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.alkostream.alquiz.AlquizApp
import com.alkostream.alquiz.data.model.LevelResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ReviewItem(
    val question: String,
    val correctAnswer: String,
    val explanation: String
)

data class SummaryState(
    val loading: Boolean = true,
    val error: String? = null,
    val result: LevelResult? = null,
    val categoryTitle: String = "",
    val accentHex: String = "#7C4DFF",
    val hasNextLevel: Boolean = false,
    val stars: Int = 0,
    val review: List<ReviewItem> = emptyList()
)

class SummaryViewModel(
    app: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(app) {

    private val repo = (app as AlquizApp).repository
    private val categoryId: String = checkNotNull(savedStateHandle["categoryId"])
    private val level: Int = checkNotNull(savedStateHandle["level"])

    private val _state = MutableStateFlow(SummaryState())
    val state: StateFlow<SummaryState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val result = repo.lastResult?.takeIf { it.categoryId == categoryId && it.level == level }
            val category = repo.getCategory(categoryId)

            if (result == null || category == null) {
                _state.value = SummaryState(loading = false, error = "Rezultati nuk u gjet.")
                return@launch
            }

            val percent = result.correctCount * 100 / result.totalQuestions.coerceAtLeast(1)
            val stars = when {
                !result.passed -> 0
                percent == 100 -> 3
                percent >= 80 -> 2
                else -> 1
            }
            val review = result.wrongQuestionIds.mapNotNull { id ->
                category.questions.firstOrNull { it.id == id }?.let {
                    ReviewItem(it.text, it.options[it.correctIndex], it.explanation)
                }
            }

            _state.value = SummaryState(
                loading = false,
                result = result,
                categoryTitle = category.title,
                accentHex = category.colorHex,
                hasNextLevel = (level + 1) in category.levelNumbers,
                stars = stars,
                review = review
            )
        }
    }
}