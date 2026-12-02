package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

class PostingCheckTest {
    private var browser: PostingBrowser? = null

    private fun editor(): PostingBrowser = PostingBrowser().also {
        browser = it
        it.mount()
        it.type("Дебет", "account", "1010")
        it.type("Кредит", "account", "2020")
    }

    @AfterTest
    fun cleanup() {
        browser?.close()
        browser = null
    }

    @Test
    fun checkingAccountNumbersAndEquivalentMoneyFormatsShowsAFullScore() {
        val editor = editor()
        editor.type("Дебет", "amount", "60000")
        editor.type("Кредит", "amount", "€600,00")

        editor.clickButton(editor.root, "Перевірити")

        assertContains(editor.resultText(), "4 / 4")
        assertContains(editor.resultText(), "Проведення правильне.")
    }

    @Test
    fun wrongAmountShowsPartialPointsAndExplainsTheImbalance() {
        val editor = editor()
        editor.type("Дебет", "amount", "50000")
        editor.type("Кредит", "amount", "60000")

        editor.clickButton(editor.root, "Перевірити")

        assertContains(editor.resultText(), "3 / 4")
        assertContains(editor.resultText(), "Неправильна сума.")
        assertContains(editor.resultText(), "Суми дебету й кредиту не збігаються.")
        assertFalse(editor.resultText().contains("Проведення правильне."))
    }

    @Test
    fun mirroredSidesShowAmountPointsAndExplainTheSideError() {
        val editor = editor()
        editor.type("Дебет", "account", "2020")
        editor.type("Кредит", "account", "1010")
        editor.type("Дебет", "amount", "60000")
        editor.type("Кредит", "amount", "60000")

        editor.clickButton(editor.root, "Перевірити")

        assertContains(editor.resultText(), "2 / 4")
        assertContains(editor.resultText(), "Переплутано дебет і кредит.")
    }

    @Test
    fun correctingAnAmountAndCheckingAgainReplacesThePreviousFeedback() {
        val editor = editor()
        editor.type("Дебет", "amount", "50000")
        editor.type("Кредит", "amount", "60000")
        editor.clickButton(editor.root, "Перевірити")
        assertContains(editor.resultText(), "3 / 4")

        editor.type("Дебет", "amount", "60000")
        editor.clickButton(editor.root, "Перевірити")

        assertContains(editor.resultText(), "4 / 4")
        assertContains(editor.resultText(), "Проведення правильне.")
        assertFalse(editor.resultText().contains("Неправильна сума."))
        assertFalse(editor.resultText().contains("Суми дебету й кредиту не збігаються."))
    }

    @Test
    fun aFullComponentScoreWithExtraRowsDoesNotShowSuccess() {
        val editor = editor()
        editor.type("Дебет", "amount", "60000")
        editor.type("Кредит", "amount", "60000")
        listOf("Дебет", "Кредит").forEach { side ->
            editor.clickButton(editor.side(side), "Додати рядок")
            editor.type(side, "account", "3030", row = 1)
            editor.type(side, "amount", "1000", row = 1)
        }

        editor.clickButton(editor.root, "Перевірити")

        assertContains(editor.resultText(), "4 / 4")
        assertContains(editor.resultText(), "Зайвий рядок.")
        assertFalse(editor.resultText().contains("Проведення правильне."))
    }
}
