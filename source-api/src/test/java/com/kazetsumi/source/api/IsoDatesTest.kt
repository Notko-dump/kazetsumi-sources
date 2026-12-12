package com.kazetsumi.source.api

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class IsoDatesTest {
    @Test
    fun parsesInstantOffsetLocalDateTimeAndDateOnly() {
        assertEquals(
            Instant.parse("2026-12-11T09:53:00Z").toEpochMilli(),
            IsoDates.parseEpochMillis("2026-12-11T09:53:00Z"),
        )
        assertEquals(
            Instant.parse("2026-12-11T09:53:00Z").toEpochMilli(),
            IsoDates.parseEpochMillis("2026-12-11T09:53:00+00:00"),
        )
        assertEquals(
            Instant.parse("2026-12-11T09:53:00Z").toEpochMilli(),
            IsoDates.parseEpochMillis("2026-12-11 09:53:00"),
        )
        assertEquals(
            LocalDate
                .of(2026, 12, 4)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
            IsoDates.parseEpochMillis("2026-12-04"),
        )
    }

    @Test
    fun returnsZeroForBlankOrInvalidInput() {
        assertEquals(0L, IsoDates.parseEpochMillis(null))
        assertEquals(0L, IsoDates.parseEpochMillis(""))
        assertEquals(0L, IsoDates.parseEpochMillis("1 day ago"))
    }
}
