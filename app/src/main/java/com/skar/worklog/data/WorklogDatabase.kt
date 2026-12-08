package com.skar.worklog.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Entry::class, EntryFts::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)], // v2: task end time and running flag
)
abstract class WorklogDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao

    companion object {
        fun create(context: Context): WorklogDatabase =
            Room.databaseBuilder(context, WorklogDatabase::class.java, "worklog.db").build()
    }
}
