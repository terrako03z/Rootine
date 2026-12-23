package com.rootine.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.rootine.app.data.ExecutionWithTasks
import com.rootine.app.data.RoutineEntity
import com.rootine.app.data.TaskAttachmentEntity
import com.rootine.app.data.TaskExecutionEntity
import com.rootine.app.domain.ScheduleCalculator

object NotificationHelper {
    const val CHANNEL_ROUTINES = "rootine_routines"
    const val CHANNEL_TIMERS = "rootine_timers"
    const val CHANNEL_ACTIVE = "rootine_active"

    const val NOTIF_ID_ACTIVE_ROUTINE = 1001
    const val NOTIF_ID_SUMMARY_BASE = 3000
    const val NOTIF_ID_TIMER_BASE = 4000

    const val EXTRA_NAV_TARGET = "extra_nav_target"
    const val EXTRA_ROUTINE_ID = "extra_routine_id"
    const val EXTRA_EXECUTION_ID = "extra_execution_id"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_ATTACHMENT_ID = "extra_attachment_id"
    const val EXTRA_MODULE_TYPE = "extra_module_type"

    const val ACTION_FINISH_TASK = "com.rootine.app.ACTION_FINISH_TASK"
    const val ACTION_START_TIMER = "com.rootine.app.ACTION_START_TIMER"
    const val ACTION_NEW_ROUTINE = "com.rootine.app.ACTION_NEW_ROUTINE"
    const val ACTION_OPEN_ACTIVE = "com.rootine.app.ACTION_OPEN_ACTIVE"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val routinesChannel = NotificationChannel(
            CHANNEL_ROUTINES,
            context.getString(R.string.channel_routines_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_routines_desc)
            enableVibration(true)
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        val timersChannel = NotificationChannel(
            CHANNEL_TIMERS,
            context.getString(R.string.channel_timers_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_timers_desc)
            enableVibration(true)
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        val activeChannel = NotificationChannel(
            CHANNEL_ACTIVE,
            context.getString(R.string.channel_active_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_active_desc)
            setShowBadge(false)
        }

        manager.createNotificationChannel(routinesChannel)
        manager.createNotificationChannel(timersChannel)
        manager.createNotificationChannel(activeChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showRoutineStartDelayNotification(
        context: Context,
        routine: RoutineEntity,
        executionId: Long,
        delayMinutes: Int
    ) {
        if (!hasNotificationPermission(context) || !routine.notificationsEnabled) return
        val contentIntent = buildOpenActivityIntent(
            context = context,
            requestCode = 100 + executionId.toInt(),
            target = "active",
            executionId = executionId,
            routineId = routine.id
        )
        val body = context.getString(R.string.notif_initial_delay, delayMinutes)
        val builder = NotificationCompat.Builder(context, CHANNEL_ROUTINES)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(routine.name)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setOngoing(routine.persistentNotification)
            .setOnlyAlertOnce(false)
            .setAutoCancel(!routine.persistentNotification)
            .setContentIntent(contentIntent)

        applySoundAndVibration(builder, routine.soundName, routine.vibrationEnabled)
        notifySafe(context, NOTIF_ID_ACTIVE_ROUTINE, builder)
    }

    fun showActiveTaskNotification(
        context: Context,
        routine: RoutineEntity?,
        executionId: Long,
        routineName: String,
        currentTask: TaskExecutionEntity,
        attachments: List<TaskAttachmentEntity>,
        isAlertUpdate: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        if (routine != null && !routine.notificationsEnabled) return

        val persistent = routine?.persistentNotification ?: true
        val channelId = if (isAlertUpdate && (routine?.notifyEachTask != false)) {
            CHANNEL_ROUTINES
        } else {
            CHANNEL_ACTIVE
        }

        val openActiveIntent = buildOpenActivityIntent(
            context = context,
            requestCode = 200 + currentTask.id.toInt(),
            target = "active",
            executionId = executionId,
            routineId = routine?.id ?: 0L,
            taskId = currentTask.taskId
        )

        val body = context.getString(R.string.notif_time_for, currentTask.taskName)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(routineName)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$body (${currentTask.plannedDurationMin} min)"))
            .setPriority(if (isAlertUpdate) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            .setOngoing(persistent)
            .setOnlyAlertOnce(!isAlertUpdate)
            .setAutoCancel(false)
            .setContentIntent(openActiveIntent)

        // Mandatory Finish action -> BroadcastReceiver works even when app is closed
        val finishBroadcast = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_FINISH_TASK
            putExtra(EXTRA_EXECUTION_ID, executionId)
            putExtra(EXTRA_TASK_ID, currentTask.taskId)
        }
        val finishPi = PendingIntent.getBroadcast(
            context,
            (10_000 + executionId * 100 + currentTask.orderIndex).toInt(),
            finishBroadcast,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(
            android.R.drawable.ic_menu_send,
            context.getString(R.string.notif_action_finish),
            finishPi
        )

        // Dynamic actions strictly for modules ACTUALLY attached to this task (up to 2 extra slots)
        var addedExtra = 0
        val memo = attachments.firstOrNull { it.type == "memo" }
        val chrono = attachments.firstOrNull { it.type == "chronometer" }
        val timer = attachments.firstOrNull { it.type == "timer" }
        val media = attachments.firstOrNull { it.type == "media" }

        if (memo != null && addedExtra < 2) {
            val pi = buildOpenActivityIntent(
                context = context,
                requestCode = (20_000 + memo.id).toInt(),
                target = "module",
                executionId = executionId,
                taskId = currentTask.taskId,
                attachmentId = memo.id,
                moduleType = "memo"
            )
            builder.addAction(android.R.drawable.ic_menu_edit, context.getString(R.string.notif_action_memo), pi)
            addedExtra++
        }
        if (timer != null && addedExtra < 2) {
            val timerBroadcast = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_START_TIMER
                putExtra(EXTRA_ATTACHMENT_ID, timer.id)
                putExtra(EXTRA_EXECUTION_ID, executionId)
                putExtra(EXTRA_TASK_ID, currentTask.taskId)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                (30_000 + timer.id).toInt(),
                timerBroadcast,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_play, context.getString(R.string.notif_action_timer), pi)
            addedExtra++
        }
        if (chrono != null && addedExtra < 2) {
            val pi = buildOpenActivityIntent(
                context = context,
                requestCode = (40_000 + chrono.id).toInt(),
                target = "module",
                executionId = executionId,
                taskId = currentTask.taskId,
                attachmentId = chrono.id,
                moduleType = "chronometer"
            )
            builder.addAction(android.R.drawable.ic_menu_recent_history, context.getString(R.string.notif_action_chrono), pi)
            addedExtra++
        }
        if (media != null && addedExtra < 2) {
            val pi = buildOpenActivityIntent(
                context = context,
                requestCode = (50_000 + media.id).toInt(),
                target = "module",
                executionId = executionId,
                taskId = currentTask.taskId,
                attachmentId = media.id,
                moduleType = "media"
            )
            builder.addAction(android.R.drawable.ic_menu_gallery, context.getString(R.string.notif_action_media), pi)
        }

        if (isAlertUpdate) {
            applySoundAndVibration(builder, routine?.soundName ?: "default", routine?.vibrationEnabled ?: true)
        }
        notifySafe(context, NOTIF_ID_ACTIVE_ROUTINE, builder)
    }

    fun showRoutineCompletedNotification(
        context: Context,
        execution: ExecutionWithTasks,
        routine: RoutineEntity?
    ) {
        cancelActiveRoutineNotification(context)
        if (!hasNotificationPermission(context)) return
        if (routine != null && (!routine.notificationsEnabled || !routine.notifyFinish)) return

        val doneCount = execution.orderedTasks.count { it.status == "completed" }
        val totalCount = execution.orderedTasks.size
        val actualMin = ScheduleCalculator.actualDurationMinutes(execution)
        val plannedMin = execution.execution.plannedDurationMin

        val body = context.getString(R.string.notif_routine_done, doneCount, totalCount, actualMin, plannedMin)
        val contentIntent = buildOpenActivityIntent(
            context = context,
            requestCode = 60_000 + execution.execution.id.toInt(),
            target = "history",
            executionId = execution.execution.id
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ROUTINES)
            .setSmallIcon(android.R.drawable.checkbox_on_background)
            .setContentTitle(execution.execution.routineName)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        applySoundAndVibration(builder, routine?.soundName ?: "default", routine?.vibrationEnabled ?: true)
        notifySafe(context, NOTIF_ID_SUMMARY_BASE + execution.execution.id.toInt(), builder)
    }

    fun showTimerFinishedNotification(
        context: Context,
        attachment: TaskAttachmentEntity
    ) {
        if (!hasNotificationPermission(context) || !attachment.timerNotifyOnEnd) return
        val contentIntent = buildOpenActivityIntent(
            context = context,
            requestCode = (70_000 + attachment.id).toInt(),
            target = "module",
            taskId = attachment.taskId,
            attachmentId = attachment.id,
            moduleType = "timer"
        )
        val body = context.getString(R.string.notif_timer_finished, attachment.label)
        val builder = NotificationCompat.Builder(context, CHANNEL_TIMERS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            .setVibrate(longArrayOf(0, 350, 180, 350))

        notifySafe(context, NOTIF_ID_TIMER_BASE + attachment.id.toInt(), builder)
    }

    fun cancelActiveRoutineNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_ACTIVE_ROUTINE)
    }

    private fun applySoundAndVibration(
        builder: NotificationCompat.Builder,
        soundName: String,
        vibrationEnabled: Boolean
    ) {
        val soundUri: Uri? = when (soundName) {
            "silent" -> null
            "chime" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        builder.setSound(soundUri)
        if (vibrationEnabled) {
            builder.setVibrate(longArrayOf(0, 220, 120, 220))
        } else {
            builder.setVibrate(null)
        }
    }

    private fun buildOpenActivityIntent(
        context: Context,
        requestCode: Int,
        target: String,
        executionId: Long = 0L,
        routineId: Long = 0L,
        taskId: Long = 0L,
        attachmentId: Long = 0L,
        moduleType: String? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_TARGET, target)
            putExtra(EXTRA_EXECUTION_ID, executionId)
            putExtra(EXTRA_ROUTINE_ID, routineId)
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_ATTACHMENT_ID, attachmentId)
            if (moduleType != null) putExtra(EXTRA_MODULE_TYPE, moduleType)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notifySafe(context: Context, id: Int, builder: NotificationCompat.Builder) {
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }
}
