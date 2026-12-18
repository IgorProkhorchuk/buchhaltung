package org.ichderbuchhalter.auth.application

import jakarta.enterprise.inject.Produces
import jakarta.inject.Singleton
import java.time.Clock

@Singleton
class AuthenticationClock {
    @Produces
    @Singleton
    fun clock(): Clock = Clock.systemUTC()
}
