package com.rootine.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String? = null,
    val iconKey: String = "wb_sunny",
    val colorHex: String = "#3D6B59",
    val startTime: String = "07:00",
    val endTime: String = "08:00",
    val plannedDurationMin: Int = 60,
    val initialDelayMin: Int = 0,
    val schedulingMode: String = "sequential", // "sequential" | "clock"
    val isEnabled: Boolean = true,
    val isPaused: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val notifyStart: Boolean = true,
    val notifyEachTask: Boolean = true,
    val notifyFinish: Boolean = true,
    val persistentNotification: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val autoAdvanceOnEnd: Boolean = false,
    val soundName: String = "default",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "routine_schedules",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class RoutineScheduleEntity(
    @PrimaryKey val routineId: Long,
    val type: String = "daily", // "daily" | "weekdays" | "interval_days" | "weekly" | "custom"
    val weekdaysCsv: String = "1,2,3,4,5,6,7", // ISO DayOfWeek 1=Mon .. 7=Sun
    val intervalDays: Int = 1,
    val startDateIso: String, // YYYY-MM-DD
    val endDateIso: String? = null,
    val exceptionsCsv: String = "" // comma-separated YYYY-MM-DD
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("routineId")]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val orderIndex: Int,
    val name: String,
    val description: String? = null,
    val durationMin: Int = 10,
    val manualStartTime: String? = null, // HH:mm used when schedulingMode == "clock"
    val bufferAfterMin: Int = 0,
    val iconKey: String = "check_circle",
    val colorHex: String? = null,
    val isFreeTime: Boolean = false
)

@Entity(
    tableName = "task_attachments",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class TaskAttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val type: String, // "memo" | "chronometer" | "timer" | "media"
    val label: String,
    val memoContent: String? = null,
    val chronoElapsedMs: Long = 0L,
    val chronoRunning: Boolean = false,
    val chronoLastStartedAt: Long? = null,
    val timerDurationSec: Int = 300,
    val timerRemainingSec: Int = 300,
    val timerAutoStart: Boolean = false,
    val timerNotifyOnEnd: Boolean = true,
    val timerRunning: Boolean = false,
    val timerLastStartedAt: Long? = null,
    val mediaUri: String? = null,
    val mediaFileName: String? = null,
    val mediaMimeType: String? = null
)

@Entity(tableName = "routine_executions")
data class RoutineExecutionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val routineName: String,
    val routineColorHex: String,
    val routineIconKey: String,
    val scheduledStartTime: String,
    val scheduledEndTime: String,
    val plannedDurationMin: Int,
    val status: String, // "running" | "paused" | "completed" | "stopped"
    val startedAt: Long,
    val pausedAt: Long? = null,
    val totalPausedMs: Long = 0L,
    val endedAt: Long? = null,
    val currentTaskIndex: Int = 0,
    val globalShiftMin: Int = 0,
    val initialDelayRemainingSec: Int = 0,
    val dateKey: String // YYYY-MM-DD
)

@Entity(
    tableName = "task_executions",
    foreignKeys = [
        ForeignKey(
            entity = RoutineExecutionEntity::class,
            parentColumns = ["id"],
            childColumns = ["executionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("executionId")]
)
data class TaskExecutionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val executionId: Long,
    val taskId: Long,
    val orderIndex: Int,
    val taskName: String,
    val plannedDurationMin: Int,
    val plannedStartTime: String,
    val plannedEndTime: String,
    val status: String, // "pending" | "active" | "completed" | "skipped"
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val actualElapsedSec: Int = 0,
    val shiftOffsetMin: Int = 0
)

data class TaskWithAttachments(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val attachments: List<TaskAttachmentEntity> = emptyList()
)

data class RoutineFull(
    @Embedded val routine: RoutineEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "routineId"
    )
    val schedule: RoutineScheduleEntity? = null,
    @Relation(
        entity = TaskEntity::class,
        parentColumn = "id",
        entityColumn = "routineId"
    )
    val tasks: List<TaskWithAttachments> = emptyList()
) {
    val orderedTasks: List<TaskWithAttachments>
        get() = tasks.sortedBy { it.task.orderIndex }
}

data class ExecutionWithTasks(
    @Embedded val execution: RoutineExecutionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "executionId"
    )
    val tasks: List<TaskExecutionEntity> = emptyList()
) {
    val orderedTasks: List<TaskExecutionEntity>
        get() = tasks.sortedBy { it.orderIndex }
}
