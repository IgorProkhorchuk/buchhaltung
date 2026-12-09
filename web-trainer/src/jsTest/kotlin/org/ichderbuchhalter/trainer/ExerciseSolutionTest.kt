package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExerciseSolutionTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun solutionIsUnavailableBeforeTheFirstCheckAndDoesNotFillInTheAnswerWhenRevealed() {
        val page = page()
        val beforeAttempt = helpButton(page.root, "Показати розв’язок")
        assertTrue(beforeAttempt == null || beforeAttempt.disabled == true)
        page.choice("Варіант Б").click()
        page.clickButton(page.root, "Перевірити")
        assertContains(page.resultText(), "0 / 1")
        assertFalse(visibleExerciseText(page).contains("AUTHOR SOLUTION"))

        page.clickButton(page.root, "Показати розв’язок")

        assertContains(visibleExerciseText(page), "AUTHOR SOLUTION")
        assertEquals(true, page.choice("Варіант Б").checked)
        assertEquals(false, page.choice("Варіант А").checked)
        assertContains(page.resultText(), "0 / 1")
        assertFalse(visibleExerciseText(page).contains("Засвоєно самостійно"))
    }

    @Test
    fun aCorrectAnswerAfterViewingTheSolutionKeepsItsPointButIsMarkedAsAssisted() {
        val page = page()
        page.clickButton(page.root, "Перевірити")
        page.clickButton(page.root, "Показати розв’язок")
        page.choice("Варіант А").click()
        page.clickButton(page.root, "Перевірити")

        assertContains(page.resultText(), "1 / 1")
        assertContains(visibleExerciseText(page), "Виконано з підказкою")
        assertFalse(visibleExerciseText(page).contains("Засвоєно самостійно"))
    }

    private fun page(): PostingBrowser = PostingBrowser().also {
        browser = it
        it.mount(exerciseWithHelp())
    }
}
