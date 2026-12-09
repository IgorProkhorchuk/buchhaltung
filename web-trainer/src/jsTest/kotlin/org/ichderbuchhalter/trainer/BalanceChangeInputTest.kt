package org.ichderbuchhalter.trainer

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class BalanceChangeInputTest {
    private var exercise: BalanceChangeBrowser? = null

    @AfterTest
    fun cleanup() { exercise?.close() }

    @Test
    fun incompleteMoneyKeepsTheTypePointAndPreservesTheRawInput() {
        val page = page()
        page.choose("decrease_both")
        listOf("", "-", "-700,", "-700,0").forEach { raw ->
            page.amount(raw)
            page.check()

            assertContains(page.result(), "1 / 2", message = raw)
            assertFalse(page.result().contains("Відповідь правильна."), raw)
            assertEquals(raw, page.field("input", "Зміна підсумку балансу").value)
        }
    }

    @Test
    fun invalidMoneyIsMarkedWithoutCancellingTheCorrectTypeOrRewritingTheInput() {
        val page = page()
        page.choose("decrease_both")
        listOf("abc", "1.000,00", "-700.001").forEach { raw ->
            page.amount(raw)
            page.check()

            assertContains(page.result(), "1 / 2", message = raw)
            assertContains(page.result(), "Неправильний формат суми.")
            val field = page.field("input", "Зміна підсумку балансу")
            assertEquals("true", field.getAttribute("aria-invalid"))
            assertEquals(raw, field.value)
        }
        page.amount("-700.00")
        page.check()
        assertContains(page.result(), "2 / 2")
        assertFalse(page.field("input", "Зміна підсумку балансу").getAttribute("aria-invalid") == "true")
    }

    @Test
    fun changingLanguagePreservesTheSelectedTypeAndUnfinishedSignedMoney() {
        val page = page()
        page.choose("decrease_both")
        page.amount("-700,")

        page.browser.remount(balanceChangeFixture(language = "de"))

        assertEquals("decrease_both", page.field("select", "Art der Bilanzveränderung").value)
        assertEquals("-700,", page.field("input", "Änderung der Bilanzsumme").value)
        page.amount("-700,00", "Änderung der Bilanzsumme")
        page.check("Prüfen")
        assertContains(page.result(), "2 / 2")
        assertContains(page.result(), "Die Antwort ist richtig.")
    }

    private fun page(): BalanceChangeBrowser = BalanceChangeBrowser().also { exercise = it }
}
