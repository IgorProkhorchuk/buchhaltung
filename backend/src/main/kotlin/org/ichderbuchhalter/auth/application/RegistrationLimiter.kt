package org.ichderbuchhalter.auth.application

import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.time.Clock
import java.time.Duration

@ApplicationScoped
class RegistrationLimiter(
    clock: Clock,
    @ConfigProperty(name = "app.auth.registration-email-limit") emailLimit: Int,
    @ConfigProperty(name = "app.auth.registration-ip-limit") ipLimit: Int,
    @ConfigProperty(name = "app.auth.registration-window") window: Duration,
) {
    private val quota = RollingRequestQuota(clock, emailLimit, ipLimit, window)
    fun reserve(email: String, sourceIp: String): Duration? = quota.reserve(email, sourceIp)
}
