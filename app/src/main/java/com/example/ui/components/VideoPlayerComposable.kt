package com.example.ui.components

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.engine.ReelsCatalog
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandStarGold
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@OptIn(UnstableApi::class)
private fun resolveMediaUri(rawUrl: String): Uri {
    val trimmed = rawUrl.trim()
    return when {
        trimmed.startsWith("raw://") -> {
            val resId = trimmed.removePrefix("raw://").toIntOrNull()
            if (resId != null) RawResourceDataSource.buildRawResourceUri(resId) else Uri.parse(trimmed)
        }
        trimmed.startsWith("http://") || trimmed.startsWith("https://") ||
            trimmed.startsWith("content://") || trimmed.startsWith("file://") ||
            trimmed.startsWith("android.resource://") -> Uri.parse(trimmed)
        trimmed.startsWith("/") -> Uri.fromFile(File(trimmed))
        else -> Uri.parse(trimmed)
    }
}

private fun formatDurationClock(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

/**
 * Lifecycle-aware Media3 ExoPlayer surface for Reels, Video Stories, and Creator Studio previews.
 * Properly configures Android media AudioAttributes & audio focus so original video audio plays
 * audibly, supports fine volume control (0f..1f), detects silent videos without audio tracks,
 * supports scrubbing & replay, and releases resources cleanly on dispose.
 */
@OptIn(UnstableApi::class)
@Composable
fun ExoReelPlayer(
    videoUrl: String,
    thumbnailMediaKey: String,
    isActive: Boolean,
    isUserPaused: Boolean,
    isMuted: Boolean,
    volume: Float = 1f,
    seekRequestMs: Long? = null,
    replayNonce: Int = 0,
    modifier: Modifier = Modifier,
    onProgressChanged: (progress: Float, positionMs: Long, durationMs: Long) -> Unit = { _, _, _ -> },
    onWatchTimeSample: (watchedSeconds: Long, completionPct: Long) -> Unit = { _, _ -> },
    onAudioTrackAvailabilityChanged: (hasAudioTrack: Boolean) -> Unit = {}
) {
    // Phase 2 Performance Engine: NEVER allocate hardware MediaCodec/ExoPlayer instances
    // for off-screen or inactive feed/reel items. Render lightweight cached thumbnail instead.
    if (!isActive) {
        Box(modifier = modifier.clipToBounds().background(Color.Black)) {
            MediaArtwork(
                mediaKey = thumbnailMediaKey,
                contentDescription = "Video thumbnail preview",
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val fallbackRawResId = remember(thumbnailMediaKey, videoUrl) {
        ReelsCatalog.bundledRawResFor("${thumbnailMediaKey}_$videoUrl")
    }
    var effectiveVideoUrl by remember(videoUrl, thumbnailMediaKey) {
        mutableStateOf(
            ReelsCatalog.resolvePlayableVideoSource(
                videoUrl = videoUrl,
                thumbnailMediaKey = thumbnailMediaKey
            )
        )
    }
    var usedLocalFallback by remember(videoUrl, thumbnailMediaKey) {
        mutableStateOf(effectiveVideoUrl.startsWith("raw://"))
    }
    var isBuffering by remember(effectiveVideoUrl) { mutableStateOf(true) }
    var hasRenderedFirstFrame by remember(effectiveVideoUrl) { mutableStateOf(false) }
    var errorMessage by remember(effectiveVideoUrl) { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var watchedAccumulatedMs by remember(effectiveVideoUrl) { mutableLongStateOf(0L) }
    var reportedWatchSample by remember(effectiveVideoUrl) { mutableStateOf(false) }
    val playerInitStartMs = remember(effectiveVideoUrl, retryNonce) { android.os.SystemClock.elapsedRealtime() }

    val exoPlayer = remember(effectiveVideoUrl, retryNonce) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(6_000)
            .setReadTimeoutMs(6_000)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaAudioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(mediaAudioAttrs, /* handleAudioFocus = */ true)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                this.volume = if (isMuted) 0f else volume.coerceIn(0f, 1f)
                setMediaItem(MediaItem.fromUri(resolveMediaUri(effectiveVideoUrl)))
                prepare()
            }
    }

    val latestIsActive by rememberUpdatedState(isActive)
    val latestIsUserPaused by rememberUpdatedState(isUserPaused)
    val latestErrorMessage by rememberUpdatedState(errorMessage)
    val latestOnAudioTrack by rememberUpdatedState(onAudioTrackAvailabilityChanged)

    // Listen to ExoPlayer state transitions & audio track presence
    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val hasAudio = tracks.groups.any { group ->
                    group.type == C.TRACK_TYPE_AUDIO && group.length > 0
                }
                latestOnAudioTrack(hasAudio)
            }

            override fun onRenderedFirstFrame() {
                if (!hasRenderedFirstFrame) {
                    val elapsedMs = (android.os.SystemClock.elapsedRealtime() - playerInitStartMs).coerceAtLeast(0L)
                    com.example.core.PerformanceMonitor.recordVideoStartup(elapsedMs)
                }
                hasRenderedFirstFrame = true
                isBuffering = false
            }

            override fun onPlayerError(error: PlaybackException) {
                val localFallbackUrl = "raw://$fallbackRawResId"
                if (!usedLocalFallback && effectiveVideoUrl != localFallbackUrl) {
                    usedLocalFallback = true
                    effectiveVideoUrl = localFallbackUrl
                    errorMessage = null
                    isBuffering = true
                    hasRenderedFirstFrame = false
                    retryNonce++
                } else {
                    isBuffering = false
                    errorMessage = "Tap retry to reload this clip."
                }
            }
        }
        exoPlayer.addListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    exoPlayer.playWhenReady = false
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    val shouldResume = latestIsActive && !latestIsUserPaused && latestErrorMessage == null
                    exoPlayer.playWhenReady = shouldResume
                    if (!shouldResume) {
                        exoPlayer.pause()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    // Sync play/pause state cleanly
    LaunchedEffect(exoPlayer, isActive, isUserPaused, errorMessage) {
        val shouldPlay = isActive && !isUserPaused && errorMessage == null
        exoPlayer.playWhenReady = shouldPlay
        if (!shouldPlay) {
            exoPlayer.pause()
        }
        if (!isActive) {
            exoPlayer.seekTo(0L)
        }
    }

    // Sync mute & fine-grained volume cleanly
    LaunchedEffect(exoPlayer, isMuted, volume) {
        exoPlayer.volume = if (isMuted) 0f else volume.coerceIn(0f, 1f)
    }

    // Explicit seek requests from preview scrubber
    LaunchedEffect(exoPlayer, seekRequestMs) {
        if (seekRequestMs != null && seekRequestMs >= 0L) {
            exoPlayer.seekTo(seekRequestMs)
        }
    }

    // Explicit replay trigger
    LaunchedEffect(exoPlayer, replayNonce) {
        if (replayNonce > 0) {
            exoPlayer.seekTo(0L)
            exoPlayer.playWhenReady = true
            exoPlayer.play()
        }
    }

    // Smooth playback progress ticker & watch-time analytics reporter
    LaunchedEffect(exoPlayer, isActive, isUserPaused) {
        while (isActive) {
            val dur = exoPlayer.duration.coerceAtLeast(1L)
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val fraction = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            onProgressChanged(fraction, pos, dur)
            if (!isUserPaused && exoPlayer.isPlaying) {
                watchedAccumulatedMs += 200L
                if (!reportedWatchSample && watchedAccumulatedMs >= 3_000L) {
                    reportedWatchSample = true
                    val pct = ((pos * 100L) / dur).coerceIn(10L, 100L)
                    onWatchTimeSample((watchedAccumulatedMs / 1000L).coerceAtLeast(3L), pct)
                }
            }
            delay(200L)
        }
    }

    Box(modifier = modifier.clipToBounds().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.exo_texture_player_view, null, false) as PlayerView).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    clipChildren = true
                    clipToPadding = true
                    clipToOutline = true
                    findViewById<ViewGroup?>(androidx.media3.ui.R.id.exo_content_frame)?.apply {
                        clipChildren = true
                        clipToPadding = true
                        clipToOutline = true
                    }
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { playerView ->
                playerView.clipChildren = true
                playerView.clipToPadding = true
                playerView.clipToOutline = true
                if (playerView.player !== exoPlayer) {
                    playerView.player = exoPlayer
                }
            },
            onRelease = { playerView ->
                playerView.player = null
            },
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        )

        // Thumbnail cover shown smoothly until first real video frame paints
        AnimatedVisibility(
            visible = !hasRenderedFirstFrame && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            MediaArtwork(
                mediaKey = thumbnailMediaKey,
                contentDescription = "Video thumbnail preview",
                modifier = Modifier.fillMaxSize()
            )
        }

        // Buffering spinner
        if (isBuffering && isActive && errorMessage == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    CircularProgressIndicator(
                        color = BrandAmber,
                        strokeWidth = 3.dp,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(28.dp)
                    )
                }
            }
        }

        // Pause icon overlay when manually paused
        if (isUserPaused && errorMessage == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Paused",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(18.dp)
                            .size(44.dp)
                    )
                }
            }
        }

        // Graceful error + retry overlay
        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Playback error",
                        tint = BrandAmber,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorMessage ?: "Unable to play video",
                        color = Color.White,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (!usedLocalFallback) {
                                usedLocalFallback = true
                                effectiveVideoUrl = "raw://$fallbackRawResId"
                            }
                            errorMessage = null
                            isBuffering = true
                            hasRenderedFirstFrame = false
                            retryNonce++
                        },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Retry playback",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Retry Video", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Full-featured Creator Studio Video Preview Player (Phase 4).
 * Plays original video audio by default (UNMUTED), with Play/Pause, Mute/Unmute,
 * interactive Volume Slider, Playback Scrubber, Replay button, and silent-video detection.
 */
