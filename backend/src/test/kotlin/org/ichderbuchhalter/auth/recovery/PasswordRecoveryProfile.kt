package org.ichderbuchhalter.auth.recovery

import org.ichderbuchhalter.auth.AuthenticationProfile
import org.ichderbuchhalter.auth.AuthenticationTestClock

open class PasswordRecoveryProfile : AuthenticationProfile() {
    override fun getConfigOverrides(): Map<String, String> = super.getConfigOverrides() + mapOf(
        "app.auth.password-reset-ttl" to "15m",
        "app.auth.password-reset-cooldown" to "60s",
        "app.auth.password-reset-email-limit" to "5",
        "app.auth.password-reset-ip-limit" to "20",
        "app.auth.password-reset-window" to "1h",
    )

    override fun getEnabledAlternatives(): Set<Class<*>> = setOf(AuthenticationTestClock::class.java)
}

class PasswordRecoveryDeliveryFailureProfile : PasswordRecoveryProfile() {
    override fun getEnabledAlternatives(): Set<Class<*>> =
        super.getEnabledAlternatives() + FailingRecoveryMailer::class.java
}
