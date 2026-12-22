package com.example.ui.vault

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.formatDuration
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.vault.VaultEncryptedDataSource
import com.example.vault.VaultFileCategory
import com.example.vault.VaultItem
import com.example.vault.VaultRepository
import com.example.viewmodel.PrivateVaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun PrivateVaultMediaViewer(
    item: VaultItem,
    viewModel: PrivateVaultViewModel,
    onRestore: (VaultItem) -> Unit,
    onDelete: (VaultItem) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C0F))
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        // Photos-style Translucent Rounded Top Bar
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vault_viewer_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Close viewer",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.formatLabel} • ${formatVaultFileSize(item.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onRestore(item) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vault_viewer_restore")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DriveFileMove,
                        contentDescription = "Restore to device",
                        tint = Color.White.copy(alpha = 0.9f)
                    )
                }
                IconButton(
                    onClick = { onDelete(item) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vault_viewer_delete")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete file",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (item.category) {
                VaultFileCategory.VIDEO -> VaultEncryptedVideoPlayer(
                    item = item,
                    repository = viewModel.repository
                )
                VaultFileCategory.AUDIO -> VaultEncryptedAudioPlayer(
                    item = item,
                    viewModel = viewModel
                )
                VaultFileCategory.IMAGE -> VaultEncryptedImageViewer(
                    item = item,
                    viewModel = viewModel
                )
                VaultFileCategory.OTHER -> VaultOtherFileViewer(
                    item = item,
                    viewModel = viewModel,
                    onRestore = { onRestore(item) },
                    onDelete = { onDelete(item) }
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VaultEncryptedVideoPlayer(
    item: VaultItem,
    repository: VaultRepository
) {
    val context = LocalContext.current
    var isPlaying by remember(item.id) { mutableStateOf(true) }
    var isBuffering by remember(item.id) { mutableStateOf(true) }
    var playbackError by remember(item.id) { mutableStateOf<String?>(null) }
    var positionMs by remember(item.id) { mutableLongStateOf(0L) }
    var durationMs by remember(item.id) { mutableLongStateOf(item.durationMs) }

    val exoPlayer = remember(item.id) {
        val dataSourceFactory = VaultEncryptedDataSource.Factory(
            blobsDir = repository.blobsDir,
            securityManager = repository.securityManager
        )
        val mediaItemBuilder = MediaItem.Builder()
            .setUri(VaultEncryptedDataSource.buildUri(item.id, item.extension))
        if (item.mimeType.isNotBlank() && !item.mimeType.equals("application/octet-stream", ignoreCase = true)) {
            mediaItemBuilder.setMimeType(item.mimeType)
        }
        val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(mediaItemBuilder.build())

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)

        ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setMediaSource(mediaSource)
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
                val dur = exoPlayer.duration
                if (dur > 0L) durationMs = dur
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                playbackError = "Unable to play this video format inside Private Vault."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
            delay(350L)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                }
            )

            if (isBuffering && playbackError == null) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            playbackError?.let { errMsg ->
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            playbackError = null
                            isBuffering = true
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        }
                    ) {
                        Text("Retry")
                    }
                }
            }
        }

        // Minimal Transport Controls
        VaultTransportControls(
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            onSeek = { target ->
                exoPlayer.seekTo(target)
                positionMs = target
            },
            onRewind10 = {
                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                exoPlayer.seekTo(target)
                positionMs = target
            },
            onForward10 = {
                val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(0L))
                exoPlayer.seekTo(target)
                positionMs = target
            },
            onTogglePlayPause = {
                when {
                    exoPlayer.playbackState == Player.STATE_ENDED -> {
                        exoPlayer.seekTo(0L)
                        exoPlayer.play()
                    }
                    exoPlayer.isPlaying -> exoPlayer.pause()
                    else -> exoPlayer.play()
                }
            }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VaultEncryptedAudioPlayer(
    item: VaultItem,
    viewModel: PrivateVaultViewModel
) {
    val context = LocalContext.current
    var isPlaying by remember(item.id) { mutableStateOf(true) }
    var playbackError by remember(item.id) { mutableStateOf<String?>(null) }
    var positionMs by remember(item.id) { mutableLongStateOf(0L) }
    var durationMs by remember(item.id) { mutableLongStateOf(item.durationMs) }
    var artBitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.id) {
        if (item.hasThumbnail) {
            artBitmap = viewModel.loadThumbnailBitmap(item.id)
        }
    }

    val exoPlayer = remember(item.id) {
        val dataSourceFactory = VaultEncryptedDataSource.Factory(
            blobsDir = viewModel.repository.blobsDir,
            securityManager = viewModel.repository.securityManager
        )
        val mediaItemBuilder = MediaItem.Builder()
            .setUri(VaultEncryptedDataSource.buildUri(item.id, item.extension))
        if (item.mimeType.isNotBlank() && !item.mimeType.equals("application/octet-stream", ignoreCase = true)) {
            mediaItemBuilder.setMimeType(item.mimeType)
        }
        val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(mediaItemBuilder.build())

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)

        ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setMediaSource(mediaSource)
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
                val dur = exoPlayer.duration
                if (dur > 0L) durationMs = dur
            }

            override fun onPlayerError(error: PlaybackException) {
                isPlaying = false
                playbackError = "Unable to play this audio format inside Private Vault."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
            delay(350L)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            val artSize = minOf(210.dp, (maxHeight * 0.42f).coerceAtLeast(96.dp))
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.size(artSize)
                    ) {
                        val bmp = artBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Audiotrack,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size((artSize * 0.36f).coerceAtLeast(36.dp))
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 14.dp else 24.dp))

                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = playbackError ?: "Encrypted In-Memory Playback • ${item.formatLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (playbackError != null) MaterialTheme.colorScheme.error else Color.White.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        VaultTransportControls(
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            onSeek = { target ->
                exoPlayer.seekTo(target)
                positionMs = target
            },
            onRewind10 = {
                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                exoPlayer.seekTo(target)
                positionMs = target
            },
            onForward10 = {
                val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(0L))
                exoPlayer.seekTo(target)
                positionMs = target
            },
            onTogglePlayPause = {
                when {
                    exoPlayer.playbackState == Player.STATE_ENDED -> {
                        exoPlayer.seekTo(0L)
                        exoPlayer.play()
                    }
                    exoPlayer.isPlaying -> exoPlayer.pause()
                    else -> exoPlayer.play()
                }
            }
        )
    }
}

