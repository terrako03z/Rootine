package com.rootine.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RootineDao {
    // --- Routines ---
    @Transaction
    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, createdAt DESC")
    fun observeAllRoutinesFull(): Flow<List<RoutineFull>>

    @Transaction
    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, createdAt DESC")
    suspend fun getAllRoutinesFull(): List<RoutineFull>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId")
    fun observeRoutineFull(routineId: Long): Flow<RoutineFull?>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId")
    suspend fun getRoutineFull(routineId: Long): RoutineFull?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM routines")
    suspend fun getNextSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Delete
    suspend fun deleteRoutine(routine: RoutineEntity)

    @Query("DELETE FROM routines WHERE id = :routineId")
    suspend fun deleteRoutineById(routineId: Long)

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()

    @Query("UPDATE routines SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :routineId")
    suspend fun updateRoutineSortOrder(routineId: Long, sortOrder: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE routines SET isEnabled = :enabled, updatedAt = :updatedAt WHERE id = :routineId")
    suspend fun setRoutineEnabled(routineId: Long, enabled: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE routines SET isPaused = :paused, updatedAt = :updatedAt WHERE id = :routineId")
    suspend fun setRoutinePaused(routineId: Long, paused: Boolean, updatedAt: Long = System.currentTimeMillis())

    // --- Schedule ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(schedule: RoutineScheduleEntity)

    // --- Tasks ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE routineId = :routineId")
    suspend fun deleteTasksForRoutine(routineId: Long)

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun observeTaskWithAttachments(taskId: Long): Flow<TaskWithAttachments?>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskWithAttachments(taskId: Long): TaskWithAttachments?

    // --- Attachments ---
    @Query("SELECT * FROM task_attachments WHERE taskId = :taskId ORDER BY id ASC")
    fun observeAttachmentsForTask(taskId: Long): Flow<List<TaskAttachmentEntity>>

    @Query("SELECT * FROM task_attachments WHERE taskId = :taskId ORDER BY id ASC")
    suspend fun getAttachmentsForTask(taskId: Long): List<TaskAttachmentEntity>

    @Query("SELECT * FROM task_attachments WHERE id = :attachmentId")
    fun observeAttachment(attachmentId: Long): Flow<TaskAttachmentEntity?>

    @Query("SELECT * FROM task_attachments WHERE id = :attachmentId")
    suspend fun getAttachmentById(attachmentId: Long): TaskAttachmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: TaskAttachmentEntity): Long

    @Update
    suspend fun updateAttachment(attachment: TaskAttachmentEntity)

    @Query("DELETE FROM task_attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: Long)

    // --- Executions ---
    @Transaction
    @Query("SELECT * FROM routine_executions WHERE status IN ('running', 'paused') ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveExecution(): Flow<ExecutionWithTasks?>

    @Transaction
    @Query("SELECT * FROM routine_executions WHERE status IN ('running', 'paused') ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveExecution(): ExecutionWithTasks?

    @Transaction
    @Query("SELECT * FROM routine_executions WHERE id = :executionId")
    suspend fun getExecutionWithTasks(executionId: Long): ExecutionWithTasks?

    @Transaction
    @Query("SELECT * FROM routine_executions WHERE status IN ('completed', 'stopped') ORDER BY startedAt DESC")
    fun observeHistoryExecutions(): Flow<List<ExecutionWithTasks>>

    @Transaction
    @Query("SELECT * FROM routine_executions WHERE status IN ('completed', 'stopped') ORDER BY startedAt DESC")
    suspend fun getHistoryExecutions(): List<ExecutionWithTasks>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExecution(execution: RoutineExecutionEntity): Long

    @Update
    suspend fun updateExecution(execution: RoutineExecutionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskExecutions(items: List<TaskExecutionEntity>)

    @Update
    suspend fun updateTaskExecution(item: TaskExecutionEntity)

    @Update
    suspend fun updateTaskExecutions(items: List<TaskExecutionEntity>)

    @Query("DELETE FROM routine_executions WHERE status IN ('completed', 'stopped')")
    suspend fun clearHistory()

    @Query("DELETE FROM routine_executions WHERE id = :executionId")
    suspend fun deleteExecutionById(executionId: Long)
}
