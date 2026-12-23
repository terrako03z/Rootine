package com.rootine.app.scheduling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rootine.app.RootineApp
import com.rootine.app.widget.RootineWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val relevant = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        if (!relevant) return

        val app = context.applicationContext as? RootineApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.rescheduleAllRoutines()
                RootineWidgetProvider.refreshAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
