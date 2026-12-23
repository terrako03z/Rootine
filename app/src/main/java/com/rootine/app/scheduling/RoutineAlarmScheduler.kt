package com.rootine.app.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rootine.app.RootineApp
import com.rootine.app.data.RoutineFull
import com.rootine.app.domain.ScheduleCalculator
import com.rootine.app.notifications.RoutineAlarmReceiver
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class RoutineAlarmScheduler(private val context: Context) {

    companion object {
        const val TYPE_ROUTINE_START = "routine_start"
        const val TYPE_DELAY_END = "delay_end"
        const val TYPE_AUTO_ADVANCE = "auto_advance"
        const val TYPE_TIMER_END = "timer_end"

        const val EXTRA_ALARM_TYPE = "extra_alarm_type"
        const val EXTRA_ROUTINE_ID = "extra_routine_id"
        const val EXTRA_EXECUTION_ID = "extra_execution_id"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_ATTACHMENT_ID = "extra_attachment_id"

        private const val REQ_ROUTINE_BASE = 100_000
        private const val REQ_DELAY_BASE = 200_000
        private const val REQ_ADVANCE_BASE = 300_000
        private const val REQ_TIMER_BASE = 400_000
    }

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleRoutine(rf: RoutineFull, globalRestDays: Set<Int>) {
        cancelRoutine(rf.routine.id)
        if (!rf.routine.isEnabled || rf.routine.isPaused) return

        val next = ScheduleCalculator.nextOccurrence(
            routine = rf.routine,
            schedule = rf.schedule,
            now = LocalDateTime.now(),
            globalRestDays = globalRestDays
        ) ?: return

        val triggerAtMillis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val delayMs = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)

        scheduleExactOrFallback(
            requestCode = REQ_ROUTINE_BASE + rf.routine.id.toInt(),
            triggerAtMillis = triggerAtMillis,
            delayMs = delayMs,
            uniqueWorkName = "routine_start_${rf.routine.id}",
            type = TYPE_ROUTINE_START,
            routineId = rf.routine.id
        )
    }

    fun cancelRoutine(routineId: Long) {
        cancelAlarm(REQ_ROUTINE_BASE + routineId.toInt(), TYPE_ROUTINE_START, routineId)
        WorkManager.getInstance(context).cancelUniqueWork("routine_start_$routineId")
    }

    fun scheduleInitialDelayEnd(executionId: Long, routineId: Long, delaySec: Int) {
        val triggerAtMillis = System.currentTimeMillis() + delaySec.coerceAtLeast(1) * 1000L
        scheduleExactOrFallback(
            requestCode = REQ_DELAY_BASE + executionId.toInt(),
            triggerAtMillis = triggerAtMillis,
            delayMs = delaySec.coerceAtLeast(1) * 1000L,
            uniqueWorkName = "delay_end_$executionId",
            type = TYPE_DELAY_END,
            routineId = routineId,
            executionId = executionId
        )
    }

    fun cancelInitialDelayEnd(executionId: Long) {
        cancelAlarm(REQ_DELAY_BASE + executionId.toInt(), TYPE_DELAY_END, executionId = executionId)
        WorkManager.getInstance(context).cancelUniqueWork("delay_end_$executionId")
    }

    fun scheduleAutoAdvance(executionId: Long, taskId: Long, durationSec: Int) {
        val safeSec = durationSec.coerceAtLeast(10)
        val triggerAtMillis = System.currentTimeMillis() + safeSec * 1000L
        scheduleExactOrFallback(
            requestCode = REQ_ADVANCE_BASE + executionId.toInt(),
            triggerAtMillis = triggerAtMillis,
            delayMs = safeSec * 1000L,
            uniqueWorkName = "auto_advance_$executionId",
            type = TYPE_AUTO_ADVANCE,
            executionId = executionId,
            taskId = taskId
        )
    }

    fun cancelAutoAdvance(executionId: Long) {
        cancelAlarm(REQ_ADVANCE_BASE + executionId.toInt(), TYPE_AUTO_ADVANCE, executionId = executionId)
        WorkManager.getInstance(context).cancelUniqueWork("auto_advance_$executionId")
    }

    fun scheduleTimerEnd(attachmentId: Long, remainingSec: Int) {
        cancelTimerEnd(attachmentId)
        val safeSec = remainingSec.coerceAtLeast(1)
        val triggerAtMillis = System.currentTimeMillis() + safeSec * 1000L
        scheduleExactOrFallback(
            requestCode = REQ_TIMER_BASE + attachmentId.toInt(),
            triggerAtMillis = triggerAtMillis,
            delayMs = safeSec * 1000L,
            uniqueWorkName = "timer_end_$attachmentId",
            type = TYPE_TIMER_END,
            attachmentId = attachmentId
        )
    }

    fun cancelTimerEnd(attachmentId: Long) {
        cancelAlarm(REQ_TIMER_BASE + attachmentId.toInt(), TYPE_TIMER_END, attachmentId = attachmentId)
        WorkManager.getInstance(context).cancelUniqueWork("timer_end_$attachmentId")
    }

    private fun scheduleExactOrFallback(
        requestCode: Int,
        triggerAtMillis: Long,
        delayMs: Long,
        uniqueWorkName: String,
        type: String,
        routineId: Long = 0L,
        executionId: Long = 0L,
        taskId: Long = 0L,
        attachmentId: Long = 0L
    ) {
        val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
            action = "com.rootine.app.ALARM_$type"
            putExtra(EXTRA_ALARM_TYPE, type)
            putExtra(EXTRA_ROUTINE_ID, routineId)
            putExtra(EXTRA_EXECUTION_ID, executionId)
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_ATTACHMENT_ID, attachmentId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val scheduledExact = if (canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                true
            } catch (_: SecurityException) {
                false
            }
        } else {
            false
        }

        if (!scheduledExact) {
            // Graceful WorkManager fallback when exact alarm permission is denied
            val input = Data.Builder()
                .putString(EXTRA_ALARM_TYPE, type)
                .putLong(EXTRA_ROUTINE_ID, routineId)
                .putLong(EXTRA_EXECUTION_ID, executionId)
                .putLong(EXTRA_TASK_ID, taskId)
                .putLong(EXTRA_ATTACHMENT_ID, attachmentId)
                .build()

            val request = OneTimeWorkRequestBuilder<RoutineFallbackWorker>()
                .setInitialDelay(Duration.ofMillis(delayMs).toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(input)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                uniqueWorkName,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    private fun cancelAlarm(
        requestCode: Int,
        type: String,
        routineId: Long = 0L,
        executionId: Long = 0L,
        taskId: Long = 0L,
        attachmentId: Long = 0L
    ) {
        val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
            action = "com.rootine.app.ALARM_$type"
            putExtra(EXTRA_ALARM_TYPE, type)
            putExtra(EXTRA_ROUTINE_ID, routineId)
            putExtra(EXTRA_EXECUTION_ID, executionId)
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_ATTACHMENT_ID, attachmentId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }
}

class RoutineFallbackWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? RootineApp ?: return Result.failure()
        val type = inputData.getString(RoutineAlarmScheduler.EXTRA_ALARM_TYPE) ?: return Result.success()
        val routineId = inputData.getLong(RoutineAlarmScheduler.EXTRA_ROUTINE_ID, 0L)
        val executionId = inputData.getLong(RoutineAlarmScheduler.EXTRA_EXECUTION_ID, 0L)
        val taskId = inputData.getLong(RoutineAlarmScheduler.EXTRA_TASK_ID, 0L)
        val attachmentId = inputData.getLong(RoutineAlarmScheduler.EXTRA_ATTACHMENT_ID, 0L)

        app.handleAlarmTrigger(type, routineId, executionId, taskId, attachmentId)
        return Result.success()
    }
}
