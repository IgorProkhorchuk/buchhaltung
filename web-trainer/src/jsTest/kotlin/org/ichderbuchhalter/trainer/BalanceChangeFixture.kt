package org.ichderbuchhalter.trainer

import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Uses the public trainer session, with the Type 2 content contract rather than a test checker. */
internal class BalanceChangeBrowser(
    checkDelta: Boolean = true,
    type: String = "decrease_both",
    delta: String = "-700.00",
) {
    val browser = PostingBrowser()

    init {
        val failure = runCatching { browser.mount(balanceChangeFixture(checkDelta, type, delta)) }.exceptionOrNull()
        if (failure != null) browser.close()
        assertNull(failure, "The public trainer entry point must mount a Type 2 balance-change exercise")
    }

    fun choose(type: String, label: String = "Тип зміни балансу") {
        val control = field("select", label)
        control.value = type
        control.dispatchEvent(js("new Event('change', {bubbles: true})"))
    }

    fun amount(raw: String, label: String = "Зміна підсумку балансу") {
        val control = field("input", label)
        control.focus()
        control.value = raw
        control.dispatchEvent(js("new Event('input', {bubbles: true})"))
    }

    fun field(tag: String, label: String): dynamic {
        val fields = browser.root.querySelectorAll(tag)
        val field = (0 until (fields.length as Int)).map { fields.item(it) }.firstOrNull { field ->
            val labels = field.labels
            field.getAttribute("aria-label") == label || (labels != null &&
                (0 until (labels.length as Int)).any { labels.item(it).textContent.trim() == label })
        }
        assertNotNull(field, "An accessible $tag labelled '$label' must be available")
        return field
    }

    fun check(label: String = "Перевірити") = browser.clickButton(browser.root, label)
    fun result(): String = browser.resultText()
    fun close() = browser.close()
}

internal fun balanceChangeFixture(
    checkDelta: Boolean = true,
    type: String = "decrease_both",
    delta: String = "-700.00",
    language: String = "uk",
): dynamic {
    val data = choiceFixture(language = language)
    data.exercise.id = "fixture-balance-change"
    data.exercise.type = 2
    data.exercise.specification = JSON.parse<dynamic>("""
        {
          "change_type_ids": ["asset_exchange", "liability_exchange", "increase_both", "decrease_both"],
          "check_delta": $checkDelta,
          "reference": {"change_type": "$type"${if (checkDelta) ",\"delta\":\"$delta\"" else ""}},
          "scoring": {"policy": "per_field", "points": 1}
        }
    """.trimIndent())
    return data
}
