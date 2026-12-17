package org.ichderbuchhalter.trainer

import kotlin.test.*

class DocumentSessionTest {
    private val browsers = mutableListOf<PostingBrowser>()
    @AfterTest fun cleanup() { browsers.forEach { it.close() } }

    @Test
    fun languageChangesPreserveSelectedIdsRawPostingTextAndAddedRowOrder() {
        val page = browser()
        val editor = DocumentControls(page.root)
        editor.fillQuestions()
        editor.fillPosting()
        editor.type(editor.posting(false, "amount"), "20,")
        editor.click("Додати рядок", editor.side())
        editor.type(editor.posting(false, "account", 1), "9999")
        editor.type(editor.posting(false, "amount", 1), "1.")
        page.remount(documentFixture("de"))
        assertDraft(DocumentControls(page.root, "de"))
        assertContains(DocumentControls(page.root, "de").visible(), "Zahlung TEST-42")
        page.remount(documentFixture())
        assertDraft(DocumentControls(page.root))
    }

    @Test
    fun revisionExerciseAndTrackHaveSeparateDraftsAndRestoreTheOriginalOnReturn() {
        val page = browser()
        val original = DocumentControls(page.root)
        original.fillQuestions()
        original.fillPosting()
        original.click("Показати підказку")
        val otherExercise = documentFixture()
        otherExercise.exercise.id = "another-document"
        val otherTrack = documentFixture()
        otherTrack.track_id = "UA"
        for (data in listOf<dynamic>(documentFixture(revision = "document-two"), otherExercise, otherTrack)) {
            page.remount(data)
            val fresh = DocumentControls(page.root)
            assertEmpty(fresh)
            assertFalse(fresh.visible().contains("AUTHOR HINT ONE"))
        }
        page.remount(documentFixture())
        val restored = DocumentControls(page.root)
        assertContains(restored.visible(), "AUTHOR HINT ONE")
        restored.check()
        assertContains(restored.result(), "6 / 6")
        assertContains(restored.visible(), "Виконано з підказкою")
    }

    @Test
    fun aFreshGuestSessionStartsEmptyAndAnswersAreNotWrittenToBrowserStorage() {
        val local = js("JSON.stringify(localStorage)") as String
        val session = js("JSON.stringify(sessionStorage)") as String
        val editor = DocumentControls(browser().root)
        editor.fillQuestions()
        editor.fillPosting()
        editor.click("Показати підказку")
        assertEmpty(DocumentControls(browser().root))
        assertEquals(local, js("JSON.stringify(localStorage)") as String)
        assertEquals(session, js("JSON.stringify(sessionStorage)") as String)
    }

    @Test
    fun mountingTheSameRootAgainRestoresTheDraftWithoutDuplicatingTheCheckAction() {
        val page = browser()
        val editor = DocumentControls(page.root)
        editor.fillQuestions()
        editor.fillPosting()
        page.mount(documentFixture())
        val restored = DocumentControls(page.root)
        val buttons = restored.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Перевірити" })
        restored.check()
        assertContains(restored.result(), "6 / 6")
    }

    private fun assertDraft(editor: DocumentControls) {
        assertEquals(true, editor.option("method", "bank").checked)
        assertEquals(true, editor.option("evidence", "bank").checked)
        assertEquals(true, editor.option("evidence", "cash").checked)
        assertEquals(false, editor.option("evidence", "other").checked)
        assertEquals("1010", editor.posting(false, "account").value)
        assertEquals("20,", editor.posting(false, "amount").value)
        assertEquals("9999", editor.posting(false, "account", 1).value)
        assertEquals("1.", editor.posting(false, "amount", 1).value)
    }
    private fun assertEmpty(editor: DocumentControls) {
        assertEquals(false, editor.option("method", "bank").checked)
        assertEquals(false, editor.option("evidence", "cash").checked)
        assertEquals("", editor.posting(false, "account").value)
        assertEquals("", editor.posting(false, "amount").value)
    }
    private fun browser(): PostingBrowser {
        val page = PostingBrowser()
        browsers += page
        page.mount(documentFixture())
        return page
    }
}
