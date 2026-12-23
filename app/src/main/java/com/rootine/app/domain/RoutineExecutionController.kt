package com.rootine.app.domain

import android.content.Context
import com.rootine.app.data.ExecutionWithTasks
import com.rootine.app.data.RootineDao
import com.rootine.app.data.RoutineExecutionEntity
import com.rootine.app.data.TaskExecutionEntity
import com.rootine.app.notifications.NotificationHelper
import com.rootine.app.scheduling.RoutineAlarmScheduler
import com.rootine.app.widget.RootineWidgetProvider
import java.time.LocalDate

class RoutineExecutionController(
    private val context: Context,
    private val dao: RootineDao,
    private val scheduler: RoutineAlarmScheduler
) {
    suspend fun startRoutine(routineId: Long): Long? {
        val rf = dao.getRoutineFull(routineId) ?: return null
        val tasks = rf.orderedTasks
        if (tasks.isEmpty()) return null

        // Stop any previous running execution gracefully without deleting it
        dao.getActiveExecution()?.let { prev ->
            stopExecution(prev.execution.id, saveAsStopped = true)
        }

        val now = System.currentTimeMillis()
        val timeline = ScheduleCalculator.analyzeTimeline(rf.routine, tasks)
        val delaySec = (rf.routine.initialDelayMin.coerceAtLeast(0)) * 60

        val executionId = dao.insertExecution(
            RoutineExecutionEntity(
                routineId = rf.routine.id,
                routineName = rf.routine.name,
                routineColorHex = rf.routine.colorHex,
                routineIconKey = rf.routine.iconKey,
                scheduledStartTime = rf.routine.startTime,
                scheduledEndTime = rf.routine.endTime,
                plannedDurationMin = rf.routine.plannedDurationMin,
                status = "running",
                startedAt = now,
                currentTaskIndex = 0,
                initialDelayRemainingSec = delaySec,
                dateKey = LocalDate.now().toString()
            )
        )

        val taskExecutions = timeline.slots.mapIndexed { idx, slot ->
            val isFirstActive = idx == 0 && delaySec == 0
            TaskExecutionEntity(
                executionId = executionId,
                taskId = slot.taskWithAttachments.task.id,
                orderIndex = idx,
                taskName = slot.taskWithAttachments.task.name,
                plannedDurationMin = slot.taskWithAttachments.task.durationMin,
                plannedStartTime = slot.startTimeStr,
                plannedEndTime = slot.endTimeStr,
                status = if (isFirstActive) "active" else "pending",
                startedAt = if (isFirstActive) now else null
            )
        }
        dao.insertTaskExecutions(taskExecutions)

        if (delaySec > 0) {
            if (rf.routine.notifyStart) {
                NotificationHelper.showRoutineStartDelayNotification(
                    context = context,
                    routine = rf.routine,
                    executionId = executionId,
                    delayMinutes = rf.routine.initialDelayMin
                )
            }
            scheduler.scheduleInitialDelayEnd(executionId, rf.routine.id, delaySec)
        } else {
            val firstTask = dao.getExecutionWithTasks(executionId)?.orderedTasks?.firstOrNull()
            if (firstTask != null) {
                onTaskActivated(rf.routine.id, executionId, firstTask, isAlert = rf.routine.notifyStart)
            }
        }

        RootineWidgetProvider.refreshAll(context)
        return executionId
    }

    suspend fun completeInitialDelay(executionId: Long) {
        val ex = dao.getExecutionWithTasks(executionId) ?: return
        if (ex.execution.status != "running") return
        val first = ex.orderedTasks.firstOrNull() ?: return
        val now = System.currentTimeMillis()
        dao.updateExecution(ex.execution.copy(initialDelayRemainingSec = 0, currentTaskIndex = 0))
        val updatedFirst = first.copy(status = "active", startedAt = now)
        dao.updateTaskExecution(updatedFirst)
        onTaskActivated(ex.execution.routineId, executionId, updatedFirst, isAlert = true)
    }

    suspend fun finishCurrentTask(executionId: Long) {
        val ex = dao.getExecutionWithTasks(executionId) ?: return
        if (ex.execution.status != "running" && ex.execution.status != "paused") return
        advanceFromCurrent(ex, markAs = "completed")
    }

    suspend fun skipCurrentTask(executionId: Long) {
        val ex = dao.getExecutionWithTasks(executionId) ?: return
        if (ex.execution.status != "running" && ex.execution.status != "paused") return
        advanceFromCurrent(ex, markAs = "skipped")
    }

    private suspend fun advanceFromCurrent(ex: ExecutionWithTasks, markAs: String) {
        scheduler.cancelAutoAdvance(ex.execution.id)
        scheduler.cancelInitialDelayEnd(ex.execution.id)

        val ordered = ex.orderedTasks
        if (ordered.isEmpty()) return
        val now = System.currentTimeMillis()
        val currentIdx = ex.execution.currentTaskIndex.coerceIn(0, ordered.lastIndex)
        val current = ordered[currentIdx]
        val elapsedSec = if (current.startedAt != null) {
            ((now - current.startedAt) / 1000L).toInt().coerceAtLeast(0)
        } else 0

        dao.updateTaskExecution(
            current.copy(
                status = markAs,
                completedAt = now,
                actualElapsedSec = elapsedSec
            )
        )

        val nextIdx = currentIdx + 1
        if (nextIdx >= ordered.size) {
            // Routine completed!
            val updatedExec = ex.execution.copy(
                status = "completed",
                endedAt = now,
                pausedAt = null,
                initialDelayRemainingSec = 0
            )
            dao.updateExecution(updatedExec)
            val finalState = dao.getExecutionWithTasks(ex.execution.id)
            val routine = dao.getRoutineFull(ex.execution.routineId)?.routine
            if (finalState != null) {
                NotificationHelper.showRoutineCompletedNotification(context, finalState, routine)
            } else {
                NotificationHelper.cancelActiveRoutineNotification(context)
            }
            RootineWidgetProvider.refreshAll(context)
        } else {
            val next = ordered[nextIdx].copy(status = "active", startedAt = now)
            dao.updateTaskExecution(next)
            dao.updateExecution(
                ex.execution.copy(
                    status = "running",
                    pausedAt = null,
                    currentTaskIndex = nextIdx,
                    initialDelayRemainingSec = 0
                )
            )
            onTaskActivated(ex.execution.routineId, ex.execution.id, next, isAlert = true)
        }
    }

    suspend fun previousTask(executionId: Long) {
        val ex = dao.getExecutionWithTasks(executionId) ?: return
        val ordered = ex.orderedTasks
        val currentIdx = ex.execution.currentTaskIndex.coerceIn(0, ordered.lastIndex)
        if (currentIdx <= 0) return

        scheduler.cancelAutoAdvance(executionId)
        val now = System.currentTimeMillis()
        val current = ordered[currentIdx]
        val prev = ordered[currentIdx - 1]
        dao.updateTaskExecution(current.copy(status = "pending", startedAt = null, completedAt = null))
        val reactivated = prev.copy(status = "active", startedAt = now, completedAt = null)
        dao.updateTaskExecution(reactivated)
        dao.updateExecution(ex.execution.copy(currentTaskIndex = currentIdx - 1, status = "running", pausedAt = null))
        onTaskActivated(ex.execution.routineId, executionId, reactivated, isAlert = false)
    }

    suspend fun pauseExecution(executionId: Long) {
        val ex = dao.getExecutionWithTasks(executionId) ?: return
        if (ex.execution.status != "running") return
        scheduler.cancelAutoAdvance(executionId)
        scheduler.cancelInitialDelayEnd(executionId)
        val now = System.currentTimeMillis()
        dao.updateExecution(ex.execution.copy(status = "paused", pausedAt = now))
    }

    suspend fun resumeExecution(executionId: Long) {
        val ex = dao.getExecutionWithTasks(executionId) ?: return
        if (ex.execution.status != "paused") return
        val now = System.currentTimeMillis()
        val extraPaused = if (ex.execution.pausedAt != null) (now - ex.execution.pausedAt).coerceAtLeast(0L) else 0L
        dao.updateExecution(
            ex.execution.copy(
                status = "running",
                pausedAt = null,
                totalPausedMs = ex.execution.totalPausedMs + extraPaused
            )
        )
        val active = ex.orderedTasks.getOrNull(ex.execution.currentTaskIndex)
        if (active != null && ex.execution.initialDelayRemainingSec == 0) {
            val routine = dao.getRoutineFull(ex.execution.routineId)?.routine
            if (routine?.autoAdvanceOnEnd == true) {
                val spentSec = if (active.startedAt != null) ((now - active.startedAt - extraPaused) / 1000L).toInt() else 0
                val remaining = (active.plannedDurationMin * 60 - spentSec).coerceAtLeast(10)
                scheduler.scheduleAutoAdvance(executionId, active.taskId, remaining)
            }
        }
    }

    suspend fun stopExecution(executionId: Long, saveAsStopped: Boolean = true) {
        scheduler.cancelAutoAdvance(executionId)
        scheduler.cancelInitialDelayEnd(executionId)
        NotificationHelper.cancelActiveRoutineNotification(context)

        val ex = dao.getExecutionWithTasks(executionId) ?: return
        if (saveAsStopped) {
            dao.updateExecution(
                ex.execution.copy(
                    status = "stopped",
                    endedAt = System.currentTimeMillis(),
                    pausedAt = null
                )
            )
        } else {
            dao.deleteExecutionById(executionId)
        }
        RootineWidgetProvider.refreshAll(context)
    }

    suspend fun shiftUpcomingTasks(executionId: Long, shiftDeltaMin: Int) {
        if (shiftDeltaMin == 0) return
        val ex = dao.getExecutionWithTasks(executionId) ?: return
        val currentIdx = ex.execution.currentTaskIndex
        val updated = ex.orderedTasks.mapIndexed { idx, te ->
            if (idx > currentIdx && te.status == "pending") {
                val newStart = ScheduleCalculator.formatMinutesAsHhMm(
                    ScheduleCalculator.parseTimeToMinutes(te.plannedStartTime) + shiftDeltaMin
                )
                val newEnd = ScheduleCalculator.formatMinutesAsHhMm(
                    ScheduleCalculator.parseTimeToMinutes(te.plannedEndTime) + shiftDeltaMin
                )
                te.copy(
                    plannedStartTime = newStart,
                    plannedEndTime = newEnd,
                    shiftOffsetMin = te.shiftOffsetMin + shiftDeltaMin
                )
            } else te
        }
        dao.updateTaskExecutions(updated)
        dao.updateExecution(ex.execution.copy(globalShiftMin = ex.execution.globalShiftMin + shiftDeltaMin))
    }

    private suspend fun onTaskActivated(
        routineId: Long,
        executionId: Long,
        taskExec: TaskExecutionEntity,
        isAlert: Boolean
    ) {
        val routine = dao.getRoutineFull(routineId)?.routine
        val attachments = dao.getAttachmentsForTask(taskExec.taskId)

        // Auto-start prepared timers flagged with timerAutoStart
        attachments.filter { it.type == "timer" && it.timerAutoStart }.forEach { att ->
            val now = System.currentTimeMillis()
            val remaining = if (att.timerRemainingSec > 0) att.timerRemainingSec else att.timerDurationSec
            dao.updateAttachment(
                att.copy(
                    timerRunning = true,
                    timerRemainingSec = remaining,
                    timerLastStartedAt = now
                )
            )
            scheduler.scheduleTimerEnd(att.id, remaining)
        }

        val refreshedAttachments = dao.getAttachmentsForTask(taskExec.taskId)
        NotificationHelper.showActiveTaskNotification(
            context = context,
            routine = routine,
            executionId = executionId,
            routineName = routine?.name ?: "",
            currentTask = taskExec,
            attachments = refreshedAttachments,
            isAlertUpdate = isAlert
        )

        if (routine?.autoAdvanceOnEnd == true) {
            scheduler.scheduleAutoAdvance(executionId, taskExec.taskId, taskExec.plannedDurationMin * 60)
        }
    }

    // --- Attachment Chronometer & Timer state persistence ---
    suspend fun toggleChronometer(attachmentId: Long) {
        val att = dao.getAttachmentById(attachmentId) ?: return
        val now = System.currentTimeMillis()
        if (att.chronoRunning) {
            val delta = if (att.chronoLastStartedAt != null) (now - att.chronoLastStartedAt).coerceAtLeast(0L) else 0L
            dao.updateAttachment(
                att.copy(
                    chronoElapsedMs = att.chronoElapsedMs + delta,
                    chronoRunning = false,
                    chronoLastStartedAt = null
                )
            )
        } else {
            dao.updateAttachment(
                att.copy(
                    chronoRunning = true,
                    chronoLastStartedAt = now
                )
            )
        }
    }

    suspend fun resetChronometer(attachmentId: Long) {
        val att = dao.getAttachmentById(attachmentId) ?: return
        dao.updateAttachment(
            att.copy(
                chronoElapsedMs = 0L,
                chronoRunning = false,
                chronoLastStartedAt = null
            )
        )
    }

    suspend fun toggleTimer(attachmentId: Long) {
        val att = dao.getAttachmentById(attachmentId) ?: return
        val now = System.currentTimeMillis()
        if (att.timerRunning) {
            val spent = if (att.timerLastStartedAt != null) ((now - att.timerLastStartedAt) / 1000L).toInt() else 0
            val rem = (att.timerRemainingSec - spent).coerceAtLeast(0)
            scheduler.cancelTimerEnd(attachmentId)
            dao.updateAttachment(
                att.copy(
                    timerRemainingSec = rem,
                    timerRunning = false,
                    timerLastStartedAt = null
                )
            )
        } else {
            val rem = if (att.timerRemainingSec > 0) att.timerRemainingSec else att.timerDurationSec
            dao.updateAttachment(
                att.copy(
                    timerRemainingSec = rem,
                    timerRunning = true,
                    timerLastStartedAt = now
                )
            )
            scheduler.scheduleTimerEnd(attachmentId, rem)
        }
    }

    suspend fun startTimerFromNotification(attachmentId: Long) {
        val att = dao.getAttachmentById(attachmentId) ?: return
        if (att.timerRunning) return
        val now = System.currentTimeMillis()
        val rem = if (att.timerRemainingSec > 0) att.timerRemainingSec else att.timerDurationSec
        dao.updateAttachment(
            att.copy(
                timerRemainingSec = rem,
                timerRunning = true,
                timerLastStartedAt = now
            )
        )
        scheduler.scheduleTimerEnd(attachmentId, rem)
    }

    suspend fun resetTimer(attachmentId: Long) {
        val att = dao.getAttachmentById(attachmentId) ?: return
        scheduler.cancelTimerEnd(attachmentId)
        dao.updateAttachment(
            att.copy(
                timerRemainingSec = att.timerDurationSec,
                timerRunning = false,
                timerLastStartedAt = null
            )
        )
    }

    suspend fun handleTimerFinished(attachmentId: Long) {
        val att = dao.getAttachmentById(attachmentId) ?: return
        dao.updateAttachment(
            att.copy(
                timerRemainingSec = 0,
                timerRunning = false,
                timerLastStartedAt = null
            )
        )
        NotificationHelper.showTimerFinishedNotification(context, att)
    }
}
