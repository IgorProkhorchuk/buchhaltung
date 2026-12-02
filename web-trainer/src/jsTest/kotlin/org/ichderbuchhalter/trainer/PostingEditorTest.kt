package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PostingEditorTest {
    private var browser: PostingBrowser? = null

    private fun editor(): PostingBrowser = PostingBrowser().also {
        browser = it
        it.mount()
    }

    @AfterTest
    fun cleanup() {
        browser?.close()
        browser = null
    }

    @Test
    fun postingUsesDebitAndCreditColumnsAndAcceptsAnUnknownAccountNumber() {
        val editor = editor()
        val headers = editor.root.querySelectorAll("table thead th")
        val text = (0 until (headers.length as Int)).map { headers.item(it).textContent as String }
        assertEquals(listOf("Дебет", "Кредит"), text)
        assertEquals("text", editor.input("Дебет", "account").type)

        editor.type("Дебет", "account", "9999")
        editor.type("Дебет", "amount", "10,")

        assertEquals("9999", editor.input("Дебет", "account").value)
        assertEquals("10,", editor.input("Дебет", "amount").value)
        assertEquals("", editor.input("Кредит", "account").value)
    }

    @Test
    fun addingACreditRowKeepsExistingInputAndDoesNotAddADebitRow() {
        val editor = editor()
        editor.type("Дебет", "account", "1010")
        editor.type("Дебет", "amount", "12,")
        editor.clickButton(editor.side("Кредит"), "Додати рядок")
        editor.type("Кредит", "account", "2020", row = 1)

        assertEquals(1, editor.side("Дебет").querySelectorAll("input[name='account']").length)
        assertEquals(2, editor.side("Кредит").querySelectorAll("input[name='account']").length)
        assertEquals("1010", editor.input("Дебет", "account").value)
        assertEquals("12,", editor.input("Дебет", "amount").value)
        assertEquals("2020", editor.input("Кредит", "account", row = 1).value)
    }

    @Test
    fun directoryIncludesAccountsOutsideTheExerciseAndAllowsEitherPostingSide() {
        val editor = editor()
        editor.clickButton(editor.side("Дебет"), "Відкрити довідник рахунків")
        val dialog = editor.dialog()
        val text = dialog.textContent as String
        assertTrue(text.contains("1010") && text.contains("2020") && text.contains("3030"))
        assertFalse(text.contains("9030"), "The directory must use only the selected account plan")
        editor.clickButton(dialog, "3030 Тестове зобов’язання C")

        assertEquals("3030", editor.input("Дебет", "account").value)
        assertEquals("", editor.input("Кредит", "account").value)
        assertEquals(false, dialog.open)
    }
}
