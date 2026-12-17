package org.ichderbuchhalter.trainer

import kotlin.test.*

class CalculationSessionTest {
    private val browsers = mutableListOf<PostingBrowser>()

    @AfterTest
    fun cleanup() { browsers.forEach { it.close() } }

    @Test
    fun languageChangesPreserveRawMoneyDecimalsAndAddedPostingRowsInOrder() {
        val page = browser(calculationFixture(posting = true, decimal = true))
        val editor = CalculationControls(page.root)
        editor.fillPosting()
        editor.type("discount", "10,")
        editor.type("payable", "€900,00")
        editor.type("ratio", "-0,")
        editor.click("Додати рядок", editor.side())
        editor.typeInput(editor.posting(false, "account", 1), "9999")
        editor.typeInput(editor.posting(false, "amount", 1), "1.")

        page.remount(calculationFixture("de", posting = true, decimal = true))
        assertDraft(CalculationControls(page.root, "de"))
        page.remount(calculationFixture(posting = true, decimal = true))
        assertDraft(CalculationControls(page.root))
    }

    @Test
    fun exerciseRevisionAndTrackKeepSeparateDraftsAndRestoreTheOriginalOnReturn() {
        val page = browser()
        CalculationControls(page.root).fillCorrect()
        val revised = calculationFixture(revision = "calculation-two")
        page.remount(revised)
        assertEmpty(CalculationControls(page.root))
        CalculationControls(page.root).type("discount", "12,")
        val otherExercise = calculationFixture()
        otherExercise.exercise.id = "another-calculation"
        page.remount(otherExercise)
        assertEmpty(CalculationControls(page.root))
        val otherTrack = calculationFixture()
        otherTrack.track_id = "UA"
        page.remount(otherTrack)
        assertEmpty(CalculationControls(page.root))

        page.remount(calculationFixture())
        val restored = CalculationControls(page.root)
        restored.check()
        assertContains(restored.result(), "2 / 2")
        page.remount(revised)
        assertEquals("12,", CalculationControls(page.root).field("discount").value)
    }

    @Test
    fun freshGuestSessionStartsEmptyWithoutWritingAnswersToBrowserStorage() {
        val local = js("JSON.stringify(localStorage)") as String
        val session = js("JSON.stringify(sessionStorage)") as String
        CalculationControls(browser().root).fillCorrect()

        assertEmpty(CalculationControls(browser().root))
        assertEquals(local, js("JSON.stringify(localStorage)") as String)
        assertEquals(session, js("JSON.stringify(sessionStorage)") as String)
    }

    @Test
    fun mountingTheSameRootAgainRestoresTheDraftWithoutDuplicatingTheCheckAction() {
        val page = browser()
        CalculationControls(page.root).fillCorrect()
        page.mount(calculationFixture())
        val editor = CalculationControls(page.root)
        val buttons = page.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Перевірити" })
        editor.check()
        assertContains(editor.result(), "2 / 2")
    }

    private fun assertDraft(editor: CalculationControls) {
        assertEquals("10,", editor.field("discount").value)
        assertEquals("€900,00", editor.field("payable").value)
        assertEquals("-0,", editor.field("ratio").value)
        assertEquals("1010", editor.posting(false, "account").value)
        assertEquals("9999", editor.posting(false, "account", 1).value)
        assertEquals("1.", editor.posting(false, "amount", 1).value)
    }

    private fun assertEmpty(editor: CalculationControls) {
        assertEquals("", editor.field("discount").value)
        assertEquals("", editor.field("payable").value)
    }

    private fun browser(data: dynamic = calculationFixture()): PostingBrowser {
        val page = PostingBrowser()
        browsers += page
        page.mount(data)
        return page
    }
}
