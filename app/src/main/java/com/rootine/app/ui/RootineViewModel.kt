package com.rootine.app.ui

import android.app.Application
import android.app.LocaleManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rootine.app.RootineApp
import com.rootine.app.data.AppSettings
import com.rootine.app.data.ExecutionWithTasks
import com.rootine.app.data.RoutineEntity
import com.rootine.app.data.RoutineFull
import com.rootine.app.data.RoutineScheduleEntity
import com.rootine.app.data.TaskAttachmentEntity
import com.rootine.app.data.TaskDraft
import com.rootine.app.notifications.NotificationHelper
import com.rootine.app.update.AppReleaseInfo
import com.rootine.app.update.AppUpdater
import com.rootine.app.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PermissionStatus(
    val notificationsGranted: Boolean = true,
    val exactAlarmsGranted: Boolean = true
)

class RootineViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as RootineApp
    val repository = app.repository
    private val executionController = app.executionController
    private val alarmScheduler = app.alarmScheduler

    val routines: StateFlow<List<RoutineFull>> = repository.allRoutinesFull
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeExecution: StateFlow<ExecutionWithTasks?> = repository.activeExecution
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val historyExecutions: StateFlow<List<ExecutionWithTasks>> = repository.historyExecutions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _permissionStatus = MutableStateFlow(PermissionStatus())
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _activeAttachmentId = MutableStateFlow<Long?>(null)
    val activeAttachmentId: StateFlow<Long?> = _activeAttachmentId.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    init {
        refreshPermissions()
        viewModelScope.launch {
            val initialSettings = repository.settings.first()
            if (initialSettings.autoCheckUpdates) {
                checkForUpdates(manual = false)
            }
        }
    }

    fun refreshPermissions() {
        _permissionStatus.value = PermissionStatus(
            notificationsGranted = NotificationHelper.hasNotificationPermission(app),
            exactAlarmsGranted = alarmScheduler.canScheduleExactAlarms()
        )
    }

    fun openAttachment(attachmentId: Long) {
        _activeAttachmentId.value = attachmentId
    }

    fun closeAttachment() {
        _activeAttachmentId.value = null
    }

    fun observeAttachment(id: Long) = repository.observeAttachment(id)

    fun observeTaskAttachments(taskId: Long) = repository.observeTaskWithAttachments(taskId)

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- Routine CRUD ---
    fun saveRoutine(
        routine: RoutineEntity,
        schedule: RoutineScheduleEntity,
        tasks: List<TaskDraft>,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.saveRoutineFull(routine, schedule, tasks)
            app.rescheduleRoutine(id)
            onSaved(id)
        }
    }

    fun duplicateRoutine(routineId: Long) {
        viewModelScope.launch {
            val newId = repository.duplicateRoutine(routineId)
            if (newId != null) {
                app.rescheduleRoutine(newId)
                postMessage("Routine dupliquée")
            }
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            alarmScheduler.cancelRoutine(routineId)
            repository.deleteRoutine(routineId)
            app.rescheduleAllRoutines()
            postMessage("Routine supprimée")
        }
    }

    fun setRoutineEnabled(routineId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setRoutineEnabled(routineId, enabled)
            app.rescheduleRoutine(routineId)
        }
    }

    fun setRoutinePaused(routineId: Long, paused: Boolean) {
        viewModelScope.launch {
            repository.setRoutinePaused(routineId, paused)
            app.rescheduleRoutine(routineId)
        }
    }

    fun swapRoutineOrder(firstId: Long, secondId: Long) {
        viewModelScope.launch {
            repository.swapRoutineOrder(firstId, secondId)
        }
    }

    // --- Execution Controls ---
    fun startRoutine(routineId: Long, onStarted: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val execId = executionController.startRoutine(routineId)
            if (execId != null) {
                onStarted(execId)
            } else {
                postMessage("Ajoutez au moins une tâche pour démarrer cette routine.")
            }
        }
    }

    fun finishCurrentTask(executionId: Long) {
        viewModelScope.launch { executionController.finishCurrentTask(executionId) }
    }

    fun skipCurrentTask(executionId: Long) {
        viewModelScope.launch { executionController.skipCurrentTask(executionId) }
    }

    fun previousTask(executionId: Long) {
        viewModelScope.launch { executionController.previousTask(executionId) }
    }

    fun pauseExecution(executionId: Long) {
        viewModelScope.launch { executionController.pauseExecution(executionId) }
    }

    fun resumeExecution(executionId: Long) {
        viewModelScope.launch { executionController.resumeExecution(executionId) }
    }

    fun stopExecution(executionId: Long) {
        viewModelScope.launch {
            val saveHistory = settings.value.saveHistory
            executionController.stopExecution(executionId, saveAsStopped = saveHistory)
        }
    }

    fun shiftUpcomingTasks(executionId: Long, shiftDeltaMin: Int) {
        viewModelScope.launch {
            executionController.shiftUpcomingTasks(executionId, shiftDeltaMin)
            postMessage("Tâches suivantes décalées de +$shiftDeltaMin min")
        }
    }

    // --- Task Attachment Modules ---
    fun updateMemo(attachmentId: Long, newText: String) {
        viewModelScope.launch {
            val existing = repository.getAttachmentById(attachmentId) ?: return@launch
            repository.updateAttachment(existing.copy(memoContent = newText))
        }
    }

    fun toggleChronometer(attachmentId: Long) {
        viewModelScope.launch { executionController.toggleChronometer(attachmentId) }
    }

    fun resetChronometer(attachmentId: Long) {
        viewModelScope.launch { executionController.resetChronometer(attachmentId) }
    }

    fun toggleTimer(attachmentId: Long) {
        viewModelScope.launch { executionController.toggleTimer(attachmentId) }
    }

    fun resetTimer(attachmentId: Long) {
        viewModelScope.launch { executionController.resetTimer(attachmentId) }
    }

    fun replaceAttachmentMedia(attachmentId: Long, uri: String, fileName: String, mimeType: String) {
        viewModelScope.launch {
            val existing = repository.getAttachmentById(attachmentId) ?: return@launch
            repository.updateAttachment(
                existing.copy(mediaUri = uri, mediaFileName = fileName, mediaMimeType = mimeType)
            )
        }
    }

    // --- History ---
    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            postMessage("Historique effacé")
        }
    }

    fun deleteExecution(id: Long) {
        viewModelScope.launch { repository.deleteExecution(id) }
    }

    // --- Settings ---
    fun updateThemeMode(mode: String) { viewModelScope.launch { repository.updateThemeMode(mode) } }
    fun updateDynamicColor(enabled: Boolean) { viewModelScope.launch { repository.updateDynamicColor(enabled) } }
    fun updatePaletteKey(key: String) { viewModelScope.launch { repository.updatePaletteKey(key) } }
    fun updateUse24Hour(use24: Boolean) { viewModelScope.launch { repository.updateUse24Hour(use24) } }
    fun updateLanguageCode(code: String) {
        viewModelScope.launch {
            repository.updateLanguageCode(code)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching {
                    val localeManager = app.getSystemService(LocaleManager::class.java)
                    val target = LocaleList.forLanguageTags(code)
                    if (localeManager != null && localeManager.applicationLocales != target) {
                        localeManager.applicationLocales = target
                    }
                }
            }
        }
    }
    fun updateDefaultSound(sound: String) { viewModelScope.launch { repository.updateDefaultSound(sound) } }
    fun updateDefaultVibration(enabled: Boolean) { viewModelScope.launch { repository.updateDefaultVibration(enabled) } }
    fun updateConfirmStop(enabled: Boolean) { viewModelScope.launch { repository.updateConfirmStop(enabled) } }
    fun updateSaveHistory(enabled: Boolean) { viewModelScope.launch { repository.updateSaveHistory(enabled) } }
    fun updateDefaultAutoAdvance(enabled: Boolean) { viewModelScope.launch { repository.updateDefaultAutoAdvance(enabled) } }
    fun updateGlobalRestDays(days: Set<Int>) {
        viewModelScope.launch {
            repository.updateGlobalRestDays(days)
            app.rescheduleAllRoutines()
        }
    }
    fun updateHeaderSurface(surface: String) { viewModelScope.launch { repository.updateHeaderSurface(surface) } }
    fun updateAutoCheckUpdates(enabled: Boolean) { viewModelScope.launch { repository.updateAutoCheckUpdates(enabled) } }

    // --- GitHub Releases Auto-Updater ---
    fun checkForUpdates(manual: Boolean = true) {
        if (_updateState.value is UpdateState.Checking || _updateState.value is UpdateState.Downloading) return
        viewModelScope.launch {
            if (manual) {
                _updateState.value = UpdateState.Checking
            }
            val result = AppUpdater.checkLatestRelease()
            result.onSuccess { check ->
                _updateState.value = when {
                    check.hasUpdate && check.latestRelease != null ->
                        UpdateState.Available(check.latestRelease)
                    manual ->
                        UpdateState.UpToDate(check.latestRelease?.tagName)
                    else ->
                        UpdateState.Idle
                }
            }.onFailure { err ->
                _updateState.value = if (manual) {
                    UpdateState.Error(err.localizedMessage ?: "HTTP error")
                } else {
                    UpdateState.Idle
                }
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context, release: AppReleaseInfo) {
        if (release.apkUrl.isNullOrBlank()) {
            AppUpdater.openReleasePage(context, release.htmlUrl)
            return
        }
        if (_updateState.value is UpdateState.Downloading) return
        viewModelScope.launch {
            _updateState.value = UpdateState.Downloading(release, 0f)
            val result = AppUpdater.downloadApk(context, release) { progress ->
                _updateState.value = UpdateState.Downloading(release, progress)
            }
            result.onSuccess { file ->
                val compatibility = AppUpdater.inspectApkCompatibility(context, file)
                _updateState.value = UpdateState.ReadyToInstall(release, file, compatibility)
                if (compatibility is com.rootine.app.update.ApkCompatibility.Compatible &&
                    AppUpdater.canRequestPackageInstalls(context)
                ) {
                    AppUpdater.launchApkInstaller(context, file)
                }
            }.onFailure { err ->
                _updateState.value = UpdateState.Error(err.localizedMessage ?: "Download error")
            }
        }
    }

    fun dismissUpdateState() {
        if (_updateState.value !is UpdateState.Downloading) {
            _updateState.value = UpdateState.Idle
        }
    }

    // --- SAF JSON Export / Import ---
    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Impossible d’ouvrir le fichier destination")
                }
            }
            if (result.isSuccess) {
                postMessage("Sauvegarde JSON exportée avec succès")
            } else {
                postMessage("Échec de l’export : ${result.exceptionOrNull()?.localizedMessage ?: "erreur"}")
            }
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    } ?: error("Fichier illisible")
                    repository.importJson(raw).getOrThrow()
                }
            }
            if (result.isSuccess) {
                app.rescheduleAllRoutines()
                postMessage("${result.getOrNull() ?: 0} routine(s) importée(s)")
            } else {
                postMessage("Échec de l’import : fichier JSON invalide")
            }
        }
    }
}
