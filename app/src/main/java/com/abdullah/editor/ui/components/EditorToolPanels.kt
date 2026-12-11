package com.abdullah.editor.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abdullah.editor.model.AspectRatioPreset
import com.abdullah.editor.model.ClipItem
import com.abdullah.editor.model.EditorState
import com.abdullah.editor.model.EditorTab
import com.abdullah.editor.model.ExportResolution
import com.abdullah.editor.model.FilterPreset
import com.abdullah.editor.model.TextPosition
import com.abdullah.editor.model.formatDurationMs
import com.abdullah.editor.ui.theme.StudioPrimary
import com.abdullah.editor.ui.theme.StudioSecondary
import com.abdullah.editor.ui.theme.StudioSurfaceElevated
import kotlin.math.roundToInt

@Composable
fun ActiveToolPanel(
    state: EditorState,
    selectedClip: ClipItem,
    onTrimChanged: (Long, Long) -> Unit,
    onSpeedChanged: (Float) -> Unit,
    onRotate90: () -> Unit,
    onAspectRatioSelected: (AspectRatioPreset) -> Unit,
    onFilterSelected: (FilterPreset) -> Unit,
    onBrightnessChanged: (Float) -> Unit,
    onContrastChanged: (Float) -> Unit,
    onSaturationChanged: (Float) -> Unit,
    onTextChanged: (String) -> Unit,
    onTextColorChanged: (Int) -> Unit,
    onTextSizeChanged: (Float) -> Unit,
    onTextPositionChanged: (TextPosition) -> Unit,
    onMuteOriginalChanged: (Boolean) -> Unit,
    onPickBackgroundAudio: () -> Unit,
    onClearBackgroundAudio: () -> Unit,
    onResolutionSelected: (ExportResolution) -> Unit,
    onStartExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (state.activeTab) {
            EditorTab.TRIM -> TrimPanel(selectedClip, onTrimChanged)
            EditorTab.SPEED -> SpeedPanel(state.speed, onSpeedChanged)
            EditorTab.TRANSFORM -> TransformPanel(
                rotationDegrees = state.rotationDegrees,
                selectedRatio = state.aspectRatio,
                onRotate90 = onRotate90,
                onAspectRatioSelected = onAspectRatioSelected
            )
            EditorTab.FILTERS -> FilterPanel(
                state = state,
                onFilterSelected = onFilterSelected,
                onBrightnessChanged = onBrightnessChanged,
                onContrastChanged = onContrastChanged,
                onSaturationChanged = onSaturationChanged
            )
            EditorTab.TEXT -> TextOverlayPanel(
                state = state,
                onTextChanged = onTextChanged,
                onColorChanged = onTextColorChanged,
                onSizeChanged = onTextSizeChanged,
                onPositionChanged = onTextPositionChanged
            )
            EditorTab.AUDIO -> AudioPanel(
                muteOriginal = state.muteOriginalAudio,
                backgroundAudioName = state.backgroundAudioName,
                onMuteChanged = onMuteOriginalChanged,
                onPickAudio = onPickBackgroundAudio,
                onClearAudio = onClearBackgroundAudio
            )
            EditorTab.EXPORT -> ExportPanel(
                state = state,
                onResolutionSelected = onResolutionSelected,
                onStartExport = onStartExport
            )
        }
    }
}

@Composable
private fun TrimPanel(
    clip: ClipItem,
    onTrimChanged: (Long, Long) -> Unit
) {
    val maxDuration = clip.durationMs.coerceAtLeast(500L).toFloat()
    val startVal = clip.trimStartMs.toFloat().coerceIn(0f, maxDuration)
    val endVal = clip.trimEndMs.toFloat().coerceIn(startVal, maxDuration)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Start: ${formatDurationMs(clip.trimStartMs)}",
            style = MaterialTheme.typography.bodySmall,
            color = StudioSecondary
        )
        Text(
            text = "Selected: ${formatDurationMs(clip.trimmedDurationMs)}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "End: ${formatDurationMs(clip.trimEndMs)}",
            style = MaterialTheme.typography.bodySmall,
            color = StudioSecondary
        )
    }

    RangeSlider(
        value = startVal..endVal,
        onValueChange = { range ->
            onTrimChanged(range.start.toLong(), range.endInclusive.toLong())
        },
        valueRange = 0f..maxDuration
    )

    Text(
        text = "Tip: Use the clip strip above to add multiple videos and merge them on export.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SpeedPanel(
    speed: Float,
    onSpeedChanged: (Float) -> Unit
) {
    val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f)
    Text(
        text = "Playback & Export Speed: ${"%.2fx".format(speed)}",
        style = MaterialTheme.typography.titleSmall
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { preset ->
            FilterChip(
                selected = kotlin.math.abs(speed - preset) < 0.03f,
                onClick = { onSpeedChanged(preset) },
                label = { Text("${preset}x") }
            )
        }
    }
    Slider(
        value = speed,
        onValueChange = { raw ->
            val stepped = (raw * 20f).roundToInt() / 20f
            onSpeedChanged(stepped)
        },
        valueRange = 0.25f..3.0f
    )
}

