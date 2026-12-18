package org.ichderbuchhalter.auth.resend

import org.ichderbuchhalter.auth.AuthenticationProfile
import org.ichderbuchhalter.auth.AuthenticationTestClock

open class ResendProfile : AuthenticationProfile() {
    override fun getConfigOverrides(): Map<String, String> = super.getConfigOverrides() + mapOf(
        "app.auth.resend-cooldown" to "60s",
        "app.auth.resend-email-limit" to "5",
        "app.auth.resend-ip-limit" to "20",
        "app.auth.resend-window" to "1h",
    )

    override fun getEnabledAlternatives(): Set<Class<*>> = setOf(AuthenticationTestClock::class.java)
}

class ResendDeliveryFailureProfile : ResendProfile() {
    override fun getEnabledAlternatives(): Set<Class<*>> =
        super.getEnabledAlternatives() + FailingVerificationEmails::class.java
}
