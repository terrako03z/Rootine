package com.rootine.app.ui.screens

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.rootine.app.data.AppSettings
import com.rootine.app.data.ExecutionWithTasks
import com.rootine.app.data.RoutineFull
import com.rootine.app.domain.ScheduleCalculator
import com.rootine.app.ui.components.EmptyStateView
import com.rootine.app.ui.components.HeaderSurfaceStyle
import com.rootine.app.ui.components.RootineHeroBanner
import com.rootine.app.ui.components.RootineLanguages
import com.rootine.app.ui.components.RoutineSummaryCard
import com.rootine.app.ui.theme.RootinePalette
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    routines: List<RoutineFull>,
    activeExecution: ExecutionWithTasks?,
    settings: AppSettings,
    onCreateRoutine: () -> Unit,
    onOpenRoutine: (Long) -> Unit,
    onStartRoutine: (Long) -> Unit,
    onOpenActiveExecution: () -> Unit,
    onUpdateThemeMode: (String) -> Unit,
    onUpdatePaletteKey: (String) -> Unit,
    onUpdateHeaderSurface: (String) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val now = remember(routines, settings) { LocalDateTime.now() }
    val today = now.toLocalDate()
    val locale = remember(settings.languageCode) { RootineLanguages.toLocale(settings.languageCode) }
    val formattedDate = remember(today, locale) {
        today.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
            .replaceFirstChar { it.titlecase(locale) }
    }
    val isGlobalRestDay = today.dayOfWeek.value in settings.globalRestDays

    val activeRoutines = remember(routines) { routines.filter { it.routine.isEnabled && !it.routine.isPaused } }
    val pausedOrDisabled = remember(routines) { routines.filter { !it.routine.isEnabled || it.routine.isPaused } }
    val upcoming = remember(routines, settings.globalRestDaysCsv) {
        ScheduleCalculator.findNextRoutine(routines, now, settings.globalRestDays)
    }

    var showPaletteDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (routines.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onCreateRoutine,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.new_routine)) },
                    modifier = Modifier.testTag("home_fab_new_routine")
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Full-bleed atmospheric top hero banner (active task or next routine)
            item(key = "hero_banner") {
                RootineHeroBanner(
                    activeExecution = activeExecution,
                    upcoming = upcoming,
                    settings = settings,
                    dateText = formattedDate,
                    isGlobalRestDay = isGlobalRestDay,
                    onBannerClick = {
                        when {
                            activeExecution != null -> onOpenActiveExecution()
                            upcoming != null -> onOpenRoutine(upcoming.routineFull.routine.id)
                            else -> onCreateRoutine()
                        }
                    },
                    onPaletteClick = { showPaletteDialog = true },
                    onLanguageClick = onOpenLanguagePicker
                )
            }

            if (routines.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Spa,
                        title = stringResource(R.string.empty_routines_title),
                        subtitle = stringResource(R.string.empty_routines_subtitle),
                        ctaLabel = stringResource(R.string.create_first_routine),
                        onCtaClick = onCreateRoutine
                    )
                }
            } else {
                if (activeRoutines.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.active_routines_section),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)
                        )
                    }
                    items(activeRoutines, key = { "active_${it.routine.id}" }) { rf ->
                        RoutineSummaryCard(
                            routineFull = rf,
                            use24Hour = settings.use24Hour,
                            onOpenDetails = { onOpenRoutine(rf.routine.id) },
                            onStart = { onStartRoutine(rf.routine.id) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                if (pausedOrDisabled.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.paused_routines_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp)
                        )
                    }
                    items(pausedOrDisabled, key = { "inactive_${it.routine.id}" }) { rf ->
                        RoutineSummaryCard(
                            routineFull = rf,
                            use24Hour = settings.use24Hour,
                            onOpenDetails = { onOpenRoutine(rf.routine.id) },
                            onStart = { onStartRoutine(rf.routine.id) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showPaletteDialog) {
        AlertDialog(
            onDismissRequest = { showPaletteDialog = false },
            title = { Text(stringResource(R.string.settings_appearance)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            "system" to R.string.theme_system,
                            "light" to R.string.theme_light,
                            "dark" to R.string.theme_dark
                        ).forEachIndexed { idx, (key, labelRes) ->
                            SegmentedButton(
                                selected = settings.themeMode == key,
                                onClick = { onUpdateThemeMode(key) },
                                shape = SegmentedButtonDefaults.itemShape(idx, 3)
                            ) { Text(stringResource(labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RootinePalette.entries.forEach { pal ->
                            val selected = settings.paletteKey == pal.key
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onUpdatePaletteKey(pal.key) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(pal.previewColor)
                                        .border(
                                            width = if (selected) 3.dp else 0.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (settings.languageCode == "en") pal.labelEn else pal.labelFr,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_header_surface),
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HeaderSurfaceStyle.entries.forEach { surface ->
                            FilterChip(
                                selected = settings.headerSurface == surface.key,
                                onClick = { onUpdateHeaderSurface(surface.key) },
                                label = { Text(stringResource(surface.labelRes), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPaletteDialog = false }) {
                    Text("OK")
                }
            }
        )
    }
}
