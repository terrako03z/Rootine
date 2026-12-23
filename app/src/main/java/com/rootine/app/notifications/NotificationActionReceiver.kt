package com.rootine.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rootine.app.RootineApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? RootineApp ?: return
        val action = intent.action ?: return
        val executionId = intent.getLongExtra(NotificationHelper.EXTRA_EXECUTION_ID, 0L)
        val attachmentId = intent.getLongExtra(NotificationHelper.EXTRA_ATTACHMENT_ID, 0L)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    NotificationHelper.ACTION_FINISH_TASK -> {
                        if (executionId > 0L) {
                            app.executionController.finishCurrentTask(executionId)
                        }
                    }
                    NotificationHelper.ACTION_START_TIMER -> {
                        if (attachmentId > 0L) {
                            app.executionController.startTimerFromNotification(attachmentId)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
