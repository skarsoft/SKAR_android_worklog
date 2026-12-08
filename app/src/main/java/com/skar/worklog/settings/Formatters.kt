package com.skar.worklog.settings

import androidx.compose.runtime.Immutable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Patterns for [Formatters.duration], taken from the current language's string resources. */
data class DurationUnits(
    val underMinute: String = "<1m",
    val minutes: String = "%1\$dm",
    val hours: String = "%1\$dh",
    val hoursMinutes: String = "%1\$dh %2\$dm",
)

/** Date/time formatting derived from [AppSettings]; built once per settings change. */
@Immutable
class Formatters(
    settings: AppSettings,
    systemIs24Hour: Boolean,
    private val locale: Locale,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val units: DurationUnits = DurationUnits(),
) {
    val is24Hour: Boolean = when (settings.timeFormat) {
        TimeFormat.SYSTEM -> systemIs24Hour
        TimeFormat.H24 -> true
        TimeFormat.H12 -> false
    }
    val relativeDates: Boolean = settings.relativeDates

    private val timeFormatter = DateTimeFormatter.ofPattern(timePattern(is24Hour, settings.showSeconds), locale)
    private val dateFormatter = dateFormatter(settings.datePattern, locale)

    fun time(epochMillis: Long): String = timeFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(zone))
    fun date(date: LocalDate): String = dateFormatter.format(date)
    fun date(epochMillis: Long): String = date(Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate())

    /** Compact length of a task, e.g. "<1m", "45m", "2h", "2h 28m" in English. */
    fun duration(millis: Long): String {
        val minutes = millis / 60_000
        return when {
            minutes < 1 -> units.underMinute
            minutes < 60 -> String.format(locale, units.minutes, minutes)
            minutes % 60 == 0L -> String.format(locale, units.hours, minutes / 60)
            else -> String.format(locale, units.hoursMinutes, minutes / 60, minutes % 60)
        }
    }

    companion object {
        fun timePattern(is24Hour: Boolean, showSeconds: Boolean): String = when {
            is24Hour && showSeconds -> "HH:mm:ss"
            is24Hour -> "HH:mm"
            showSeconds -> "h:mm:ss a"
            else -> "h:mm a"
        }

        /** Returns a formatter for [pattern], or null if it is not usable for plain dates. */
        fun tryDateFormatter(pattern: String, locale: Locale): DateTimeFormatter? {
            if (pattern == DatePatterns.SYSTEM) {
                return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
            }
            if (pattern.isBlank()) return null
            return try {
                DateTimeFormatter.ofPattern(pattern, locale).also { it.format(LocalDate.of(2026, 12, 5)) }
            } catch (e: RuntimeException) { // IllegalArgumentException, DateTimeException
                null
            }
        }

        fun dateFormatter(pattern: String, locale: Locale): DateTimeFormatter =
            tryDateFormatter(pattern, locale) ?: DateTimeFormatter.ofPattern(DatePatterns.DEFAULT, locale)
    }
}
