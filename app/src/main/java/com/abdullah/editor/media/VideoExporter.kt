package com.abdullah.editor.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.abdullah.editor.model.EditorState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
class VideoExporter(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var activeTempFile: File? = null
    private var progressRunnable: Runnable? = null

    fun startExport(
        state: EditorState,
        onProgress: (Float) -> Unit,
        onSuccess: (Uri, String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (state.clips.isEmpty()) {
            onError("No video clip selected.")
            return
        }

        cancel()

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outputFileName = "AbdullahEdit_$timeStamp.mp4"
        val tempOutputFile = File(exportDir, outputFileName)
        if (tempOutputFile.exists()) tempOutputFile.delete()
        activeTempFile = tempOutputFile

        val composition = MediaEffectFactory.buildExportComposition(state)
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopProgressPolling()
                    activeTransformer = null
                    val savedUri = saveToGalleryOrProvider(tempOutputFile, outputFileName)
                    onSuccess(savedUri, outputFileName)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    stopProgressPolling()
                    activeTransformer = null
                    tempOutputFile.delete()
                    onError(exportException.localizedMessage ?: "Export failed (${exportException.errorCodeName})")
                }
            })
            .build()

        activeTransformer = transformer
        transformer.start(composition, tempOutputFile.absolutePath)
        startProgressPolling(transformer, onProgress)
    }

    fun cancel() {
        stopProgressPolling()
        activeTransformer?.cancel()
        activeTransformer = null
        activeTempFile?.delete()
        activeTempFile = null
    }

    private fun startProgressPolling(transformer: Transformer, onProgress: (Float) -> Unit) {
        val progressHolder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress((progressHolder.progress / 100f).coerceIn(0f, 1f))
                }
                if (activeTransformer === transformer) {
                    mainHandler.postDelayed(this, 200L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.post(runnable)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun saveToGalleryOrProvider(tempFile: File, displayName: String): Uri {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_MOVIES}/AbdullahEdit"
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val insertedUri = resolver.insert(collection, values)
                if (insertedUri != null) {
                    resolver.openOutputStream(insertedUri)?.use { out ->
                        tempFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(insertedUri, values, null, null)
                    tempFile.delete()
                    return insertedUri
                }
            } else {
                @Suppress("DEPRECATION")
                val moviesDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                    "AbdullahEdit"
                ).apply { mkdirs() }
                val destFile = File(moviesDir, displayName)
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destFile.absolutePath),
                    arrayOf("video/mp4"),
                    null
                )
                return Uri.fromFile(destFile)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
        } catch (_: Exception) {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
        }
    }
}
