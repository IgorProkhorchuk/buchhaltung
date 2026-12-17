package org.ichderbuchhalter.trainer

import kotlin.test.*

class CalculationHelpTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun oneExerciseHelpPanelRevealsHintsProgressively() {
        val editor = editor()
        val buttons = editor.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Показати підказку" })
        editor.click("Показати підказку")
        assertContains(editor.visible(), "AUTHOR HINT ONE")
        assertFalse(editor.visible().contains("AUTHOR HINT TWO"))
        editor.click("Показати підказку")
        assertContains(editor.visible(), "AUTHOR HINT TWO")
    }

    @Test
    fun revealedHintSurvivesEditingAndLanguageChangeAndMakesSuccessAssisted() {
        val editor = editor()
        editor.fillCorrect()
        editor.click("Показати підказку")
        editor.type("discount", "10000")
        browser!!.remount(calculationFixture("de"))
        val translated = CalculationControls(browser!!.root, "de")
        assertContains(translated.visible(), "AUTOR HINWEIS EINS")
        translated.check()

        assertContains(translated.result(), "2 / 2")
        assertContains(translated.visible(), "Mit Hilfe gelöst")
    }

    @Test
    fun solutionUnlocksAfterCheckingAndDoesNotAutofillTheAnswer() {
        val editor = editor()
        val solution = helpButton(editor.root, "Показати розв’язок")
        assertTrue(solution == null || solution.disabled == true)
        editor.check()
        editor.click("Показати розв’язок")

        assertContains(editor.visible(), "AUTHOR SOLUTION")
        assertEquals("", editor.field("discount").value)
        assertEquals("", editor.field("payable").value)
        editor.fillCorrect()
        editor.check()
        assertContains(editor.visible(), "Виконано з підказкою")
    }

    private fun editor(): CalculationControls {
        val page = PostingBrowser()
        browser = page
        page.mount(calculationFixture())
        return CalculationControls(page.root)
    }
}
