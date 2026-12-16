package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LinkedPostingHelpTest {
    private var page: LinkedPostingBrowser? = null

    @AfterTest
    fun cleanup() { page?.browser?.close() }

    @Test
    fun helpBelongsToTheWholeExerciseAndACorrectFirstStepCannotDeclareOverallMastery() {
        val editor = editor()
        val buttons = editor.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Показати підказку" })
        editor.fill(1, "3030", "1010")

        editor.check()

        assertContains(editor.result(), "4 / 8")
        assertFalse(editor.visibleText().contains("Засвоєно самостійно"))
        assertFalse(editor.visibleText().contains("Виконано з підказкою"))
    }

    @Test
    fun revealedHintsSurviveRowEditingAndLanguageChangeWithoutChangingEitherAnswer() {
        val editor = editor()
        editor.fillCorrect()
        editor.browser.clickButton(editor.root, "Показати підказку")
        editor.browser.clickButton(editor.side(2), "Додати рядок")
        editor.browser.clickButton(editor.input(2, false, "account", 1).parentElement, "Видалити рядок")

        editor.remount(exerciseWithHelp(linkedPostingFixture(language = "de")))

        assertContains(editor.visibleText(), "AUTOR HINWEIS EINS")
        assertFalse(editor.visibleText().contains("AUTOR HINWEIS ZWEI"))
        assertEquals("3030", editor.input(1, false, "account").value)
        assertEquals("2020", editor.input(2, false, "account").value)
        editor.check()
        assertContains(editor.result(), "8 / 8")
        assertContains(editor.visibleText(), "Mit Hilfe gelöst")
    }

    @Test
    fun theSolutionUnlocksAfterAnOverallCheckAndDoesNotFillEitherStep() {
        val editor = editor()
        val solution = helpButton(editor.root, "Показати розв’язок")
        assertTrue(solution == null || solution.disabled == true)
        editor.fill(1, "3030", "1010")
        editor.check()

        editor.browser.clickButton(editor.root, "Показати розв’язок")

        assertContains(editor.visibleText(), "AUTHOR SOLUTION")
        assertContains(editor.result(), "4 / 8")
        assertEquals("", editor.input(2, false, "account").value)
        assertEquals("", editor.input(2, true, "amount").value)
        editor.fill(2, "2020", "3030")
        editor.check()
        assertContains(editor.result(), "8 / 8")
        assertContains(editor.visibleText(), "Виконано з підказкою")
    }

    @Test
    fun fullComponentPointsWithExtraRowsStillReportErrorsAndNeverDeclareMastery() {
        val data = exerciseWithHelp(linkedPostingFixture())
        data.exercise.feedback = js("({})")
        val editor = editor(data)
        editor.fillCorrect()
        editor.browser.clickButton(editor.side(2), "Додати рядок")
        editor.type(2, false, "account", "1010", 1)
        editor.type(2, false, "amount", "100", 1)

        editor.check()

        assertContains(editor.result(), "8 / 8")
        assertContains(editor.result(), "Відповідь містить помилки")
        assertContains(editor.stepResult(2), "Зайвий рядок.")
        assertFalse(editor.visibleText().contains("Засвоєно самостійно"))
        assertFalse(editor.visibleText().contains("Виконано з підказкою"))
    }

    private fun editor(data: dynamic = exerciseWithHelp(linkedPostingFixture())): LinkedPostingBrowser =
        LinkedPostingBrowser().also {
            page = it
            it.mount(data)
        }
}
