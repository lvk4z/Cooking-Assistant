package com.example.cookingassistant.voice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerVoiceQuestionTest {

    @Test
    fun recognizesQuestionsAboutRemainingTimerTime() {
        assertTrue(isTimerRemainingQuestion("Ile czasu zostało?"))
        assertTrue(isTimerRemainingQuestion("Ile zostało na timerze?"))
        assertTrue(isTimerRemainingQuestion("Ile minut?"))
    }

    @Test
    fun ignoresUnrelatedQuestions() {
        assertFalse(isTimerRemainingQuestion("Ile soli dodać?"))
        assertFalse(isTimerRemainingQuestion("Co teraz zrobić?"))
    }
}
