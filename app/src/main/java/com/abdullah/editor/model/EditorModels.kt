package com.abdullah.editor.model

import android.graphics.Color
import android.net.Uri
import java.util.UUID

data class ClipItem(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs
) {
    val trimmedDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(0L)
}

enum class AspectRatioPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    PORTRAIT_9_16("9:16", 9f / 16f),
    SQUARE_1_1("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f)
}

enum class FilterPreset(val label: String) {
    NONE("Normal"),
    GRAYSCALE("B&W"),
    INVERTED("Invert"),
    WARM("Warm"),
    COOL("Cool"),
    VIVID("Vivid"),
    VINTAGE("Vintage")
}

enum class ExportResolution(val label: String, val heightPx: Int?) {
    ORIGINAL("Original", null),
    FHD_1080P("1080p", 1080),
    HD_720P("720p", 720),
    SD_480P("480p", 480)
}

enum class TextPosition(val label: String, val anchorY: Float) {
    TOP("Top", -0.8f),
    CENTER("Center", 0f),
    BOTTOM("Bottom", 0.8f)
}

data class TextOverlayConfig(
    val text: String = "",
    val colorArgb: Int = Color.WHITE,
    val sizeScale: Float = 1.0f,
    val position: TextPosition = TextPosition.BOTTOM,
    val alpha: Float = 0.95f
)

enum class EditorTab(val label: String) {
    TRIM("Trim"),
    SPEED("Speed"),
    TRANSFORM("Transform"),
    FILTERS("Filters"),
    TEXT("Text"),
    AUDIO("Audio"),
    EXPORT("Export")
}

sealed interface ExportState {
    data object Idle : ExportState
    data class Exporting(val progress: Float) : ExportState
    data class Success(val outputUri: Uri, val fileName: String) : ExportState
    data class Error(val message: String) : ExportState
}

data class EditorState(
    val clips: List<ClipItem> = emptyList(),
    val selectedClipIndex: Int = 0,
    val activeTab: EditorTab = EditorTab.TRIM,
    val speed: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.ORIGINAL,
    val filterPreset: FilterPreset = FilterPreset.NONE,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val textOverlay: TextOverlayConfig = TextOverlayConfig(),
    val backgroundAudioUri: Uri? = null,
    val backgroundAudioName: String? = null,
    val muteOriginalAudio: Boolean = false,
    val exportResolution: ExportResolution = ExportResolution.HD_720P,
    val exportState: ExportState = ExportState.Idle
) {
    val selectedClip: ClipItem?
        get() = clips.getOrNull(selectedClipIndex)

    val totalDurationMs: Long
        get() = clips.sumOf { it.trimmedDurationMs }
}

fun formatDurationMs(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (safeMs % 1000L) / 100L
    return if (minutes >= 60L) {
        val hours = minutes / 60L
        val remMinutes = minutes % 60L
        "%d:%02d:%02d".format(hours, remMinutes, seconds)
    } else {
        "%02d:%02d.%d".format(minutes, seconds, tenths)
    }
}

fun clampTrimRange(
    startMs: Long,
    endMs: Long,
    durationMs: Long,
    minLengthMs: Long = 500L
): Pair<Long, Long> {
    if (durationMs <= 0L) return 0L to 0L
    val safeMin = minLengthMs.coerceAtMost(durationMs)
    val clampedStart = startMs.coerceIn(0L, (durationMs - safeMin).coerceAtLeast(0L))
    val clampedEnd = endMs.coerceIn((clampedStart + safeMin).coerceAtMost(durationMs), durationMs)
    return clampedStart to clampedEnd
}