@Composable
private fun TransformPanel(
    rotationDegrees: Float,
    selectedRatio: AspectRatioPreset,
    onRotate90: () -> Unit,
    onAspectRatioSelected: (AspectRatioPreset) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Rotation", style = MaterialTheme.typography.titleSmall)
            Text(
                "${rotationDegrees.toInt()}°",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedButton(onClick = onRotate90) {
            Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Rotate 90°")
        }
    }

    Text("Aspect Ratio / Crop", style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AspectRatioPreset.entries.forEach { preset ->
            FilterChip(
                selected = selectedRatio == preset,
                onClick = { onAspectRatioSelected(preset) },
                label = { Text(preset.label) }
            )
        }
    }
}

@Composable
private fun FilterPanel(
    state: EditorState,
    onFilterSelected: (FilterPreset) -> Unit,
    onBrightnessChanged: (Float) -> Unit,
    onContrastChanged: (Float) -> Unit,
    onSaturationChanged: (Float) -> Unit
) {
    Text("Color Filters", style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterPreset.entries.forEach { preset ->
            FilterChip(
                selected = state.filterPreset == preset,
                onClick = { onFilterSelected(preset) },
                label = { Text(preset.label) }
            )
        }
    }

    LabeledSlider(
        label = "Brightness",
        valueText = "${(state.brightness * 100).roundToInt()}%",
        value = state.brightness,
        valueRange = -0.5f..0.5f,
        onValueChange = onBrightnessChanged
    )
    LabeledSlider(
        label = "Contrast",
        valueText = "${(state.contrast * 100).roundToInt()}%",
        value = state.contrast,
        valueRange = -0.5f..0.5f,
        onValueChange = onContrastChanged
    )
    LabeledSlider(
        label = "Saturation",
        valueText = "${state.saturation.roundToInt()}",
        value = state.saturation,
        valueRange = -100f..100f,
        onValueChange = onSaturationChanged
    )
}

@Composable
private fun TextOverlayPanel(
    state: EditorState,
    onTextChanged: (String) -> Unit,
    onColorChanged: (Int) -> Unit,
    onSizeChanged: (Float) -> Unit,
    onPositionChanged: (TextPosition) -> Unit
) {
    val colorChoices = listOf(
        AndroidColor.WHITE,
        AndroidColor.YELLOW,
        AndroidColor.CYAN,
        AndroidColor.GREEN,
        AndroidColor.RED,
        AndroidColor.MAGENTA
    )

    OutlinedTextField(
        value = state.textOverlay.text,
        onValueChange = onTextChanged,
        label = { Text("Overlay Text (leave empty to hide)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Color", style = MaterialTheme.typography.bodySmall)
        colorChoices.forEach { argb ->
            val selected = state.textOverlay.colorArgb == argb
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) StudioPrimary else Color.DarkGray,
                        shape = CircleShape
                    )
                    .clickable { onColorChanged(argb) }
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Position", style = MaterialTheme.typography.bodySmall)
        TextPosition.entries.forEach { pos ->
            FilterChip(
                selected = state.textOverlay.position == pos,
                onClick = { onPositionChanged(pos) },
                label = { Text(pos.label) }
            )
        }
    }

    LabeledSlider(
        label = "Text Size",
        valueText = "${"%.1fx".format(state.textOverlay.sizeScale)}",
        value = state.textOverlay.sizeScale,
        valueRange = 0.6f..2.0f,
        onValueChange = onSizeChanged
    )
}

@Composable
private fun AudioPanel(
    muteOriginal: Boolean,
    backgroundAudioName: String?,
    onMuteChanged: (Boolean) -> Unit,
    onPickAudio: () -> Unit,
    onClearAudio: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioSurfaceElevated)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Mute Original Video Audio", style = MaterialTheme.typography.titleSmall)
            Text(
                "Silence audio tracks from video clips",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = muteOriginal, onCheckedChange = onMuteChanged)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onPickAudio,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(backgroundAudioName ?: "Add Background Music")
        }
        if (backgroundAudioName != null) {
            IconButton(onClick = onClearAudio) {
                Icon(Icons.Default.Close, contentDescription = "Remove audio")
            }
        }
    }
}

@Composable
private fun ExportPanel(
    state: EditorState,
    onResolutionSelected: (ExportResolution) -> Unit,
    onStartExport: () -> Unit
) {
    Text("Export Quality", style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ExportResolution.entries.forEach { res ->
            FilterChip(
                selected = state.exportResolution == res,
                onClick = { onResolutionSelected(res) },
                label = { Text(res.label) }
            )
        }
    }

    val summary = buildString {
        append("${state.clips.size} clip(s) • Total ${formatDurationMs(state.totalDurationMs)}")
        if (state.speed != 1.0f) append(" • ${"%.2fx".format(state.speed)}")
        if (state.backgroundAudioUri != null) append(" • +Audio")
    }
    Text(
        text = summary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(Modifier.height(4.dp))
    Button(
        onClick = onStartExport,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = StudioPrimary)
    ) {
        Icon(Icons.Default.MovieCreation, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Export MP4 to Gallery")
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(
                valueText,
                style = MaterialTheme.typography.bodySmall,
                color = StudioSecondary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}
