package org.ichderbuchhalter.auth.recovery

import io.quarkus.mailer.Mail
import io.quarkus.mailer.Mailer
import io.quarkus.mailer.reactive.ReactiveMailer
import jakarta.enterprise.inject.Alternative
import jakarta.inject.Singleton
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean

/** Reject before acceptance; otherwise use Quarkus's reactive mailer and MockMailbox. */
@Alternative
@Singleton
class FailingRecoveryMailer(private val delegate: ReactiveMailer) : Mailer {
    private val failure = AtomicBoolean()

    fun failNext() { failure.set(true) }
    fun resetFailure() { failure.set(false) }

    override fun send(vararg mails: Mail) {
        if (failure.compareAndSet(true, false)) throw IllegalStateException("SMTP rejected the message before acceptance")
        delegate.send(*mails).await().atMost(Duration.ofSeconds(5))
    }
}
