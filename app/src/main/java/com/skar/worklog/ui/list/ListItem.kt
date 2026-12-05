package com.skar.worklog.ui.list

import com.skar.worklog.data.Entry
import com.skar.worklog.data.localDate
import java.time.LocalDate
import java.time.ZoneId

sealed interface ListItem {
    data class Header(val date: LocalDate) : ListItem
    data class Row(val entry: Entry) : ListItem
}

/**
 * The day header to put between two neighbours of a newest-first list, or null.
 * A header goes before the first entry and wherever the local calendar day changes.
 */
fun dayHeaderBetween(before: Entry?, after: Entry?, zone: ZoneId): LocalDate? {
    if (after == null) return null
    val day = after.localDate(zone)
    return if (before == null || before.localDate(zone) != day) day else null
}
