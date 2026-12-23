package com.rootine.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rootine.app.ui.theme.JetBrainsMonoFamily
import com.example.R
import com.rootine.app.data.AppSettings
import com.rootine.app.data.AttachmentDraft
import com.rootine.app.data.RoutineEntity
import com.rootine.app.data.RoutineFull
import com.rootine.app.data.RoutineScheduleEntity
import com.rootine.app.data.TaskDraft
import com.rootine.app.domain.ScheduleCalculator
import com.rootine.app.ui.components.RootineIcons
import com.rootine.app.ui.components.RootineTimePickerDialog
import com.rootine.app.ui.components.WeekdayChipsRow
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutineEditorScreen(
    existingRoutine: RoutineFull?,
    settings: AppSettings,
    onBack: () -> Unit,
    onSave: (RoutineEntity, RoutineScheduleEntity, List<TaskDraft>) -> Unit,
    modifier: Modifier = Modifier
) {
    val existing = existingRoutine?.routine
    val existingSched = existingRoutine?.schedule

    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var iconKey by remember(existing?.id) { mutableStateOf(existing?.iconKey ?: "wb_sunny") }
    var colorHex by remember(existing?.id) { mutableStateOf(existing?.colorHex ?: RootineIcons.colorHexOptions.first()) }
    var startTime by remember(existing?.id) { mutableStateOf(existing?.startTime ?: "07:00") }
    var endTime by remember(existing?.id) { mutableStateOf(existing?.endTime ?: "08:00") }
    var initialDelayText by remember(existing?.id) { mutableStateOf((existing?.initialDelayMin ?: 0).toString()) }
    var schedulingMode by remember(existing?.id) { mutableStateOf(existing?.schedulingMode ?: "sequential") }

    var recurrenceType by remember(existing?.id) { mutableStateOf(existingSched?.type ?: "daily") }
    var selectedDays by remember(existing?.id) {
        mutableStateOf(
            existingSched?.weekdaysCsv?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.toSet()
                ?: setOf(1, 2, 3, 4, 5, 6, 7)
        )
    }
    var intervalDaysText by remember(existing?.id) { mutableStateOf((existingSched?.intervalDays ?: 2).toString()) }
    var startDateIso by remember(existing?.id) { mutableStateOf(existingSched?.startDateIso ?: LocalDate.now().toString()) }
    var endDateIso by remember(existing?.id) { mutableStateOf(existingSched?.endDateIso.orEmpty()) }
    var exceptionsCsv by remember(existing?.id) { mutableStateOf(existingSched?.exceptionsCsv.orEmpty()) }

    var notificationsEnabled by remember(existing?.id) { mutableStateOf(existing?.notificationsEnabled ?: true) }
    var notifyStart by remember(existing?.id) { mutableStateOf(existing?.notifyStart ?: true) }
    var notifyEachTask by remember(existing?.id) { mutableStateOf(existing?.notifyEachTask ?: true) }
    var notifyFinish by remember(existing?.id) { mutableStateOf(existing?.notifyFinish ?: true) }
    var persistentNotification by remember(existing?.id) { mutableStateOf(existing?.persistentNotification ?: true) }
    var vibrationEnabled by remember(existing?.id) { mutableStateOf(existing?.vibrationEnabled ?: settings.defaultVibration) }
    var autoAdvanceOnEnd by remember(existing?.id) { mutableStateOf(existing?.autoAdvanceOnEnd ?: settings.defaultAutoAdvance) }

    var nextLocalKey by remember { mutableLongStateOf(1000L) }
    var tasks by remember(existing?.id) {
        mutableStateOf(
            existingRoutine?.orderedTasks?.mapIndexed { idx, twa ->
                TaskDraft(
                    localKey = (idx + 1).toLong(),
                    existingId = twa.task.id,
                    name = twa.task.name,
                    description = twa.task.description.orEmpty(),
                    durationMin = twa.task.durationMin,
                    manualStartTime = twa.task.manualStartTime,
                    bufferAfterMin = twa.task.bufferAfterMin,
                    iconKey = twa.task.iconKey,
                    colorHex = twa.task.colorHex,
                    isFreeTime = twa.task.isFreeTime,
                    attachments = twa.attachments.mapIndexed { aIdx, att ->
                        AttachmentDraft(
                            localKey = (idx + 1) * 100L + aIdx,
                            existingId = att.id,
                            type = att.type,
                            label = att.label,
                            memoContent = att.memoContent.orEmpty(),
                            timerDurationSec = att.timerDurationSec,
                            timerAutoStart = att.timerAutoStart,
                            timerNotifyOnEnd = att.timerNotifyOnEnd,
                            mediaUri = att.mediaUri,
                            mediaFileName = att.mediaFileName,
                            mediaMimeType = att.mediaMimeType
                        )
                    }
                )
            } ?: emptyList()
        )
    }

    var nameError by remember { mutableStateOf(false) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var editingTaskIndex by remember { mutableStateOf<Int?>(null) }
    var addingModuleForTaskIndex by remember { mutableStateOf<Int?>(null) }

    val startMin = ScheduleCalculator.parseTimeToMinutes(startTime)
    var endMin = ScheduleCalculator.parseTimeToMinutes(endTime)
    if (endMin <= startMin) endMin += 1440
    val computedWindowDuration = (endMin - startMin).coerceAtLeast(1)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (existing == null) R.string.new_routine else R.string.edit_routine
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (name.trim().isEmpty()) {
                                nameError = true
                                return@Button
                            }
                            val entity = RoutineEntity(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                description = description.trim().ifEmpty { null },
                                iconKey = iconKey,
                                colorHex = colorHex,
                                startTime = startTime,
                                endTime = endTime,
                                plannedDurationMin = computedWindowDuration,
                                initialDelayMin = initialDelayText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                schedulingMode = schedulingMode,
                                isEnabled = existing?.isEnabled ?: true,
                                isPaused = existing?.isPaused ?: false,
                                notificationsEnabled = notificationsEnabled,
                                notifyStart = notifyStart,
                                notifyEachTask = notifyEachTask,
                                notifyFinish = notifyFinish,
                                persistentNotification = persistentNotification,
                                vibrationEnabled = vibrationEnabled,
                                autoAdvanceOnEnd = autoAdvanceOnEnd,
                                soundName = existing?.soundName ?: settings.defaultSoundName,
                                sortOrder = existing?.sortOrder ?: 0,
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                            val schedule = RoutineScheduleEntity(
                                routineId = entity.id,
                                type = recurrenceType,
                                weekdaysCsv = selectedDays.sorted().joinToString(","),
                                intervalDays = intervalDaysText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                startDateIso = startDateIso.trim().ifEmpty { LocalDate.now().toString() },
                                endDateIso = endDateIso.trim().ifEmpty { null },
                                exceptionsCsv = exceptionsCsv.trim()
                            )
                            onSave(entity, schedule, tasks.filter { it.name.isNotBlank() })
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("editor_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.save))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Identity section
            item {
                EditorSectionCard(title = stringResource(R.string.section_identity)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            nameError = false
                        },
                        label = { Text(stringResource(R.string.routine_name_label)) },
                        isError = nameError,
                        supportingText = if (nameError) {
                            { Text(stringResource(R.string.error_empty_name)) }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_name_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(stringResource(R.string.routine_description_label)) },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Icône", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RootineIcons.options.size) { i ->
                            val opt = RootineIcons.options[i]
                            val selected = iconKey == opt.key
                            Surface(
                                onClick = { iconKey = opt.key },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        opt.icon,
                                        contentDescription = opt.key,
                                        tint = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Couleur", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(RootineIcons.colorHexOptions.size) { i ->
                            val hex = RootineIcons.colorHexOptions[i]
                            val c = RootineIcons.parseColorHex(hex)
                            val selected = colorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { colorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Schedule & timing
            item {
                EditorSectionCard(title = stringResource(R.string.section_schedule)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showStartPicker = true },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = stringResource(R.string.start_time),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ScheduleCalculator.formatDisplayTime(startTime, settings.use24Hour),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showEndPicker = true },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = stringResource(R.string.end_time),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ScheduleCalculator.formatDisplayTime(endTime, settings.use24Hour),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = initialDelayText,
                        onValueChange = { initialDelayText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(stringResource(R.string.initial_delay_min)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = schedulingMode == "sequential",
                            onClick = { schedulingMode = "sequential" },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) { Text(stringResource(R.string.mode_sequential), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        SegmentedButton(
                            selected = schedulingMode == "clock",
                            onClick = { schedulingMode = "clock" },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) { Text(stringResource(R.string.mode_clock), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }

            // Recurrence
            item {
                EditorSectionCard(title = stringResource(R.string.section_recurrence)) {
                    val types = listOf(
                        "daily" to R.string.recurrence_daily,
                        "weekdays" to R.string.recurrence_weekdays,
                        "interval_days" to R.string.recurrence_interval_days,
                        "weekly" to R.string.recurrence_weekly,
                        "custom" to R.string.recurrence_custom
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        types.forEach { (key, labelRes) ->
                            FilterChip(
                                selected = recurrenceType == key,
                                onClick = { recurrenceType = key },
                                label = { Text(stringResource(labelRes)) }
                            )
                        }
                    }
                    if (recurrenceType == "custom") {
                        Spacer(Modifier.height(10.dp))
                        WeekdayChipsRow(
                            selectedDays = selectedDays,
                            onToggleDay = { day ->
                                selectedDays = if (day in selectedDays) selectedDays - day else selectedDays + day
                            }
                        )
                    }
                    if (recurrenceType == "interval_days") {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = intervalDaysText,
                            onValueChange = { intervalDaysText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Intervalle (jours)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = startDateIso,
                            onValueChange = { startDateIso = it },
                            label = { Text("Début (AAAA-MM-JJ)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endDateIso,
                            onValueChange = { endDateIso = it },
                            label = { Text("Fin (opt.)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = exceptionsCsv,
                        onValueChange = { exceptionsCsv = it },
                        label = { Text("Exceptions (AAAA-MM-JJ, séparées par virgule)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Notifications per routine
            item {
                EditorSectionCard(title = stringResource(R.string.section_notifications)) {
                    SwitchRow("Notifications activées", notificationsEnabled) { notificationsEnabled = it }
                    if (notificationsEnabled) {
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        SwitchRow("Alerter au début", notifyStart) { notifyStart = it }
                        SwitchRow("Alerter à chaque tâche", notifyEachTask) { notifyEachTask = it }
                        SwitchRow("Récapitulatif de fin", notifyFinish) { notifyFinish = it }
                        SwitchRow("Notification persistante", persistentNotification) { persistentNotification = it }
                        SwitchRow("Vibration", vibrationEnabled) { vibrationEnabled = it }
                        SwitchRow("Avance automatique en fin de tâche", autoAdvanceOnEnd) { autoAdvanceOnEnd = it }
                    }
                }
            }

            // Tasks section header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.section_tasks)} (${tasks.size})",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            val newTask = TaskDraft(
                                localKey = nextLocalKey++,
                                name = "",
                                durationMin = 10
                            )
                            tasks = tasks + newTask
                            editingTaskIndex = tasks.lastIndex
                        },
                        modifier = Modifier.testTag("editor_add_task_button")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.add_task))
                    }
                }
            }

            itemsIndexed(tasks, key = { _, td -> td.localKey }) { idx, task ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { editingTaskIndex = idx }
                            ) {
                                Text(
                                    text = task.name.ifBlank { "Tâche ${idx + 1} (touchez pour éditer)" },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = buildString {
                                        append("${task.durationMin} min")
                                        if (task.bufferAfterMin > 0) append(" · pause ${task.bufferAfterMin} min")
                                        if (schedulingMode == "clock" && !task.manualStartTime.isNullOrBlank()) {
                                            append(" · à ${task.manualStartTime}")
                                        }
                                        if (task.isFreeTime) append(" · temps libre")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (idx > 0) {
                                IconButton(onClick = {
                                    val m = tasks.toMutableList()
                                    val tmp = m[idx - 1]; m[idx - 1] = m[idx]; m[idx] = tmp
                                    tasks = m
                                }) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Monter") }
                            }
                            if (idx < tasks.lastIndex) {
                                IconButton(onClick = {
                                    val m = tasks.toMutableList()
                                    val tmp = m[idx + 1]; m[idx + 1] = m[idx]; m[idx] = tmp
                                    tasks = m
                                }) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Descendre") }
                            }
                            IconButton(onClick = {
                                tasks = tasks.toMutableList().also { it.removeAt(idx) }
                            }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Supprimer",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            task.attachments.forEachIndexed { attIdx, att ->
                                val ic = when (att.type) {
                                    "memo" -> Icons.Rounded.Notes
                                    "chronometer" -> Icons.Rounded.Timer
                                    "timer" -> Icons.Rounded.Alarm
                                    else -> Icons.Rounded.PermMedia
                                }
                                AssistChip(
                                    onClick = {
                                        val updatedAtts = task.attachments.toMutableList().also { it.removeAt(attIdx) }
                                        tasks = tasks.toMutableList().also { it[idx] = task.copy(attachments = updatedAtts) }
                                    },
                                    label = { Text("${att.label} ×") },
                                    leadingIcon = { Icon(ic, null, modifier = Modifier.size(16.dp)) }
                                )
                            }
                            AssistChip(
                                onClick = { addingModuleForTaskIndex = idx },
                                label = { Text("+ Module") }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStartPicker) {
        RootineTimePickerDialog(
            initialHhMm = startTime,
            title = stringResource(R.string.start_time),
            is24Hour = settings.use24Hour,
            onDismiss = { showStartPicker = false },
            onConfirm = { startTime = it; showStartPicker = false }
        )
    }

    if (showEndPicker) {
        RootineTimePickerDialog(
            initialHhMm = endTime,
            title = stringResource(R.string.end_time),
            is24Hour = settings.use24Hour,
            onDismiss = { showEndPicker = false },
            onConfirm = { endTime = it; showEndPicker = false }
        )
    }

    editingTaskIndex?.let { idx ->
        tasks.getOrNull(idx)?.let { task ->
            TaskEditDialog(
                initial = task,
                isClockMode = schedulingMode == "clock",
                is24Hour = settings.use24Hour,
                onDismiss = { editingTaskIndex = null },
                onConfirm = { updated ->
                    tasks = tasks.toMutableList().also { it[idx] = updated }
                    editingTaskIndex = null
                }
            )
        }
    }

    addingModuleForTaskIndex?.let { idx ->
        tasks.getOrNull(idx)?.let { task ->
            AddModuleDialog(
                onDismiss = { addingModuleForTaskIndex = null },
                onAdd = { draft ->
                    val withKey = draft.copy(localKey = nextLocalKey++)
                    tasks = tasks.toMutableList().also {
                        it[idx] = task.copy(attachments = task.attachments + withKey)
                    }
                    addingModuleForTaskIndex = null
                }
            )
        }
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TaskEditDialog(
    initial: TaskDraft,
    isClockMode: Boolean,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (TaskDraft) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var description by remember { mutableStateOf(initial.description) }
    var durationText by remember { mutableStateOf(initial.durationMin.toString()) }
    var bufferText by remember { mutableStateOf(initial.bufferAfterMin.toString()) }
    var manualStart by remember { mutableStateOf(initial.manualStartTime ?: "07:00") }
    var useManualStart by remember { mutableStateOf(isClockMode || !initial.manualStartTime.isNullOrBlank()) }
    var isFreeTime by remember { mutableStateOf(initial.isFreeTime) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Détails de la tâche") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.task_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("task_dialog_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (opt.)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text(stringResource(R.string.task_duration_min), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bufferText,
                        onValueChange = { bufferText = it.filter { c -> c.isDigit() } },
                        label = { Text(stringResource(R.string.task_buffer_min), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (isClockMode) {
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(
                            "Heure fixe : ${ScheduleCalculator.formatDisplayTime(manualStart, is24Hour)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                SwitchRow(stringResource(R.string.task_free_time), isFreeTime) { isFreeTime = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(
                    initial.copy(
                        name = name.trim().ifEmpty { "Tâche" },
                        description = description.trim(),
                        durationMin = durationText.toIntOrNull()?.coerceAtLeast(1) ?: 10,
                        bufferAfterMin = bufferText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        manualStartTime = if (useManualStart && isClockMode) manualStart else null,
                        isFreeTime = isFreeTime
                    )
                )
            }) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )

    if (showTimePicker) {
        RootineTimePickerDialog(
            initialHhMm = manualStart,
            title = "Heure de début",
            is24Hour = is24Hour,
            onDismiss = { showTimePicker = false },
            onConfirm = { manualStart = it; useManualStart = true; showTimePicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddModuleDialog(
    onDismiss: () -> Unit,
    onAdd: (AttachmentDraft) -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf("memo") }
    var label by remember { mutableStateOf("Mémo") }
    var memoContent by remember { mutableStateOf("") }
    var timerMinutes by remember { mutableIntStateOf(5) }
    var timerAutoStart by remember { mutableStateOf(false) }
    var timerNotify by remember { mutableStateOf(true) }
    var mediaUri by remember { mutableStateOf<String?>(null) }
    var mediaFileName by remember { mutableStateOf<String?>(null) }
    var mediaMime by remember { mutableStateOf<String?>(null) }

    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            mediaUri = uri.toString()
            mediaMime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            mediaFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "fichier"
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            mediaUri = uri.toString()
            mediaMime = context.contentResolver.getType(uri) ?: "image/*"
            mediaFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "media"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter un module") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("memo" to "Mémo", "chronometer" to "Chrono", "timer" to "Timer", "media" to "Média").forEach { (k, l) ->
                        FilterChip(
                            selected = type == k,
                            onClick = { type = k; label = l },
                            label = { Text(l, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Titre du module") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                when (type) {
                    "memo" -> {
                        OutlinedTextField(
                            value = memoContent,
                            onValueChange = { memoContent = it },
                            label = { Text("Contenu initial (**gras**, [ ] case…)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "timer" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Durée : $timerMinutes min", modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { timerMinutes = (timerMinutes - 1).coerceAtLeast(1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("−", maxLines = 1) }
                            OutlinedButton(
                                onClick = { timerMinutes += 1 },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("+", maxLines = 1) }
                        }
                        SwitchRow("Démarrage auto", timerAutoStart) { timerAutoStart = it }
                        SwitchRow("Notifier à la fin", timerNotify) { timerNotify = it }
                    }
                    "media" -> {
                        Text(
                            text = mediaFileName ?: "Aucun fichier sélectionné",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Galerie", maxLines = 1, softWrap = false) }
                            Button(
                                onClick = {
                                    docLauncher.launch(arrayOf("audio/*", "video/*", "image/*", "*/*"))
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Fichier", maxLines = 1, softWrap = false) }
                        }
                    }
                    "chronometer" -> {
                        Text(
                            "Le chronomètre sera sauvegardé automatiquement dans cette tâche.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onAdd(
                    AttachmentDraft(
                        localKey = 0L,
                        type = type,
                        label = label.trim().ifEmpty { type },
                        memoContent = memoContent,
                        timerDurationSec = timerMinutes * 60,
                        timerAutoStart = timerAutoStart,
                        timerNotifyOnEnd = timerNotify,
                        mediaUri = mediaUri,
                        mediaFileName = mediaFileName,
                        mediaMimeType = mediaMime
                    )
                )
            }) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
