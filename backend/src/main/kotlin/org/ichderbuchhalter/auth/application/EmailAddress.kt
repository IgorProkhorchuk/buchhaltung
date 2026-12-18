package org.ichderbuchhalter.auth.application

import java.util.Locale

internal object EmailAddress {
    private val pattern =
        Regex("[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]*[a-z0-9])?)+")

    fun parse(value: String): String? = value.trim().lowercase(Locale.ROOT)
        .takeIf { it.length <= 254 && pattern.matches(it) }
}
