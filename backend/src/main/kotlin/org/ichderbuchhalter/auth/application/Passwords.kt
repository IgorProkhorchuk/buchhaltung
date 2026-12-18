package org.ichderbuchhalter.auth.application

internal object Passwords {
    fun valid(value: String): Boolean =
        value.codePointCount(0, value.length) >= 15 && value.toByteArray(Charsets.UTF_8).size <= 72 && '\u0000' !in value
}
