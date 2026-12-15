package org.ichderbuchhalter.trainer

import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Drives the existing JavaScript session and finds controls by their accessible step and side names. */
internal class LinkedPostingBrowser {
    val browser = PostingBrowser()
    val root: dynamic get() = browser.root
    var language: String = "uk"
        private set

    fun mount(data: dynamic = linkedPostingFixture()) {
        language = data.language as String
        browser.mount(data)
    }

    fun remount(data: dynamic) {
        language = data.language as String
        browser.remount(data)
    }

    fun step(index: Int): dynamic {
        val name = when (language) {
            "de" -> "Schritt $index"
            "en" -> "Step $index"
            else -> "Крок $index"
        }
        val groups = root.querySelectorAll("fieldset, [role='group'], section[aria-label], section[aria-labelledby]")
        val group = (0 until (groups.length as Int)).map { groups.item(it) }.firstOrNull {
            accessibleName(it) == name
        }
        assertNotNull(group, "An accessible group named '$name' must identify the document step")
        return group
    }

    fun side(index: Int, credit: Boolean = false): dynamic {
        val label = when (language) {
            "de" -> if (credit) "Haben" else "Soll"
            "en" -> if (credit) "Credit" else "Debit"
            else -> if (credit) "Кредит" else "Дебет"
        }
        val group = step(index).querySelector("fieldset[aria-label='$label']")
        assertNotNull(group, "Step $index must provide a labelled '$label' column")
        return group
    }

    fun input(index: Int, credit: Boolean, name: String, row: Int = 0): dynamic {
        val field = side(index, credit).querySelectorAll("input[name='$name']").item(row)
        assertNotNull(field, "Step $index must provide $name in row ${row + 1}")
        return field
    }

    fun type(index: Int, credit: Boolean, name: String, value: String, row: Int = 0) {
        val field = input(index, credit, name, row)
        field.focus()
        field.value = value
        field.dispatchEvent(js("new Event('input', {bubbles:true})"))
    }

    fun fill(index: Int, debit: String, credit: String, amount: String = "60000") {
        type(index, false, "account", debit)
        type(index, true, "account", credit)
        type(index, false, "amount", amount)
        type(index, true, "amount", amount)
    }

    fun fillCorrect(amount: String = "60000") {
        fill(1, "3030", "1010", amount)
        fill(2, "2020", "3030", amount)
    }

    fun check() = browser.clickButton(root, when (language) {
        "de" -> "Prüfen"
        "en" -> "Check"
        else -> "Перевірити"
    })

    fun stepResult(index: Int): String {
        val status = step(index).querySelector("[role='status']")
        assertNotNull(status, "Step $index must announce its own result")
        return status.textContent as String
    }

    fun summary(): dynamic {
        val groups = listOf(step(1), step(2))
        val statuses = root.querySelectorAll("[role='status']")
        val summaries = (0 until (statuses.length as Int)).map { statuses.item(it) }.filter { status ->
            groups.none { it.contains(status) as Boolean }
        }
        assertEquals(1, summaries.size, "The exercise must have one overall accessible result outside its steps")
        return summaries.single()
    }

    fun result(): String = summary().textContent as String
    fun visibleText(): String = root.innerText as String

    private fun accessibleName(node: dynamic): String {
        val label = node.getAttribute("aria-label") as String?
        if (label != null) return label
        val ids = node.getAttribute("aria-labelledby") as String?
        if (ids != null) return ids.split(' ').joinToString(" ") { id ->
            (node.ownerDocument.getElementById(id)?.textContent as String?) ?: ""
        }.trim()
        return (node.querySelector(":scope > legend")?.textContent as String?)?.trim() ?: ""
    }
}
