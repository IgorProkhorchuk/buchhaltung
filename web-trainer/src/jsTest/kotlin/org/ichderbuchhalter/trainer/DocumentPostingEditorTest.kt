package org.ichderbuchhalter.trainer

import kotlin.test.*

class DocumentPostingEditorTest {
    private var browser: PostingBrowser? = null
    @AfterTest fun cleanup() { browser?.close() }

    @Test
    fun correctQuestionsRetainTheirPointsWhenThePostingIsMissing() {
        val editor = editor()
        editor.fillQuestions()
        editor.check()
        assertContains(editor.result(), "2 / 6")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    @Test
    fun correctPostingRetainsItsPointsWhenBothQuestionsAreWrong() {
        val editor = editor()
        editor.choose("method", "cash")
        editor.choose("evidence", "other")
        editor.fillPosting()
        editor.check()
        assertContains(editor.result(), "4 / 6")
        assertContains(editor.feedback("method"), "0 / 1")
        assertContains(editor.feedback("evidence"), "0 / 1")
    }

    @Test
    fun wrongPostingAmountsRetainAccountAndQuestionPointsWithoutRewritingTheDraft() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting("180,00 EUR")
        editor.check()
        assertContains(editor.result(), "4 / 6")
        assertContains(editor.visible(), "AUTHOR AMOUNT ERROR")
        assertEquals("180,00 EUR", editor.posting(false, "amount").value)
    }

    @Test
    fun invalidMoneyIsMarkedLocallyAndDoesNotRemoveQuestionCredit() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.type(editor.posting(false, "amount"), "bad")
        editor.check()
        assertContains(editor.result(), "5 / 6")
        assertEquals("true", editor.posting(false, "amount").getAttribute("aria-invalid"))
        assertTrue(editor.posting(true, "amount").getAttribute("aria-invalid") != "true")
        assertEquals("bad", editor.posting(false, "amount").value)
    }

    @Test
    fun accountDirectorySelectionReturnsFocusAndPreservesQuestionSelection() {
        val editor = editor()
        editor.fillQuestions()
        editor.click("Відкрити довідник рахунків", editor.side())
        editor.click("1010 Тестовий актив A", browser!!.dialog())
        assertEquals("1010", editor.posting(false, "account").value)
        assertEquals(true, editor.option("evidence", "cash").checked)
        assertTrue(js("document").activeElement === editor.posting(false, "account"))
    }

    @Test
    fun addingAndRemovingAnExtraRowPreservesQuestionsAndControlsMastery() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.click("Додати рядок", editor.side())
        assertTrue(js("document").activeElement === editor.posting(false, "account", 1))
        editor.type(editor.posting(false, "account", 1), "3030")
        editor.type(editor.posting(false, "amount", 1), "100")
        editor.check()
        assertContains(editor.result(), "6 / 6")
        assertContains(editor.result(), "Відповідь містить помилки")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
        editor.click("Видалити рядок", editor.posting(false, "account", 1).parentElement)
        assertTrue(js("document").activeElement === editor.posting(false, "account"))
        assertEquals(true, editor.option("method", "bank").checked)
        editor.check()
        assertContains(editor.visible(), "Засвоєно самостійно")
    }

    private fun editor(): DocumentControls {
        val page = PostingBrowser()
        browser = page
        page.mount(documentFixture())
        return DocumentControls(page.root)
    }
}
