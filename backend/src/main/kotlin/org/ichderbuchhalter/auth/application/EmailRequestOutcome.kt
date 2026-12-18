package org.ichderbuchhalter.auth.application

import java.time.Duration

sealed interface EmailRequestOutcome {
    data object Accepted : EmailRequestOutcome
    data object InvalidEmail : EmailRequestOutcome
    data class Limited(val retryAfter: Duration) : EmailRequestOutcome
}
