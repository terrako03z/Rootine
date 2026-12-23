package com.rootine.app.domain

import com.rootine.app.data.ExecutionWithTasks
import com.rootine.app.data.RoutineEntity
import com.rootine.app.data.RoutineFull
import com.rootine.app.data.RoutineScheduleEntity
import com.rootine.app.data.TaskWithAttachments
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class ScheduledTaskSlot(
    val taskWithAttachments: TaskWithAttachments,
    val startMinOfDay: Int,
    val endMinOfDay: Int,
    val startTimeStr: String,
    val endTimeStr: String,
    val marginBeforeMin: Int,   // > 0 means free margin before this task
    val overlapBeforeMin: Int,  // > 0 means overlap conflict with previous task
    val bufferAfterMin: Int,
    val exceedsRoutineEnd: Boolean
)

data class RoutineTimelineAnalysis(
    val slots: List<ScheduledTaskSlot>,
    val routineStartMin: Int,
    val routineEndMin: Int,
    val effectiveEndMin: Int,
    val windowDurationMin: Int,
    val totalTaskAndBufferMin: Int,
    val overflowMin: Int,       // > 0 means routine overflows past endTime
    val freeMarginEndMin: Int,  // > 0 means extra margin left before endTime
    val hasConflicts: Boolean
)

data class UpcomingRoutineInfo(
    val routineFull: RoutineFull,
    val triggerDateTime: LocalDateTime,
    val isToday: Boolean,
    val minutesUntil: Long
)

data class HistoryStats(
    val totalCompletedRoutines: Int,
    val totalStoppedRoutines: Int,
    val totalCompletedTasks: Int,
    val totalPlannedTasks: Int,
    val completionRatePercent: Int,
    val totalPlannedMin: Int,
    val totalActualMin: Int,
    val recentComparisons: List<RoutineComparisonPoint>,
    val groupedByDate: Map<String, List<ExecutionWithTasks>>
)

data class RoutineComparisonPoint(
    val label: String,
    val dateKey: String,
    val plannedMin: Int,
    val actualMin: Int
)

object ScheduleCalculator {
    private val hhMmFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun parseTimeToMinutes(hhMm: String?, fallback: Int = 7 * 60): Int {
        if (hhMm.isNullOrBlank()) return fallback
        val parts = hhMm.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return fallback
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: return fallback
        return h * 60 + m
    }

