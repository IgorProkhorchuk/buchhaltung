package org.ichderbuchhalter.trainer

import kotlin.js.Promise
import kotlin.test.*

class DocumentNavigationTest {
    private var browser: ExerciseNavigationBrowser? = null
    @AfterTest fun cleanup() { browser?.close() }

    @Test
    fun theoryAndPracticeLinksRestoreQuestionsPostingAndPreviouslyRevealedHelp(): Promise<Unit> = Promise.resolve(Unit).then {
        val page = page()
        val editor = page.editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.click("Показати підказку")
        page.go("theory").then { page.go("practice-uk") }.then {
            val restored = page.editor()
            restored.check()
            assertContains(restored.result(), "6 / 6")
            assertContains(restored.visible(), "AUTHOR HINT ONE")
            assertContains(restored.visible(), "Виконано з підказкою")
            assertTrue(page.methods.all { it == "GET" }, "Navigation must not transmit answers")
        }
    }

    @Test
    fun historyBackAndForwardPreserveQuestionIdsAndUnfinishedPostingRowOrder(): Promise<Unit> = Promise.resolve(Unit).then {
        val page = page()
        val editor = page.editor()
        editor.choose("method", "cash")
        editor.choose("evidence", "cash")
        editor.fillPosting()
        editor.type(editor.posting(false, "amount"), "20,")
        editor.click("Додати рядок", editor.side())
        editor.type(editor.posting(false, "account", 1), "9999")
        page.go("theory").then { page.back("practice-uk") }.then {
            assertDraft(page.editor())
            page.forward("theory")
        }.then { page.back("practice-uk") }.then { assertDraft(page.editor()) }
    }

    @Test
    fun languageLinksRetainSelectionsAndUseTranslatedDocumentOptionsAndHelp(): Promise<Unit> = Promise.resolve(Unit).then {
        val page = page()
        val editor = page.editor()
        editor.fillQuestions()
        editor.fillPosting()
        editor.click("Показати підказку")
        page.go("practice-de").then {
            val translated = page.editor()
            assertContains(translated.visible(), "Musterbeleg – nicht für die reale Buchführung")
            assertContains(translated.visible(), "AUTOR HINWEIS EINS")
            assertEquals(true, translated.option("evidence", "cash").checked)
            translated.check()
            assertContains(translated.result(), "6 / 6")
            assertContains(translated.visible(), "Mit Hilfe gelöst")
            page.back("practice-uk")
        }.then {
            assertEquals(true, page.editor().option("method", "bank").checked)
            assertContains(page.editor().visible(), "AUTHOR HINT ONE")
        }
    }

    private fun assertDraft(editor: DocumentControls) {
        assertEquals(true, editor.option("method", "cash").checked)
        assertEquals(false, editor.option("evidence", "bank").checked)
        assertEquals(true, editor.option("evidence", "cash").checked)
        assertEquals("20,", editor.posting(false, "amount").value)
        assertEquals("1010", editor.posting(false, "account").value)
        assertEquals("9999", editor.posting(false, "account", 1).value)
    }
    private fun ExerciseNavigationBrowser.editor() = DocumentControls(editorRoot(), language())
    private fun page(): ExerciseNavigationBrowser {
        val page = ExerciseNavigationBrowser { documentFixture(it) }
        browser = page
        page.start()
        return page
    }
}
