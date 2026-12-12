package com.alkostream.alquiz.ui.levels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.alkostream.alquiz.AlquizApp
import com.alkostream.alquiz.data.model.Category
import com.alkostream.alquiz.data.model.CategoryProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LevelsState(
    val category: Category? = null,
    val progress: CategoryProgress? = null
)

class LevelsViewModel(
    app: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(app) {

    private val repo = (app as AlquizApp).repository
    private val categoryId: String = checkNotNull(savedStateHandle["categoryId"])

    private val _state = MutableStateFlow(LevelsState())
    val state: StateFlow<LevelsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val category = repo.getCategory(categoryId)
            repo.observeProgress().collect { map ->
                _state.value = LevelsState(category, map[categoryId])
            }
        }
    }
}