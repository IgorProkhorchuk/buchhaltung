package org.ichderbuchhalter.trainer

import kotlin.test.*

class DocumentEditorTest {
    private var browser: PostingBrowser? = null
    @AfterTest fun cleanup() { browser?.close() }

    @Test
    fun allFourTemplatesDisplayTheTeachingNoticeAndReadOnlyDocumentFields() {
        for (template in listOf("bank_statement", "invoice", "cash_receipt", "cash_payment")) {
            browser?.close()
            val editor = editor(documentFixture(template = template))
            assertContains(editor.visible(), "Навчальний документ — не для реального обліку")
            assertContains(editor.visible(), "Дата документа")
            assertContains(editor.visible(), "17.12.2026")
            assertContains(editor.visible(), "Призначення платежу")
            assertContains(editor.visible(), "Оплата рахунка TEST-42, 200,00 EUR")
            val editable = editor.root.querySelectorAll("input, textarea, [contenteditable=true]")
            assertFalse((0 until (editable.length as Int)).any {
                editable.item(it).value == "Оплата рахунка TEST-42, 200,00 EUR"
            }, "Document source values must not become answer fields")
        }
    }

    @Test
    fun questionsStartUnselectedAndShareOneOverallCheckWithThePosting() {
        val editor = editor()
        assertEquals("radio", editor.option("method", "bank").type)
        assertEquals("checkbox", editor.option("evidence", "bank").type)
        for ((question, ids) in mapOf("method" to listOf("bank", "cash"), "evidence" to listOf("bank", "cash", "other"))) {
            ids.forEach { assertEquals(false, editor.option(question, it).checked) }
        }
        val buttons = editor.root.querySelectorAll("button")
        assertEquals(1, (0 until (buttons.length as Int)).count { buttons.item(it).textContent.trim() == "Перевірити" })
        assertEquals("", editor.posting(false, "account").value)
        assertEquals("", editor.posting(true, "amount").value)
        editor.check()
        assertContains(editor.result(), "0 / 6")
        assertEquals("polite", editor.status().getAttribute("aria-live"))
    }

    @Test
    fun completeQuestionsAndPostingEarnFullPointsAndIndependentMastery() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.check()
        assertContains(editor.result(), "6 / 6")
        assertContains(editor.visible(), "Засвоєно самостійно")
    }

    @Test
    fun radioReplacementDoesNotClearAnOptionWithTheSameIdInAnotherQuestion() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.choose("method", "cash")
        assertEquals(false, editor.option("method", "bank").checked)
        assertEquals(true, editor.option("method", "cash").checked)
        assertEquals(true, editor.option("evidence", "bank").checked)
        editor.check()
        assertContains(editor.result(), "5 / 6")
    }

    @Test
    fun anIncompleteMultipleSelectionEarnsNoFractionOfTheQuestionPoint() {
        val editor = editor()
        editor.choose("method", "bank")
        editor.choose("evidence", "bank")
        editor.fillPosting()
        editor.check()
        assertContains(editor.result(), "5 / 6")
        assertContains(editor.feedback("evidence"), "0 / 1")
    }

    @Test
    fun removingAnExtraCheckboxAllowsACorrectedExactSetOnRecheck() {
        val editor = editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.choose("evidence", "other")
        editor.check()
        assertContains(editor.result(), "5 / 6")
        editor.choose("evidence", "other")
        editor.check()
        assertContains(editor.result(), "6 / 6")
    }

    @Test
    fun documentLabelsAndValuesRemainLiteralTextRatherThanExecutableMarkup() {
        val data = documentFixture()
        val literal = "</script><script>window.__documentInjected=true</script><img src=x onerror=alert(1)>"
        data.exercise.specification.document.fields[0].value.uk = literal
        data.exercise.specification.document.fields[0].label.uk = "<b>Literal label</b>"
        val editor = editor(data)
        assertContains(editor.visible(), literal)
        assertContains(editor.visible(), "<b>Literal label</b>")
        assertEquals(0, editor.root.querySelectorAll("script, img, b").length)
    }

    @Test
    fun englishDocumentAndControlsOnTheUkrainianTrackUseHryvniaWithoutConversion() {
        val data = documentFixture("en")
        data.track_id = "UA"
        data.exercise.specification.document.fields[1].value.en = "Payment TEST-42, UAH 200.00"
        val editor = editor(data)
        assertContains(editor.visible(), "Training document — not for real accounting")
        assertContains(editor.visible(), "Payment description")
        assertContains(editor.visible(), "Payment TEST-42, UAH 200.00")
        editor.fillQuestions()
        editor.fillPosting("200,00 грн")
        editor.check()
        assertContains(editor.result(), "6 / 6")
        assertContains(editor.visible(), "Mastered independently")
    }

    private fun editor(data: dynamic = documentFixture()): DocumentControls {
        val page = PostingBrowser()
        browser = page
        page.mount(data)
        return DocumentControls(page.root, data.language as String)
    }
}
