package com.gopakpak.learn.ui.screens

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity
import com.gopakpak.learn.data.local.CustomPuzzleRecordEntity
import com.gopakpak.learn.data.local.CustomPuzzleSessionEntity
import com.gopakpak.learn.puzzle.CustomPuzzleStorage
import com.gopakpak.learn.puzzle.PuzzleBitmapSlicer
import com.gopakpak.learn.puzzle.PuzzleDifficultyPreset
import com.gopakpak.learn.puzzle.PuzzleThumbnailCache
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplSectionTitle
import com.gopakpak.learn.ui.theme.LocalGplColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomPuzzleHubAndEditor(
    photos: List<CustomPuzzlePhotoEntity>,
    records: List<CustomPuzzleRecordEntity>,
    sessions: List<CustomPuzzleSessionEntity>,
    onPlaySfx: (GplSfx) -> Unit,
    onSavePhoto: (CustomPuzzlePhotoEntity) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onStartPlay: (photo: CustomPuzzlePhotoEntity, mode: PuzzlePlayMode, cols: Int, rows: Int) -> Unit,
    onNotice: (String) -> Unit
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var stagedEditPath by rememberSaveable { mutableStateOf<String?>(null) }
    var stagedSourceType by rememberSaveable { mutableStateOf("GALLERY") }
    var decodingImage by remember { mutableStateOf(false) }
    var tempCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var photoToDelete by remember { mutableStateOf<CustomPuzzlePhotoEntity?>(null) }
    var photoToLaunch by remember { mutableStateOf<CustomPuzzlePhotoEntity?>(null) }
    var showHistoryDialog by rememberSaveable { mutableStateOf(false) }

    fun handlePickedUri(uri: Uri, sourceType: String) {
        decodingImage = true
        scope.launch {
            try {
                val staged = CustomPuzzleStorage.stageUriForEditor(context, uri)
                if (staged != null) {
                    CustomPuzzleStorage.deleteStagedEditorFile(stagedEditPath)
                    stagedSourceType = sourceType
                    stagedEditPath = staged
                } else {
                    onNotice("Foto tidak dapat dibuka. Pastikan berkas gambar valid.")
                }
            } finally {
                decodingImage = false
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            handlePickedUri(uri, "GALLERY")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val file = tempCameraFilePath?.let(::File)
        tempCameraFilePath = null
        if (ok && file != null && file.exists() && file.length() > 0L) {
            decodingImage = true
            scope.launch {
                try {
                    val uri = Uri.fromFile(file)
                    val staged = CustomPuzzleStorage.stageUriForEditor(context, uri)
                    if (staged != null) {
                        CustomPuzzleStorage.deleteStagedEditorFile(stagedEditPath)
                        stagedSourceType = "CAMERA"
                        stagedEditPath = staged
                    } else {
                        onNotice("Foto kamera gagal diproses. Silakan coba lagi.")
                    }
                } finally {
                    runCatching { file.delete() }
                    decodingImage = false
                }
            }
        } else {
            runCatching { file?.delete() }
        }
    }

    val activeEditPath = stagedEditPath
    if (activeEditPath != null) {
        CustomPhotoCropEditor(
            stagedImagePath = activeEditPath,
            sourceType = stagedSourceType,
            defaultTitle = "Foto Puzzle #${photos.size + 1}",
            onPlaySfx = onPlaySfx,
            onInvalidSource = {
                CustomPuzzleStorage.deleteStagedEditorFile(activeEditPath)
                stagedEditPath = null
                onNotice("Berkas sementara foto tidak ditemukan. Silakan pilih foto lagi.")
            },
            onCancel = {
                CustomPuzzleStorage.deleteStagedEditorFile(activeEditPath)
                stagedEditPath = null
            },
            onSave = { title, mode, cols, rows, zoom, panX, panY, startImmediately, onFailure ->
                scope.launch {
                    val saved = CustomPuzzleStorage.saveCroppedPhotoFromPath(
                        context = context,
                        stagedFilePath = activeEditPath,
                        zoom = zoom,
                        panXFraction = panX,
                        panYFraction = panY
                    )
                    if (saved == null) {
                        onFailure()
                        onNotice("Gagal menyimpan foto ke penyimpanan lokal.")
                        return@launch
                    }
                    val entity = CustomPuzzlePhotoEntity(
                        photoId = saved.photoId,
                        title = title.trim().ifBlank { "Foto Puzzle #${photos.size + 1}" }.take(40),
                        imagePath = saved.imagePath,
                        thumbPath = saved.thumbPath,
                        sourceType = stagedSourceType,
                        defaultMode = mode.name,
                        defaultCols = cols,
                        defaultRows = rows
                    )
                    onSavePhoto(entity)
                    CustomPuzzleStorage.deleteStagedEditorFile(activeEditPath)
                    stagedEditPath = null
                    onPlaySfx(GplSfx.CORRECT)
                    if (startImmediately) {
                        onStartPlay(entity, mode, cols, rows)
                    } else {
                        onNotice("Foto \"${entity.title}\" tersimpan secara lokal.")
                    }
                }
            }
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("cp_hub_list")
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "📷 Puzzle Gambar Sendiri",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Pilih foto dari galeri atau kamera, potong sesuai selera, lalu susun offline sebagai Sliding Puzzle atau Jigsaw Klasik.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "🔒 Offline Privat • ${photos.size} Foto Tersimpan",
                                style = MaterialTheme.typography.labelMedium,
                                color = gplColors.gold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                enabled = !decodingImage,
                                onClick = {
                                    onPlaySfx(GplSfx.TAP)
                                    runCatching {
                                        galleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }.onFailure {
                                        onNotice("Pemilih foto tidak tersedia di perangkat ini.")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = gplColors.gold,
                                    contentColor = gplColors.navy
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("cp_pick_gallery_btn")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pilih dari Galeri")
                            }
                            OutlinedButton(
                                enabled = !decodingImage,
                                onClick = {
                                    onPlaySfx(GplSfx.TAP)
                                    try {
                                        val (file, uri) = CustomPuzzleStorage.createTempCameraCaptureUri(context)
                                        tempCameraFilePath = file.absolutePath
                                        cameraLauncher.launch(uri)
                                    } catch (_: ActivityNotFoundException) {
                                        tempCameraFilePath?.let { File(it).delete() }
                                        tempCameraFilePath = null
                                        onNotice("Kamera tidak tersedia di perangkat ini. Pilih foto dari galeri.")
                                    } catch (_: Exception) {
                                        tempCameraFilePath?.let { File(it).delete() }
                                        tempCameraFilePath = null
                                        onNotice("Tidak dapat membuka kamera. Pilih foto dari galeri.")
                                    }
                                },
                                border = BorderStroke(1.dp, gplColors.gold),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("cp_take_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ambil Foto Kamera", color = Color.White)
                            }
                        }
                        if (decodingImage) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = gplColors.gold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Memuat foto...", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                GplSectionTitle(
                    title = "Koleksi Foto Saya (${photos.size})",
                    actionLabel = if (sessions.isNotEmpty()) "Riwayat (${sessions.size})" else null,
                    onActionClick = if (sessions.isNotEmpty()) {
                        { showHistoryDialog = true }
                    } else null
                )
            }
        }

        if (photos.isEmpty()) {
            item {
                GplCenteredContainer {
                    GplEmptyState(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "Belum Ada Foto Pribadi",
                        message = "Ketuk \"Pilih dari Galeri\" atau \"Ambil Foto Kamera\" untuk membuat puzzle dari foto Anda sendiri."
                    )
                }
            }
        } else {
            items(photos, key = { it.photoId }) { photo ->
                val photoRecords = remember(records, photo.photoId) {
                    records.filter { it.photoId == photo.photoId }
                }
                val bestTime = remember(photoRecords) {
                    photoRecords.mapNotNull { it.bestTimeSeconds }.minOrNull()
                }
                val bestMoves = remember(photoRecords) {
                    photoRecords.mapNotNull { it.bestMoves }.minOrNull()
                }
                val totalCompletions = remember(photoRecords) {
                    photoRecords.sumOf { it.completions }
                }
                val thumbBmp by produceState<ImageBitmap?>(initialValue = null, photo.thumbPath, photo.imagePath) {
                    val path = withContext(Dispatchers.IO) {
                        File(photo.thumbPath).takeIf { it.exists() }?.absolutePath
                            ?: File(photo.imagePath).takeIf { it.exists() }?.absolutePath
                    }
                    value = if (path != null) {
                        PuzzleBitmapSlicer.loadLocalThumbnail(filePath = path, targetPx = 256)
                    } else {
                        null
                    }
                }
                val defaultMode = runCatching { PuzzlePlayMode.valueOf(photo.defaultMode) }
                    .getOrDefault(PuzzlePlayMode.SLIDING)

                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.2.dp, gplColors.gold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cp_photo_card_${photo.photoId}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(gplColors.surfaceAlt)
                                ) {
                                    val localThumb = thumbBmp
                                    if (localThumb != null) {
                                        Image(
                                            bitmap = localThumb,
                                            contentDescription = photo.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription = photo.title,
                                            tint = gplColors.textSecondary
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = photo.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = gplColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val srcLabel = if (photo.sourceType == "CAMERA") "Kamera" else "Galeri"
                                    Text(
                                        text = "$srcLabel • ${defaultMode.label} ${photo.defaultCols}×${photo.defaultRows} • $totalCompletions× selesai",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = gplColors.textSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = gplColors.surfaceAlt) {
                                            Text(
                                                text = "⏱️ ${bestTime?.let { CustomPuzzleStorage.formatDuration(it) } ?: "-"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = gplColors.textPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(shape = RoundedCornerShape(8.dp), color = gplColors.surfaceAlt) {
                                            Text(
                                                text = "👣 ${bestMoves?.let { "$it langkah" } ?: "-"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = gplColors.textPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        onPlaySfx(GplSfx.TAP)
                                        photoToLaunch = photo
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = gplColors.actionContainer,
                                        contentColor = gplColors.onActionContainer
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("cp_play_${photo.photoId}")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mainkan")
                                }
                                IconButton(
                                    onClick = {
                                        onPlaySfx(GplSfx.TAP)
                                        photoToDelete = photo
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("cp_delete_${photo.photoId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus ${photo.title}",
                                        tint = gplColors.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

    }

    photoToLaunch?.let { photo ->
        LaunchCustomPuzzleDialog(
            photo = photo,
            records = records.filter { it.photoId == photo.photoId },
            onDismiss = { photoToLaunch = null },
            onStart = { mode, cols, rows ->
                photoToLaunch = null
                onStartPlay(photo, mode, cols, rows)
            }
        )
    }

    photoToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { photoToDelete = null },
            containerColor = gplColors.surface,
            title = { Text("Hapus Foto Ini?", color = gplColors.textPrimary) },
            text = {
                Text(
                    text = "Foto \"${target.title}\" beserta rekor dan riwayat sesinya akan dihapus dari penyimpanan perangkat. Foto lain dan Puzzle Budaya Pakpak tetap aman.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = gplColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        PuzzleThumbnailCache.invalidatePrefix("file:${target.thumbPath}")
                        PuzzleThumbnailCache.invalidatePrefix("file:${target.imagePath}")
                        onDeletePhoto(target.photoId)
                        photoToDelete = null
                        onNotice("Foto \"${target.title}\" telah dihapus.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = gplColors.error, contentColor = Color.White),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cp_confirm_delete_btn")
                ) {
                    Text("Hapus Foto")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { photoToDelete = null },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cp_cancel_delete_btn")
                ) {
                    Text("Batal")
                }
            }
        )
    }

    if (showHistoryDialog) {
        val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("id-ID")) }
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            containerColor = gplColors.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = gplColors.gold)
                    Spacer(Modifier.width(8.dp))
                    Text("Riwayat Sesi Foto", color = gplColors.textPrimary)
                }
            },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(320.dp)
                ) {
                    items(sessions.take(30), key = { it.sessionId }) { s ->
                        val statusLabel = when (s.status) {
                            "COMPLETED" -> "Selesai"
                            "RESTARTED" -> "Diacak Ulang"
                            else -> "Keluar"
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = gplColors.surfaceAlt,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${s.photoTitle} • ${s.mode} ${s.cols}×${s.rows}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.textPrimary
                                )
                                Text(
                                    text = "$statusLabel • ${CustomPuzzleStorage.formatDuration(s.elapsedSeconds)} • ${s.moves} langkah • ${dateFmt.format(Date(s.finishedAt))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = gplColors.textSecondary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showHistoryDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Tutup")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LaunchCustomPuzzleDialog(
    photo: CustomPuzzlePhotoEntity,
    records: List<CustomPuzzleRecordEntity>,
    onDismiss: () -> Unit,
    onStart: (PuzzlePlayMode, Int, Int) -> Unit
) {
    val gplColors = LocalGplColors.current
    var mode by remember(photo.photoId) {
        mutableStateOf(
            runCatching { PuzzlePlayMode.valueOf(photo.defaultMode) }.getOrDefault(PuzzlePlayMode.SLIDING)
        )
    }
    var cols by remember(photo.photoId) { mutableIntStateOf(photo.defaultCols.coerceIn(2, 7)) }
    var rows by remember(photo.photoId) { mutableIntStateOf(photo.defaultRows.coerceIn(2, 7)) }
    val activeRecord = remember(records, mode, cols, rows) {
        records.firstOrNull { it.mode == mode.name && it.cols == cols && it.rows == rows }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = gplColors.surface,
        title = { Text("Mainkan: ${photo.title}", color = gplColors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mode Permainan:", style = MaterialTheme.typography.labelMedium, color = gplColors.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PuzzlePlayMode.entries.forEach { m ->
                        val selected = mode == m
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) gplColors.actionContainer else gplColors.surfaceAlt,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { mode = m }
                                .testTag("cp_launch_mode_${m.name}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(
                                    text = m.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) gplColors.onActionContainer else gplColors.textPrimary
                                )
                            }
                        }
                    }
                }
                Text("Ukuran Papan (${cols}×${rows}):", style = MaterialTheme.typography.labelMedium, color = gplColors.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PuzzleDifficultyPreset.entries.forEach { preset ->
                        val selected = cols == preset.gridSize && rows == preset.gridSize
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) gplColors.gold else gplColors.surfaceAlt,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    cols = preset.gridSize
                                    rows = preset.gridSize
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = "${preset.gridSize}×${preset.gridSize}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) gplColors.navy else gplColors.textPrimary
                                )
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Kolom: $cols", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                enabled = cols > 2,
                                onClick = { cols-- },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) { Text("-") }
                            OutlinedButton(
                                enabled = cols < 7,
                                onClick = { cols++ },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) { Text("+") }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Baris: $rows", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                enabled = rows > 2,
                                onClick = { rows-- },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) { Text("-") }
                            OutlinedButton(
                                enabled = rows < 7,
                                onClick = { rows++ },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) { Text("+") }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = gplColors.surfaceAlt,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Rekor ${mode.label} ${cols}×${rows}:",
                            style = MaterialTheme.typography.labelSmall,
                            color = gplColors.textSecondary
                        )
                        Text(
                            text = "⏱️ Waktu: ${activeRecord?.bestTimeSeconds?.let { CustomPuzzleStorage.formatDuration(it) } ?: "-"}   •   👣 Langkah: ${activeRecord?.bestMoves ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = gplColors.textPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(mode, cols, rows) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = gplColors.actionContainer,
                    contentColor = gplColors.onActionContainer
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cp_launch_start_btn")
            ) {
                Text("Mulai Susun")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomPhotoCropEditor(
    stagedImagePath: String,
    sourceType: String,
    defaultTitle: String,
    onPlaySfx: (GplSfx) -> Unit,
    onInvalidSource: () -> Unit = {},
    onCancel: () -> Unit,
    onSave: (
        title: String,
        mode: PuzzlePlayMode,
        cols: Int,
        rows: Int,
        zoom: Float,
        panX: Float,
        panY: Float,
        startImmediately: Boolean,
        onFailure: () -> Unit
    ) -> Unit
) {
    val gplColors = LocalGplColors.current
    var title by rememberSaveable { mutableStateOf(defaultTitle) }
    var mode by rememberSaveable { mutableStateOf(PuzzlePlayMode.SLIDING) }
    var cols by rememberSaveable { mutableIntStateOf(3) }
    var rows by rememberSaveable { mutableIntStateOf(3) }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var panX by rememberSaveable { mutableFloatStateOf(0f) }
    var panY by rememberSaveable { mutableFloatStateOf(0f) }
    var saving by remember { mutableStateOf(false) }

    var loadedBitmap by remember(stagedImagePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(stagedImagePath) {
        val decoded = CustomPuzzleStorage.decodeStagedEditorBitmap(stagedImagePath)
        if (decoded == null) {
            onInvalidSource()
        } else {
            loadedBitmap = decoded
        }
    }

    DisposableEffect(stagedImagePath) {
        onDispose {
            loadedBitmap = null
        }
    }

    val previewImageBitmap = remember(loadedBitmap) {
        loadedBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    BackHandler(enabled = !saving, onBack = onCancel)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("cp_editor_list")
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                    border = BorderStroke(1.2.dp, gplColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "✂️ Atur Potongan & Grid Foto (${if (sourceType == "CAMERA") "Kamera" else "Galeri"})",
                            style = MaterialTheme.typography.titleMedium,
                            color = gplColors.textPrimary
                        )
                        Text(
                            text = "Geser atau cubit gambar untuk mengatur fokus puzzle sebelum bermain.",
                            style = MaterialTheme.typography.bodySmall,
                            color = gplColors.textSecondary
                        )
                        Spacer(Modifier.height(10.dp))

                        val activeBitmap = loadedBitmap
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .border(2.dp, gplColors.gold, RoundedCornerShape(16.dp))
                                .then(
                                    if (activeBitmap != null && !activeBitmap.isRecycled) {
                                        Modifier.pointerInput(activeBitmap) {
                                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                                zoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                                panX = (panX + pan.x / (size.width * 0.45f)).coerceIn(-1f, 1f)
                                                panY = (panY + pan.y / (size.height * 0.45f)).coerceIn(-1f, 1f)
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("cp_crop_viewport")
                        ) {
                            if (activeBitmap != null && !activeBitmap.isRecycled && previewImageBitmap != null) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val srcRect = CustomPuzzleStorage.computeSquareCropRect(
                                        srcWidth = activeBitmap.width,
                                        srcHeight = activeBitmap.height,
                                        zoom = zoom,
                                        panXFraction = panX,
                                        panYFraction = panY
                                    )
                                    drawImage(
                                        image = previewImageBitmap,
                                        srcOffset = IntOffset(srcRect.left, srcRect.top),
                                        srcSize = IntSize(srcRect.width(), srcRect.height()),
                                        dstOffset = IntOffset.Zero,
                                        dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
                                    )
                                    // Grid overlay guide
                                    val lineColor = Color.White.copy(alpha = 0.55f)
                                    for (c in 1 until cols) {
                                        val x = size.width * (c.toFloat() / cols)
                                        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2f)
                                    }
                                    for (r in 1 until rows) {
                                        val y = size.height * (r.toFloat() / rows)
                                        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
                                    }
                                }
                            } else {
                                CircularProgressIndicator(
                                    color = gplColors.brandAccent,
                                    modifier = Modifier.testTag("cp_crop_loading")
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Perbesar: ${"%.1f".format(zoom)}×", style = MaterialTheme.typography.labelMedium, color = gplColors.textPrimary)
                            TextButton(
                                onClick = {
                                    zoom = 1f
                                    panX = 0f
                                    panY = 0f
                                }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset Posisi")
                            }
                        }
                        Slider(
                            value = zoom,
                            onValueChange = { zoom = it },
                            valueRange = 1f..4f
                        )

                        val focusManager = LocalFocusManager.current
                        val keyboardController = LocalSoftwareKeyboardController.current
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(40) },
                            label = { Text("Judul Foto Puzzle") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cp_title_input")
                        )

                        Spacer(Modifier.height(10.dp))
                        Text("Mode Awal:", style = MaterialTheme.typography.labelMedium, color = gplColors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PuzzlePlayMode.entries.forEach { m ->
                                val selected = mode == m
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) gplColors.actionContainer else gplColors.surfaceAlt,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            onPlaySfx(GplSfx.TAP)
                                            mode = m
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                        Text(
                                            text = m.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) gplColors.onActionContainer else gplColors.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        var showCustomStepper by rememberSaveable { mutableStateOf(false) }
                        Spacer(Modifier.height(10.dp))
                        Text("Ukuran Papan (${cols}×${rows}):", style = MaterialTheme.typography.labelMedium, color = gplColors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PuzzleDifficultyPreset.entries.forEach { preset ->
                                val selected = cols == preset.gridSize && rows == preset.gridSize
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) gplColors.gold else gplColors.surfaceAlt,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            cols = preset.gridSize
                                            rows = preset.gridSize
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = "${preset.gridSize}×${preset.gridSize}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) gplColors.navy else gplColors.textPrimary
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (cols != rows || showCustomStepper) gplColors.gold else gplColors.surfaceAlt,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showCustomStepper = !showCustomStepper }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Kustom", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        if (showCustomStepper) {
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Kolom: $cols", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            enabled = cols > 2,
                                            onClick = { cols-- },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("-") }
                                        OutlinedButton(
                                            enabled = cols < 7,
                                            onClick = { cols++ },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("+") }
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Baris: $rows", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            enabled = rows > 2,
                                            onClick = { rows-- },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("-") }
                                        OutlinedButton(
                                            enabled = rows < 7,
                                            onClick = { rows++ },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("+") }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                enabled = !saving,
                                onClick = onCancel,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("cp_cancel_edit_btn")
                            ) {
                                Text("Batal")
                            }
                            OutlinedButton(
                                enabled = !saving && loadedBitmap != null,
                                onClick = {
                                    saving = true
                                    onSave(title, mode, cols, rows, zoom, panX, panY, false) {
                                        saving = false
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("cp_save_only_btn")
                            ) {
                                Text("Simpan")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            enabled = !saving && loadedBitmap != null,
                            onClick = {
                                saving = true
                                onSave(title, mode, cols, rows, zoom, panX, panY, true) {
                                    saving = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = gplColors.actionContainer,
                                contentColor = gplColors.onActionContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("cp_save_and_play_btn")
                        ) {
                            Text("Simpan & Mulai Main")
                        }
                    }
                }
            }
        }
    }
}
