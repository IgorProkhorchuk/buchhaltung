package org.ichderbuchhalter.trainer

import kotlin.js.Promise
import kotlin.test.*

class FullCycleNavigationTest {
    private var browser: ExerciseNavigationBrowser? = null

    @AfterTest
    fun cleanup() {
        browser?.close()
        browser = null
    }

    @Test
    fun theoryAndPracticeNavigationRestoresEveryStageAndPreviouslyUsedHelp(): Promise<Unit> = Promise.resolve(Unit).then {
        val page = page()
        val editor = page.editor()
        editor.fillCorrect()
        editor.click(editor.root, "Показати підказку")
        page.go("theory").then { page.go("practice-uk") }.then {
            val restored = page.editor()
            restored.check()
            assertContains(restored.result(), "23 / 23")
            assertContains(restored.visible(), "AUTHOR HINT ONE")
            assertContains(restored.visible(), "Виконано з підказкою")
            assertTrue(page.methods.all { it == "GET" }, "Navigation must not transmit answers")
        }
    }

    @Test
    fun realHistoryBackAndForwardKeepUnfinishedFieldsAndPostingRowOrder(): Promise<Unit> = Promise.resolve(Unit).then {
        val page = page()
        val editor = page.editor()
        editor.fillCorrect()
        editor.type(editor.amount(1, "1010"), "10,")
        editor.type(editor.posting(1, true, "amount"), "20,")
        editor.type(editor.turnover("1010", false), "30,")
        editor.type(editor.amount(4, "1010"), "40,")
        editor.click(editor.side(2), "Додати рядок")
        editor.type(editor.posting(2, false, "account", 1), "9999")
        page.go("theory").then { page.back("practice-uk") }.then {
            assertDraft(page.editor())
            page.forward("theory")
        }.then { page.back("practice-uk") }.then {
            assertDraft(page.editor())
        }
    }

    @Test
    fun languageLinksRetainTheCycleAndRevealHelpInTheDestinationLanguage(): Promise<Unit> = Promise.resolve(Unit).then {
        val page = page()
        val editor = page.editor()
        editor.fillCorrect()
        editor.click(editor.root, "Показати підказку")
        page.go("practice-de").then {
            val translated = page.editor()
            assertContains(translated.visible(), "AUTOR HINWEIS EINS")
            translated.check()
            assertContains(translated.result(), "23 / 23")
            assertContains(translated.visible(), "Mit Hilfe gelöst")
            page.back("practice-uk")
        }.then {
            assertEquals("100000", page.editor().amount(1, "1010").value)
            assertContains(page.editor().visible(), "AUTHOR HINT ONE")
        }
    }

    private fun assertDraft(editor: FullCycleControls) {
        assertEquals("10,", editor.amount(1, "1010").value)
        assertEquals("20,", editor.posting(1, true, "amount").value)
        assertEquals("30,", editor.turnover("1010", false).value)
        assertEquals("40,", editor.amount(4, "1010").value)
        assertEquals("1010", editor.posting(2, false, "account").value)
        assertEquals("9999", editor.posting(2, false, "account", 1).value)
    }

    private fun ExerciseNavigationBrowser.editor() = FullCycleControls(editorRoot(), language())

    private fun page(): ExerciseNavigationBrowser {
        val page = ExerciseNavigationBrowser { fullCycleFixture(it) }
        browser = page
        page.start()
        return page
    }
}
