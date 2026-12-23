package com.rootine.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.rootine.app.RootineApp
import com.rootine.app.domain.ScheduleCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class RootineWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, RootineWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(context, manager, ids)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val app = context.applicationContext as? RootineApp ?: return
            val routines = app.repository.getAllRoutinesFull()
            val settings = app.repository.getSettings()
            val next = ScheduleCalculator.findNextRoutine(
                routines = routines,
                now = LocalDateTime.now(),
                globalRestDays = settings.globalRestDays
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                9001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_rootine)
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

                if (next == null) {
                    views.setTextViewText(R.id.widget_label, context.getString(R.string.app_name))
                    views.setTextViewText(R.id.widget_routine_name, context.getString(R.string.widget_empty_title))
                    views.setTextViewText(R.id.widget_routine_subtitle, context.getString(R.string.widget_empty_subtitle))
                    views.setTextViewText(R.id.widget_routine_time, "--:--")
                } else {
                    val dateFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH)
                    val dateStr = if (next.isToday) {
                        context.getString(R.string.widget_next_prefix)
                    } else {
                        next.triggerDateTime.toLocalDate().format(dateFmt)
                    }
                    val formattedTime = ScheduleCalculator.formatDisplayTime(
                        next.routineFull.routine.startTime,
                        settings.use24Hour
                    )
                    views.setTextViewText(R.id.widget_label, dateStr)
                    views.setTextViewText(R.id.widget_routine_name, next.routineFull.routine.name)
                    views.setTextViewText(
                        R.id.widget_routine_subtitle,
                        "${next.routineFull.orderedTasks.size} tâches · ${next.routineFull.routine.plannedDurationMin} min"
                    )
                    views.setTextViewText(R.id.widget_routine_time, formattedTime)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
