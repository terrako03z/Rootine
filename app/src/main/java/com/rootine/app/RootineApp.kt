package com.rootine.app

import android.app.Application
import com.rootine.app.data.RootineDatabase
import com.rootine.app.data.RootineRepository
import com.rootine.app.data.SettingsStore
import com.rootine.app.domain.RoutineExecutionController
import com.rootine.app.notifications.NotificationHelper
import com.rootine.app.scheduling.RoutineAlarmScheduler
import com.rootine.app.widget.RootineWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RootineApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: RootineDatabase
        private set
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var repository: RootineRepository
        private set
    lateinit var alarmScheduler: RoutineAlarmScheduler
        private set
    lateinit var executionController: RoutineExecutionController
        private set

    override fun onCreate() {
        super.onCreate()
        database = RootineDatabase.getInstance(this)
        settingsStore = SettingsStore(this)
        repository = RootineRepository(database, settingsStore)
        alarmScheduler = RoutineAlarmScheduler(this)
        executionController = RoutineExecutionController(this, database.rootineDao(), alarmScheduler)
        NotificationHelper.createChannels(this)
    }

    suspend fun rescheduleAllRoutines() {
        val settings = repository.getSettings()
        val routines = repository.getAllRoutinesFull()
        routines.forEach { rf ->
            alarmScheduler.scheduleRoutine(rf, settings.globalRestDays)
        }
        RootineWidgetProvider.refreshAll(this)
    }

    suspend fun rescheduleRoutine(routineId: Long) {
        val settings = repository.getSettings()
        val rf = repository.getRoutineFull(routineId)
        if (rf != null) {
            alarmScheduler.scheduleRoutine(rf, settings.globalRestDays)
        } else {
            alarmScheduler.cancelRoutine(routineId)
        }
        RootineWidgetProvider.refreshAll(this)
    }

    suspend fun handleAlarmTrigger(
        type: String,
        routineId: Long,
        executionId: Long,
        taskId: Long,
        attachmentId: Long
    ) {
        when (type) {
            RoutineAlarmScheduler.TYPE_ROUTINE_START -> {
                if (routineId > 0L) {
                    executionController.startRoutine(routineId)
                    // Schedule next occurrence
                    rescheduleRoutine(routineId)
                }
            }
            RoutineAlarmScheduler.TYPE_DELAY_END -> {
                if (executionId > 0L) {
                    executionController.completeInitialDelay(executionId)
                }
            }
            RoutineAlarmScheduler.TYPE_AUTO_ADVANCE -> {
                if (executionId > 0L) {
                    val active = repository.getActiveExecution()
                    val current = active?.orderedTasks?.getOrNull(active.execution.currentTaskIndex)
                    if (active != null && active.execution.id == executionId && current?.taskId == taskId) {
                        executionController.finishCurrentTask(executionId)
                    }
                }
            }
            RoutineAlarmScheduler.TYPE_TIMER_END -> {
                if (attachmentId > 0L) {
                    executionController.handleTimerFinished(attachmentId)
                }
            }
        }
    }

    fun triggerRescheduleAsync() {
        applicationScope.launch { rescheduleAllRoutines() }
    }
}
