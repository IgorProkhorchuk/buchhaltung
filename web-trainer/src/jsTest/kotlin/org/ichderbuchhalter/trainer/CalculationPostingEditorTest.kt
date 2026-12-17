package org.ichderbuchhalter.trainer

import kotlin.test.*

class CalculationPostingEditorTest {
    private var browser: PostingBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun optionalPostingSharesTheOverallCheckAndAddsItsPointsToTheNumericFields() {
        val editor = editor()
        editor.fillCorrect()
        editor.check()
        assertContains(editor.result(), "2 / 6")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))

        editor.fillPosting()
        editor.check()
        assertContains(editor.result(), "6 / 6")
        assertContains(editor.visible(), "Засвоєно самостійно")
    }

    @Test
    fun numericFollowThroughDoesNotImplicitlyChangeThePostingReference() {
        val editor = editor()
        editor.type("discount", "9000")
        editor.type("payable", "91000")
        editor.fillPosting("91000")
        editor.check()

        assertContains(editor.result(), "3 / 6")
        assertContains(editor.feedback("payable"), "AUTHOR CARRIED")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    @Test
    fun directorySelectionRestoresFocusAndKeepsTheNumericDraft() {
        val editor = editor()
        editor.type("discount", "10,")
        editor.click("Відкрити довідник рахунків", editor.side())
        editor.click("1010 Тестовий актив A", browser!!.dialog())

        assertEquals("1010", editor.posting(false, "account").value)
        assertEquals("10,", editor.field("discount").value)
        assertTrue(js("document").activeElement === editor.posting(false, "account"))
    }

    @Test
    fun addedPostingRowPreventsMasteryAndRemovingItRestoresFocusAndNumericCredit() {
        val editor = editor()
        editor.fillCorrect()
        editor.fillPosting()
        editor.click("Додати рядок", editor.side())
        assertTrue(js("document").activeElement === editor.posting(false, "account", 1))
        editor.typeInput(editor.posting(false, "account", 1), "3030")
        editor.typeInput(editor.posting(false, "amount", 1), "100")
        editor.check()
        assertContains(editor.result(), "6 / 6")
        assertContains(editor.result(), "Відповідь містить помилки")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))

        editor.click("Видалити рядок", editor.posting(false, "account", 1).parentElement)
        assertTrue(js("document").activeElement === editor.posting(false, "account"))
        assertEquals("10000", editor.field("discount").value)
        editor.check()
        assertContains(editor.visible(), "Засвоєно самостійно")
    }

    private fun editor(): CalculationControls {
        val page = PostingBrowser()
        browser = page
        page.mount(calculationFixture(posting = true))
        return CalculationControls(page.root)
    }
}
