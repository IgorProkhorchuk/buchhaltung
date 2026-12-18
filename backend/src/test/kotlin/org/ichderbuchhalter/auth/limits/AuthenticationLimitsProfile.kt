package org.ichderbuchhalter.auth.limits

import org.ichderbuchhalter.auth.AuthenticationProfile
import org.ichderbuchhalter.auth.AuthenticationTestClock
import org.ichderbuchhalter.auth.resend.FailingVerificationEmails

open class AuthenticationLimitsProfile : AuthenticationProfile() {
    override fun getConfigOverrides(): Map<String, String> = super.getConfigOverrides() + mapOf(
        "app.auth.registration-email-limit" to "3",
        "app.auth.registration-ip-limit" to "5",
        "app.auth.registration-window" to "60s",
        "app.auth.login-email-limit" to "4",
        "app.auth.login-ip-limit" to "7",
        "app.auth.login-window" to "120s",
        "app.auth.test-observe-password-requests" to "true",
    )

    override fun getEnabledAlternatives(): Set<Class<*>> =
        setOf(AuthenticationTestClock::class.java)
}

class RegistrationLimitsDeliveryProfile : AuthenticationLimitsProfile() {
    override fun getEnabledAlternatives(): Set<Class<*>> =
        super.getEnabledAlternatives() + FailingVerificationEmails::class.java
}