    fun formatMinutesAsHhMm(totalMinutes: Int): String {
        val wrapped = ((totalMinutes % 1440) + 1440) % 1440
        val h = wrapped / 60
        val m = wrapped % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatDisplayTime(hhMm: String, use24Hour: Boolean): String {
        val mins = parseTimeToMinutes(hhMm, 0)
        val h = (mins / 60) % 24
        val m = mins % 60
        if (use24Hour) {
            return String.format(Locale.US, "%02d:%02d", h, m)
        }
        val amPm = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun formatSecondsClock(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatMillisChrono(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val totalSeconds = safe / 1000
        val tenths = (safe % 1000) / 100
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d.%d", hours, minutes, seconds, tenths)
        } else {
            String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
        }
    }

    fun analyzeTimeline(
        routine: RoutineEntity,
        tasks: List<TaskWithAttachments>
    ): RoutineTimelineAnalysis {
        val ordered = tasks.sortedBy { it.task.orderIndex }
        val routineStart = parseTimeToMinutes(routine.startTime, 7 * 60)
        var routineEnd = parseTimeToMinutes(routine.endTime, routineStart + routine.plannedDurationMin.coerceAtLeast(15))
        if (routineEnd <= routineStart) {
            routineEnd += 1440 // Handle overnight routine cleanly
        }
        val windowDuration = (routineEnd - routineStart).coerceAtLeast(1)

        val slots = mutableListOf<ScheduledTaskSlot>()
        var cursor = routineStart + routine.initialDelayMin.coerceAtLeast(0)
        var previousEnd = cursor
        var totalDurationWithBuffers = routine.initialDelayMin.coerceAtLeast(0)

        ordered.forEachIndexed { idx, twa ->
            val t = twa.task
            val duration = t.durationMin.coerceAtLeast(1)
            val buffer = t.bufferAfterMin.coerceAtLeast(0)

            val taskStart = if (routine.schedulingMode == "clock" && !t.manualStartTime.isNullOrBlank()) {
                var parsed = parseTimeToMinutes(t.manualStartTime, cursor)
                if (parsed < routineStart && (routineStart - parsed) > 360) parsed += 1440
                parsed
            } else {
                cursor
            }
            val taskEnd = taskStart + duration

            val gap = if (idx == 0) {
                taskStart - (routineStart + routine.initialDelayMin.coerceAtLeast(0))
            } else {
                taskStart - previousEnd
            }

            val marginBefore = if (gap > 0) gap else 0
            val overlapBefore = if (gap < 0) -gap else 0

            slots.add(
                ScheduledTaskSlot(
                    taskWithAttachments = twa,
                    startMinOfDay = taskStart,
                    endMinOfDay = taskEnd,
                    startTimeStr = formatMinutesAsHhMm(taskStart),
                    endTimeStr = formatMinutesAsHhMm(taskEnd),
                    marginBeforeMin = marginBefore,
                    overlapBeforeMin = overlapBefore,
                    bufferAfterMin = buffer,
                    exceedsRoutineEnd = taskEnd > routineEnd
                )
            )

            cursor = taskEnd + buffer
            previousEnd = taskEnd
            totalDurationWithBuffers += duration + buffer
        }

        val lastTaskEnd = slots.maxOfOrNull { it.endMinOfDay } ?: (routineStart + routine.initialDelayMin)
        val overflow = (lastTaskEnd - routineEnd).coerceAtLeast(0)
        val freeMarginEnd = (routineEnd - lastTaskEnd).coerceAtLeast(0)
        val hasConflicts = overflow > 0 || slots.any { it.overlapBeforeMin > 0 }

        return RoutineTimelineAnalysis(
            slots = slots,
            routineStartMin = routineStart,
            routineEndMin = routineEnd,
            effectiveEndMin = lastTaskEnd,
            windowDurationMin = windowDuration,
            totalTaskAndBufferMin = totalDurationWithBuffers,
            overflowMin = overflow,
            freeMarginEndMin = freeMarginEnd,
            hasConflicts = hasConflicts
        )
    }

    fun isScheduledOnDate(
        routine: RoutineEntity,
        schedule: RoutineScheduleEntity?,
        date: LocalDate,
        globalRestDays: Set<Int>
    ): Boolean {
        if (!routine.isEnabled || routine.isPaused) return false
        val isoDay = date.dayOfWeek.value // 1=Mon .. 7=Sun
        if (isoDay in globalRestDays) return false
        if (schedule == null) return true

        val startDate = runCatching { LocalDate.parse(schedule.startDateIso) }.getOrNull() ?: date
        if (date.isBefore(startDate)) return false

        val endDate = schedule.endDateIso?.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        if (endDate != null && date.isAfter(endDate)) return false

        val exceptions = schedule.exceptionsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        if (date.toString() in exceptions) return false

        val allowedWeekdays = schedule.weekdaysCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

        return when (schedule.type) {
            "daily" -> true
            "weekdays" -> isoDay in 1..5
            "interval_days" -> {
                val interval = schedule.intervalDays.coerceAtLeast(1).toLong()
                val diff = ChronoUnit.DAYS.between(startDate, date)
                diff >= 0 && (diff % interval == 0L)
            }
            "weekly" -> isoDay == startDate.dayOfWeek.value
            "custom" -> allowedWeekdays.isEmpty() || isoDay in allowedWeekdays
            else -> true
        }
    }

    fun nextOccurrence(
        routine: RoutineEntity,
        schedule: RoutineScheduleEntity?,
        now: LocalDateTime,
        globalRestDays: Set<Int>
    ): LocalDateTime? {
        if (!routine.isEnabled || routine.isPaused) return null
        val startMins = parseTimeToMinutes(routine.startTime, 7 * 60)
        val startTime = LocalTime.of((startMins / 60) % 24, startMins % 60)

        for (dayOffset in 0..366) {
            val candidateDate = now.toLocalDate().plusDays(dayOffset.toLong())
            if (isScheduledOnDate(routine, schedule, candidateDate, globalRestDays)) {
                val candidateDateTime = LocalDateTime.of(candidateDate, startTime)
                if (candidateDateTime.isAfter(now)) {
                    return candidateDateTime
                }
            }
        }
        return null
    }

    fun findNextRoutine(
        routines: List<RoutineFull>,
        now: LocalDateTime,
        globalRestDays: Set<Int>
    ): UpcomingRoutineInfo? {
        return routines.mapNotNull { rf ->
            val next = nextOccurrence(rf.routine, rf.schedule, now, globalRestDays) ?: return@mapNotNull null
            val minutesUntil = ChronoUnit.MINUTES.between(now, next).coerceAtLeast(0L)
            UpcomingRoutineInfo(
                routineFull = rf,
                triggerDateTime = next,
                isToday = next.toLocalDate() == now.toLocalDate(),
                minutesUntil = minutesUntil
            )
        }.minByOrNull { it.triggerDateTime }
    }

    fun computeHistoryStats(executions: List<ExecutionWithTasks>): HistoryStats {
        val completed = executions.filter { it.execution.status == "completed" }
        val stopped = executions.filter { it.execution.status == "stopped" }
        val allTasks = executions.flatMap { it.orderedTasks }
        val completedTasks = allTasks.count { it.status == "completed" }
        val plannedTasks = allTasks.size
        val rate = if (plannedTasks > 0) ((completedTasks * 100f) / plannedTasks).toInt().coerceIn(0, 100) else 0

        val totalPlannedMin = executions.sumOf { it.execution.plannedDurationMin }
        val totalActualMin = executions.sumOf { ex ->
            actualDurationMinutes(ex)
        }

        val recent = executions.take(7).reversed().map { ex ->
            RoutineComparisonPoint(
                label = ex.execution.routineName.take(8),
                dateKey = ex.execution.dateKey,
                plannedMin = ex.execution.plannedDurationMin.coerceAtLeast(1),
                actualMin = actualDurationMinutes(ex).coerceAtLeast(0)
            )
        }

        return HistoryStats(
            totalCompletedRoutines = completed.size,
            totalStoppedRoutines = stopped.size,
            totalCompletedTasks = completedTasks,
            totalPlannedTasks = plannedTasks,
            completionRatePercent = rate,
            totalPlannedMin = totalPlannedMin,
            totalActualMin = totalActualMin,
            recentComparisons = recent,
            groupedByDate = executions.groupBy { it.execution.dateKey }
        )
    }

    fun actualDurationMinutes(ex: ExecutionWithTasks): Int {
        val e = ex.execution
        val end = e.endedAt ?: System.currentTimeMillis()
        val elapsedMs = (end - e.startedAt - e.totalPausedMs).coerceAtLeast(0L)
        return (elapsedMs / 60_000L).toInt()
    }

    fun formatLocalTime(time: LocalTime, use24Hour: Boolean): String {
        return formatDisplayTime(time.format(hhMmFormatter), use24Hour)
    }
}
