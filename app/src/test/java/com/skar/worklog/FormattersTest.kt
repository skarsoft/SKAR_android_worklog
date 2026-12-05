package com.skar.worklog

import com.skar.worklog.settings.AppSettings
import com.skar.worklog.settings.DatePatterns
import com.skar.worklog.settings.Formatters
import com.skar.worklog.settings.TimeFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale

class FormattersTest {
    private val t = LocalDateTime.of(2026, 12, 5, 14, 7, 9).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun fmt(s: AppSettings, system24: Boolean = true) = Formatters(s, system24, Locale.US, ZoneOffset.UTC)

    @Test fun timeFormats() {
        assertEquals("14:07", fmt(AppSettings(timeFormat = TimeFormat.H24)).time(t))
        assertEquals("14:07:09", fmt(AppSettings(timeFormat = TimeFormat.H24, showSeconds = true)).time(t))
        assertEquals("2:07 PM", fmt(AppSettings(timeFormat = TimeFormat.H12)).time(t))
        assertEquals("2:07 PM", fmt(AppSettings(timeFormat = TimeFormat.SYSTEM), system24 = false).time(t))
        assertEquals("14:07", fmt(AppSettings(timeFormat = TimeFormat.SYSTEM), system24 = true).time(t))
    }

    @Test fun dateFormats() {
        assertEquals("2026-12-05", fmt(AppSettings(datePattern = "yyyy-MM-dd")).date(t))
        assertEquals("Sat, 5 Dec 2026", fmt(AppSettings(datePattern = DatePatterns.DEFAULT)).date(t))
    }

    @Test fun invalidPatternFallsBackToDefault() {
        assertNull(Formatters.tryDateFormatter("HH:mm", Locale.US)) // time fields on a date
        assertNull(Formatters.tryDateFormatter("yyyy-{{", Locale.US))
        assertNotNull(Formatters.tryDateFormatter(DatePatterns.SYSTEM, Locale.US))
        assertEquals("Sat, 5 Dec 2026", fmt(AppSettings(datePattern = "HH:mm")).date(t))
    }
}
