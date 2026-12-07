package com.example.s76192_storagelab.room

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(course: Course)

    @Delete
    suspend fun delete(course: Course)

    @Query("SELECT * FROM courses WHERE credit = :credit ORDER BY code")
    fun byCredit(credit: Int): Flow<List<Course>>

    @Query("SELECT * FROM courses ORDER BY code")
    fun all(): Flow<List<Course>>
}
