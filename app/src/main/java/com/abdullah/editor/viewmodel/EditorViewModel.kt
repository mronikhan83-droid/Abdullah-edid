package com.abdullah.editor.viewmodel

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abdullah.editor.media.VideoExporter
import com.abdullah.editor.model.AspectRatioPreset
import com.abdullah.editor.model.ClipItem
import com.abdullah.editor.model.EditorState
import com.abdullah.editor.model.EditorTab
import com.abdullah.editor.model.ExportResolution
import com.abdullah.editor.model.ExportState
import com.abdullah.editor.model.FilterPreset
import com.abdullah.editor.model.TextPosition
import com.abdullah.editor.model.clampTrimRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    private val exporter = VideoExporter(application.applicationContext)

    fun addVideoClips(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val loadedClips = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri -> loadClipMetadata(uri) }
            }
            if (loadedClips.isNotEmpty()) {
                _state.update { current ->
                    val updatedClips = current.clips + loadedClips
                    current.copy(
                        clips = updatedClips,
                        selectedClipIndex = if (current.clips.isEmpty()) 0 else current.selectedClipIndex
                    )
                }
            }
        }
    }

    fun selectClip(index: Int) {
        _state.update { current ->
            if (index in current.clips.indices) {
                current.copy(selectedClipIndex = index)
            } else {
                current
            }
        }
    }

    fun removeClip(index: Int) {
        _state.update { current ->
            if (index !in current.clips.indices) return@update current
            val updated = current.clips.toMutableList().apply { removeAt(index) }
            val nextIndex = when {
                updated.isEmpty() -> 0
                current.selectedClipIndex >= updated.size -> updated.lastIndex
                else -> current.selectedClipIndex
            }
            current.copy(clips = updated, selectedClipIndex = nextIndex)
        }
    }

    fun moveClip(index: Int, delta: Int) {
        _state.update { current ->
            val target = index + delta
            if (index !in current.clips.indices || target !in current.clips.indices) {
                return@update current
            }
            val updated = current.clips.toMutableList()
            val item = updated.removeAt(index)
            updated.add(target, item)
            current.copy(clips = updated, selectedClipIndex = target)
        }
    }

    fun updateActiveClipTrim(startMs: Long, endMs: Long) {
        _state.update { current ->
            val idx = current.selectedClipIndex
            val clip = current.clips.getOrNull(idx) ?: return@update current
            val (clampedStart, clampedEnd) = clampTrimRange(startMs, endMs, clip.durationMs)
            val updatedClips = current.clips.toMutableList()
            updatedClips[idx] = clip.copy(trimStartMs = clampedStart, trimEndMs = clampedEnd)
            current.copy(clips = updatedClips)
        }
    }

    fun selectTab(tab: EditorTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun setSpeed(speed: Float) {
        _state.update { it.copy(speed = speed.coerceIn(0.25f, 3.0f)) }
    }

    fun rotate90() {
        _state.update { it.copy(rotationDegrees = (it.rotationDegrees + 90f) % 360f) }
    }

    fun setAspectRatio(preset: AspectRatioPreset) {
        _state.update { it.copy(aspectRatio = preset) }
    }

    fun setFilterPreset(preset: FilterPreset) {
        _state.update { it.copy(filterPreset = preset) }
    }

    fun setBrightness(value: Float) {
        _state.update { it.copy(brightness = value.coerceIn(-0.5f, 0.5f)) }
    }

    fun setContrast(value: Float) {
        _state.update { it.copy(contrast = value.coerceIn(-0.5f, 0.5f)) }
    }

    fun setSaturation(value: Float) {
        _state.update { it.copy(saturation = value.coerceIn(-100f, 100f)) }
    }

    fun updateTextOverlay(
        text: String = _state.value.textOverlay.text,
        colorArgb: Int = _state.value.textOverlay.colorArgb,
        sizeScale: Float = _state.value.textOverlay.sizeScale,
        position: TextPosition = _state.value.textOverlay.position,
        alpha: Float = _state.value.textOverlay.alpha
    ) {
        _state.update {
            it.copy(
                textOverlay = it.textOverlay.copy(
                    text = text,
                    colorArgb = colorArgb,
                    sizeScale = sizeScale,
                    position = position,
                    alpha = alpha
                )
            )
        }
    }

    fun setBackgroundAudio(uri: Uri?) {
        val name = uri?.let { resolveDisplayName(it) }
        _state.update { it.copy(backgroundAudioUri = uri, backgroundAudioName = name) }
    }

    fun setMuteOriginalAudio(mute: Boolean) {
        _state.update { it.copy(muteOriginalAudio = mute) }
    }

    fun setExportResolution(resolution: ExportResolution) {
        _state.update { it.copy(exportResolution = resolution) }
    }

    fun resetAdjustments() {
        _state.update { current ->
            val resetClips = current.clips.map { clip ->
                clip.copy(trimStartMs = 0L, trimEndMs = clip.durationMs)
            }
            current.copy(
                clips = resetClips,
                speed = 1.0f,
                rotationDegrees = 0f,
                aspectRatio = AspectRatioPreset.ORIGINAL,
                filterPreset = FilterPreset.NONE,
                brightness = 0f,
                contrast = 0f,
                saturation = 0f,
                textOverlay = current.textOverlay.copy(text = ""),
                backgroundAudioUri = null,
                backgroundAudioName = null,
                muteOriginalAudio = false
            )
        }
    }

    fun startExport() {
        val snapshot = _state.value
        if (snapshot.clips.isEmpty()) return
        _state.update { it.copy(exportState = ExportState.Exporting(0f)) }
        exporter.startExport(
            state = snapshot,
            onProgress = { progress ->
                _state.update { it.copy(exportState = ExportState.Exporting(progress)) }
            },
            onSuccess = { uri, fileName ->
                _state.update { it.copy(exportState = ExportState.Success(uri, fileName)) }
            },
            onError = { message ->
                _state.update { it.copy(exportState = ExportState.Error(message)) }
            }
        )
    }

    fun cancelExport() {
        exporter.cancel()
        _state.update { it.copy(exportState = ExportState.Idle) }
    }

    fun dismissExportDialog() {
        _state.update { it.copy(exportState = ExportState.Idle) }
    }

    private fun loadClipMetadata(uri: Uri): ClipItem? {
        val context = getApplication<Application>()
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_DURATION
            )?.toLongOrNull()?.coerceAtLeast(1000L) ?: 10_000L
            val name = resolveDisplayName(uri) ?: "Clip"
            ClipItem(
                uri = uri,
                displayName = name,
                durationMs = durationMs
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        val context = getApplication<Application>()
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && cursor.moveToFirst()) {
                    cursor.getString(nameIndex)
                } else {
                    null
                }
            }
        }.getOrNull() ?: uri.lastPathSegment
    }

    override fun onCleared() {
        super.onCleared()
        exporter.cancel()
    }
}
