package org.ichderbuchhalter.trainer

import kotlin.test.*

class DocumentFeedbackTest {
    private var browser: PostingBrowser? = null
    @AfterTest fun cleanup() { browser?.close() }

    @Test
    fun wrongQuestionUsesAuthorFeedbackAndAssociatesItsRelevantDocumentField() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.choose("method", "cash")
        editor.check()
        assertContains(editor.result(), "5 / 6")
        assertContains(editor.feedback("method"), "AUTHOR DOCUMENT ERROR")
        assertContains(editor.feedback("method"), "0 / 1")
        assertTrue(editor.descriptions("method").any {
            (it.textContent as String).contains("Призначення платежу") &&
                (it.textContent as String).contains("Оплата рахунка TEST-42") &&
                (it.getClientRects().length as Int) > 0
        }, "The question must point to a visible relevant field of the document")
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
    }

    @Test
    fun anUnansweredQuestionHasAssociatedFeedbackWithoutInvalidatingTheOtherOne() {
        val editor = editor()
        editor.choose("evidence", "bank")
        editor.choose("evidence", "cash")
        editor.fillPosting()
        editor.check()
        assertContains(editor.result(), "5 / 6")
        assertContains(editor.feedback("method"), "0 / 1")
        assertContains(editor.feedback("evidence"), "1 / 1")
        assertTrue(editor.feedback("method").isNotBlank())
    }

    @Test
    fun multipleSelectionFeedbackLinksBothAuthoredDocumentFields() {
        val editor = editor()
        editor.choose("evidence", "other")
        editor.check()
        assertContains(editor.feedback("evidence"), "Дата документа")
        assertContains(editor.feedback("evidence"), "Призначення платежу")
        assertContains(editor.feedback("evidence"), "AUTHOR DOCUMENT ERROR")
    }

    @Test
    fun changingAnOptionClearsStaleScoresQuestionFeedbackAndMastery() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.check()
        assertContains(editor.visible(), "Засвоєно самостійно")
        editor.choose("method", "cash")
        assertFalse(editor.visible().contains("6 / 6"))
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
        assertFalse(editor.feedback("method").contains("1 / 1"))
        editor.check()
        assertContains(editor.result(), "5 / 6")
    }

    @Test
    fun changingAPostingValueAlsoClearsTheWholeExerciseResult() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.check()
        editor.type(editor.posting(false, "amount"), "20,")
        assertFalse(editor.visible().contains("6 / 6"))
        assertFalse(editor.visible().contains("Засвоєно самостійно"))
        assertEquals(true, editor.option("method", "bank").checked)
    }

    @Test
    fun germanFeedbackUsesTranslatedDocumentContextAndAuthorExplanation() {
        val editor = editor(documentFixture("de"))
        editor.choose("method", "cash")
        editor.check()
        assertContains(editor.feedback("method"), "AUTOR BELEGFEHLER")
        assertContains(editor.feedback("method"), "Verwendungszweck")
        assertFalse(editor.visible().contains("Призначення платежу"))
    }

    private fun editor(data: dynamic = documentFixture()): DocumentControls {
        val page = PostingBrowser()
        browser = page
        page.mount(data)
        return DocumentControls(page.root, data.language as String)
    }
}
