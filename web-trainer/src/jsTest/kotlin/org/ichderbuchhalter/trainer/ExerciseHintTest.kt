package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExerciseHintTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun hintsAreHiddenInitiallyAndRevealedOneAtATimeWithoutChangingTheAnswer() {
        val page = page()
        page.choice("Варіант А").click()
        assertFalse(visibleExerciseText(page).contains("AUTHOR HINT ONE"))
        assertFalse(visibleExerciseText(page).contains("AUTHOR SOLUTION"))

        page.clickButton(page.root, "Показати підказку")

        assertContains(visibleExerciseText(page), "AUTHOR HINT ONE")
        assertFalse(visibleExerciseText(page).contains("AUTHOR HINT TWO"))
        assertFalse(visibleExerciseText(page).contains("AUTHOR SOLUTION"))
        assertEquals(true, page.choice("Варіант А").checked)
        page.clickButton(page.root, "Показати підказку")
        val text = visibleExerciseText(page)
        assertContains(text, "AUTHOR HINT TWO")
        assertTrue(text.indexOf("AUTHOR HINT ONE") < text.indexOf("AUTHOR HINT TWO"))
        val exhausted = helpButton(page.root, "Показати підказку")
        assertTrue(exhausted == null || exhausted.disabled == true, "No third hint may be revealed")
        assertEquals(1, text.split("AUTHOR HINT ONE").size - 1)
    }

    @Test
    fun usingAHintPreservesTheFullScoreButPreventsIndependentMastery() {
        val page = page()
        page.clickButton(page.root, "Показати підказку")
        page.choice("Варіант А").click()
        page.clickButton(page.root, "Перевірити")

        assertContains(page.resultText(), "1 / 1")
        assertContains(visibleExerciseText(page), "Виконано з підказкою")
        assertFalse(visibleExerciseText(page).contains("Засвоєно самостійно"))
    }

    @Test
    fun openingAHintKeepsTheExistingScoreAndTheNextCheckRecordsTheHelp() {
        val page = page()
        page.choice("Варіант А").click()
        page.clickButton(page.root, "Перевірити")
        assertContains(page.resultText(), "1 / 1")
        assertContains(visibleExerciseText(page), "Засвоєно самостійно")

        page.clickButton(page.root, "Показати підказку")

        assertContains(page.resultText(), "1 / 1")
        page.clickButton(page.root, "Перевірити")
        assertContains(visibleExerciseText(page), "Виконано з підказкою")
        assertFalse(visibleExerciseText(page).contains("Засвоєно самостійно"))
    }

    @Test
    fun revealingAHintKeepsKeyboardFocusOnTheHintButton() {
        val page = page()
        val control = helpButton(page.root, "Показати підказку")
        assertNotNull(control)
        control.focus()
        control.click()

        val document: dynamic = js("document")
        assertTrue(document.activeElement === control)
        assertContains(visibleExerciseText(page), "AUTHOR HINT ONE")
    }

    private fun page(): PostingBrowser = PostingBrowser().also {
        browser = it
        it.mount(exerciseWithHelp())
    }
}
