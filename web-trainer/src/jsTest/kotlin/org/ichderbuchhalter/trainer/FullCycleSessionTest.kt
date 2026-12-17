package org.ichderbuchhalter.trainer

import kotlin.test.*

class FullCycleSessionTest {
    private val browsers = mutableListOf<PostingBrowser>()

    @AfterTest
    fun cleanup() { browsers.forEach { it.close() } }

    @Test
    fun languageChangesPreserveRawValuesAcrossAllStagesAndAddedPostingRowsInOrder() {
        val browser = browser()
        val editor = FullCycleControls(browser.root)
        editor.fillCorrect()
        editor.type(editor.amount(1, "1010"), "10,")
        editor.type(editor.posting(1, true, "amount"), "€200,00")
        editor.type(editor.turnover("2020", false), "20,")
        editor.type(editor.amount(4, "1010"), "90,")
        editor.click(editor.side(2), "Додати рядок")
        editor.type(editor.posting(2, false, "account", 1), "9999")
        editor.type(editor.posting(2, false, "amount", 1), "1.")

        browser.remount(fullCycleFixture("de"))
        assertDraft(FullCycleControls(browser.root, "de"))
        browser.remount(fullCycleFixture())
        assertDraft(FullCycleControls(browser.root))
    }

    @Test
    fun exerciseRevisionAndTrackKeepSeparateDraftsAndReturningRestoresTheWholeCycle() {
        val browser = browser()
        FullCycleControls(browser.root).fillCorrect()
        val revision = fullCycleFixture(revision = "cycle-two")
        browser.remount(revision)
        assertEmpty(FullCycleControls(browser.root))
        val revised = FullCycleControls(browser.root)
        revised.type(revised.amount(4, "1010"), "12,")
        val otherExercise = fullCycleFixture()
        otherExercise.exercise.id = "another-cycle"
        browser.remount(otherExercise)
        assertEmpty(FullCycleControls(browser.root))
        val otherTrack = fullCycleFixture()
        otherTrack.track_id = "UA"
        browser.remount(otherTrack)
        assertEmpty(FullCycleControls(browser.root))

        browser.remount(fullCycleFixture())
        val restored = FullCycleControls(browser.root)
        restored.check()
        assertContains(restored.result(), "23 / 23")
        browser.remount(revision)
        assertEquals("12,", FullCycleControls(browser.root).amount(4, "1010").value)
    }

    @Test
    fun aFreshGuestSessionStartsEmptyAndAnswersAreNotWrittenToBrowserStorage() {
        val localBefore = js("JSON.stringify(localStorage)") as String
        val sessionBefore = js("JSON.stringify(sessionStorage)") as String
        FullCycleControls(browser().root).fillCorrect()

        assertEmpty(FullCycleControls(browser().root))
        assertEquals(localBefore, js("JSON.stringify(localStorage)") as String)
        assertEquals(sessionBefore, js("JSON.stringify(sessionStorage)") as String)
    }

    @Test
    fun mountingTheSameRootAgainKeepsAllStagesWithoutDuplicatingTheCheckAction() {
        val browser = browser()
        FullCycleControls(browser.root).fillCorrect()
        browser.mount(fullCycleFixture())
        val editor = FullCycleControls(browser.root)
        val buttons = editor.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Перевірити" })
        editor.check()
        assertContains(editor.result(), "23 / 23")
    }

    private fun assertDraft(editor: FullCycleControls) {
        assertEquals("10,", editor.amount(1, "1010").value)
        assertEquals("€200,00", editor.posting(1, true, "amount").value)
        assertEquals("20,", editor.turnover("2020", false).value)
        assertEquals("90,", editor.amount(4, "1010").value)
        assertEquals("1010", editor.posting(2, false, "account").value)
        assertEquals("9999", editor.posting(2, false, "account", 1).value)
        assertEquals("1.", editor.posting(2, false, "amount", 1).value)
    }

    private fun assertEmpty(editor: FullCycleControls) {
        for (stage in listOf(1, 3, 4)) assertEquals("", editor.amount(stage, "1010").value)
        assertEquals("", editor.posting(1, false, "amount").value)
    }

    private fun browser(): PostingBrowser {
        val browser = PostingBrowser()
        browsers += browser
        browser.mount(fullCycleFixture())
        return browser
    }
}
