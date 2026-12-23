package com.example.cookingassistant.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cookingassistant.data.Recipe
import com.example.cookingassistant.data.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RecipeImportResult(
    val importedTitle: String? = null,
    val isError: Boolean = false
)

class RecipeListViewModel(
    private val repository: RecipeRepository
) : ViewModel() {

    val recipes: StateFlow<List<Recipe>> = repository.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _importResult = MutableStateFlow<RecipeImportResult?>(null)
    val importResult: StateFlow<RecipeImportResult?> = _importResult.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultRecipes()
        }
    }

    fun importRecipeJson(json: String) {
        viewModelScope.launch {
            try {
                val recipe = repository.importFromJson(json)
                _importResult.value = RecipeImportResult(importedTitle = recipe.title)
            } catch (error: IllegalArgumentException) {
                Log.w("RecipeListViewModel", "Recipe import failed: ${error.message}")
                _importResult.value = RecipeImportResult(isError = true)
            }
        }
    }

    fun clearImportResult() {
        _importResult.value = null
    }

    companion object {
        fun factory(repository: RecipeRepository) = viewModelFactory {
            initializer {
                RecipeListViewModel(repository)
            }
        }
    }
}
