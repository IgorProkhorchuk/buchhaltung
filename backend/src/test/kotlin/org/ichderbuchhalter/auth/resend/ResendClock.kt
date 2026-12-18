package org.ichderbuchhalter.auth.resend

import jakarta.enterprise.inject.Alternative
import jakarta.inject.Singleton
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicReference

/** Enabled only by the resend profiles; the production time source must consume java.time.Clock. */
@Alternative
@Singleton
class ResendClock private constructor(
    private val zone: ZoneId,
    private val time: AtomicReference<Instant>,
) : Clock() {
    constructor() : this(ZoneOffset.UTC, AtomicReference(START))

    override fun instant(): Instant = time.get()
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = ResendClock(zone, time)

    fun reset() { time.set(START) }
    fun advance(duration: Duration) { time.updateAndGet { it.plus(duration) } }

    companion object {
        private val START = Instant.parse("2026-12-18T12:17:00Z")
    }
}
