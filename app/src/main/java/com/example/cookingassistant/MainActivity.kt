package com.example.cookingassistant

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.cookingassistant.data.AppDatabase
import com.example.cookingassistant.data.Recipe
import com.example.cookingassistant.data.RecipeRepository
import com.example.cookingassistant.ui.CookingViewModel
import com.example.cookingassistant.ui.RecipeListViewModel
import com.example.cookingassistant.ui.screens.CookingScreen
import com.example.cookingassistant.ui.screens.RecipeIngredientsScreen
import com.example.cookingassistant.ui.screens.RecipeListScreen
import com.example.cookingassistant.ui.theme.CookingAssistantTheme

class MainActivity : ComponentActivity() {

    private data object RecipeListRoute

    private data class IngredientsRoute(val recipeId: Int)

    private data class CookingRoute(val recipeId: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )

        setContent {
            val repository = remember {
                RecipeRepository(AppDatabase.getInstance(applicationContext).recipeDao())
            }
            val backStack = rememberSaveable(
                saver = listSaver<SnapshotStateList<Any>, String>(
                    save = { stack -> stack.map(::saveRoute) },
                    restore = { savedRoutes ->
                        mutableStateListOf<Any>().apply {
                            addAll(savedRoutes.map(::restoreRoute))
                            if (isEmpty()) add(RecipeListRoute)
                        }
                    }
                )
            ) {
                mutableStateListOf<Any>(RecipeListRoute)
            }

            CookingAssistantTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    NavDisplay(
                        backStack = backStack,
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator()
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        onBack = {
                            if (backStack.size > 1) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        },
                        entryProvider = { key ->
                            when (key) {
                                RecipeListRoute -> NavEntry(key) {
                                    val recipeListViewModel: RecipeListViewModel = viewModel(
                                        factory = RecipeListViewModel.factory(repository)
                                    )
                                    val recipes by recipeListViewModel.recipes
                                        .collectAsStateWithLifecycle()
                                    val importResult by recipeListViewModel.importResult
                                        .collectAsStateWithLifecycle()
                                    RecipeListScreen(
                                        recipes = recipes,
                                        importResult = importResult,
                                        onRecipeClick = { id ->
                                            Log.d("CookingAssistant", "Open recipe: $id")
                                            backStack.add(IngredientsRoute(id))
                                        },
                                        onImportJson = recipeListViewModel::importRecipeJson,
                                        onClearImportResult = recipeListViewModel::clearImportResult
                                    )
                                }

                                is IngredientsRoute -> NavEntry(key) {
                                    val recipe by produceState<Recipe?>(
                                        initialValue = null,
                                        key.recipeId
                                    ) {
                                        value = repository.getById(key.recipeId)
                                    }
                                    val loadedRecipe = recipe
                                    if (loadedRecipe == null) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(R.string.recipe_loading),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        RecipeIngredientsScreen(
                                            recipe = loadedRecipe,
                                            onStart = {
                                                if (backStack.lastOrNull() == key) {
                                                    backStack.add(CookingRoute(key.recipeId))
                                                }
                                            },
                                            onBack = {
                                                if (backStack.lastOrNull() == key) {
                                                    backStack.removeAt(backStack.lastIndex)
                                                }
                                            }
                                        )
                                    }
                                }

                                is CookingRoute -> NavEntry(key) {
                                    val cookingViewModel: CookingViewModel = viewModel(
                                        factory = CookingViewModel.factory(
                                            repository,
                                            key.recipeId,
                                            applicationContext
                                        )
                                    )
                                    val state by cookingViewModel.uiState
                                        .collectAsStateWithLifecycle()
                                    CookingScreen(
                                        state = state,
                                        onNextStep = cookingViewModel::nextStep,
                                        onPreviousStep = cookingViewModel::previousStep,
                                        onRestartTimer = cookingViewModel::restartCurrentTimer,
                                        onExit = {
                                            Log.d("CookingAssistant", "Exit cooking")
                                            while (backStack.size > 1) {
                                                backStack.removeAt(backStack.lastIndex)
                                            }
                                        }
                                    )
                                }

                                else -> error("Unknown route: $key")
                            }
                        }
                    )
                }
            }
        }
    }

    private fun saveRoute(route: Any): String = when (route) {
        RecipeListRoute -> "recipes"
        is IngredientsRoute -> "ingredients:${route.recipeId}"
        is CookingRoute -> "cooking:${route.recipeId}"
        else -> error("Unknown route: $route")
    }

    private fun restoreRoute(savedRoute: String): Any = when {
        savedRoute == "recipes" -> RecipeListRoute
        savedRoute.startsWith("ingredients:") -> {
            val recipeId = savedRoute.substringAfter(':').toIntOrNull()
                ?: error("Invalid saved ingredients route: $savedRoute")
            IngredientsRoute(recipeId)
        }
        savedRoute.startsWith("cooking:") -> {
            val recipeId = savedRoute.substringAfter(':').toIntOrNull()
                ?: error("Invalid saved cooking route: $savedRoute")
            CookingRoute(recipeId)
        }
        else -> error("Unknown saved route: $savedRoute")
    }
}
