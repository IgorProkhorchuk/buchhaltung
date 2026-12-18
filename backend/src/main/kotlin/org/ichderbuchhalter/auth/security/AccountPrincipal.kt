package org.ichderbuchhalter.auth.security

import java.security.Principal

data class AccountPrincipal(private val subject: String, val email: String) : Principal {
    override fun getName(): String = subject
}
