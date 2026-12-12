package com.kazetsumi.source.api

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/** Parses ISO-8601 timestamps and dates served by manga sites into UTC epoch milliseconds. */
object IsoDates {
    /** Returns UTC epoch milliseconds for [text], or 0 when blank or not a recognised ISO date. */
    fun parseEpochMillis(text: String?): Long {
        val trimmed = text?.trim().orEmpty()
        if (trimmed.isEmpty()) return 0L
        return tryParse { Instant.parse(trimmed).toEpochMilli() }
            ?: tryParse { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }
            ?: tryParse { LocalDateTime.parse(trimmed.replace(' ', 'T')).toInstant(ZoneOffset.UTC).toEpochMilli() }
            ?: tryParse {
                LocalDate
                    .parse(trimmed)
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }
            ?: 0L
    }

    private inline fun tryParse(block: () -> Long): Long? =
        try {
            block()
        } catch (_: DateTimeParseException) {
            null
        }
}
