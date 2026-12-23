package com.example.cookingassistant.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RecipeRepository(
    private val recipeDao: RecipeDao
) {

    fun observeAll(): Flow<List<Recipe>> {
        return recipeDao.observeAll().map { entities ->
            entities.map(::toRecipe)
        }
    }

    suspend fun getById(id: Int): Recipe? {
        return recipeDao.getById(id)?.let(::toRecipe)
    }

    suspend fun ensureDefaultRecipes() {
        val defaults = defaultRecipes()
        if (recipeDao.count() == 0) {
            recipeDao.insertAll(defaults.map(::toEntity))
            Log.d("RecipeRepository", "Seeded default recipes")
            return
        }
        val existingByTitle = recipeDao.getAll().associateBy { it.title }
        defaults.forEach { defaultRecipe ->
            val existing = existingByTitle[defaultRecipe.title] ?: return@forEach
            val existingSteps = RecipeJsonCodec.decodeSteps(existing.stepsJson)
            val missingTimerDoneText = existingSteps.any {
                it.timerSeconds != null && it.timerDoneText.isNullOrBlank()
            }
            if (missingTimerDoneText) {
                recipeDao.updateSteps(existing.id, RecipeJsonCodec.encodeSteps(defaultRecipe.steps))
                Log.d("RecipeRepository", "Updated default recipe steps: ${defaultRecipe.title}")
            }
        }
    }

    suspend fun importFromJson(json: String): Recipe {
        val parsed = RecipeJsonCodec.parseRecipe(json)
        val generatedId = recipeDao.insert(toEntity(parsed)).toInt()
        Log.d("RecipeRepository", "Imported recipe: ${parsed.title} (id=$generatedId)")
        return parsed.copy(id = generatedId)
    }

    private fun toEntity(recipe: Recipe): RecipeEntity {
        return RecipeEntity(
            title = recipe.title,
            ingredientsJson = RecipeJsonCodec.encodeIngredients(recipe.ingredients),
            stepsJson = RecipeJsonCodec.encodeSteps(recipe.steps)
        )
    }

    private fun toRecipe(entity: RecipeEntity): Recipe {
        return Recipe(
            id = entity.id,
            title = entity.title,
            ingredients = RecipeJsonCodec.decodeIngredients(entity.ingredientsJson),
            steps = RecipeJsonCodec.decodeSteps(entity.stepsJson)
        )
    }

    private fun defaultRecipes(): List<Recipe> = listOf(
        Recipe(
            id = 0,
            title = "Jajecznica",
            ingredients = listOf(
                Ingredient("3 jajka", listOf("jajko", "jajka", "jajek", "jaj")),
                Ingredient("10 gramów masła", listOf("masło", "masła", "masłem")),
                Ingredient("sól do smaku", listOf("sól", "soli")),
                Ingredient("pieprz do smaku", listOf("pieprz", "pieprzu"))
            ),
            steps = listOf(
                Step("Rozbij jajka do miski"),
                Step("Dobrze wymieszaj jajka"),
                Step(
                    "Rozgrzej masło na patelni",
                    timerSeconds = 60,
                    timerDoneText = "Wlej jajka na patelnię."
                ),
                Step("Wlej jajka na patelnię"),
                Step(
                    "Mieszaj przez 3-4 minuty",
                    timerSeconds = 180,
                    timerDoneText = "Zdejmij patelnię z ognia i dopraw solą oraz pieprzem."
                ),
                Step("Dopraw solą i pieprzem do smaku")
            )
        ),
        Recipe(
            id = 0,
            title = "Naleśniki",
            ingredients = listOf(
                Ingredient("200 gramów mąki", listOf("mąka", "mąki", "mąkę")),
                Ingredient("300 mililitrów mleka", listOf("mleko", "mleka", "mleku")),
                Ingredient("2 jajka", listOf("jajko", "jajka", "jajek", "jaj")),
                Ingredient("szczypta soli", listOf("sól", "soli")),
                Ingredient("1 łyżeczka cukru", listOf("cukier", "cukru")),
                Ingredient("10 gramów masła", listOf("masło", "masła", "masłem"))
            ),
            steps = listOf(
                Step("Przygotuj miskę i wymieszaj mąkę, mleko i jajka"),
                Step("Dodaj szczyptę soli i łyżeczkę cukru do ciasta"),
                Step(
                    "Rozgrzej patelnię z masłem",
                    timerSeconds = 90,
                    timerDoneText = "Wlej porcję ciasta i rozprowadź na patelni."
                ),
                Step("Wlej ciasto i rozprowadź na patelni"),
                Step(
                    "Smaż naleśnik przez 2 minuty",
                    timerSeconds = 120,
                    timerDoneText = "Przewróć naleśnik na drugą stronę."
                ),
                Step(
                    "Przewróć naleśnik i smaż drugą stronę",
                    timerSeconds = 60,
                    timerDoneText = "Przełóż gotowy naleśnik na talerz."
                ),
                Step("Przełóż gotowy naleśnik na talerz")
            )
        ),
        Recipe(
            id = 0,
            title = "Makaron z sosem pomidorowym",
            ingredients = listOf(
                Ingredient("2 litry wody", listOf("woda", "wody", "wodę")),
                Ingredient("200 gramów makaronu", listOf("makaron", "makaronu")),
                Ingredient("1 cebula", listOf("cebula", "cebuli", "cebulę")),
                Ingredient("1 łyżka oleju", listOf("olej", "oleju")),
                Ingredient("400 gramów przecieru pomidorowego", listOf("przecier", "przecieru")),
                Ingredient("2 ząbki czosnku", listOf("czosnek", "czosnku")),
                Ingredient("1 łyżeczka oregano", listOf("oregano")),
                Ingredient("sól do smaku", listOf("sól", "soli"))
            ),
            steps = listOf(
                Step(
                    "Zagotuj wodę w garnku",
                    timerSeconds = 300,
                    timerDoneText = "Dodaj sól i wrzuć makaron do wrzącej wody."
                ),
                Step("Dodaj sól i wrzuć makaron"),
                Step(
                    "Gotuj makaron przez 10-12 minut",
                    timerSeconds = 660,
                    timerDoneText = "Odsącz ugotowany makaron."
                ),
                Step(
                    "Na patelni przesmaż cebulę na oleju",
                    timerSeconds = 180,
                    timerDoneText = "Dodaj przecier pomidorowy na patelnię."
                ),
                Step("Dodaj przecier pomidorowy"),
                Step("Dodaj czosnek, oregano i sól"),
                Step(
                    "Dusić sos przez 5 minut",
                    timerSeconds = 300,
                    timerDoneText = "Zdejmij sos z ognia, dodaj odsączony makaron i wymieszaj."
                ),
                Step("Odsącz makaron i dodaj do sosu"),
                Step("Wymieszaj i podawaj")
            )
        )
    )
}
