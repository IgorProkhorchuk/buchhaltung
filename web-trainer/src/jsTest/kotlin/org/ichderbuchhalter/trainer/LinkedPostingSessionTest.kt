package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class LinkedPostingSessionTest {
    private val pages = mutableListOf<LinkedPostingBrowser>()

    @AfterTest
    fun cleanup() { pages.forEach { it.browser.close() } }

    @Test
    fun recreatingTheComponentInAnotherLanguageKeepsRawInputAndRowsForEveryStep() {
        val editor = editor()
        editor.type(1, false, "account", "9999")
        editor.type(1, false, "amount", "10,")
        editor.type(2, false, "amount", "€600,00")
        editor.browser.clickButton(editor.side(2, true), "Додати рядок")
        editor.type(2, true, "account", "1010", 1)

        editor.remount(linkedPostingFixture(language = "de"))

        assertEquals("9999", editor.input(1, false, "account").value)
        assertEquals("10,", editor.input(1, false, "amount").value)
        assertEquals("€600,00", editor.input(2, false, "amount").value)
        assertEquals("1010", editor.input(2, true, "account", 1).value)
        editor.remount(linkedPostingFixture())
        assertEquals("10,", editor.input(1, false, "amount").value)
        assertEquals(2, editor.side(2, true).querySelectorAll("input[name='account']").length)
    }

    @Test
    fun draftsAreIsolatedByTrackExerciseAndRevisionAndReturningRestoresBothSteps() {
        val editor = editor()
        editor.fillCorrect()
        editor.remount(linkedPostingFixture(revision = "linked-revision-two"))
        assertEmpty(editor)
        editor.type(2, true, "amount", "12,")
        val otherExercise = linkedPostingFixture()
        otherExercise.exercise.id = "another-linked-exercise"
        editor.remount(otherExercise)
        assertEmpty(editor)
        val otherTrack = linkedPostingFixture()
        otherTrack.track_id = "UA"
        editor.remount(otherTrack)
        assertEmpty(editor)

        editor.remount(linkedPostingFixture())

        assertEquals("3030", editor.input(1, false, "account").value)
        assertEquals("2020", editor.input(2, false, "account").value)
        editor.check()
        assertContains(editor.result(), "8 / 8")
        editor.remount(linkedPostingFixture(revision = "linked-revision-two"))
        assertEquals("12,", editor.input(2, true, "amount").value)
    }

    @Test
    fun freshGuestSessionsStartEmptyAndDraftsNeverWriteBrowserStorage() {
        val localBefore = js("JSON.stringify(localStorage)") as String
        val sessionBefore = js("JSON.stringify(sessionStorage)") as String
        val original = editor()
        original.fillCorrect()

        val fresh = editor()

        assertEmpty(fresh)
        assertEquals(localBefore, js("JSON.stringify(localStorage)") as String)
        assertEquals(sessionBefore, js("JSON.stringify(sessionStorage)") as String)
    }

    @Test
    fun mountingTheSameRootAgainKeepsTheDraftWithoutDuplicatingEditorsOrCheckActions() {
        val editor = editor()
        editor.fillCorrect()

        editor.mount(linkedPostingFixture())

        assertEquals("3030", editor.input(1, false, "account").value)
        assertEquals("2020", editor.input(2, false, "account").value)
        val buttons = editor.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Перевірити" })
        editor.check()
        assertContains(editor.result(), "8 / 8")
    }

    @Test
    fun theUkrainianTrackSupportsEnglishControlsAndHryvniaAmounts() {
        val data = linkedPostingFixture(language = "en")
        data.track_id = "UA"
        val editor = editor(data)
        editor.fillCorrect("600,00 грн")

        editor.check()

        assertContains(editor.result(), "Points")
        assertContains(editor.result(), "8 / 8")
        assertContains(editor.stepResult(1), "4 / 4")
        assertContains(editor.stepResult(2), "4 / 4")
        assertContains(editor.visibleText(), "Mastered independently")
    }

    private fun assertEmpty(editor: LinkedPostingBrowser) {
        for (step in 1..2) for (credit in listOf(false, true)) {
            assertEquals("", editor.input(step, credit, "account").value)
            assertEquals("", editor.input(step, credit, "amount").value)
        }
    }

    private fun editor(data: dynamic = linkedPostingFixture()): LinkedPostingBrowser = LinkedPostingBrowser().also {
        pages += it
        it.mount(data)
    }
}
