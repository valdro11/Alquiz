package com.alkostream.alquiz.ui.quiz

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.alkostream.alquiz.AlquizApp
import com.alkostream.alquiz.data.model.LevelResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val QUESTION_TIME_MS = 20_000L
private const val MAX_LIVES = 3
private const val XP_CORRECT = 10
private const val XP_SPEED_BONUS = 5
private const val PASS_PERCENT = 60

/** Një alternativë e përzier: mban indeksin origjinal nga JSON. */
data class OptionUi(val originalIndex: Int, val text: String)

data class QuizUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val categoryTitle: String = "",
    val accentHex: String = "#7C4DFF",
    val level: Int = 1,
    val questionNumber: Int = 1,
    val totalQuestions: Int = 0,
    val questionText: String = "",
    val options: List<OptionUi> = emptyList(),
    val hiddenPositions: Set<Int> = emptySet(),   // pozicionet e fshira nga 50/50
    val correctPosition: Int = -1,
    val selectedPosition: Int? = null,
    val answered: Boolean = false,
    val timedOut: Boolean = false,
    val explanation: String = "",
    val lives: Int = MAX_LIVES,
    val xp: Int = 0,
    val timeLeftMs: Long = QUESTION_TIME_MS,
    val fiftyUses: Int = 0,
    val isLastStep: Boolean = false,
    val result: LevelResult? = null               // plotësohet kur mbaron niveli
)

class QuizViewModel(
    app: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(app) {

    private val repo = (app as AlquizApp).repository
    private val categoryId: String = checkNotNull(savedStateHandle["categoryId"])
    private val level: Int = checkNotNull(savedStateHandle["level"])

    private val _state = MutableStateFlow(QuizUiState(level = level))
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    private var questions = emptyList<com.alkostream.alquiz.data.model.Question>()
    private var index = 0
    private var correctCount = 0
    private val wrongIds = mutableListOf<String>()
    private var timerJob: Job? = null
    private var finishing = false

    init {
        viewModelScope.launch {
            val category = repo.getCategory(categoryId)
            val list = category?.questionsForLevel(level)?.shuffled().orEmpty()
            if (category == null || list.isEmpty()) {
                _state.update { it.copy(loading = false, error = "Ky nivel nuk ka pyetje.") }
                return@launch
            }
            questions = list
            _state.update { it.copy(categoryTitle = category.title, accentHex = category.colorHex) }
            showQuestion(0)
        }
    }

    private fun showQuestion(i: Int) {
        index = i
        val q = questions[i]
        val shuffled = q.options.mapIndexed { idx, text -> OptionUi(idx, text) }.shuffled()
        _state.update { s ->
            s.copy(
                loading = false,
                questionNumber = i + 1,
                totalQuestions = questions.size,
                questionText = q.text,
                options = shuffled,
                hiddenPositions = emptySet(),
                correctPosition = shuffled.indexOfFirst { o -> o.originalIndex == q.correctIndex },
                selectedPosition = null,
                answered = false,
                timedOut = false,
                explanation = q.explanation,
                timeLeftMs = QUESTION_TIME_MS,
                isLastStep = i == questions.size - 1
            )
        }
        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var last = SystemClock.elapsedRealtime()
            while (_state.value.timeLeftMs > 0) {
                delay(100)
                val now = SystemClock.elapsedRealtime()
                val dt = now - last
                last = now
                _state.update { it.copy(timeLeftMs = (it.timeLeftMs - dt).coerceAtLeast(0)) }
            }
            if (!_state.value.answered) resolve(null)   // koha mbaroi
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
    }

    fun resumeTimer() {
        val s = _state.value
        if (!s.loading && s.error == null && !s.answered && s.result == null && questions.isNotEmpty()) {
            startTimer()
        }
    }

    fun selectAnswer(position: Int) {
        val s = _state.value
        if (s.loading || s.answered || position in s.hiddenPositions) return
        resolve(position)
    }

    /** position = null nënkupton që koha mbaroi. */
    private fun resolve(position: Int?) {
        timerJob?.cancel()
        val s = _state.value
        if (s.answered) return
        val correct = position != null && position == s.correctPosition

        var gained = 0
        if (correct) {
            correctCount++
            gained = XP_CORRECT + if (s.timeLeftMs > QUESTION_TIME_MS / 2) XP_SPEED_BONUS else 0
        } else {
            wrongIds += questions[index].id
        }

        _state.update {
            it.copy(
                answered = true,
                selectedPosition = position,
                timedOut = position == null,
                lives = if (correct) it.lives else it.lives - 1,
                xp = it.xp + gained
            )
        }
    }

    fun useFiftyFifty() {
        val s = _state.value
        // vetëm një herë për pyetje
        if (s.loading || s.answered || s.hiddenPositions.isNotEmpty()) return
        val toHide = s.options.indices
            .filter { it != s.correctPosition }
            .shuffled()
            .take(2)
            .toSet()
        _state.update { it.copy(hiddenPositions = toHide, fiftyUses = it.fiftyUses + 1) }
    }

    fun next() {
        val s = _state.value
        if (!s.answered) return
        if (s.lives <= 0 || index >= questions.size - 1) finish() else showQuestion(index + 1)
    }

    private fun finish() {
        if (finishing) return
        finishing = true
        val s = _state.value
        val total = questions.size
        val passed = s.lives > 0 && (correctCount * 100 / total) >= PASS_PERCENT
        val result = LevelResult(
            categoryId = categoryId,
            level = level,
            correctCount = correctCount,
            totalQuestions = total,
            xpEarned = s.xp,
            livesLeft = s.lives,
            passed = passed,
            wrongQuestionIds = wrongIds.toList()
        )
        viewModelScope.launch {
            repo.completeLevel(categoryId, level, s.xp, passed)
            repo.lastResult = result          // <-- SHTOJE
            _state.update { it.copy(result = result) }
        }
    }
}