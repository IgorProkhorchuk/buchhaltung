package org.ichderbuchhalter.auth.sessions

import org.ichderbuchhalter.auth.AuthenticationProfile
import org.ichderbuchhalter.auth.AuthenticationTestClock

open class ServerSessionProfile : AuthenticationProfile() {
    override fun getConfigOverrides(): Map<String, String> = super.getConfigOverrides() + mapOf(
        "app.auth.session-idle-timeout" to "30m",
        "app.auth.session-absolute-timeout" to "8h",
    )

    override fun getEnabledAlternatives(): Set<Class<*>> = setOf(AuthenticationTestClock::class.java)
}

class ShortServerSessionProfile : ServerSessionProfile() {
    override fun getConfigOverrides(): Map<String, String> = super.getConfigOverrides() + mapOf(
        "app.auth.session-idle-timeout" to "5s",
        "app.auth.session-absolute-timeout" to "20s",
    )
}
