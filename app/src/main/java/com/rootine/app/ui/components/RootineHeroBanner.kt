package com.rootine.app.ui.components

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.rootine.app.data.AppSettings
import com.rootine.app.data.ExecutionWithTasks
import com.rootine.app.domain.ScheduleCalculator
import com.rootine.app.domain.UpcomingRoutineInfo
import com.rootine.app.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter

@Composable
fun RootineHeroBanner(
    activeExecution: ExecutionWithTasks?,
    upcoming: UpcomingRoutineInfo?,
    settings: AppSettings,
    dateText: String,
    isGlobalRestDay: Boolean,
    onBannerClick: () -> Unit,
    onPaletteClick: () -> Unit,
    onLanguageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = remember(settings.languageCode) {
        RootineLanguages.toLocale(settings.languageCode)
    }
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prev = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (prev != null) controller.isAppearanceLightStatusBars = prev
        }
    }

    // Live ticker when an execution is running so remaining task time counts down in real time
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeExecution?.execution?.id, activeExecution?.execution?.status) {
        while (activeExecution?.execution?.status == "running") {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Derive deep rich atmospheric tones matching the active/upcoming routine or app palette
    val baseAccent = when {
        activeExecution != null -> RootineIcons.parseColorHex(
            activeExecution.execution.routineColorHex,
            Color(0xFF00B8C4)
        )
        upcoming != null -> RootineIcons.parseColorHex(
            upcoming.routineFull.routine.colorHex,
            Color(0xFF00B8C4)
        )
        else -> MaterialTheme.colorScheme.primary
    }

    // Rich dark oceanic/teal-tinted backdrop inspired directly by the Vector Actif card
    val bgTop = remember(baseAccent) { lerp(Color(0xFF021F24), baseAccent, 0.22f) }
    val bgBottom = remember(baseAccent) { lerp(Color(0xFF053840), baseAccent, 0.34f) }
    val brightAccent = remember(baseAccent) { lerp(baseAccent, Color(0xFF8CF2F7), 0.72f) }
    val mutedTitle = remember(brightAccent) { brightAccent.copy(alpha = 0.56f) }
    val squircleFill = remember(brightAccent) { brightAccent.copy(alpha = 0.16f) }

    // Determine banner mode & copy
    val heroIcon: ImageVector
    val titleMuted: String
    val titleBold: String
    val metaLine: String
    val topCaption: String
    val progressFraction: Float?

    if (activeExecution != null) {
        val ex = activeExecution.execution
        val ordered = activeExecution.orderedTasks
        val idx = ex.currentTaskIndex.coerceIn(0, (ordered.size - 1).coerceAtLeast(0))
        val task = ordered.getOrNull(idx)
        val isPaused = ex.status == "paused"

        heroIcon = if (isPaused) Icons.Rounded.Pause else Icons.Rounded.Timer
        titleMuted = ex.routineName
        titleBold = stringResource(
            if (isPaused) R.string.hero_status_paused else R.string.hero_status_active
        )

        val elapsedSec = if (task?.startedAt != null) {
            val ref = if (isPaused && ex.pausedAt != null) ex.pausedAt else nowMs
            ((ref - task.startedAt) / 1000L).coerceAtLeast(0L)
        } else 0L
        val plannedSec = ((task?.plannedDurationMin ?: 1) * 60L).coerceAtLeast(1L)
        val remainingSec = (plannedSec - elapsedSec).coerceAtLeast(0L)
        val remainingStr = ScheduleCalculator.formatSecondsClock(remainingSec)
        val taskName = task?.taskName.orEmpty()

        topCaption = dateText.uppercase(locale)
        metaLine = "$taskName · ${idx + 1}/${ordered.size} · $remainingStr"
        progressFraction = (elapsedSec.toFloat() / plannedSec.toFloat()).coerceIn(0f, 1f)
    } else if (upcoming != null) {
        val r = upcoming.routineFull.routine
        heroIcon = RootineIcons.byKey(r.iconKey)
        val countdownBold = when {
            upcoming.minutesUntil < 1L -> stringResource(R.string.hero_status_now)
            upcoming.minutesUntil < 60L -> stringResource(R.string.hero_status_in_min, upcoming.minutesUntil)
            upcoming.isToday -> {
                val h = upcoming.minutesUntil / 60L
                val m = (upcoming.minutesUntil % 60L).toString().padStart(2, '0')
                stringResource(R.string.hero_status_in_hm, h, m)
            }
            else -> upcoming.triggerDateTime.toLocalDate()
                .format(DateTimeFormatter.ofPattern("EEE d MMM", locale))
        }
        val startFormatted = ScheduleCalculator.formatDisplayTime(r.startTime, settings.use24Hour)
        val endFormatted = ScheduleCalculator.formatDisplayTime(r.endTime, settings.use24Hour)
        val taskCount = upcoming.routineFull.orderedTasks.size
        val tasksLabel = stringResource(R.string.hero_tasks_count, taskCount)
        val restDayCaps = stringResource(R.string.hero_rest_day_caps)

        topCaption = buildString {
            append(dateText.uppercase(locale))
            if (isGlobalRestDay) {
                append(" · ")
                append(restDayCaps)
            }
        }
        titleMuted = r.name
        titleBold = countdownBold
        metaLine = "$startFormatted–$endFormatted · $tasksLabel · ${r.plannedDurationMin} min"
        progressFraction = null
    } else {
        heroIcon = Icons.Rounded.Check
        topCaption = dateText.uppercase(locale)
        titleMuted = "Rootine"
        titleBold = stringResource(R.string.hero_status_active)
        metaLine = stringResource(R.string.hero_empty_meta)
        progressFraction = null
    }

    val bannerShape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(bannerShape)
            .background(
                Brush.verticalGradient(colors = listOf(bgTop, bgBottom))
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = brightAccent),
                onClick = onBannerClick
            )
            .testTag("home_hero_banner")
    ) {
        // Selected animated header surface theme (Snow, Maze, Circuit, Code rain, Still)
        HeaderSurfaceOverlay(
            surfaceKey = settings.headerSurface,
            accentColor = brightAccent,
            modifier = Modifier.matchParentSize()
        )

        // Foreground content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 12.dp, top = 26.dp, bottom = 22.dp)
        ) {
            Text(
                text = topCaption,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    letterSpacing = 1.2.sp
                ),
                color = brightAccent.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rounded squircle icon badge (exact Vector Actif proportion)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = squircleFill,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = heroIcon,
                            contentDescription = null,
                            tint = brightAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(Modifier.width(16.dp))

                // Two-tone headline + monospace metadata line
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = mutedTitle,
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append(titleMuted)
                            }
                            append(" ")
                            withStyle(
                                SpanStyle(
                                    color = brightAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append(titleBold)
                            }
                        },
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 26.sp,
                            lineHeight = 30.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.sp,
                            letterSpacing = 0.2.sp
                        ),
                        color = brightAccent.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (progressFraction != null) {
                        Spacer(Modifier.height(10.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .height(4.dp)
                        ) {
                            drawRoundRect(
                                color = brightAccent.copy(alpha = 0.20f),
                                size = size,
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                            drawRoundRect(
                                color = brightAccent,
                                size = Size(size.width * progressFraction, size.height),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }

                // Right vertical quick-action stack (Palette + Globe matching reference)
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = onPaletteClick,
                        modifier = Modifier.testTag("hero_palette_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Palette",
                            tint = brightAccent.copy(alpha = 0.92f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onLanguageClick,
                        modifier = Modifier.testTag("hero_language_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = "Langue",
                            tint = brightAccent.copy(alpha = 0.92f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
