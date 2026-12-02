package org.ichderbuchhalter.core.money

/** Parses editable money fields using implicit minor units, independently of the UI language. */
object MoneyInput {
    private val digitSpaces = Regex("([0-9])[ \u00a0\u202f]+(?=[0-9])")
    private val number = Regex("[0-9]+(?:[.,][0-9]{0,2})?")

    fun parse(raw: String, currency: String, allowSign: Boolean = false): MoneyInputResult {
        val text = digitSpaces.replace(withoutCurrency(raw.trim(), currency), "$1")
        val signed = text.startsWith('-') || text.startsWith('+')
        if (signed && !allowSign) return MoneyInputResult.Invalid

        val unsigned = if (signed) text.drop(1) else text
        if (unsigned.isEmpty()) return MoneyInputResult.Incomplete
        if (!number.matches(unsigned)) return MoneyInputResult.Invalid

        val separator = unsigned.indexOfFirst { it == '.' || it == ',' }
        if (separator >= 0 && unsigned.length - separator - 1 < 2) {
            return MoneyInputResult.Incomplete
        }

        return MoneyInputResult.Complete(canonicalAmount(unsigned, text.startsWith('-')))
    }

    private fun canonicalAmount(unsigned: String, negative: Boolean): String {
        val digits = unsigned.replace(".", "").replace(",", "").padStart(3, '0')
        val whole = digits.dropLast(2).trimStart('0').ifEmpty { "0" }
        val cents = digits.takeLast(2)
        val sign = if (negative && (whole != "0" || cents != "00")) "-" else ""
        return "$sign$whole.$cents"
    }

    private fun withoutCurrency(text: String, currency: String): String {
        val markers = when (currency) {
            "EUR" -> listOf("EUR", "€")
            "UAH" -> listOf("UAH", "₴", "грн")
            else -> throw IllegalArgumentException("Unsupported currency: $currency")
        }
        for (marker in markers) {
            if (text.startsWith(marker)) return text.removePrefix(marker).trimStart()
            if (text.endsWith(marker)) return text.removeSuffix(marker).trimEnd()
        }
        return text
    }
}
