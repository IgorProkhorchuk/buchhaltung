package org.ichderbuchhalter.trainer

import kotlin.js.Promise
import kotlin.test.*

class GlossaryExerciseStateTest {
    private var browser: GlossaryBrowser? = null

    @AfterTest
    fun cleanup() { browser?.close() }

    @Test
    fun openingATermKeepsUnfinishedAmountsUnknownAccountsAndAddedRows(): Promise<Unit> {
        val glossary = page()
        val editor = glossary.page
        editor.type("Дебет", "account", "9999")
        editor.type("Дебет", "amount", "10,")
        editor.clickButton(editor.side("Кредит"), "Додати рядок")
        editor.type("Кредит", "account", "3030", row = 1)
        glossary.open()

        return glossary.dismiss().then {
            assertEquals("9999", editor.input("Дебет", "account").value)
            assertEquals("10,", editor.input("Дебет", "amount").value)
            assertEquals("3030", editor.input("Кредит", "account", row = 1).value)
            assertEquals(2, editor.side("Кредит").querySelectorAll("input[name='account']").length)
        }
    }

    @Test
    fun closingATermPreservesTheCheckedResultAnswerAndPreviouslyRevealedHint(): Promise<Unit> {
        val glossary = page()
        val editor = glossary.page
        editor.type("Дебет", "account", "1010")
        editor.type("Дебет", "amount", "60000")
        editor.type("Кредит", "account", "2020")
        editor.type("Кредит", "amount", "60000")
        editor.clickButton(editor.root, "Показати підказку")
        editor.clickButton(editor.root, "Перевірити")
        val previousResult = editor.resultText()
        assertContains(previousResult, "4 / 4")
        assertContains(visibleExerciseText(editor), "AUTHOR HINT ONE")
        assertContains(visibleExerciseText(editor), "Виконано з підказкою")
        val oldUrl = js("window.location.href") as String
        glossary.open()

        return glossary.dismiss().then {
            assertEquals(oldUrl, js("window.location.href") as String)
            assertEquals("1010", editor.input("Дебет", "account").value)
            assertEquals("60000", editor.input("Дебет", "amount").value)
            assertEquals("2020", editor.input("Кредит", "account").value)
            assertEquals("60000", editor.input("Кредит", "amount").value)
            assertEquals(previousResult, editor.resultText())
            assertContains(visibleExerciseText(editor), "AUTHOR HINT ONE")
            assertFalse(visibleExerciseText(editor).contains("AUTHOR HINT TWO"))
            assertContains(visibleExerciseText(editor), "Виконано з підказкою")
        }
    }

    private fun page(): GlossaryBrowser = GlossaryBrowser().also { browser = it }
}
