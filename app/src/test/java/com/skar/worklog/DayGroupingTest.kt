package com.skar.worklog

import com.skar.worklog.data.Entry
import com.skar.worklog.ui.list.dayHeaderBetween
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DayGroupingTest {
    private val zone = ZoneId.of("Europe/Tallinn")
    private fun at(s: String) = Entry(timestamp = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli(), note = "")

    @Test fun headerBeforeFirstItem() {
        assertEquals(LocalDate.of(2026, 12, 5), dayHeaderBetween(null, at("2026-12-05T10:00"), zone))
    }

    @Test fun noHeaderAfterLastItem() {
        assertNull(dayHeaderBetween(at("2026-12-05T10:00"), null, zone))
    }

    @Test fun noHeaderWithinSameDay() {
        assertNull(dayHeaderBetween(at("2026-12-05T23:59"), at("2026-12-05T00:00"), zone))
    }

    @Test fun headerWhenLocalDayChanges() {
        assertEquals(
            LocalDate.of(2026, 12, 4),
            dayHeaderBetween(at("2026-12-05T00:01"), at("2026-12-04T23:59"), zone),
        )
    }
}
