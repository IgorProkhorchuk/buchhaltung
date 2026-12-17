package org.ichderbuchhalter.trainer

import kotlin.test.assertNotNull

/** User actions through labels and accessible feedback, independent of future Type 6 classes. */
internal class CalculationControls(val root: dynamic, val language: String = "uk") {
    fun label(id: String): String = when (id) {
        "discount" -> text("Знижка", "Rabatt", "Discount")
        "payable" -> text("До оплати", "Zahlbetrag", "Payable")
        "ratio" -> text("Коефіцієнт", "Verhältnis", "Ratio")
        else -> error("Unknown synthetic field $id")
    }

    fun field(id: String): dynamic {
        val inputs = root.querySelectorAll("input")
        val field = (0 until (inputs.length as Int)).map { inputs.item(it) }.firstOrNull { input ->
            input.getAttribute("aria-label") == label(id) ||
                (0 until (input.labels.length as Int)).any { input.labels.item(it).textContent.trim() == label(id) }
        }
        assertNotNull(field, "A field labelled '${label(id)}' must be available")
        return field
    }

    fun type(id: String, value: String) = typeInput(field(id), value)

    fun typeInput(input: dynamic, value: String) {
        input.focus()
        input.value = value
        input.dispatchEvent(js("new Event('input', {bubbles:true})"))
    }

    fun fillCorrect() {
        type("discount", "10000")
        type("payable", "90000")
    }

    fun click(label: String, container: dynamic = root) {
        val button = helpButton(container, label)
        assertNotNull(button, "A button labelled '$label' must be available")
        button.click()
    }

    fun check() = click(text("Перевірити", "Prüfen", "Check"))
    fun visible(): String = root.innerText as String
    fun result(): String = status().textContent as String
    fun status(): dynamic {
        val status = root.querySelector("[role=status]")
        assertNotNull(status, "Checking must announce an overall result")
        return status
    }

    fun feedback(id: String): String {
        val describedBy = field(id).getAttribute("aria-describedby") as String?
        assertNotNull(describedBy, "The field feedback must be associated with '${label(id)}'")
        return describedBy.split(' ').filter { it.isNotBlank() }.joinToString(" ") {
            val message = root.ownerDocument.getElementById(it)
            assertNotNull(message, "Feedback reference '$it' must resolve")
            message.textContent as String
        }
    }

    fun side(credit: Boolean = false): dynamic {
        val name = if (credit) text("Кредит", "Haben", "Credit") else text("Дебет", "Soll", "Debit")
        val side = root.querySelector("fieldset[aria-label='$name']")
        assertNotNull(side, "The final posting must provide a '$name' column")
        return side
    }

    fun posting(credit: Boolean, name: String, row: Int = 0): dynamic {
        val input = side(credit).querySelectorAll("input[name='$name']").item(row)
        assertNotNull(input, "The final posting must provide $name")
        return input
    }

    fun fillPosting(amount: String = "90000") {
        typeInput(posting(false, "account"), "1010")
        typeInput(posting(true, "account"), "2020")
        typeInput(posting(false, "amount"), amount)
        typeInput(posting(true, "amount"), amount)
    }

    private fun text(uk: String, de: String, en: String): String = when (language) {
        "de" -> de
        "en" -> en
        else -> uk
    }
}
