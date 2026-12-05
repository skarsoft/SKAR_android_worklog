package com.skar.worklog.data

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One timestamped note. [timestamp] is epoch milliseconds (UTC). */
@Entity(tableName = "entries", indices = [Index("timestamp")])
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val note: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    /** Horizontal accuracy in metres, if known. */
    val accuracy: Float? = null,
)

val Entry.hasLocation: Boolean get() = latitude != null && longitude != null

fun Entry.localDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()

/**
 * Full-text index over [Entry.note]. Room keeps it in sync with `entries` through triggers;
 * its rowid equals [Entry.id].
 */
@Fts4(contentEntity = Entry::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "entries_fts")
data class EntryFts(val note: String)
