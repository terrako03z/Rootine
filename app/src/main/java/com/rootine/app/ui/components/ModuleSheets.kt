package com.rootine.app.ui.components

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.rootine.app.data.TaskAttachmentEntity
import com.rootine.app.domain.ScheduleCalculator
import com.rootine.app.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskModuleSheet(
    attachment: TaskAttachmentEntity,
    onDismiss: () -> Unit,
    onUpdateMemo: (String) -> Unit,
    onToggleChronometer: () -> Unit,
    onResetChronometer: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onReplaceMedia: (uri: String, fileName: String, mimeType: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = attachment.label,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                }
            }
            Spacer(Modifier.height(12.dp))

            when (attachment.type) {
                "memo" -> MemoModuleBody(
                    initialText = attachment.memoContent.orEmpty(),
                    onUpdateMemo = onUpdateMemo
                )
                "chronometer" -> ChronometerModuleBody(
                    attachment = attachment,
                    onToggle = onToggleChronometer,
                    onReset = onResetChronometer
                )
                "timer" -> TimerModuleBody(
                    attachment = attachment,
                    onToggle = onToggleTimer,
                    onReset = onResetTimer
                )
                "media" -> MediaModuleBody(
                    attachment = attachment,
                    onReplaceMedia = onReplaceMedia
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoModuleBody(
    initialText: String,
    onUpdateMemo: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    var editMode by remember { mutableStateOf(initialText.isBlank()) }

    LaunchedEffect(text) {
        delay(350L)
        if (text != initialText) {
            onUpdateMemo(text)
        }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalButton(
            onClick = { editMode = !editMode },
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Icon(
                imageVector = if (editMode) Icons.Rounded.Visibility else Icons.Rounded.Edit,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(if (editMode) "Aperçu" else "Éditer", maxLines = 1, softWrap = false)
        }
        if (editMode) {
            IconButton(onClick = { text += " **gras**" }) {
                Icon(Icons.Rounded.FormatBold, contentDescription = "Gras")
            }
            IconButton(onClick = { text += " *italique*" }) {
                Icon(Icons.Rounded.FormatItalic, contentDescription = "Italique")
            }
            IconButton(onClick = { text += "\n- élément" }) {
                Icon(Icons.Rounded.FormatListBulleted, contentDescription = "Liste")
            }
            IconButton(onClick = { text += "\n[ ] tâche" }) {
                Icon(Icons.Rounded.CheckBox, contentDescription = "Case à cocher")
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    if (editMode) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Saisissez votre note (**gras**, *italique*, - liste, [ ] case)…") },
            minLines = 6,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Sauvegarde automatique locale activée",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            MemoFormattedPreview(
                rawText = text.ifBlank { "Mémo vide. Touchez Éditer pour écrire." },
                onMemoChange = {
                    text = it
                    onUpdateMemo(it)
                },
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Composable
private fun ChronometerModuleBody(
    attachment: TaskAttachmentEntity,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(attachment.chronoRunning, attachment.chronoLastStartedAt) {
        while (attachment.chronoRunning) {
            nowMs = System.currentTimeMillis()
            delay(100L)
        }
    }

    val liveElapsedMs = if (attachment.chronoRunning && attachment.chronoLastStartedAt != null) {
        attachment.chronoElapsedMs + (nowMs - attachment.chronoLastStartedAt).coerceAtLeast(0L)
    } else {
        attachment.chronoElapsedMs
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = ScheduleCalculator.formatMillisChrono(liveElapsedMs),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (attachment.chronoRunning) "En cours" else "En pause",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onReset,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Réinitialiser", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = onToggle,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
        ) {
            Icon(
                if (attachment.chronoRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (attachment.chronoRunning) "Pause" else if (liveElapsedMs > 0) "Reprendre" else "Démarrer",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TimerModuleBody(
    attachment: TaskAttachmentEntity,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(attachment.timerRunning, attachment.timerLastStartedAt) {
        while (attachment.timerRunning) {
            nowMs = System.currentTimeMillis()
            delay(250L)
        }
    }

    val remainingSec = if (attachment.timerRunning && attachment.timerLastStartedAt != null) {
        val spent = ((nowMs - attachment.timerLastStartedAt) / 1000L).toInt().coerceAtLeast(0)
        (attachment.timerRemainingSec - spent).coerceAtLeast(0)
    } else {
        attachment.timerRemainingSec.coerceAtLeast(0)
    }
    val total = attachment.timerDurationSec.coerceAtLeast(1)
    val progress = remainingSec.toFloat() / total.toFloat()

    ExpressiveProgressRing(
        progress = progress,
        size = 210.dp,
        strokeWidth = 14.dp
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = ScheduleCalculator.formatSecondsClock(remainingSec.toLong()),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (remainingSec == 0) "Terminé" else "/ ${ScheduleCalculator.formatSecondsClock(total.toLong())}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(20.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onReset,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Réinitialiser", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = onToggle,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
        ) {
            Icon(
                if (attachment.timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (attachment.timerRunning) "Pause" else "Démarrer",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaModuleBody(
    attachment: TaskAttachmentEntity,
    onReplaceMedia: (uri: String, fileName: String, mimeType: String) -> Unit
) {
    val context = LocalContext.current
    val uriString = attachment.mediaUri
    val mime = attachment.mediaMimeType.orEmpty()

    val pickDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val resolvedMime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "media"
            onReplaceMedia(uri.toString(), name, resolvedMime)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val resolvedMime = context.contentResolver.getType(uri) ?: "image/*"
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "image"
            onReplaceMedia(uri.toString(), name, resolvedMime)
        }
    }

    val isAccessible = remember(uriString) {
        if (uriString.isNullOrBlank()) false
        else runCatching {
            val u = Uri.parse(uriString)
            context.contentResolver.openInputStream(u)?.use { true } ?: false
        }.getOrDefault(false)
    }

    if (!isAccessible || uriString.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (uriString.isNullOrBlank()) Icons.Rounded.PermMedia else Icons.Rounded.BrokenImage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (uriString.isNullOrBlank()) "Aucun fichier associé" else "Fichier local indisponible",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Sélectionnez une image, vidéo, audio ou document local.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Galerie", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            pickDocLauncher.launch(arrayOf("audio/*", "video/*", "image/*", "*/*"))
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Fichier", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        return
    }

    val uri = Uri.parse(uriString)
    when {
        mime.startsWith("image/") -> {
            AsyncImage(
                model = uri,
                contentDescription = attachment.mediaFileName ?: attachment.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(22.dp))
            )
        }
        mime.startsWith("video/") || mime.startsWith("audio/") -> {
            val isVideo = mime.startsWith("video/")
            val exoPlayer = remember(uriString) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(uri))
                    prepare()
                }
            }
            DisposableEffect(exoPlayer) {
                onDispose { exoPlayer.release() }
            }
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            if (isVideo) 640 else 280
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isVideo) 240.dp else 120.dp)
                    .clip(RoundedCornerShape(20.dp))
            )
        }
        else -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = attachment.mediaFileName ?: "Fichier local",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = mime,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledTonalIconButton(onClick = {
            pickDocLauncher.launch(arrayOf("audio/*", "video/*", "image/*", "*/*"))
        }) {
            Icon(Icons.Rounded.PermMedia, contentDescription = "Remplacer le média")
        }
        Text(
            text = attachment.mediaFileName ?: uri.lastPathSegment.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
    }
}
