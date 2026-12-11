package com.abdullah.editor.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Filter
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.abdullah.editor.model.ClipItem
import com.abdullah.editor.model.EditorState
import com.abdullah.editor.model.EditorTab
import com.abdullah.editor.model.ExportState
import com.abdullah.editor.model.formatDurationMs
import com.abdullah.editor.ui.components.ActiveToolPanel
import com.abdullah.editor.ui.components.VideoPreviewPlayer
import com.abdullah.editor.ui.theme.StudioBackground
import com.abdullah.editor.ui.theme.StudioBorder
import com.abdullah.editor.ui.theme.StudioPrimary
import com.abdullah.editor.ui.theme.StudioSecondary
import com.abdullah.editor.ui.theme.StudioSurface
import com.abdullah.editor.ui.theme.StudioSurfaceElevated
import com.abdullah.editor.viewmodel.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(viewModel: EditorViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        viewModel.addVideoClips(uris)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.setBackgroundAudio(uri)
        }
    }

    fun launchVideoPicker() {
        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }

    Scaffold(
        containerColor = StudioBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Abdullah Edit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.clips.isNotEmpty()) {
                            Text(
                                text = "${state.clips.size} clip(s) • ${formatDurationMs(state.totalDurationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StudioSurface
                ),
                actions = {
                    if (state.clips.isNotEmpty()) {
                        IconButton(onClick = { viewModel.resetAdjustments() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset edits")
                        }
                        Button(
                            onClick = { viewModel.startExport() },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioPrimary),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text("Export")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val selectedClip = state.selectedClip
        if (selectedClip == null) {
            EmptyStudioView(
                onPickVideos = ::launchVideoPicker,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            EditorWorkspace(
                state = state,
                selectedClip = selectedClip,
                viewModel = viewModel,
                onAddClip = ::launchVideoPicker,
                onPickBackgroundAudio = { audioPicker.launch("audio/*") },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    }

    ExportStatusDialog(
        exportState = state.exportState,
        onCancel = { viewModel.cancelExport() },
        onDismiss = { viewModel.dismissExportDialog() },
        onShare = { uri ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Edited Video"))
        }
    )
}

@Composable
private fun EmptyStudioView(
    onPickVideos: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(StudioSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.VideoLibrary,
                contentDescription = null,
                tint = StudioPrimary,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Abdullah Edit Studio",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Trim, merge clips, adjust speed, apply color filters, add text overlays, mix background music, and export HD MP4.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onPickVideos,
            colors = ButtonDefaults.buttonColors(containerColor = StudioPrimary)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Select Video(s)")
        }
    }
}

@Composable
private fun EditorWorkspace(
    state: EditorState,
    selectedClip: ClipItem,
    viewModel: EditorViewModel,
    onAddClip: () -> Unit,
    onPickBackgroundAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        VideoPreviewPlayer(
            clip = selectedClip,
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )

        ClipTimelineStrip(
            clips = state.clips,
            selectedIndex = state.selectedClipIndex,
            onSelectClip = viewModel::selectClip,
            onRemoveClip = viewModel::removeClip,
            onMoveClip = viewModel::moveClip,
            onAddClip = onAddClip
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.54f)
                .background(StudioSurface)
        ) {
            ToolTabBar(
                activeTab = state.activeTab,
                onTabSelected = viewModel::selectTab
            )
            ActiveToolPanel(
                state = state,
                selectedClip = selectedClip,
                onTrimChanged = viewModel::updateActiveClipTrim,
                onSpeedChanged = viewModel::setSpeed,
                onRotate90 = viewModel::rotate90,
                onAspectRatioSelected = viewModel::setAspectRatio,
                onFilterSelected = viewModel::setFilterPreset,
                onBrightnessChanged = viewModel::setBrightness,
                onContrastChanged = viewModel::setContrast,
                onSaturationChanged = viewModel::setSaturation,
                onTextChanged = { viewModel.updateTextOverlay(text = it) },
                onTextColorChanged = { viewModel.updateTextOverlay(colorArgb = it) },
                onTextSizeChanged = { viewModel.updateTextOverlay(sizeScale = it) },
                onTextPositionChanged = { viewModel.updateTextOverlay(position = it) },
                onMuteOriginalChanged = viewModel::setMuteOriginalAudio,
                onPickBackgroundAudio = onPickBackgroundAudio,
                onClearBackgroundAudio = { viewModel.setBackgroundAudio(null) },
                onResolutionSelected = viewModel::setExportResolution,
                onStartExport = viewModel::startExport,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ClipTimelineStrip(
    clips: List<ClipItem>,
    selectedIndex: Int,
    onSelectClip: (Int) -> Unit,
    onRemoveClip: (Int) -> Unit,
    onMoveClip: (Int, Int) -> Unit,
    onAddClip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        clips.forEachIndexed { index, clip ->
            val selected = index == selectedIndex
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) StudioSurfaceElevated else StudioSurface)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) StudioPrimary else StudioBorder,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectClip(index) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(modifier = Modifier.width(88.dp)) {
                    Text(
                        text = "${index + 1}. ${clip.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatDurationMs(clip.trimmedDurationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioSecondary
                    )
                }
                if (selected && clips.size > 1) {
                    if (index > 0) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Move left",
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onMoveClip(index, -1) }
                        )
                    }
                    if (index < clips.lastIndex) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Move right",
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onMoveClip(index, 1) }
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove clip",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onRemoveClip(index) }
                )
            }
        }

        OutlinedButton(
            onClick = onAddClip,
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Clip")
        }
    }
}

@Composable
private fun ToolTabBar(
    activeTab: EditorTab,
    onTabSelected: (EditorTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurfaceElevated)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        EditorTab.entries.forEach { tab ->
            val selected = tab == activeTab
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) StudioPrimary else Color.Transparent)
                    .clickable { onTabSelected(tab) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = tab.icon(),
                    contentDescription = null,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun EditorTab.icon(): ImageVector = when (this) {
    EditorTab.TRIM -> Icons.Default.ContentCut
    EditorTab.SPEED -> Icons.Default.Speed
    EditorTab.TRANSFORM -> Icons.Default.CropRotate
    EditorTab.FILTERS -> Icons.Default.Filter
    EditorTab.TEXT -> Icons.Default.Title
    EditorTab.AUDIO -> Icons.Default.MusicNote
    EditorTab.EXPORT -> Icons.Default.FileDownload
}

@Composable
private fun ExportStatusDialog(
    exportState: ExportState,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onShare: (android.net.Uri) -> Unit
) {
    when (exportState) {
        ExportState.Idle -> Unit
        is ExportState.Exporting -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Exporting Video...") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LinearProgressIndicator(
                            progress = { exportState.progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("${(exportState.progress * 100).toInt()}% complete")
                    }
                },
                confirmButton = {
                    TextButton(onClick = onCancel) {
                        Text("Cancel")
                    }
                }
            )
        }
        is ExportState.Success -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Export Complete") },
                text = {
                    Text("Saved ${exportState.fileName} to Movies/AbdullahEdit.")
                },
                confirmButton = {
                    Button(onClick = { onShare(exportState.outputUri) }) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Done")
                    }
                }
            )
        }
        is ExportState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Export Error") },
                text = { Text(exportState.message) },
                confirmButton = {
                    TextButton(onClick = onDismiss) {
                        Text("OK")
                    }
                }
            )
        }
    }
}
