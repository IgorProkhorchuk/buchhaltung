package org.ichderbuchhalter.trainer

import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** User actions through accessible stages/account rows; no dependency on future editor classes. */
internal class FullCycleControls(val root: dynamic, val language: String = "uk") {
    private val stages = when (language) {
        "de" -> listOf("Eröffnungsbilanz", "Geschäftsvorfälle", "Kontenabschluss", "Schlussbilanz")
        "en" -> listOf("Opening balance", "Transactions", "Account closing", "Final balance")
        else -> listOf("Початковий баланс", "Господарські операції", "Закриття рахунків", "Заключний баланс")
    }

    fun text(uk: String, de: String, en: String): String = when (language) {
        "de" -> de
        "en" -> en
        else -> uk
    }
    fun stage(index: Int): dynamic = group(root, stages[index - 1])
    fun operation(index: Int): dynamic = group(stage(2), "OP-${if (index == 1) "out" else "back"}-$language")

    fun account(stage: Int, code: String): dynamic {
        val name = when (code) {
            "1010" -> text("Тестовий актив A", "Testaktivkonto A", "Test account 1")
            "2020" -> text("Тестовий актив B", "Testaktivkonto B", "Test account 2")
            "3030" -> text("Тестове зобов’язання C", "Testpassivkonto C", "Test account 3")
            else -> error("Unknown synthetic account $code")
        }
        return group(stage(stage), name, contains = true)
    }

    fun field(container: dynamic, label: String): dynamic {
        val fields = container.querySelectorAll("input, select")
        val found = (0 until (fields.length as Int)).map { fields.item(it) }.firstOrNull { accessibleName(it) == label }
        assertNotNull(found, "A control labelled '$label' must be available")
        return found
    }

    fun amount(stage: Int, code: String): dynamic = field(account(stage, code),
        if (stage == 3) text("Сальдо", "Saldo", "Balance") else text("Сума", "Betrag", "Amount"))

    fun turnover(code: String, credit: Boolean): dynamic = field(account(3, code),
        if (credit) text("Оборот кредиту", "Habenumsatz", "Credit turnover")
        else text("Оборот дебету", "Sollumsatz", "Debit turnover"))

    fun side(index: Int, credit: Boolean = false): dynamic = group(operation(index), sideLabel(credit))
    fun posting(index: Int, credit: Boolean, name: String, row: Int = 0): dynamic {
        val found = side(index, credit).querySelectorAll("input[name='$name']").item(row)
        assertNotNull(found, "Operation $index must provide $name in row ${row + 1}")
        return found
    }

    fun type(field: dynamic, value: String) {
        field.focus()
        field.value = value
        field.dispatchEvent(js("new Event('input', {bubbles:true})"))
    }

    fun chooseSide(stage: Int, code: String, credit: Boolean) {
        val row = account(stage, code)
        val radios = row.querySelectorAll("input[type=radio]")
        val radio = (0 until (radios.length as Int)).map { radios.item(it) }
            .firstOrNull { accessibleName(it) == sideLabel(credit) }
        if (radio != null) radio.click() else {
            val select = field(row, text("Сторона", "Seite", "Side"))
            select.value = if (credit) "credit" else "debit"
            select.dispatchEvent(js("new Event('change', {bubbles:true})"))
        }
    }

    fun balance(stage: Int, code: String, value: String, credit: Boolean = false) {
        chooseSide(stage, code, credit)
        type(amount(stage, code), value)
    }

    fun fillOperation(index: Int, debit: String, credit: String, amount: String) {
        type(posting(index, false, "account"), debit)
        type(posting(index, true, "account"), credit)
        type(posting(index, false, "amount"), amount)
        type(posting(index, true, "amount"), amount)
    }

    fun closing(code: String, debit: String, credit: String, amount: String, creditBalance: Boolean = false) {
        type(turnover(code, false), debit)
        type(turnover(code, true), credit)
        balance(3, code, amount, creditBalance)
    }

    fun fillCorrect(closed: Boolean = false) {
        balance(1, "1010", "100000")
        balance(1, "2020", "0")
        balance(1, "3030", "100000", credit = true)
        fillOperation(1, "2020", "1010", "20000")
        fillOperation(2, "1010", "2020", if (closed) "20000" else "10000")
        closing("1010", if (closed) "20000" else "10000", "20000", if (closed) "100000" else "90000")
        closing("2020", "20000", if (closed) "20000" else "10000", if (closed) "0" else "10000")
        closing("3030", "0", "0", "100000", creditBalance = true)
        balance(4, "1010", if (closed) "100000" else "90000")
        balance(4, "2020", if (closed) "0" else "10000")
        balance(4, "3030", "100000", credit = true)
    }

    fun click(container: dynamic, label: String) {
        val button = helpButton(container, label)
        assertNotNull(button, "A button labelled '$label' must be available")
        button.click()
    }

    fun check() = click(root, text("Перевірити", "Prüfen", "Check"))
    fun stageResult(index: Int): String = status(stage(index)).textContent as String
    fun result(): String = summary().textContent as String
    fun visible(): String = root.innerText as String
    fun summary(): dynamic {
        val regions = (1..4).map { stage(it) }
        val statuses = root.querySelectorAll("[role=status]")
        val found = (0 until (statuses.length as Int)).map { statuses.item(it) }
            .filter { status -> regions.none { it.contains(status) as Boolean } }
        assertEquals(1, found.size, "One overall result must be outside the four stages")
        return found.single()
    }

    private fun sideLabel(credit: Boolean) = if (credit) text("Кредит", "Haben", "Credit") else text("Дебет", "Soll", "Debit")
    private fun status(container: dynamic): dynamic {
        val result = container.querySelector("[role=status]")
        assertNotNull(result, "Each stage must announce its result")
        return result
    }

    private fun group(container: dynamic, name: String, contains: Boolean = false): dynamic {
        val nodes = container.querySelectorAll("fieldset, [role=group], tr:has(> th[scope=row]), section[aria-label], section[aria-labelledby]")
        val found = (0 until (nodes.length as Int)).map { nodes.item(it) }.firstOrNull {
            val label = accessibleName(it)
            if (contains) label.contains(name) else label == name
        }
        assertNotNull(found, "An accessible region named '$name' must be available")
        return found
    }

    private fun accessibleName(node: dynamic): String {
        val label = node.getAttribute("aria-label") as String?
        if (label != null) return label
        val labelledBy = node.getAttribute("aria-labelledby") as String?
        if (labelledBy != null) return labelledBy.split(' ').joinToString(" ") {
            (node.ownerDocument.getElementById(it)?.textContent as String?) ?: ""
        }.trim()
        val labels = node.labels
        if (labels != null && (labels.length as Int) > 0) return (0 until (labels.length as Int))
            .joinToString(" ") { labels.item(it).textContent as String }.trim()
        return ((node.querySelector(":scope > legend, :scope > th")?.textContent as String?) ?: "").trim()
    }
}
