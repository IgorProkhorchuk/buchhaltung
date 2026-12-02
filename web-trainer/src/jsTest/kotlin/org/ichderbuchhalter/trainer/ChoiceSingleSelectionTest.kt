package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ChoiceSingleSelectionTest {
    private var browser: PostingBrowser? = null

    private fun exercise(): PostingBrowser = PostingBrowser().also {
        browser = it
        val failure = runCatching { it.mount(choiceFixture()) }.exceptionOrNull()
        assertNull(failure, "The public trainer entry point must mount a Type 1 single-choice exercise")
    }

    @AfterTest
    fun cleanup() {
        browser?.close()
        browser = null
    }

    @Test
    fun choosingTheCorrectOptionEarnsTheSingleAvailablePoint() {
        val exercise = exercise()
        exercise.choice("Варіант А").click()

        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "1 / 1")
        assertContains(exercise.resultText(), "Відповідь правильна.")
    }

    @Test
    fun choosingAWrongOptionEarnsZeroAndDoesNotShowSuccess() {
        val exercise = exercise()
        exercise.choice("Варіант Б").click()

        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "0 / 1")
        assertFalse(exercise.resultText().contains("Відповідь правильна."))
    }

    @Test
    fun anUnansweredQuestionKeepsItsMaximumAndEarnsZero() {
        val exercise = exercise()

        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "0 / 1")
        assertFalse(exercise.resultText().contains("Відповідь правильна."))
    }

    @Test
    fun choosingAnotherRadioOptionReplacesThePreviousSelection() {
        val exercise = exercise()
        assertEquals("radio", exercise.choice("Варіант А").type)
        exercise.choice("Варіант А").click()
        exercise.choice("Варіант Б").click()

        assertEquals(false, exercise.choice("Варіант А").checked)
        assertEquals(true, exercise.choice("Варіант Б").checked)
        exercise.clickButton(exercise.root, "Перевірити")
        assertContains(exercise.resultText(), "0 / 1")
    }
}
