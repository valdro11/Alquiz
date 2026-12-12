package com.alkostream.alquiz.ui.leaderboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alkostream.alquiz.AlquizApp
import com.alkostream.alquiz.data.model.Category
import com.alkostream.alquiz.data.model.LeaderboardScope
import com.alkostream.alquiz.data.model.NicknameResult
import com.alkostream.alquiz.data.repository.LeaderboardResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LeaderboardUiState(
    val categories: List<Category> = emptyList(),
    val board: LeaderboardScope = LeaderboardScope.Overall,
    val result: LeaderboardResult? = null,     // null = po ngarkohet
    val myXp: Int = 0,
    val myRank: Int? = null,                   // vetëm kur nuk je mes rreshtave të shfaqur
    val myNickname: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class LeaderboardViewModel(app: Application) : AndroidViewModel(app) {

    private val alquiz = app as AlquizApp
    private val quizRepo = alquiz.repository
    private val profile = alquiz.profileRepository
    private val lb = alquiz.leaderboardRepository

    private val board = MutableStateFlow<LeaderboardScope>(LeaderboardScope.Overall)
    private val categories = MutableStateFlow<List<Category>>(emptyList())

    /** Tabela live. Ndërrimi i skedës nis me null (ngarkim), që të mos shfaqet tabela e vjetër. */
    private val result: StateFlow<LeaderboardResult?> = board
        .flatMapLatest { b ->
            flow<LeaderboardResult?> {
                emit(null)
                emitAll(lb.observeLeaderboard(b))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** XP-ja ime për skedën e zgjedhur, nga progresi lokal (punon edhe offline). */
    private val myXp: Flow<Int> = combine(board, quizRepo.observeProgress()) { b, progress ->
        when (b) {
            LeaderboardScope.Overall -> progress.values.sumOf { it.xp }
            is LeaderboardScope.Category -> progress[b.categoryId]?.xp ?: 0
        }
    }

    /** Vendi im nëse nuk jam te rreshtat e shfaqur. Kërkon internet, ndaj offline është null. */
    private val myRank: Flow<Int?> = combine(board, myXp, result) { b, x, r -> Triple(b, x, r) }
        .distinctUntilChanged()
        .flatMapLatest { (b, x, r) ->
            flow<Int?> {
                val inList = r?.entries?.any { it.isMe } == true
                if (r == null || r.error || r.fromCache || inList || x <= 0) emit(null)
                else emit(lb.fetchMyRank(b, x))
            }
        }

    val state: StateFlow<LeaderboardUiState> =
        combine(board, categories, result, myXp, myRank) { b, c, r, x, rank ->
            LeaderboardUiState(categories = c, board = b, result = r, myXp = x, myRank = rank)
        }
            .combine(profile.nickname) { s, nick -> s.copy(myNickname = nick ?: "") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LeaderboardUiState())

    init {
        viewModelScope.launch { categories.value = quizRepo.getCategories() }
    }

    fun select(scope: LeaderboardScope) {
        board.value = scope
    }

    /** Ruan nofkën e re. Sinkronizuesi e dërgon vetë te Firestore brenda disa sekondave. */
    fun saveNickname(raw: String, onResult: (NicknameResult) -> Unit) {
        viewModelScope.launch { onResult(profile.saveNickname(raw)) }
    }
}