@Composable
fun StudioVideoPreviewPlayer(
    videoUrl: String,
    thumbnailMediaKey: String,
    isMuted: Boolean,
    volume: Float,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var isPaused by remember(videoUrl) { mutableStateOf(false) }
    var progress by remember(videoUrl) { mutableFloatStateOf(0f) }
    var positionMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var durationMs by remember(videoUrl) { mutableLongStateOf(1L) }
    var seekRequestMs by remember(videoUrl) { mutableStateOf<Long?>(null) }
    var replayNonce by remember(videoUrl) { mutableIntStateOf(0) }
    var hasAudioTrack by remember(videoUrl) { mutableStateOf<Boolean?>(null) }
    var showVolumeSlider by remember { mutableStateOf(false) }

    Box(modifier = modifier.background(Color.Black)) {
        ExoReelPlayer(
            videoUrl = videoUrl,
            thumbnailMediaKey = thumbnailMediaKey,
            isActive = true,
            isUserPaused = isPaused,
            isMuted = isMuted,
            volume = volume,
            seekRequestMs = seekRequestMs,
            replayNonce = replayNonce,
            onProgressChanged = { frac, pos, dur ->
                progress = frac
                positionMs = pos
                durationMs = dur
            },
            onAudioTrackAvailabilityChanged = { detected ->
                hasAudioTrack = detected
            },
            modifier = Modifier
                .fillMaxSize()
                .clickable { isPaused = !isPaused }
        )

        // Top audio status pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.62f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .testTag("studio_video_audio_status_pill")
        ) {
            Row(
                modifier = Modifier
                    .clickable {
                        if (hasAudioTrack == false) return@clickable
                        showVolumeSlider = !showVolumeSlider
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (isMuted || hasAudioTrack == false) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = "Audio status",
                    tint = if (hasAudioTrack == false) Color(0xFFB8B8C8) else if (isMuted) BrandCoral else BrandStarGold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = when {
                        hasAudioTrack == false -> "No Audio Track"
                        isMuted -> "Muted"
                        else -> "Original Audio • ${(volume * 100).toInt()}%"
                    },
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Bottom interactive playback & volume control bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (showVolumeSlider && hasAudioTrack != false) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Vol", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = if (isMuted) 0f else volume,
                        onValueChange = { next ->
                            if (isMuted && next > 0.02f) onToggleMute()
                            onVolumeChange(next.coerceIn(0f, 1f))
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = BrandStarGold,
                            activeTrackColor = BrandStarGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .testTag("studio_video_volume_slider")
                    )
                    Text("${((if (isMuted) 0f else volume) * 100).toInt()}%", color = BrandStarGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Playback Scrubber
            Slider(
                value = progress.coerceIn(0f, 1f),
                onValueChange = { frac ->
                    progress = frac
                    seekRequestMs = (frac * durationMs.coerceAtLeast(1L)).toLong()
                },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = BrandAmber,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .testTag("studio_video_scrubber")
            )

            // Play/Pause, Replay, Time, Mute/Unmute row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { isPaused = !isPaused },
                        modifier = Modifier.testTag("studio_video_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (isPaused) "Play video" else "Pause video",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            isPaused = false
                            replayNonce++
                        },
                        modifier = Modifier.testTag("studio_video_replay_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = "Replay video",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${formatDurationClock(positionMs)} / ${formatDurationClock(durationMs)}",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleMute,
                        enabled = hasAudioTrack != false,
                        modifier = Modifier.testTag("studio_video_mute_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isMuted || hasAudioTrack == false) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = if (isMuted) "Unmute video" else "Mute video",
                            tint = if (isMuted || hasAudioTrack == false) BrandCoral else BrandStarGold
                        )
                    }
                }
            }
        }
    }
}
