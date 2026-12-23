package com.rootine.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rootine.app.RootineApp
import com.rootine.app.scheduling.RoutineAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RoutineAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? RootineApp ?: return
        val type = intent.getStringExtra(RoutineAlarmScheduler.EXTRA_ALARM_TYPE) ?: return
        val routineId = intent.getLongExtra(RoutineAlarmScheduler.EXTRA_ROUTINE_ID, 0L)
        val executionId = intent.getLongExtra(RoutineAlarmScheduler.EXTRA_EXECUTION_ID, 0L)
        val taskId = intent.getLongExtra(RoutineAlarmScheduler.EXTRA_TASK_ID, 0L)
        val attachmentId = intent.getLongExtra(RoutineAlarmScheduler.EXTRA_ATTACHMENT_ID, 0L)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.handleAlarmTrigger(type, routineId, executionId, taskId, attachmentId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
