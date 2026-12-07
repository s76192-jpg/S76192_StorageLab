package com.example.s76192_storagelab.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Student::class, Course::class], version = 2, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun students(): StudentDao
    abstract fun courses(): CourseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDb? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE students ADD COLUMN phone TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS courses (" +
                        "code TEXT NOT NULL PRIMARY KEY, " +
                        "title TEXT NOT NULL, " +
                        "credit INTEGER NOT NULL, " +
                        "lecturer TEXT)"
                )
            }
        }

        fun get(ctx: Context): AppDb = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                ctx.applicationContext,
                AppDb::class.java,
                "room_school.db"
            ).addMigrations(MIGRATION_1_2)
                .build()
                .also { INSTANCE = it }
        }
    }
}
