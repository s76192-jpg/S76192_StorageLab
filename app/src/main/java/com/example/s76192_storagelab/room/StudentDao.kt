package com.example.s76192_storagelab.room

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Insert
    suspend fun insert(s: Student)

    @Update
    suspend fun update(s: Student)

    @Delete
    suspend fun delete(s: Student)

    @Query("SELECT * FROM students ORDER BY id")
    fun all(): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE name LIKE '%' || :term || '%' ORDER BY name")
    fun search(term: String): Flow<List<Student>>

    @Query("SELECT COUNT(*) FROM students")
    suspend fun countNow(): Int
}
