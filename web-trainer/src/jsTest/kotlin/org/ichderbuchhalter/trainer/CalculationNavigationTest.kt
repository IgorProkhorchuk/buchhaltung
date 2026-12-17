package org.ichderbuchhalter.trainer

import kotlin.js.Promise
import kotlin.test.*

class CalculationNavigationTest {
    private var browser: ExerciseNavigationBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun theoryAndPracticeLinksRestoreNumbersPostingAndPreviouslyRevealedHelp(): Promise<Unit> = Promise.resolve(Unit).then {
        val page = page()
        val editor = page.editor()
        editor.fillCorrect()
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
    fun historyBackAndForwardPreserveUnfinishedValuesAndPostingRowOrder(): Promise<Unit> = Promise.resolve(Unit).then {
        val page = page()
        val editor = page.editor()
        editor.fillPosting()
        editor.type("discount", "10,")
        editor.type("payable", "90,")
        editor.click("Додати рядок", editor.side())
        editor.typeInput(editor.posting(false, "account", 1), "9999")
        page.go("theory").then { page.back("practice-uk") }.then {
            assertDraft(page.editor())
            page.forward("theory")
        }.then { page.back("practice-uk") }.then {
            assertDraft(page.editor())
        }
    }

    @Test
    fun languageLinksRetainAnswersAndShowHelpAndControlsInTheDestinationLanguage(): Promise<Unit> = Promise.resolve(Unit).then {
        val page = page()
        val editor = page.editor()
        editor.fillCorrect()
        editor.fillPosting()
        editor.click("Показати підказку")
        page.go("practice-de").then {
            val translated = page.editor()
            assertContains(translated.visible(), "AUTOR HINWEIS EINS")
            translated.check()
            assertContains(translated.result(), "6 / 6")
            assertContains(translated.visible(), "Mit Hilfe gelöst")
            page.back("practice-uk")
        }.then {
            assertEquals("10000", page.editor().field("discount").value)
            assertContains(page.editor().visible(), "AUTHOR HINT ONE")
        }
    }

    private fun assertDraft(editor: CalculationControls) {
        assertEquals("10,", editor.field("discount").value)
        assertEquals("90,", editor.field("payable").value)
        assertEquals("1010", editor.posting(false, "account").value)
        assertEquals("9999", editor.posting(false, "account", 1).value)
    }

    private fun ExerciseNavigationBrowser.editor() = CalculationControls(editorRoot(), language())

    private fun page(): ExerciseNavigationBrowser {
        val page = ExerciseNavigationBrowser { calculationFixture(it, posting = true) }
        browser = page
        page.start()
        return page
    }
}
