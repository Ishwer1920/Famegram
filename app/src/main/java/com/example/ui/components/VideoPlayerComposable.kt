package com.example.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import kotlinx.coroutines.delay

/**
 * Lifecycle-aware Media3 ExoPlayer surface for Reels and Video Stories.
 * Handles auto-play when active, instant pause when scrolled offscreen or app backgrounds,
 * thumbnail cover until first frame renders, buffering indicator, mute toggle, progress reporting,
 * and graceful error/retry state.
 */
@OptIn(UnstableApi::class)
@Composable
fun ExoReelPlayer(
    videoUrl: String,
    thumbnailMediaKey: String,
    isActive: Boolean,
    isUserPaused: Boolean,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
    onProgressChanged: (progress: Float, positionMs: Long, durationMs: Long) -> Unit = { _, _, _ -> },
    onWatchTimeSample: (watchedSeconds: Long, completionPct: Long) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var hasRenderedFirstFrame by remember(videoUrl) { mutableStateOf(false) }
    var errorMessage by remember(videoUrl) { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableStateOf(0) }
    var watchedAccumulatedMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var reportedWatchSample by remember(videoUrl) { mutableStateOf(false) }

    val exoPlayer = remember(videoUrl, retryNonce) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = if (isMuted) 0f else 1f
            setMediaItem(MediaItem.fromUri(videoUrl))
            prepare()
        }
    }

    // Listen to ExoPlayer state transitions
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                }
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
                isBuffering = false
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = "Video stream unavailable. Check your connection and retry."
            }
        }
        exoPlayer.addListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    exoPlayer.playWhenReady = false
                }
                Lifecycle.Event.ON_RESUME -> {
                    exoPlayer.playWhenReady = isActive && !isUserPaused && errorMessage == null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Sync play/pause & mute state cleanly
    LaunchedEffect(exoPlayer, isActive, isUserPaused, errorMessage) {
        val shouldPlay = isActive && !isUserPaused && errorMessage == null
        exoPlayer.playWhenReady = shouldPlay
        if (!isActive) {
            exoPlayer.seekTo(0L)
        }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    // Smooth playback progress ticker & watch-time analytics reporter
    LaunchedEffect(exoPlayer, isActive, isUserPaused) {
        while (isActive && !isUserPaused) {
            val dur = exoPlayer.duration.coerceAtLeast(1L)
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val fraction = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            onProgressChanged(fraction, pos, dur)
            if (exoPlayer.isPlaying) {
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

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { playerView ->
                if (playerView.player !== exoPlayer) {
                    playerView.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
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
