package org.ichderbuchhalter.trainer

import kotlin.test.*

class FullCycleHelpTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun completingOnlyTheOpeningStageCannotDeclareOverallMasteryOrDuplicateHelpPanels() {
        val editor = editor()
        editor.balance(1, "1010", "100000")
        editor.balance(1, "2020", "0")
        editor.balance(1, "3030", "100000", credit = true)
        editor.check()

        assertContains(editor.result(), "3 / 23")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
        val buttons = editor.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Показати підказку" })
    }

    @Test
    fun aHintRemainsRevealedAfterEditingAndLanguageChangeAndMakesTheWholeCycleAssisted() {
        val editor = editor()
        editor.fillCorrect()
        editor.click(editor.root, "Показати підказку")
        editor.type(editor.amount(3, "1010"), "90000")
        browser!!.remount(fullCycleFixture("de"))
        val translated = FullCycleControls(browser!!.root, "de")
        assertContains(translated.visible(), "AUTOR HINWEIS EINS")
        assertFalse(translated.visible().contains("AUTOR HINWEIS ZWEI"))
        translated.check()

        assertContains(translated.result(), "23 / 23")
        assertContains(translated.visible(), "Mit Hilfe gelöst")
    }

    @Test
    fun theSolutionUnlocksAfterTheOverallCheckWithoutAutofillingAnyStage() {
        val editor = editor()
        val solution = helpButton(editor.root, "Показати розв’язок")
        assertTrue(solution == null || solution.disabled == true)
        editor.check()
        editor.click(editor.root, "Показати розв’язок")

        assertContains(editor.visible(), "AUTHOR SOLUTION")
        assertEquals("", editor.amount(1, "1010").value)
        assertEquals("", editor.posting(1, false, "amount").value)
        assertEquals("", editor.turnover("1010", false).value)
        assertEquals("", editor.amount(4, "1010").value)
        editor.fillCorrect()
        editor.check()
        assertContains(editor.visible(), "Виконано з підказкою")
    }

    @Test
    fun extraPostingRowsPreventMasteryEvenWhenAllRequiredComponentsEarnFullPoints() {
        val editor = editor()
        editor.fillCorrect()
        editor.click(editor.side(1), "Додати рядок")
        editor.type(editor.posting(1, false, "account", 1), "3030")
        editor.type(editor.posting(1, false, "amount", 1), "100")
        editor.check()

        assertContains(editor.result(), "23 / 23")
        assertContains(editor.result(), "Відповідь містить помилки")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
        assertFalse(editor.visible().contains("Виконано з підказкою"))
    }

    private fun editor(): FullCycleControls {
        val page = PostingBrowser()
        browser = page
        page.mount(fullCycleFixture())
        return FullCycleControls(page.root)
    }
}
