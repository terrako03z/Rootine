package com.rootine.app.ui.screens

import android.os.Build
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.rootine.app.update.AppUpdater
import com.rootine.app.data.AppSettings
import com.rootine.app.ui.PermissionStatus
import com.rootine.app.ui.components.HeaderSurfaceStyle
import com.rootine.app.ui.components.RootineLanguages
import com.rootine.app.ui.components.WeekdayChipsRow
import com.rootine.app.ui.theme.JetBrainsMonoFamily
import com.rootine.app.ui.theme.RootinePalette
import com.rootine.app.update.AppUpdateConfig
import com.rootine.app.update.UpdateState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissions: PermissionStatus,
    onUpdateThemeMode: (String) -> Unit,
    onUpdateDynamicColor: (Boolean) -> Unit,
    onUpdatePaletteKey: (String) -> Unit,
    onUpdateHeaderSurface: (String) -> Unit,
    onUpdateUse24Hour: (Boolean) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onUpdateDefaultSound: (String) -> Unit,
    onUpdateDefaultVibration: (Boolean) -> Unit,
    onUpdateConfirmStop: (Boolean) -> Unit,
    onUpdateSaveHistory: (Boolean) -> Unit,
    onUpdateDefaultAutoAdvance: (Boolean) -> Unit,
    onUpdateGlobalRestDays: (Set<Int>) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    updateState: UpdateState,
    onUpdateAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.displayMedium
                )
            }

            // Appearance
            item {
                SettingsCard(title = stringResource(R.string.settings_appearance)) {
                    Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("system" to R.string.theme_system, "light" to R.string.theme_light, "dark" to R.string.theme_dark)
                            .forEachIndexed { idx, (key, res) ->
                                SegmentedButton(
                                    selected = settings.themeMode == key,
                                    onClick = { onUpdateThemeMode(key) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, 3)
                                ) { Text(stringResource(res), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Spacer(Modifier.height(10.dp))
                        SettingsSwitch(
                            title = stringResource(R.string.settings_dynamic_color),
                            checked = settings.dynamicColor,
                            onCheckedChange = onUpdateDynamicColor
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.settings_palette), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RootinePalette.entries.forEach { pal ->
                            val selected = settings.paletteKey == pal.key
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    onUpdatePaletteKey(pal.key)
                                    onUpdateDynamicColor(false)
                                }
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

                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.settings_header_surface), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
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

                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.settings_time_format), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = settings.use24Hour,
                            onClick = { onUpdateUse24Hour(true) },
                            label = { Text("24h (14:30)", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = !settings.use24Hour,
                            onClick = { onUpdateUse24Hour(false) },
                            label = { Text("12h (2:30 PM)", maxLines = 1, softWrap = false) }
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    val activeLang = RootineLanguages.byCode(settings.languageCode)
                    Surface(
                        onClick = onOpenLanguagePicker,
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .testTag("settings_language_selector")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = activeLang.flag, fontSize = 22.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeLang.nativeName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = activeLang.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(R.string.language_sheet_subtitle, RootineLanguages.all.size),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.UnfoldMore,
                                contentDescription = stringResource(R.string.settings_language),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Behavior defaults
            item {
                SettingsCard(title = stringResource(R.string.settings_defaults)) {
                    Text(stringResource(R.string.settings_sound_default), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "default" to R.string.sound_default,
                            "chime" to R.string.sound_chime,
                            "silent" to R.string.sound_silent
                        ).forEach { (k, labelRes) ->
                            FilterChip(
                                selected = settings.defaultSoundName == k,
                                onClick = { onUpdateDefaultSound(k) },
                                label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    SettingsSwitch(stringResource(R.string.settings_vibration_default), settings.defaultVibration, onUpdateDefaultVibration)
                    SettingsSwitch(stringResource(R.string.settings_confirm_stop), settings.confirmStop, onUpdateConfirmStop)
                    SettingsSwitch(stringResource(R.string.settings_save_history), settings.saveHistory, onUpdateSaveHistory)
                    SettingsSwitch(stringResource(R.string.settings_auto_advance), settings.defaultAutoAdvance, onUpdateDefaultAutoAdvance)
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.settings_rest_days), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    WeekdayChipsRow(
                        selectedDays = settings.globalRestDays,
                        onToggleDay = { d ->
                            val cur = settings.globalRestDays
                            onUpdateGlobalRestDays(if (d in cur) cur - d else cur + d)
                        }
                    )
                }
            }

            // Android Permissions
            item {
                SettingsCard(title = stringResource(R.string.settings_permissions)) {
                    PermissionRow(
                        title = stringResource(R.string.perm_notifications),
                        granted = permissions.notificationsGranted,
                        onRequest = onRequestNotificationPermission
                    )
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    PermissionRow(
                        title = stringResource(R.string.perm_exact_alarms),
                        granted = permissions.exactAlarmsGranted,
                        onRequest = onRequestExactAlarmPermission
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.perm_battery_note),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Local JSON backup via SAF
            item {
                SettingsCard(title = stringResource(R.string.settings_backup)) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onExportJson,
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("settings_export_json_button")
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.export_json),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onImportJson,
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("settings_import_json_button")
                        ) {
                            Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.import_json),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // GitHub Releases Auto-Updater
            item {
                SettingsCard(title = stringResource(R.string.settings_updates)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.updates_current_version_full,
                                    BuildConfig.VERSION_NAME,
                                    BuildConfig.VERSION_CODE
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.updates_repo_hint,
                                    "${AppUpdateConfig.GITHUB_OWNER}/${AppUpdateConfig.GITHUB_REPO}"
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(Modifier.padding(vertical = 10.dp))

                    SettingsSwitch(
                        title = stringResource(R.string.updates_auto_check),
                        checked = settings.autoCheckUpdates,
                        onCheckedChange = onUpdateAutoCheckUpdates
                    )

                    Spacer(Modifier.height(10.dp))

                    val isChecking = updateState is UpdateState.Checking
                    Button(
                        onClick = onCheckForUpdates,
                        enabled = !isChecking && updateState !is UpdateState.Downloading,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("settings_check_updates_button")
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.updates_checking),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Icon(Icons.Rounded.SystemUpdate, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.updates_check_button),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { AppUpdater.openReleasePage(context, AppUpdateConfig.RELEASES_PAGE_URL) },
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_releases_button")
                    ) {
                        Text(
                            text = stringResource(R.string.updates_open_releases_page),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    when (updateState) {
                        is UpdateState.UpToDate -> {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (!updateState.latestTag.isNullOrBlank()) {
                                    stringResource(R.string.updates_up_to_date_with_tag, updateState.latestTag)
                                } else {
                                    stringResource(R.string.updates_no_releases_yet)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        is UpdateState.Error -> {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.updates_error, updateState.message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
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
private fun SettingsSwitch(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, onRequest: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(if (granted) R.string.perm_granted else R.string.perm_denied),
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
        if (!granted) {
            OutlinedButton(onClick = onRequest) {
                Text(stringResource(R.string.perm_request))
            }
        }
    }
}
