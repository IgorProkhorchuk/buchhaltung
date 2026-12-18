package org.ichderbuchhalter.auth.application

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.ArrayDeque

internal class RollingRequestQuota(
    private val clock: Clock,
    private val emailLimit: Int,
    private val ipLimit: Int,
    private val window: Duration,
) {
    private val lock = Any()
    private val emails = mutableMapOf<String, ArrayDeque<Instant>>()
    private val addresses = mutableMapOf<String, ArrayDeque<Instant>>()

    /** Returns the wait until both quotas allow a request, or null after reserving both slots. */
    fun reserve(email: String, sourceIp: String): Duration? = synchronized(lock) {
        val now = clock.instant()
        expire(emails, now)
        expire(addresses, now)
        val waits = listOfNotNull(waitFor(emails[email], emailLimit, now), waitFor(addresses[sourceIp], ipLimit, now))
        if (waits.isNotEmpty()) return@synchronized waits.max()
        val expiresAt = now.plus(window)
        emails.getOrPut(email) { ArrayDeque() }.addLast(expiresAt)
        addresses.getOrPut(sourceIp) { ArrayDeque() }.addLast(expiresAt)
        null
    }

    private fun waitFor(requests: ArrayDeque<Instant>?, limit: Int, now: Instant): Duration? =
        requests?.takeIf { it.size >= limit }?.let { Duration.between(now, it.first) }

    private fun expire(buckets: MutableMap<String, ArrayDeque<Instant>>, now: Instant) {
        buckets.entries.removeIf { (_, requests) ->
            while (requests.isNotEmpty() && !requests.first.isAfter(now)) requests.removeFirst()
            requests.isEmpty()
        }
    }
}
