package com.example.cookingassistant.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.cookingassistant.R
import com.example.cookingassistant.data.Recipe

@Composable
fun RecipeIngredientsScreen(
    recipe: Recipe,
    onStart: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var checkedIngredients by rememberSaveable(recipe.id) {
        mutableStateOf(List(recipe.ingredients.size) { false })
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = recipe.title, style = MaterialTheme.typography.headlineMedium)
        Text(text = stringResource(R.string.cooking_ingredients))
        Text(text = stringResource(R.string.ingredients_check_hint))
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
        ) {
            recipe.ingredients.forEachIndexed { index, ingredient ->
                val checked = checkedIngredients[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .toggleable(
                            value = checked,
                            role = Role.Checkbox,
                            onValueChange = { value ->
                                checkedIngredients = checkedIngredients.mapIndexed { i, previous ->
                                    if (i == index) value else previous
                                }
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Text(text = ingredient.amount, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(text = stringResource(R.string.ingredients_start))
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(text = stringResource(R.string.ingredients_back))
        }
    }
}
