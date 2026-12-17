package org.ichderbuchhalter.trainer

import kotlin.test.*

class DocumentHelpTest {
    private var browser: PostingBrowser? = null
    @AfterTest fun cleanup() { browser?.close() }

    @Test
    fun aSingleHelpPanelRevealsHintsProgressivelyForTheWholeExercise() {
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
    fun hintUseSurvivesEditingAndLanguageChangeAndMakesFullCreditAssisted() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.click("Показати підказку")
        editor.choose("method", "cash")
        editor.choose("method", "bank")
        browser!!.remount(documentFixture("de"))
        val translated = DocumentControls(browser!!.root, "de")
        assertContains(translated.visible(), "AUTOR HINWEIS EINS")
        translated.check()
        assertContains(translated.result(), "6 / 6")
        assertContains(translated.visible(), "Mit Hilfe gelöst")
    }

    @Test
    fun solutionUnlocksAfterCheckingWithoutAutofillingAnyAnswer() {
        val editor = editor()
        val solution = helpButton(editor.root, "Показати розв’язок")
        assertTrue(solution == null || solution.disabled == true)
        editor.check()
        editor.click("Показати розв’язок")
        assertContains(editor.visible(), "AUTHOR SOLUTION")
        assertEquals(false, editor.option("method", "bank").checked)
        assertEquals(false, editor.option("evidence", "bank").checked)
        assertEquals("", editor.posting(false, "amount").value)
        editor.fillQuestions()
        editor.fillPosting()
        editor.check()
        assertContains(editor.visible(), "Виконано з підказкою")
    }

    private fun editor(): DocumentControls {
        val page = PostingBrowser()
        browser = page
        page.mount(documentFixture())
        return DocumentControls(page.root)
    }
}
