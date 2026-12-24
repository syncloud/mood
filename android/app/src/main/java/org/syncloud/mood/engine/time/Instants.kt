package org.syncloud.mood.engine.time

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object Instants {

    val ZERO: Instant = Instant.parse("0001-01-01T00:00:00Z")

    private val seconds: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss").withZone(ZoneOffset.UTC)

    fun parse(text: String): Instant = OffsetDateTime.parse(text).toInstant()

    fun rfc3339Nano(instant: Instant): String {
        val base = seconds.format(instant)
        val nanos = instant.nano
        if (nanos == 0) return base + "Z"
        val fraction = nanos.toString().padStart(9, '0').trimEnd('0')
        return "$base.${fraction}Z"
    }

    fun hoursBetween(from: Instant, to: Instant): Double {
        val nanos = saturatedNanos(from, to)
        val hour = 3_600_000_000_000L
        return (nanos / hour).toDouble() + (nanos % hour).toDouble() / (60 * 60 * 1e9)
    }

    fun saturatedNanos(from: Instant, to: Instant): Long {
        val seconds = to.epochSecond - from.epochSecond
        val limit = Long.MAX_VALUE / 1_000_000_000L
        if (seconds >= limit) return Long.MAX_VALUE
        if (seconds <= -limit) return Long.MIN_VALUE
        return seconds * 1_000_000_000L + (to.nano - from.nano).toLong()
    }
}
