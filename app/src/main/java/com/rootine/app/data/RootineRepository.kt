package com.rootine.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import java.time.LocalDate

data class TaskDraft(
    val localKey: Long,
    val existingId: Long = 0,
    val name: String = "",
    val description: String = "",
    val durationMin: Int = 10,
    val manualStartTime: String? = null,
    val bufferAfterMin: Int = 0,
    val iconKey: String = "check_circle",
    val colorHex: String? = null,
    val isFreeTime: Boolean = false,
    val attachments: List<AttachmentDraft> = emptyList()
)

data class AttachmentDraft(
    val localKey: Long,
    val existingId: Long = 0,
    val type: String, // "memo" | "chronometer" | "timer" | "media"
    val label: String,
    val memoContent: String = "",
    val timerDurationSec: Int = 300,
    val timerAutoStart: Boolean = false,
    val timerNotifyOnEnd: Boolean = true,
    val mediaUri: String? = null,
    val mediaFileName: String? = null,
    val mediaMimeType: String? = null
)

class RootineRepository(
    private val database: RootineDatabase,
    private val settingsStore: SettingsStore
) {
    private val dao = database.rootineDao()
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val allRoutinesFull: Flow<List<RoutineFull>> = dao.observeAllRoutinesFull()
    val activeExecution: Flow<ExecutionWithTasks?> = dao.observeActiveExecution()
    val historyExecutions: Flow<List<ExecutionWithTasks>> = dao.observeHistoryExecutions()
    val settings: Flow<AppSettings> = settingsStore.settings

    fun observeRoutineFull(id: Long): Flow<RoutineFull?> = dao.observeRoutineFull(id)
    fun observeAttachment(id: Long): Flow<TaskAttachmentEntity?> = dao.observeAttachment(id)
    fun observeTaskWithAttachments(id: Long): Flow<TaskWithAttachments?> = dao.observeTaskWithAttachments(id)

    suspend fun getAllRoutinesFull(): List<RoutineFull> = dao.getAllRoutinesFull()
    suspend fun getRoutineFull(id: Long): RoutineFull? = dao.getRoutineFull(id)
    suspend fun getActiveExecution(): ExecutionWithTasks? = dao.getActiveExecution()
    suspend fun getSettings(): AppSettings = settingsStore.getCurrent()

    suspend fun saveRoutineFull(
        routine: RoutineEntity,
        schedule: RoutineScheduleEntity,
        tasks: List<TaskDraft>
    ): Long {
        return database.withTransaction {
            val now = System.currentTimeMillis()
            val savedId = if (routine.id == 0L) {
                val order = dao.getNextSortOrder()
                dao.insertRoutine(routine.copy(sortOrder = order, createdAt = now, updatedAt = now))
            } else {
                dao.updateRoutine(routine.copy(updatedAt = now))
                routine.id
            }

            dao.upsertSchedule(schedule.copy(routineId = savedId))

            // Rebuild tasks & preserve existing attachment timer/chrono states when IDs match
            val oldTasks = dao.getRoutineFull(savedId)?.orderedTasks.orEmpty()
            val oldAttachmentsById = oldTasks.flatMap { it.attachments }.associateBy { it.id }

            dao.deleteTasksForRoutine(savedId)
            tasks.forEachIndexed { index, draft ->
                val taskId = dao.insertTask(
                    TaskEntity(
                        routineId = savedId,
                        orderIndex = index,
                        name = draft.name.trim(),
                        description = draft.description.trim().ifEmpty { null },
                        durationMin = draft.durationMin.coerceAtLeast(1),
                        manualStartTime = draft.manualStartTime?.takeIf { it.isNotBlank() },
                        bufferAfterMin = draft.bufferAfterMin.coerceAtLeast(0),
                        iconKey = draft.iconKey,
                        colorHex = draft.colorHex,
                        isFreeTime = draft.isFreeTime
                    )
                )
                draft.attachments.forEach { att ->
                    val prev = oldAttachmentsById[att.existingId]
                    val durationChanged = prev == null || prev.timerDurationSec != att.timerDurationSec
                    dao.insertAttachment(
                        TaskAttachmentEntity(
                            taskId = taskId,
                            type = att.type,
                            label = att.label.trim().ifEmpty { defaultLabelFor(att.type) },
                            memoContent = if (att.type == "memo") att.memoContent else null,
                            chronoElapsedMs = prev?.chronoElapsedMs ?: 0L,
                            chronoRunning = prev?.chronoRunning ?: false,
                            chronoLastStartedAt = prev?.chronoLastStartedAt,
                            timerDurationSec = att.timerDurationSec.coerceAtLeast(5),
                            timerRemainingSec = if (durationChanged) att.timerDurationSec.coerceAtLeast(5) else (prev?.timerRemainingSec ?: att.timerDurationSec),
                            timerAutoStart = att.timerAutoStart,
                            timerNotifyOnEnd = att.timerNotifyOnEnd,
                            timerRunning = if (durationChanged) false else (prev?.timerRunning ?: false),
                            timerLastStartedAt = if (durationChanged) null else prev?.timerLastStartedAt,
                            mediaUri = att.mediaUri,
                            mediaFileName = att.mediaFileName,
                            mediaMimeType = att.mediaMimeType
                        )
                    )
                }
            }
            savedId
        }
    }

    suspend fun duplicateRoutine(routineId: Long): Long? {
        val original = dao.getRoutineFull(routineId) ?: return null
        return database.withTransaction {
            val now = System.currentTimeMillis()
            val newId = dao.insertRoutine(
                original.routine.copy(
                    id = 0,
                    name = "${original.routine.name} (copie)",
                    sortOrder = dao.getNextSortOrder(),
                    createdAt = now,
                    updatedAt = now
                )
            )
            val sched = original.schedule ?: RoutineScheduleEntity(
                routineId = newId,
                startDateIso = LocalDate.now().toString()
            )
            dao.upsertSchedule(sched.copy(routineId = newId))
            original.orderedTasks.forEachIndexed { idx, twa ->
                val newTaskId = dao.insertTask(
                    twa.task.copy(id = 0, routineId = newId, orderIndex = idx)
                )
                twa.attachments.forEach { att ->
                    dao.insertAttachment(
                        att.copy(
                            id = 0,
                            taskId = newTaskId,
                            chronoElapsedMs = 0L,
                            chronoRunning = false,
                            chronoLastStartedAt = null,
                            timerRemainingSec = att.timerDurationSec,
                            timerRunning = false,
                            timerLastStartedAt = null
                        )
                    )
                }
            }
            newId
        }
    }

    suspend fun deleteRoutine(routineId: Long) = dao.deleteRoutineById(routineId)
    suspend fun setRoutineEnabled(routineId: Long, enabled: Boolean) = dao.setRoutineEnabled(routineId, enabled)
    suspend fun setRoutinePaused(routineId: Long, paused: Boolean) = dao.setRoutinePaused(routineId, paused)

    suspend fun swapRoutineOrder(firstId: Long, secondId: Long) {
        val all = dao.getAllRoutinesFull()
        val idx1 = all.indexOfFirst { it.routine.id == firstId }
        val idx2 = all.indexOfFirst { it.routine.id == secondId }
        if (idx1 == -1 || idx2 == -1) return
        val mutable = all.toMutableList()
        val tmp = mutable[idx1]
        mutable[idx1] = mutable[idx2]
        mutable[idx2] = tmp
        database.withTransaction {
            mutable.forEachIndexed { index, r ->
                dao.updateRoutineSortOrder(r.routine.id, index)
            }
        }
    }

    suspend fun updateAttachment(attachment: TaskAttachmentEntity) = dao.updateAttachment(attachment)
    suspend fun getAttachmentById(id: Long): TaskAttachmentEntity? = dao.getAttachmentById(id)
    suspend fun getAttachmentsForTask(taskId: Long): List<TaskAttachmentEntity> = dao.getAttachmentsForTask(taskId)
    suspend fun addAttachment(attachment: TaskAttachmentEntity): Long = dao.insertAttachment(attachment)
    suspend fun deleteAttachment(id: Long) = dao.deleteAttachmentById(id)

    suspend fun clearHistory() = dao.clearHistory()
    suspend fun deleteExecution(id: Long) = dao.deleteExecutionById(id)

    // --- Settings proxies ---
    suspend fun updateThemeMode(mode: String) = settingsStore.updateThemeMode(mode)
    suspend fun updateDynamicColor(enabled: Boolean) = settingsStore.updateDynamicColor(enabled)
    suspend fun updatePaletteKey(key: String) = settingsStore.updatePaletteKey(key)
    suspend fun updateUse24Hour(use24: Boolean) = settingsStore.updateUse24Hour(use24)
    suspend fun updateLanguageCode(code: String) = settingsStore.updateLanguageCode(code)
    suspend fun updateDefaultSound(sound: String) = settingsStore.updateDefaultSound(sound)
    suspend fun updateDefaultVibration(enabled: Boolean) = settingsStore.updateDefaultVibration(enabled)
    suspend fun updateConfirmStop(enabled: Boolean) = settingsStore.updateConfirmStop(enabled)
    suspend fun updateSaveHistory(enabled: Boolean) = settingsStore.updateSaveHistory(enabled)
    suspend fun updateDefaultAutoAdvance(enabled: Boolean) = settingsStore.updateDefaultAutoAdvance(enabled)
    suspend fun updateGlobalRestDays(days: Set<Int>) = settingsStore.updateGlobalRestDays(days)
    suspend fun updateHeaderSurface(surface: String) = settingsStore.updateHeaderSurface(surface)
    suspend fun updateAutoCheckUpdates(enabled: Boolean) = settingsStore.updateAutoCheckUpdates(enabled)

    // --- JSON Backup ---
    suspend fun exportJson(): String {
        val routines = dao.getAllRoutinesFull()
        val history = dao.getHistoryExecutions()
        val s = settingsStore.getCurrent()

        val payload = RootineBackupPayload(
            version = 1,
            exportedAt = System.currentTimeMillis(),
            settings = BackupSettings(
                themeMode = s.themeMode,
                dynamicColor = s.dynamicColor,
                paletteKey = s.paletteKey,
                use24Hour = s.use24Hour,
                languageCode = s.languageCode,
                defaultSoundName = s.defaultSoundName,
                defaultVibration = s.defaultVibration,
                confirmStop = s.confirmStop,
                saveHistory = s.saveHistory,
                defaultAutoAdvance = s.defaultAutoAdvance,
                globalRestDaysCsv = s.globalRestDaysCsv,
                headerSurface = s.headerSurface,
                autoCheckUpdates = s.autoCheckUpdates
            ),
            routines = routines.map { rf ->
                BackupRoutine(
                    name = rf.routine.name,
                    description = rf.routine.description,
                    iconKey = rf.routine.iconKey,
                    colorHex = rf.routine.colorHex,
                    startTime = rf.routine.startTime,
                    endTime = rf.routine.endTime,
                    plannedDurationMin = rf.routine.plannedDurationMin,
                    initialDelayMin = rf.routine.initialDelayMin,
                    schedulingMode = rf.routine.schedulingMode,
                    isEnabled = rf.routine.isEnabled,
                    isPaused = rf.routine.isPaused,
                    notificationsEnabled = rf.routine.notificationsEnabled,
                    notifyStart = rf.routine.notifyStart,
                    notifyEachTask = rf.routine.notifyEachTask,
                    notifyFinish = rf.routine.notifyFinish,
                    persistentNotification = rf.routine.persistentNotification,
                    vibrationEnabled = rf.routine.vibrationEnabled,
                    autoAdvanceOnEnd = rf.routine.autoAdvanceOnEnd,
                    soundName = rf.routine.soundName,
                    sortOrder = rf.routine.sortOrder,
                    schedule = rf.schedule?.let {
                        BackupSchedule(
                            type = it.type,
                            weekdaysCsv = it.weekdaysCsv,
                            intervalDays = it.intervalDays,
                            startDateIso = it.startDateIso,
                            endDateIso = it.endDateIso,
                            exceptionsCsv = it.exceptionsCsv
                        )
                    },
                    tasks = rf.orderedTasks.map { twa ->
                        BackupTask(
                            orderIndex = twa.task.orderIndex,
                            name = twa.task.name,
                            description = twa.task.description,
                            durationMin = twa.task.durationMin,
                            manualStartTime = twa.task.manualStartTime,
                            bufferAfterMin = twa.task.bufferAfterMin,
                            iconKey = twa.task.iconKey,
                            colorHex = twa.task.colorHex,
                            isFreeTime = twa.task.isFreeTime,
                            attachments = twa.attachments.map { att ->
                                BackupAttachment(
                                    type = att.type,
                                    label = att.label,
                                    memoContent = att.memoContent,
                                    chronoElapsedMs = att.chronoElapsedMs,
                                    timerDurationSec = att.timerDurationSec,
                                    timerRemainingSec = att.timerRemainingSec,
                                    timerAutoStart = att.timerAutoStart,
                                    timerNotifyOnEnd = att.timerNotifyOnEnd,
                                    mediaUri = att.mediaUri,
                                    mediaFileName = att.mediaFileName,
                                    mediaMimeType = att.mediaMimeType
                                )
                            }
                        )
                    }
                )
            },
            executions = history.map { ex ->
                BackupExecution(
                    routineName = ex.execution.routineName,
                    routineColorHex = ex.execution.routineColorHex,
                    routineIconKey = ex.execution.routineIconKey,
                    scheduledStartTime = ex.execution.scheduledStartTime,
                    scheduledEndTime = ex.execution.scheduledEndTime,
                    plannedDurationMin = ex.execution.plannedDurationMin,
                    status = ex.execution.status,
                    startedAt = ex.execution.startedAt,
                    endedAt = ex.execution.endedAt,
                    totalPausedMs = ex.execution.totalPausedMs,
                    dateKey = ex.execution.dateKey,
                    tasks = ex.orderedTasks.map { te ->
                        BackupTaskExecution(
                            orderIndex = te.orderIndex,
                            taskName = te.taskName,
                            plannedDurationMin = te.plannedDurationMin,
                            plannedStartTime = te.plannedStartTime,
                            plannedEndTime = te.plannedEndTime,
                            status = te.status,
                            actualElapsedSec = te.actualElapsedSec,
                            shiftOffsetMin = te.shiftOffsetMin
                        )
                    }
                )
            }
        )
        return json.encodeToString(payload)
    }

    suspend fun importJson(rawJson: String): Result<Int> = runCatching {
        val payload = json.decodeFromString<RootineBackupPayload>(rawJson)
        var importedRoutines = 0
        database.withTransaction {
            val now = System.currentTimeMillis()
            val baseOrder = dao.getNextSortOrder()
            payload.routines.forEachIndexed { idx, br ->
                val routineId = dao.insertRoutine(
                    RoutineEntity(
                        name = br.name,
                        description = br.description,
                        iconKey = br.iconKey,
                        colorHex = br.colorHex,
                        startTime = br.startTime,
                        endTime = br.endTime,
                        plannedDurationMin = br.plannedDurationMin,
                        initialDelayMin = br.initialDelayMin,
                        schedulingMode = br.schedulingMode,
                        isEnabled = br.isEnabled,
                        isPaused = br.isPaused,
                        notificationsEnabled = br.notificationsEnabled,
                        notifyStart = br.notifyStart,
                        notifyEachTask = br.notifyEachTask,
                        notifyFinish = br.notifyFinish,
                        persistentNotification = br.persistentNotification,
                        vibrationEnabled = br.vibrationEnabled,
                        autoAdvanceOnEnd = br.autoAdvanceOnEnd,
                        soundName = br.soundName,
                        sortOrder = baseOrder + idx,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                val bs = br.schedule ?: BackupSchedule(startDateIso = LocalDate.now().toString())
                dao.upsertSchedule(
                    RoutineScheduleEntity(
                        routineId = routineId,
                        type = bs.type,
                        weekdaysCsv = bs.weekdaysCsv,
                        intervalDays = bs.intervalDays,
                        startDateIso = bs.startDateIso,
                        endDateIso = bs.endDateIso,
                        exceptionsCsv = bs.exceptionsCsv
                    )
                )
                br.tasks.forEachIndexed { tIdx, bt ->
                    val taskId = dao.insertTask(
                        TaskEntity(
                            routineId = routineId,
                            orderIndex = tIdx,
                            name = bt.name,
                            description = bt.description,
                            durationMin = bt.durationMin,
                            manualStartTime = bt.manualStartTime,
                            bufferAfterMin = bt.bufferAfterMin,
                            iconKey = bt.iconKey,
                            colorHex = bt.colorHex,
                            isFreeTime = bt.isFreeTime
                        )
                    )
                    bt.attachments.forEach { ba ->
                        dao.insertAttachment(
                            TaskAttachmentEntity(
                                taskId = taskId,
                                type = ba.type,
                                label = ba.label,
                                memoContent = ba.memoContent,
                                chronoElapsedMs = ba.chronoElapsedMs,
                                timerDurationSec = ba.timerDurationSec,
                                timerRemainingSec = ba.timerRemainingSec,
                                timerAutoStart = ba.timerAutoStart,
                                timerNotifyOnEnd = ba.timerNotifyOnEnd,
                                mediaUri = ba.mediaUri,
                                mediaFileName = ba.mediaFileName,
                                mediaMimeType = ba.mediaMimeType
                            )
                        )
                    }
                }
                importedRoutines++
            }
            payload.executions.forEach { be ->
                val exId = dao.insertExecution(
                    RoutineExecutionEntity(
                        routineId = 0L,
                        routineName = be.routineName,
                        routineColorHex = be.routineColorHex,
                        routineIconKey = be.routineIconKey,
                        scheduledStartTime = be.scheduledStartTime,
                        scheduledEndTime = be.scheduledEndTime,
                        plannedDurationMin = be.plannedDurationMin,
                        status = be.status,
                        startedAt = be.startedAt,
                        totalPausedMs = be.totalPausedMs,
                        endedAt = be.endedAt,
                        dateKey = be.dateKey
                    )
                )
                dao.insertTaskExecutions(
                    be.tasks.map { bte ->
                        TaskExecutionEntity(
                            executionId = exId,
                            taskId = 0L,
                            orderIndex = bte.orderIndex,
                            taskName = bte.taskName,
                            plannedDurationMin = bte.plannedDurationMin,
                            plannedStartTime = bte.plannedStartTime,
                            plannedEndTime = bte.plannedEndTime,
                            status = bte.status,
                            actualElapsedSec = bte.actualElapsedSec,
                            shiftOffsetMin = bte.shiftOffsetMin
                        )
                    }
                )
            }
        }
        payload.settings?.let { bs ->
            settingsStore.replaceAll(
                AppSettings(
                    themeMode = bs.themeMode,
                    dynamicColor = bs.dynamicColor,
                    paletteKey = bs.paletteKey,
                    use24Hour = bs.use24Hour,
                    languageCode = bs.languageCode,
                    defaultSoundName = bs.defaultSoundName,
                    defaultVibration = bs.defaultVibration,
                    confirmStop = bs.confirmStop,
                    saveHistory = bs.saveHistory,
                    defaultAutoAdvance = bs.defaultAutoAdvance,
                    globalRestDaysCsv = bs.globalRestDaysCsv,
                    headerSurface = bs.headerSurface,
                    autoCheckUpdates = bs.autoCheckUpdates
                )
            )
        }
        importedRoutines
    }

    private fun defaultLabelFor(type: String): String = when (type) {
        "memo" -> "Mémo"
        "chronometer" -> "Chronomètre"
        "timer" -> "Timer"
        "media" -> "Média"
        else -> "Module"
    }
}
