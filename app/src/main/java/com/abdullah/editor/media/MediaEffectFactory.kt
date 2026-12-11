package com.abdullah.editor.media

import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.abdullah.editor.model.ClipItem
import com.abdullah.editor.model.EditorState
import com.abdullah.editor.model.FilterPreset
import com.abdullah.editor.model.TextOverlayConfig
import com.google.common.collect.ImmutableList
import kotlin.math.abs

@OptIn(UnstableApi::class)
object MediaEffectFactory {

    fun buildVideoEffects(
        state: EditorState,
        includeExportResolution: Boolean
    ): List<Effect> {
        val effects = mutableListOf<Effect>()

        if (state.rotationDegrees != 0f) {
            effects.add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees(state.rotationDegrees)
                    .build()
            )
        }

        state.aspectRatio.ratio?.let { targetRatio ->
            effects.add(
                Presentation.createForAspectRatio(
                    targetRatio,
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                )
            )
        }

        if (includeExportResolution) {
            state.exportResolution.heightPx?.let { targetHeight ->
                effects.add(Presentation.createForHeight(targetHeight))
            }
        }

        when (state.filterPreset) {
            FilterPreset.NONE -> Unit
            FilterPreset.GRAYSCALE -> effects.add(RgbFilter.createGrayscaleFilter())
            FilterPreset.INVERTED -> effects.add(RgbFilter.createInvertedFilter())
            FilterPreset.WARM -> effects.add(
                HslAdjustment.Builder()
                    .adjustHue(-12f)
                    .adjustSaturation(25f)
                    .build()
            )
            FilterPreset.COOL -> effects.add(
                HslAdjustment.Builder()
                    .adjustHue(18f)
                    .adjustSaturation(15f)
                    .build()
            )
            FilterPreset.VIVID -> {
                effects.add(HslAdjustment.Builder().adjustSaturation(45f).build())
                effects.add(Contrast(0.15f))
            }
            FilterPreset.VINTAGE -> {
                effects.add(
                    HslAdjustment.Builder()
                        .adjustHue(-8f)
                        .adjustSaturation(-25f)
                        .build()
                )
                effects.add(Contrast(-0.1f))
            }
        }

        if (abs(state.brightness) > 0.01f) {
            effects.add(Brightness(state.brightness.coerceIn(-0.9f, 0.9f)))
        }
        if (abs(state.contrast) > 0.01f) {
            effects.add(Contrast(state.contrast.coerceIn(-0.9f, 0.9f)))
        }
        if (abs(state.saturation) > 0.5f) {
            effects.add(
                HslAdjustment.Builder()
                    .adjustSaturation(state.saturation.coerceIn(-100f, 100f))
                    .build()
            )
        }

        buildTextOverlayEffect(state.textOverlay)?.let { effects.add(it) }

        return effects
    }

    private fun buildTextOverlayEffect(config: TextOverlayConfig): OverlayEffect? {
        val rawText = config.text.trim()
        if (rawText.isEmpty()) return null

        val spannable = SpannableString(rawText).apply {
            setSpan(
                ForegroundColorSpan(config.colorArgb),
                0,
                length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            setSpan(
                RelativeSizeSpan(1.4f * config.sizeScale.coerceIn(0.6f, 2.2f)),
                0,
                length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            setSpan(
                StyleSpan(Typeface.BOLD),
                0,
                length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        val overlaySettings = StaticOverlaySettings.Builder()
            .setBackgroundFrameAnchor(0f, config.position.anchorY)
            .setOverlayFrameAnchor(0f, config.position.anchorY)
            .setAlphaScale(config.alpha.coerceIn(0.1f, 1.0f))
            .build()

        val textOverlay = TextOverlay.createStaticTextOverlay(spannable, overlaySettings)
        return OverlayEffect(ImmutableList.of(textOverlay))
    }

    fun buildMediaItemForClip(clip: ClipItem): MediaItem {
        val clipping = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
            .apply {
                if (clip.trimEndMs > clip.trimStartMs && clip.trimEndMs < clip.durationMs) {
                    setEndPositionMs(clip.trimEndMs)
                }
            }
            .build()

        return MediaItem.Builder()
            .setUri(clip.uri)
            .setClippingConfiguration(clipping)
            .build()
    }

    fun buildExportComposition(state: EditorState): Composition {
        val baseVideoEffects = buildVideoEffects(state, includeExportResolution = true)

        val editedClips = state.clips.map { clip ->
            val audioProcessors = mutableListOf<AudioProcessor>()
            val clipVideoEffects = baseVideoEffects.toMutableList()

            if (abs(state.speed - 1.0f) > 0.01f) {
                val targetSpeed = state.speed.coerceIn(0.25f, 3.0f)
                val speedProvider = object : SpeedProvider {
                    override fun getSpeed(timeUs: Long): Float = targetSpeed
                    override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
                }
                val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
                audioProcessors.add(speedPair.first)
                clipVideoEffects.add(speedPair.second)
            }

            EditedMediaItem.Builder(buildMediaItemForClip(clip))
                .setRemoveAudio(state.muteOriginalAudio)
                .setEffects(Effects(audioProcessors, clipVideoEffects))
                .build()
        }

        val videoSequence = EditedMediaItemSequence.Builder(editedClips).build()

        val bgAudioUri = state.backgroundAudioUri
        return if (bgAudioUri != null) {
            val bgAudioItem = EditedMediaItem.Builder(MediaItem.fromUri(bgAudioUri)).build()
            val bgAudioSequence = EditedMediaItemSequence.Builder(listOf(bgAudioItem))
                .setIsLooping(true)
                .build()
            Composition.Builder(videoSequence, bgAudioSequence).build()
        } else {
            Composition.Builder(videoSequence).build()
        }
    }
}
