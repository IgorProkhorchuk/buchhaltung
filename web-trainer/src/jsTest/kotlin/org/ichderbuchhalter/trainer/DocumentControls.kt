package org.ichderbuchhalter.trainer

import kotlin.test.assertNotNull

/** User actions and accessible DOM observations; no editor, scoring or persistence implementation. */
internal class DocumentControls(val root: dynamic, val language: String = "uk") {
    fun group(id: String): dynamic {
        val label = when (id) {
            "method" -> text("Спосіб оплати", "Zahlungsart", "Payment method")
            "evidence" -> text("Відомості для перевірки", "Prüfangaben", "Evidence to check")
            else -> error("Unknown test question $id")
        }
        val groups = root.querySelectorAll("fieldset, [role=group], [role=radiogroup]")
        val group = (0 until (groups.length as Int)).map { groups.item(it) }.firstOrNull {
            it.getAttribute("aria-label") == label || it.querySelector("legend")?.textContent?.trim() == label ||
                labelledText(it) == label
        }
        assertNotNull(group, "The question '$label' must have an accessible group")
        return group
    }

    fun option(question: String, id: String): dynamic {
        val label = when (question to id) {
            "method" to "bank" -> text("Банк", "Bank", "Bank")
            "method" to "cash" -> text("Готівка", "Bar", "Cash")
            "evidence" to "bank" -> text("Опис", "Beschreibung", "Description")
            "evidence" to "cash" -> text("Дата", "Datum", "Date")
            "evidence" to "other" -> text("Інше", "Andere", "Other")
            else -> error("Unknown test option $question/$id")
        }
        val inputs = group(question).querySelectorAll("input[type=radio], input[type=checkbox]")
        val input = (0 until (inputs.length as Int)).map { inputs.item(it) }.firstOrNull { field ->
            field.getAttribute("aria-label") == label || (0 until (field.labels.length as Int)).any {
                field.labels.item(it).textContent.trim() == label
            }
        }
        assertNotNull(input, "The option '$label' must be available in '$question'")
        return input
    }

    fun choose(question: String, id: String) { option(question, id).click() }
    fun fillQuestions() {
        choose("method", "bank")
        choose("evidence", "bank")
        choose("evidence", "cash")
    }

    fun side(credit: Boolean = false): dynamic {
        val label = if (credit) text("Кредит", "Haben", "Credit") else text("Дебет", "Soll", "Debit")
        val side = root.querySelector("fieldset[aria-label='$label']")
        assertNotNull(side, "The posting must have a '$label' column")
        return side
    }

    fun posting(credit: Boolean, name: String, row: Int = 0): dynamic {
        val input = side(credit).querySelectorAll("input[name='$name']").item(row)
        assertNotNull(input, "The posting must provide $name in row ${row + 1}")
        return input
    }

    fun type(input: dynamic, value: String) {
        input.focus()
        input.value = value
        input.dispatchEvent(js("new Event('input', {bubbles:true})"))
    }

    fun fillPosting(amount: String = "20000") {
        type(posting(false, "account"), "1010")
        type(posting(true, "account"), "2020")
        type(posting(false, "amount"), amount)
        type(posting(true, "amount"), amount)
    }

    fun click(label: String, container: dynamic = root) {
        val button = helpButton(container, label)
        assertNotNull(button, "The button '$label' must be available")
        button.click()
    }

    fun check() = click(text("Перевірити", "Prüfen", "Check"))
    fun visible(): String = root.innerText as String
    fun status(): dynamic {
        val status = root.querySelector("[role=status]")
        assertNotNull(status, "Checking must provide an accessible overall result")
        return status
    }
    fun result(): String = status().textContent as String
    fun descriptions(question: String): List<dynamic> {
        val ids = group(question).getAttribute("aria-describedby") as String?
        assertNotNull(ids, "Question feedback and relevant document fields must be associated with '$question'")
        return ids.split(' ').filter { it.isNotBlank() }.map {
            val node = root.ownerDocument.getElementById(it)
            assertNotNull(node, "Accessible description '$it' must resolve")
            node
        }
    }
    fun feedback(question: String): String = descriptions(question).joinToString(" ") { it.textContent as String }

    private fun labelledText(node: dynamic): String? {
        val id = node.getAttribute("aria-labelledby") as String? ?: return null
        return id.split(' ').joinToString(" ") { (root.ownerDocument.getElementById(it)?.textContent as String?).orEmpty() }
    }
    private fun text(uk: String, de: String, en: String): String = when (language) { "de" -> de; "en" -> en; else -> uk }
}
