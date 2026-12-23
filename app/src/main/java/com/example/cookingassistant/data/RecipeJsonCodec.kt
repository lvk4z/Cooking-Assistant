package com.example.cookingassistant.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object RecipeJsonCodec {

    val RECIPE_TEMPLATE_JSON: String = """
        {
          "title": "Nazwa przepisu",
          "ingredients": [
            {
              "amount": "200 gramów mąki",
              "names": ["mąka", "mąki", "mąkę"]
            },
            {
              "amount": "2 jajka",
              "names": ["jajko", "jajka", "jajek"]
            }
          ],
          "steps": [
            {
              "text": "Wymieszaj składniki w misce."
            },
            {
              "text": "Smaż przez 3 minuty.",
              "timerSeconds": 180,
              "timerDoneText": "Zdejmij patelnię z ognia i przełóż na talerz."
            }
          ]
        }
    """.trimIndent()

    fun parseRecipe(json: String): Recipe {
        val root = try {
            JSONObject(json)
        } catch (error: JSONException) {
            throw IllegalArgumentException("Invalid JSON format", error)
        }

        val title = root.optString("title").trim()
        require(title.isNotBlank()) { "Recipe title is required" }

        val ingredientsArray = root.optJSONArray("ingredients")
            ?: throw IllegalArgumentException("Recipe ingredients array is required")
        val ingredients = parseIngredientsArray(ingredientsArray)
        require(ingredients.isNotEmpty()) { "Recipe must contain at least one ingredient" }

        val stepsArray = root.optJSONArray("steps")
            ?: throw IllegalArgumentException("Recipe steps array is required")
        val steps = parseStepsArray(stepsArray)
        require(steps.isNotEmpty()) { "Recipe must contain at least one step" }

        return Recipe(
            id = 0,
            title = title,
            ingredients = ingredients,
            steps = steps
        )
    }

    fun encodeIngredients(ingredients: List<Ingredient>): String {
        val array = JSONArray()
        ingredients.forEach { ingredient ->
            val namesArray = JSONArray()
            ingredient.names.forEach { namesArray.put(it) }
            val item = JSONObject()
                .put("amount", ingredient.amount)
                .put("names", namesArray)
            array.put(item)
        }
        return array.toString()
    }

    fun decodeIngredients(json: String): List<Ingredient> {
        return parseIngredientsArray(JSONArray(json))
    }

    fun encodeSteps(steps: List<Step>): String {
        val array = JSONArray()
        steps.forEach { step ->
            val item = JSONObject().put("text", step.text)
            step.timerSeconds?.takeIf { it > 0 }?.let { item.put("timerSeconds", it) }
            step.timerDoneText?.takeIf { it.isNotBlank() }?.let { item.put("timerDoneText", it) }
            array.put(item)
        }
        return array.toString()
    }

    fun decodeSteps(json: String): List<Step> {
        return parseStepsArray(JSONArray(json))
    }

    private fun parseIngredientsArray(array: JSONArray): List<Ingredient> {
        val result = mutableListOf<Ingredient>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index)
                ?: throw IllegalArgumentException("Ingredient at index $index must be an object")
            val amount = item.optString("amount").trim()
            require(amount.isNotBlank()) { "Ingredient amount is required at index $index" }

            val names = mutableListOf<String>()
            val namesArray = item.optJSONArray("names")
            if (namesArray != null) {
                for (nameIndex in 0 until namesArray.length()) {
                    val name = namesArray.optString(nameIndex).trim()
                    if (name.isNotBlank()) names.add(name)
                }
            }
            if (names.isEmpty()) {
                names.add(amount)
            }
            result.add(Ingredient(amount = amount, names = names))
        }
        return result
    }

    private fun parseStepsArray(array: JSONArray): List<Step> {
        val result = mutableListOf<Step>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index)
                ?: throw IllegalArgumentException("Step at index $index must be an object")
            val text = item.optString("text").trim()
            require(text.isNotBlank()) { "Step text is required at index $index" }

            val timerSeconds = if (item.has("timerSeconds") && !item.isNull("timerSeconds")) {
                val value = item.optInt("timerSeconds", -1)
                require(value > 0) { "Step timerSeconds must be positive at index $index" }
                value
            } else {
                null
            }
            val timerDoneText = if (item.has("timerDoneText") && !item.isNull("timerDoneText")) {
                item.optString("timerDoneText").trim().takeIf { it.isNotBlank() }
            } else {
                null
            }
            result.add(Step(text = text, timerSeconds = timerSeconds, timerDoneText = timerDoneText))
        }
        return result
    }
}
