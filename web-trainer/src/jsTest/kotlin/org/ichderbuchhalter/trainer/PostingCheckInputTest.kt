package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PostingCheckInputTest {
    private var browser: PostingBrowser? = null

    private fun editor(): PostingBrowser = PostingBrowser().also {
        browser = it
        it.mount()
        it.type("Дебет", "account", "1010")
        it.type("Кредит", "account", "2020")
        it.type("Кредит", "amount", "60000")
    }

    @AfterTest
    fun cleanup() {
        browser?.close()
        browser = null
    }

    @Test
    fun unfinishedMoneyKeepsTheRawDraftAndCorrectComponentsEarnTheirPoints() {
        val editor = editor()
        editor.type("Дебет", "amount", "10,")

        editor.clickButton(editor.root, "Перевірити")

        assertEquals("10,", editor.input("Дебет", "amount").value)
        assertContains(editor.resultText(), "3 / 4")
        assertContains(editor.resultText(), "Завершіть введення рахунку та суми.")
        assertFalse(editor.resultText().contains("Проведення правильне."))
    }

    @Test
    fun malformedMoneyIsMarkedInvalidAndIsNotRoundedOrConvertedToZero() {
        val editor = editor()
        editor.type("Дебет", "amount", "1.000,00")

        editor.clickButton(editor.root, "Перевірити")

        assertEquals("1.000,00", editor.input("Дебет", "amount").value)
        assertEquals("true", editor.input("Дебет", "amount").getAttribute("aria-invalid"))
        assertContains(editor.resultText(), "3 / 4")
        assertContains(editor.resultText(), "Неправильний формат суми.")
    }

    @Test
    fun aNumberFromAnotherAccountPlanDoesNotResolveToTheCurrentPlanAccount() {
        val editor = editor()
        editor.type("Дебет", "account", "9010")
        editor.type("Дебет", "amount", "60000")

        editor.clickButton(editor.root, "Перевірити")

        assertContains(editor.resultText(), "3 / 4")
        assertContains(editor.resultText(), "Неправильний рахунок.")
        assertEquals("9010", editor.input("Дебет", "account").value)
    }

    @Test
    fun checkingAfterLanguageChangeUsesTheSameDraftAndGermanFeedback() {
        val editor = editor()
        editor.type("Дебет", "amount", "500,00")
        editor.clickButton(editor.root, "Перевірити")
        assertContains(editor.resultText(), "3 / 4")

        editor.remount(postingFixture(language = "de"))
        editor.clickButton(editor.root, "Prüfen")

        assertEquals("500,00", editor.input("Soll", "amount").value)
        assertEquals("60000", editor.input("Haben", "amount").value)
        assertContains(editor.resultText(), "3 / 4")
        assertContains(editor.resultText(), "Falscher Betrag.")
        assertFalse(editor.resultText().contains("Неправильна сума."))
    }
}
