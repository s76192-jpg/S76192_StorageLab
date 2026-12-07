package com.example.s76192_storagelab.campus

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room database for CampusNotes (version 1).
 * Migration plan: when adding columns (e.g. category or updatedAt) in version 2,
 * define MIGRATION_1_2 with ALTER TABLE notes ADD COLUMN ... and register it via addMigrations().
 */
@Database(entities = [Note::class], version = 1, exportSchema = false)
abstract class CampusDb : RoomDatabase() {
    abstract fun notes(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: CampusDb? = null

        fun get(ctx: Context): CampusDb = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                ctx.applicationContext,
                CampusDb::class.java,
                "campus_notes.db"
            ).build().also { INSTANCE = it }
        }
    }
}
