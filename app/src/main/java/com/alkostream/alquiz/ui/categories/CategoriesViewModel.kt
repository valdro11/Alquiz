package com.alkostream.alquiz.ui.categories

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alkostream.alquiz.AlquizApp
import com.alkostream.alquiz.data.model.Category
import com.alkostream.alquiz.data.model.CategoryProgress
import com.alkostream.alquiz.data.repository.QuizRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CategoryUi(
    val category: Category,
    val progress: CategoryProgress?,
    val percent: Int
)

class CategoriesViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as AlquizApp).repository

    private val _items = MutableStateFlow<List<CategoryUi>>(emptyList())
    val items: StateFlow<List<CategoryUi>> = _items.asStateFlow()

    init {
        viewModelScope.launch {
            val categories = repo.getCategories()
            repo.observeProgress().collect { progressMap ->
                _items.value = categories.map { c ->
                    val p = progressMap[c.id]
                    CategoryUi(c, p, QuizRepository.progressPercent(c, p))
                }
            }
        }
    }
}