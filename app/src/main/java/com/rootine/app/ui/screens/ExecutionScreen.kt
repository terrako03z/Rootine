package com.rootine.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.rootine.app.data.AppSettings
import com.rootine.app.data.ExecutionWithTasks
import com.rootine.app.data.TaskAttachmentEntity
import com.rootine.app.domain.ScheduleCalculator
import com.rootine.app.ui.components.EmptyStateView
import com.rootine.app.ui.components.ExpressiveProgressRing
import com.rootine.app.ui.components.RootineIcons
import com.rootine.app.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExecutionScreen(
    execution: ExecutionWithTasks?,
    activeTaskAttachments: List<TaskAttachmentEntity>,
    settings: AppSettings,
    onBack: () -> Unit,
    onFinishTask: (Long) -> Unit,
    onSkipTask: (Long) -> Unit,
    onPreviousTask: (Long) -> Unit,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onStop: (Long) -> Unit,
    onShiftTasks: (Long, Int) -> Unit,
    onOpenAttachment: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showStopConfirm by remember { mutableStateOf(false) }
    var acknowledgedDelayForTaskId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(execution?.execution?.id, execution?.execution?.status) {
        while (execution?.execution?.status == "running") {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        execution?.execution?.routineName ?: stringResource(R.string.running_routine_title),
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (execution == null) {
            EmptyStateView(
                icon = Icons.Rounded.Timer,
                title = stringResource(R.string.no_active_execution),
                subtitle = stringResource(R.string.no_active_execution_hint),
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        val ex = execution.execution
        val ordered = execution.orderedTasks
        val currentIdx = ex.currentTaskIndex.coerceIn(0, (ordered.size - 1).coerceAtLeast(0))
        val currentTask = ordered.getOrNull(currentIdx)
        val accent = RootineIcons.parseColorHex(ex.routineColorHex, MaterialTheme.colorScheme.primary)
        val isPaused = ex.status == "paused"

        val elapsedTaskSec = remember(currentTask?.startedAt, ex.status, nowMs) {
            val start = currentTask?.startedAt ?: return@remember 0L
            val reference = if (isPaused && ex.pausedAt != null) ex.pausedAt else nowMs
            ((reference - start) / 1000L).coerceAtLeast(0L)
        }
        val plannedSec = ((currentTask?.plannedDurationMin ?: 1) * 60L).coerceAtLeast(1L)
        val remainingSec = (plannedSec - elapsedTaskSec).coerceAtLeast(0L)
        val delayMin = ((elapsedTaskSec - plannedSec) / 60L).toInt().coerceAtLeast(0)
        val isOvertime = elapsedTaskSec > plannedSec + 30L
        val progress = if (ex.initialDelayRemainingSec > 0) {
            0f
        } else {
            (elapsedTaskSec.toFloat() / plannedSec.toFloat()).coerceIn(0f, 1f)
        }
        val upcoming = ordered.drop(currentIdx + 1)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Text(
                    text = "Tâche ${currentIdx + 1} sur ${ordered.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                ExpressiveProgressRing(
                    progress = progress,
                    size = 240.dp,
                    strokeWidth = 16.dp,
                    color = if (isOvertime) MaterialTheme.colorScheme.error else accent
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (ex.initialDelayRemainingSec > 0) {
                            Text(
                                text = "Attente initiale",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${ex.initialDelayRemainingSec / 60} min",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        } else {
                            Text(
                                text = if (isOvertime) {
                                    "+${ScheduleCalculator.formatSecondsClock(elapsedTaskSec - plannedSec)}"
                                } else {
                                    ScheduleCalculator.formatSecondsClock(remainingSec)
                                },
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isOvertime) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isPaused) "En pause" else "Prévu : ${currentTask?.plannedDurationMin ?: 0} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (currentTask != null) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentTask.taskName,
                            style = MaterialTheme.typography.headlineLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${ScheduleCalculator.formatDisplayTime(currentTask.plannedStartTime, settings.use24Hour)} – ${ScheduleCalculator.formatDisplayTime(currentTask.plannedEndTime, settings.use24Hour)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Delay detection & user choice
                if (isOvertime && delayMin >= 1 && acknowledgedDelayForTaskId != currentTask.id) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = stringResource(R.string.delay_detected_title, delayMin),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            onShiftTasks(ex.id, delayMin)
                                            acknowledgedDelayForTaskId = currentTask.id
                                        },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            stringResource(R.string.delay_shift_tasks),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { acknowledgedDelayForTaskId = currentTask.id },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            stringResource(R.string.delay_keep_schedule),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Direct modules attached to the active task
                if (activeTaskAttachments.isNotEmpty()) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            activeTaskAttachments.forEach { att ->
                                val ic = when (att.type) {
                                    "memo" -> Icons.Rounded.Notes
                                    "chronometer" -> Icons.Rounded.Timer
                                    "timer" -> Icons.Rounded.Alarm
                                    else -> Icons.Rounded.PermMedia
                                }
                                AssistChip(
                                    onClick = { onOpenAttachment(att.id) },
                                    label = { Text(att.label) },
                                    leadingIcon = { Icon(ic, null, modifier = Modifier.size(18.dp)) }
                                )
                            }
                        }
                    }
                }
            }

            // Primary controls
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onFinishTask(ex.id) },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("execution_finish_task_button")
                    ) {
                        Icon(Icons.Rounded.Check, null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.task_finish),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = { onPreviousTask(ex.id) },
                            enabled = currentIdx > 0,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.task_previous))
                        }
                        FilledTonalButton(
                            onClick = { if (isPaused) onResume(ex.id) else onPause(ex.id) },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("execution_pause_resume_button")
                        ) {
                            Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isPaused) stringResource(R.string.resume) else stringResource(R.string.routine_pause),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { onSkipTask(ex.id) },
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.task_skip))
                        }
                        FilledTonalIconButton(
                            onClick = {
                                if (settings.confirmStop) showStopConfirm = true else onStop(ex.id)
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = stringResource(R.string.routine_stop))
                        }
                    }
                }
            }

            if (upcoming.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.upcoming_tasks),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    )
                }
                items(upcoming, key = { it.id }) { te ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ScheduleCalculator.formatDisplayTime(te.plannedStartTime, settings.use24Hour),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = te.taskName,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${te.plannedDurationMin} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStopConfirm && execution != null) {
        AlertDialog(
            onDismissRequest = { showStopConfirm = false },
            title = { Text(stringResource(R.string.stop_routine_title)) },
            text = { Text(stringResource(R.string.stop_routine_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showStopConfirm = false
                    onStop(execution.execution.id)
                    onBack()
                }) {
                    Text(stringResource(R.string.routine_stop), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
