package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ChoiceMultipleSelectionTest {
    private var browser: PostingBrowser? = null

    private fun exercise(): PostingBrowser = PostingBrowser().also {
        browser = it
        val failure = runCatching { it.mount(choiceFixture(selection = "multiple")) }.exceptionOrNull()
        assertNull(failure, "The public trainer entry point must mount a Type 1 multiple-choice exercise")
    }

    @AfterTest
    fun cleanup() {
        browser?.close()
        browser = null
    }

    @Test
    fun selectingExactlyTheReferenceSetEarnsOnePointForTheWholeChoice() {
        val exercise = exercise()
        assertEquals("checkbox", exercise.choice("Варіант А").type)
        exercise.choice("Варіант А").click()
        exercise.choice("Варіант В").click()

        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "1 / 1")
        assertContains(exercise.resultText(), "Відповідь правильна.")
    }

    @Test
    fun omittingOneCorrectOptionEarnsZeroRatherThanPartialPoints() {
        val exercise = exercise()
        exercise.choice("Варіант А").click()

        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "0 / 1")
        assertFalse(exercise.resultText().contains("Відповідь правильна."))
    }

    @Test
    fun choosingAllOptionsIncludingAnIncorrectOneEarnsZero() {
        val exercise = exercise()
        listOf("Варіант А", "Варіант Б", "Варіант В").forEach { exercise.choice(it).click() }

        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "0 / 1")
        assertFalse(exercise.resultText().contains("Відповідь правильна."))
    }

    @Test
    fun selectingTheCorrectOptionsInReverseOrderHasTheSameFullScore() {
        val exercise = exercise()
        exercise.choice("Варіант В").click()
        exercise.choice("Варіант А").click()

        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "1 / 1")
        assertContains(exercise.resultText(), "Відповідь правильна.")
    }

    @Test
    fun removingAnExtraOptionAndCheckingAgainUsesTheCorrectedSelection() {
        val exercise = exercise()
        listOf("Варіант А", "Варіант Б", "Варіант В").forEach { exercise.choice(it).click() }
        exercise.clickButton(exercise.root, "Перевірити")
        assertContains(exercise.resultText(), "0 / 1")

        exercise.choice("Варіант Б").click()
        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "1 / 1")
        assertFalse(exercise.resultText().contains("0 / 1"))
        assertContains(exercise.resultText(), "Відповідь правильна.")
    }

    @Test
    fun anEmptyMultipleSelectionEarnsZero() {
        val exercise = exercise()

        exercise.clickButton(exercise.root, "Перевірити")

        assertContains(exercise.resultText(), "0 / 1")
        assertFalse(exercise.resultText().contains("Відповідь правильна."))
    }

    @Test
    fun changingLanguagePreservesSelectedIdsAndTheScore() {
        val exercise = exercise()
        exercise.choice("Варіант А").click()
        exercise.choice("Варіант В").click()
        exercise.clickButton(exercise.root, "Перевірити")
        assertContains(exercise.resultText(), "1 / 1")

        exercise.remount(choiceFixture(selection = "multiple", language = "de"))

        assertEquals(true, exercise.choice("Antwort A").checked)
        assertEquals(false, exercise.choice("Antwort B").checked)
        assertEquals(true, exercise.choice("Antwort C").checked)
        exercise.clickButton(exercise.root, "Prüfen")
        assertContains(exercise.resultText(), "1 / 1")
        assertContains(exercise.resultText(), "Die Antwort ist richtig.")
    }
}
