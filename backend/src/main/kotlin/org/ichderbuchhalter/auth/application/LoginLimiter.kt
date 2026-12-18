package org.ichderbuchhalter.auth.application

import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.time.Clock
import java.time.Duration

@ApplicationScoped
class LoginLimiter(
    clock: Clock,
    @ConfigProperty(name = "app.auth.login-email-limit") emailLimit: Int,
    @ConfigProperty(name = "app.auth.login-ip-limit") ipLimit: Int,
    @ConfigProperty(name = "app.auth.login-window") window: Duration,
) {
    private val quota = RollingRequestQuota(clock, emailLimit, ipLimit, window)
    /** Missing or malformed usernames still consume the IP budget. */
    fun reserve(email: String?, sourceIp: String): Duration? = quota.reserve(email, sourceIp)
}
