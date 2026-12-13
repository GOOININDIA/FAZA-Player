package com.example.ui.components

import android.net.Uri
import android.view.LayoutInflater
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import kotlinx.coroutines.delay

/**
 * Full-screen bundled app intro video overlay (`R.raw.app_intro`) displayed every time
 * FAZA Player opens. Uses a TextureView-backed Media3 PlayerView for flicker-free rendering
 * and smooth Compose fade-out transitions, with automatic error and timeout safety fallbacks.
 */
@OptIn(UnstableApi::class)
@Composable
fun AppIntroVideoOverlay(
    playTrigger: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Absorb back presses while the short intro animation plays so the user doesn't accidentally exit.
    BackHandler(enabled = true) { }

    val context = LocalContext.current
    val currentOnFinished by rememberUpdatedState(onFinished)
    var hasCompleted by remember(playTrigger) { mutableStateOf(false) }

    val finishOnce = remember(playTrigger) {
        {
            if (!hasCompleted) {
                hasCompleted = true
                currentOnFinished()
            }
        }
    }

    val exoPlayer = remember(playTrigger) {
        val rawUri = Uri.parse("android.resource://${context.packageName}/${R.raw.app_intro}")
        ExoPlayer.Builder(context)
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    /* handleAudioFocus = */ false
                )
                repeatMode = Player.REPEAT_MODE_OFF
                playWhenReady = true
                setMediaItem(MediaItem.fromUri(rawUri))
                prepare()
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    finishOnce()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                finishOnce()
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Hard safety timeout so a codec hiccup on any device can never stall app startup.
    LaunchedEffect(playTrigger) {
        delay(7_000L)
        finishOnce()
    }

    val consumeClicksSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = consumeClicksSource,
                indication = null,
                onClick = {}
            )
            .testTag("app_intro_video_overlay")
    ) {
        val isPortrait = maxHeight >= maxWidth
        AndroidView(
            factory = { viewContext ->
                (LayoutInflater.from(viewContext)
                    .inflate(R.layout.view_intro_player, null, false) as PlayerView).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    resizeMode = if (isPortrait) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                }
            },
            update = { playerView ->
                if (playerView.player !== exoPlayer) {
                    playerView.player = exoPlayer
                }
                playerView.resizeMode = if (isPortrait) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
