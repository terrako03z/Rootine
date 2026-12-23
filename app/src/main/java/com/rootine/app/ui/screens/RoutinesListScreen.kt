package com.rootine.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.rootine.app.data.AppSettings
import com.rootine.app.data.RoutineFull
import com.rootine.app.ui.components.EmptyStateView
import com.rootine.app.ui.components.RoutineSummaryCard

private enum class RoutineFilter(val labelRes: Int) {
    ALL(R.string.filter_all),
    ACTIVE(R.string.filter_active),
    PAUSED(R.string.filter_paused),
    DISABLED(R.string.filter_disabled)
}

@Composable
fun RoutinesListScreen(
    routines: List<RoutineFull>,
    settings: AppSettings,
    onCreateRoutine: () -> Unit,
    onOpenRoutine: (Long) -> Unit,
    onEditRoutine: (Long) -> Unit,
    onStartRoutine: (Long) -> Unit,
    onDuplicateRoutine: (Long) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onToggleEnabled: (Long, Boolean) -> Unit,
    onTogglePaused: (Long, Boolean) -> Unit,
    onSwapOrder: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(RoutineFilter.ALL) }
    var routineToDelete by remember { mutableStateOf<RoutineFull?>(null) }

    val filtered = remember(routines, query, filter) {
        routines.filter { rf ->
            val r = rf.routine
            val matchesQuery = query.isBlank() ||
                r.name.contains(query, ignoreCase = true) ||
                (r.description?.contains(query, ignoreCase = true) == true)
            val matchesFilter = when (filter) {
                RoutineFilter.ALL -> true
                RoutineFilter.ACTIVE -> r.isEnabled && !r.isPaused
                RoutineFilter.PAUSED -> r.isPaused
                RoutineFilter.DISABLED -> !r.isEnabled
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateRoutine,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.new_routine)) },
                modifier = Modifier.testTag("routines_fab_add")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.nav_routines),
                    style = MaterialTheme.typography.displayMedium
                )
            }

            if (routines.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.search_routines_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routines_search_input")
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RoutineFilter.entries.size) { index ->
                            val item = RoutineFilter.entries[index]
                            FilterChip(
                                selected = filter == item,
                                onClick = { filter = item },
                                label = { Text(stringResource(item.labelRes)) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.ListAlt,
                        title = if (routines.isEmpty()) {
                            stringResource(R.string.empty_routines_title)
                        } else {
                            "Aucun résultat"
                        },
                        subtitle = if (routines.isEmpty()) {
                            stringResource(R.string.empty_routines_subtitle)
                        } else {
                            "Modifiez votre recherche ou le filtre sélectionné."
                        },
                        ctaLabel = if (routines.isEmpty()) stringResource(R.string.create_first_routine) else null,
                        onCtaClick = if (routines.isEmpty()) onCreateRoutine else null
                    )
                }
            } else {
                itemsIndexed(filtered, key = { _, rf -> rf.routine.id }) { index, rf ->
                    val r = rf.routine
                    var menuExpanded by remember { mutableStateOf(false) }

                    RoutineSummaryCard(
                        routineFull = rf,
                        use24Hour = settings.use24Hour,
                        onOpenDetails = { onOpenRoutine(r.id) },
                        onStart = { onStartRoutine(r.id) },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = r.isEnabled,
                                    onCheckedChange = { onToggleEnabled(r.id, it) },
                                    modifier = Modifier.testTag("toggle_routine_${r.id}")
                                )
                                Box {
                                    IconButton(onClick = { menuExpanded = true }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "Options")
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.start_now)) },
                                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                            enabled = rf.orderedTasks.isNotEmpty(),
                                            onClick = {
                                                menuExpanded = false
                                                onStartRoutine(r.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (r.isPaused) stringResource(R.string.resume)
                                                    else stringResource(R.string.action_pause)
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    if (r.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                                    null
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onTogglePaused(r.id, !r.isPaused)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_edit)) },
                                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                            onClick = {
                                                menuExpanded = false
                                                onEditRoutine(r.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_duplicate)) },
                                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                            onClick = {
                                                menuExpanded = false
                                                onDuplicateRoutine(r.id)
                                            }
                                        )
                                        if (filter == RoutineFilter.ALL && query.isBlank() && index > 0) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.action_move_up)) },
                                                leadingIcon = { Icon(Icons.Rounded.ArrowUpward, null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onSwapOrder(r.id, filtered[index - 1].routine.id)
                                                }
                                            )
                                        }
                                        if (filter == RoutineFilter.ALL && query.isBlank() && index < filtered.lastIndex) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.action_move_down)) },
                                                leadingIcon = { Icon(Icons.Rounded.ArrowDownward, null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onSwapOrder(r.id, filtered[index + 1].routine.id)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_delete)) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.Delete,
                                                    null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                routineToDelete = rf
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    routineToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { routineToDelete = null },
            title = { Text(stringResource(R.string.delete_routine_title)) },
            text = { Text(stringResource(R.string.delete_routine_message, target.routine.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRoutine(target.routine.id)
                        routineToDelete = null
                    }
                ) {
                    Text(
                        stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { routineToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
