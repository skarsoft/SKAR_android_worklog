package com.skar.worklog.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Entry::class, EntryFts::class], version = 1, exportSchema = true)
abstract class WorklogDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao

    companion object {
        fun create(context: Context): WorklogDatabase =
            Room.databaseBuilder(context, WorklogDatabase::class.java, "worklog.db").build()
    }
}