@Composable
private fun VaultTransportControls(
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    onRewind10: () -> Unit,
    onForward10: () -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
    val sliderPos = (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                FazaSlider(
                    value = sliderPos,
                    onValueChange = { frac -> onSeek((frac * durationMs.coerceAtLeast(0L)).toLong()) },
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                    thumbRingColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                    Text(
                        text = formatDuration(durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onRewind10) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(24.dp))
                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(24.dp))
                    IconButton(onClick = onForward10) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultEncryptedImageViewer(
    item: VaultItem,
    viewModel: PrivateVaultViewModel
) {
    var bitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(item.id) { mutableStateOf(true) }
    var scale by remember(item.id) { mutableFloatStateOf(1f) }
    var offset by remember(item.id) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(item.id) {
        loading = true
        bitmap = viewModel.loadFullImageBitmap(item)
        loading = false
    }

    when {
        loading -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        bitmap != null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(item.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale > 1f) {
                                Offset(offset.x + pan.x, offset.y + pan.y)
                            } else {
                                Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val safeBitmap = bitmap ?: return@Box
                Image(
                    bitmap = safeBitmap.asImageBitmap(),
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }
        }
        else -> {
            Text(
                text = "Unable to decode encrypted image",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun VaultOtherFileViewer(
    item: VaultItem,
    viewModel: PrivateVaultViewModel,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val isPdf = item.mimeType.equals("application/pdf", ignoreCase = true) ||
        item.extension.equals("pdf", ignoreCase = true)
    val isText = item.mimeType.startsWith("text/", ignoreCase = true) ||
        item.extension.lowercase() in setOf("txt", "md", "json", "csv", "xml", "log", "ini", "yaml", "yml")

    when {
        isPdf -> VaultPdfViewer(item = item, viewModel = viewModel)
        isText -> VaultTextViewer(item = item, viewModel = viewModel)
        else -> VaultGenericFileInfo(item = item, onRestore = onRestore, onDelete = onDelete)
    }
}

@Composable
private fun VaultPdfViewer(
    item: VaultItem,
    viewModel: PrivateVaultViewModel
) {
    var pages by remember(item.id) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var loading by remember(item.id) { mutableStateOf(true) }
    var tempFile by remember(item.id) { mutableStateOf<File?>(null) }

    LaunchedEffect(item.id) {
        loading = true
        val file = viewModel.preparePdfSessionFile(item)
        tempFile = file
        pages = if (file != null) {
            withContext(Dispatchers.IO) {
                val rendered = mutableListOf<Bitmap>()
                runCatching {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val count = renderer.pageCount.coerceAtMost(25)
                            for (i in 0 until count) {
                                renderer.openPage(i).use { page ->
                                    val targetW = 1080
                                    val targetH = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * targetW)
                                        .toInt().coerceIn(200, 2400)
                                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(android.graphics.Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    rendered.add(bmp)
                                }
                            }
                        }
                    }
                }
                rendered
            }
        } else {
            emptyList()
        }
        // Immediately wipe temp file once pages are rendered into memory
        viewModel.clearSessionTempFiles()
        loading = false
    }

    DisposableEffect(item.id) {
        onDispose {
            viewModel.clearSessionTempFiles()
            tempFile = null
        }
    }

    when {
        loading -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        pages.isNotEmpty() -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pages.size) { index ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                bitmap = pages[index].asImageBitmap(),
                                contentDescription = "Page ${index + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
        else -> Text(
            text = "Unable to preview this PDF document",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun VaultTextViewer(
    item: VaultItem,
    viewModel: PrivateVaultViewModel
) {
    var content by remember(item.id) { mutableStateOf<String?>(null) }
    var loading by remember(item.id) { mutableStateOf(true) }

    LaunchedEffect(item.id) {
        loading = true
        content = viewModel.loadTextPreview(item)
        loading = false
    }

    when {
        loading -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        content != null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                val safeContent = content ?: return@Box
                Text(
                    text = safeContent,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                )
            }
        }
        else -> Text(
            text = "File is too large for inline text preview",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun VaultGenericFileInfo(
    item: VaultItem,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val addedDate = remember(item.addedAtMs) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.addedAtMs))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${item.formatLabel} • ${formatVaultFileSize(item.sizeBytes)}\nEncrypted on $addedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "This file is encrypted safely inside Private Vault. Restore it to device storage to open it in an external app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                AdaptiveSplitOrStack(
                    shouldStack = metrics.isNarrowPhone || metrics.isLargeFont,
                    first = { mod ->
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = mod.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Delete",
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    second = { mod ->
                        Button(
                            onClick = onRestore,
                            modifier = mod.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Restore",
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
            }
        }
    }
}

fun formatVaultFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(java.util.Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(java.util.Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(java.util.Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}
