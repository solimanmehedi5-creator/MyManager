package com.mymanager.app

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY CASE WHEN deadlineMillis IS NULL THEN 1 ELSE 0 END, deadlineMillis ASC")
    fun observeTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTask(id: Int): Task?

    @Query("SELECT * FROM tasks WHERE deadlineMillis IS NOT NULL AND status != 'Done'")
    suspend fun getTasksWithDeadlines(): List<Task>

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)
}
