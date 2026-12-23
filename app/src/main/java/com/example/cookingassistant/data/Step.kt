package com.example.cookingassistant.data

data class Step(
    val text: String,
    val timerSeconds: Int? = null,
    val timerDoneText: String? = null
)
