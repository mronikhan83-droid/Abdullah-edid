package com.abdullah.editor.ui.components

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.abdullah.editor.media.MediaEffectFactory
import com.abdullah.editor.model.ClipItem
import com.abdullah.editor.model.EditorState
import com.abdullah.editor.model.formatDurationMs
import com.abdullah.editor.ui.theme.StudioPrimary
import com.abdullah.editor.ui.theme.StudioSurface
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPreviewPlayer(
    clip: ClipItem,
    state: EditorState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    val trimmedDuration = clip.trimmedDurationMs.coerceAtLeast(1L)

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Re-apply media item and live GL effects when clip or visual parameters change
    LaunchedEffect(
        clip.id,
        clip.uri,
        clip.trimStartMs,
        clip.trimEndMs,
        state.rotationDegrees,
        state.aspectRatio,
        state.filterPreset,
        state.brightness,
        state.contrast,
        state.saturation,
        state.textOverlay
    ) {
        val resumePos = player.currentPosition.coerceIn(0L, trimmedDuration)
        val wasPlaying = player.isPlaying
        val effects = MediaEffectFactory.buildVideoEffects(state, includeExportResolution = false)
        player.setVideoEffects(effects)
        player.setMediaItem(MediaEffectFactory.buildMediaItemForClip(clip))
        player.prepare()
        if (resumePos > 0L) {
            player.seekTo(resumePos)
        }
        player.playWhenReady = wasPlaying
    }

    LaunchedEffect(state.speed, state.muteOriginalAudio) {
        player.setPlaybackSpeed(state.speed)
        player.volume = if (state.muteOriginalAudio) 0f else 1f
    }

    LaunchedEffect(isPlaying, clip.id) {
        while (true) {
            currentPosMs = player.currentPosition.coerceIn(0L, trimmedDuration)
            delay(100L)
        }
    }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        this.player = player
                    }
                },
                update = { view ->
                    if (view.player !== player) {
                        view.player = player
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(StudioSurface)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (player.isPlaying) player.pause() else player.play()
                },
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(StudioPrimary)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White
                )
            }

            IconButton(
                onClick = {
                    player.seekTo(0L)
                    currentPosMs = 0L
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = "Restart",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = formatDurationMs(currentPosMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Slider(
                value = (currentPosMs.toFloat() / trimmedDuration.toFloat()).coerceIn(0f, 1f),
                onValueChange = { fraction ->
                    val target = (fraction * trimmedDuration).toLong()
                    currentPosMs = target
                    player.seekTo(target)
                },
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = StudioPrimary,
                    activeTrackColor = StudioPrimary
                )
            )

            Text(
                text = formatDurationMs(trimmedDuration),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
