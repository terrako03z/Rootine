package com.rootine.app.data

import kotlinx.serialization.Serializable

@Serializable
data class RootineBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: BackupSettings? = null,
    val routines: List<BackupRoutine> = emptyList(),
    val executions: List<BackupExecution> = emptyList()
)

@Serializable
data class BackupSettings(
    val themeMode: String = "system",
    val dynamicColor: Boolean = true,
    val paletteKey: String = "sage",
    val use24Hour: Boolean = true,
    val languageCode: String = "fr",
    val defaultSoundName: String = "default",
    val defaultVibration: Boolean = true,
    val confirmStop: Boolean = true,
    val saveHistory: Boolean = true,
    val defaultAutoAdvance: Boolean = false,
    val globalRestDaysCsv: String = "",
    val headerSurface: String = "code_rain",
    val autoCheckUpdates: Boolean = true
)

@Serializable
data class BackupRoutine(
    val name: String,
    val description: String? = null,
    val iconKey: String = "wb_sunny",
    val colorHex: String = "#3D6B59",
    val startTime: String = "07:00",
    val endTime: String = "08:00",
    val plannedDurationMin: Int = 60,
    val initialDelayMin: Int = 0,
    val schedulingMode: String = "sequential",
    val isEnabled: Boolean = true,
    val isPaused: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val notifyStart: Boolean = true,
    val notifyEachTask: Boolean = true,
    val notifyFinish: Boolean = true,
    val persistentNotification: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val autoAdvanceOnEnd: Boolean = false,
    val soundName: String = "default",
    val sortOrder: Int = 0,
    val schedule: BackupSchedule? = null,
    val tasks: List<BackupTask> = emptyList()
)

@Serializable
data class BackupSchedule(
    val type: String = "daily",
    val weekdaysCsv: String = "1,2,3,4,5,6,7",
    val intervalDays: Int = 1,
    val startDateIso: String,
    val endDateIso: String? = null,
    val exceptionsCsv: String = ""
)

@Serializable
data class BackupTask(
    val orderIndex: Int,
    val name: String,
    val description: String? = null,
    val durationMin: Int = 10,
    val manualStartTime: String? = null,
    val bufferAfterMin: Int = 0,
    val iconKey: String = "check_circle",
    val colorHex: String? = null,
    val isFreeTime: Boolean = false,
    val attachments: List<BackupAttachment> = emptyList()
)

@Serializable
data class BackupAttachment(
    val type: String,
    val label: String,
    val memoContent: String? = null,
    val chronoElapsedMs: Long = 0L,
    val timerDurationSec: Int = 300,
    val timerRemainingSec: Int = 300,
    val timerAutoStart: Boolean = false,
    val timerNotifyOnEnd: Boolean = true,
    val mediaUri: String? = null,
    val mediaFileName: String? = null,
    val mediaMimeType: String? = null
)

@Serializable
data class BackupExecution(
    val routineName: String,
    val routineColorHex: String,
    val routineIconKey: String,
    val scheduledStartTime: String,
    val scheduledEndTime: String,
    val plannedDurationMin: Int,
    val status: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val totalPausedMs: Long = 0L,
    val dateKey: String,
    val tasks: List<BackupTaskExecution> = emptyList()
)

@Serializable
data class BackupTaskExecution(
    val orderIndex: Int,
    val taskName: String,
    val plannedDurationMin: Int,
    val plannedStartTime: String,
    val plannedEndTime: String,
    val status: String,
    val actualElapsedSec: Int = 0,
    val shiftOffsetMin: Int = 0
)
