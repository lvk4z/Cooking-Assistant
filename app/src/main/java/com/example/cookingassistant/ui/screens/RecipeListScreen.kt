package com.example.cookingassistant.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.cookingassistant.R
import com.example.cookingassistant.data.Recipe
import com.example.cookingassistant.data.RecipeJsonCodec
import com.example.cookingassistant.ui.RecipeImportResult
import java.io.IOException

@Composable
fun RecipeListScreen(
    recipes: List<Recipe>,
    importResult: RecipeImportResult?,
    onRecipeClick: (Int) -> Unit,
    onImportJson: (String) -> Unit,
    onClearImportResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var localStatusMessage by remember { mutableStateOf<String?>(null) }
    var localStatusIsError by remember { mutableStateOf(false) }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        localStatusMessage = null
        localStatusIsError = false
        try {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                it.readText()
            }
            if (json.isNullOrBlank()) {
                localStatusMessage = resources.getString(R.string.recipe_import_read_error)
                localStatusIsError = true
            } else {
                onImportJson(json)
            }
        } catch (error: IOException) {
            Log.e("RecipeListScreen", "Could not read selected JSON file", error)
            localStatusMessage = resources.getString(R.string.recipe_import_read_error)
            localStatusIsError = true
        }
    }

    val statusMessage = when {
        localStatusMessage != null -> localStatusMessage
        importResult?.importedTitle != null -> stringResource(
            R.string.recipe_import_success,
            importResult.importedTitle
        )
        importResult?.isError == true -> stringResource(R.string.recipe_import_error)
        else -> null
    }
    val statusIsError = localStatusIsError || importResult?.isError == true

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.recipe_list_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.recipe_list_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(
                        ClipData.newPlainText(
                            "recipe_template.json",
                            RecipeJsonCodec.RECIPE_TEMPLATE_JSON
                        )
                    )
                    onClearImportResult()
                    localStatusMessage = resources.getString(R.string.recipe_template_copied)
                    localStatusIsError = false
                    Log.d("RecipeListScreen", "Copied recipe JSON template")
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = stringResource(R.string.recipe_copy_template))
            }
            Button(
                onClick = {
                    onClearImportResult()
                    importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = stringResource(R.string.recipe_import_json))
            }
        }
        if (statusMessage != null) {
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = if (statusIsError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (recipes.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.recipe_list_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            itemsIndexed(items = recipes, key = { _, recipe -> recipe.id }) { index, recipe ->
                Card(
                    onClick = { onRecipeClick(recipe.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(52.dp)
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (index + 1).toString().padStart(2, '0'),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(start = 16.dp)) {
                            Text(
                                text = recipe.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.recipe_card_summary,
                                    resources.getQuantityString(
                                        R.plurals.ingredient_count,
                                        recipe.ingredients.size,
                                        recipe.ingredients.size
                                    ),
                                    resources.getQuantityString(
                                        R.plurals.step_count,
                                        recipe.steps.size,
                                        recipe.steps.size
                                    )
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
