package com.example.cookingassistant.voice

import com.example.cookingassistant.data.Ingredient
import java.util.Locale

fun handleVoiceCommand(
    text: String,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onRepeatStep: () -> Unit
) {
    val command = text.trim { it.isWhitespace() || it in ".,!?…" }
        .lowercase(Locale.forLanguageTag("pl-PL"))

    when (command) {
        "dalej" -> onNextStep()
        "wstecz" -> onPreviousStep()
        "powtórz" -> onRepeatStep()
    }
}

fun findQuestionIngredients(text: String, ingredients: List<Ingredient>): List<Ingredient>? {
    val words = text.lowercase(Locale.forLanguageTag("pl-PL"))
        .split(Regex("[^\\p{L}\\p{N}]+"))
    if ("ile" !in words && !("ilość" in words && ("jaka" in words || "jaką" in words))) {
        return null
    }
    if (words.any { it in listOf("czas", "czasu", "minut", "minuty", "sekund", "godzin", "godziny") }) {
        return null
    }
    return ingredients.filter { ingredient -> ingredient.names.any { it in words } }
}

fun isTimerRemainingQuestion(text: String): Boolean {
    val words = text.lowercase(Locale.forLanguageTag("pl-PL"))
        .split(Regex("[^\\p{L}\\p{N}]+"))
    if ("ile" !in words) return false

    return words.any {
        it in setOf(
            "czas",
            "czasu",
            "minut",
            "minuta",
            "minuty",
            "minutę",
            "sekund",
            "sekunda",
            "sekundy",
            "sekundę",
            "timer",
            "timera",
            "timerze",
            "zostało",
            "zostalo",
            "pozostało",
            "pozostalo"
        )
    }
}
