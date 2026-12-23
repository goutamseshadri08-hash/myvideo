package com.myvtube.app.ui.player

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.myvtube.app.data.VideoItem
import com.myvtube.app.ui.AppLayout
import com.myvtube.app.ui.PlayerUiState
import com.myvtube.app.ui.components.UpNextVideoRow
import com.myvtube.app.ui.components.VideoThumbnail
import com.myvtube.app.ui.components.formatDuration
import com.myvtube.app.ui.theme.LocalAppColors
import com.myvtube.app.ui.theme.LocalAppLayout
import kotlinx.coroutines.delay

@Composable
fun YouTubeWatchOverlay(
    playerState: PlayerUiState,
    exoPlayer: ExoPlayer,
    allVideos: List<VideoItem>,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleFullscreen: () -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onSwitchToWebPlayer: () -> Unit,
    onRetry: () -> Unit,
    onOpenFaceTags: (VideoItem) -> Unit,
    onOpenCast: (VideoItem) -> Unit,
    onSelectVideo: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onToggleHidden: (VideoItem) -> Unit = {}
) {
    val video = playerState.currentVideo ?: return
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val colors = LocalAppColors.current
    val isNetflix = LocalAppLayout.current == AppLayout.NETFLIX

    BackHandler(enabled = playerState.isExpanded) {
        if (playerState.isFullscreen) {
            onToggleFullscreen()
        } else {
            onMinimize()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .then(if (!playerState.isFullscreen) Modifier.statusBarsPadding() else Modifier)
    ) {
        // Video Player Surface (16:9 in portrait, full screen in fullscreen)
        Box(
            modifier = if (playerState.isFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            }
                .background(Color.Black)
        ) {
            if (video.isWebEmbed) {
                WebEmbedPlayer(
                    url = video.streamUrl,
                    onMinimize = onMinimize,
                    onToggleFullscreen = onToggleFullscreen,
                    isFullscreen = playerState.isFullscreen,
                    onOpenExternal = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.originalUrl)))
                    }
                )
            } else {
                NativeExoPlayerBox(
                    exoPlayer = exoPlayer,
                    playerState = playerState,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekTo = onSeekTo,
                    onSeekBy = onSeekBy,
                    onPlayNext = onPlayNext,
                    onPlayPrevious = onPlayPrevious,
                    onSetSpeed = onSetSpeed,
                    onToggleFullscreen = onToggleFullscreen,
                    onMinimize = onMinimize,
                    onSwitchToWebPlayer = onSwitchToWebPlayer,
                    onRetry = onRetry,
                    onOpenCast = { onOpenCast(video) }
                )
            }
        }

        // Video Details + Action Pills + Up Next Queue (hidden in fullscreen)
        if (!playerState.isFullscreen) {
            val upNextList = remember(allVideos, video.id) {
                allVideos.filter { it.id != video.id }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = video.title,
                            color = colors.textPrimary,
                            fontSize = if (isNetflix) 20.sp else 18.sp,
                            fontWeight = if (isNetflix) FontWeight.ExtraBold else FontWeight.Bold,
                            lineHeight = 24.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${video.sourceDomain} • ${video.mediaType} • ${video.originalUrl}",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Action Pills Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionPill(
                            icon = if (video.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            label = if (video.isFavorite) "Favorited" else "Favorite",
                            tint = if (video.isFavorite) colors.accent else colors.textPrimary,
                            onClick = { onToggleFavorite(video) }
                        )
                        ActionPill(
                            icon = if (video.isWatchLater) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            label = if (isNetflix) {
                                if (video.isWatchLater) "In My List" else "My List"
                            } else {
                                if (video.isWatchLater) "Saved" else "Watch Later"
                            },
                            onClick = { onToggleWatchLater(video) }
                        )
                        ActionPill(
                            icon = Icons.Default.Face,
                            label = "People",
                            onClick = { onOpenFaceTags(video) }
                        )
                        ActionPill(
                            icon = if (video.isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            label = if (video.isHidden) "Unhide" else "Hide",
                            onClick = { onToggleHidden(video) }
                        )
                        ActionPill(
                            icon = Icons.Default.Cast,
                            label = "Cast",
                            onClick = { onOpenCast(video) }
                        )
                        ActionPill(
                            icon = Icons.Default.Share,
                            label = "Share",
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, video.originalUrl)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share video link"))
                            }
                        )
                        ActionPill(
                            icon = Icons.Default.ContentCopy,
                            label = "Copy URL",
                            onClick = {
                                clipboard.setText(AnnotatedString(video.streamUrl))
                            }
                        )
                        ActionPill(
                            icon = Icons.Default.OpenInBrowser,
                            label = "Browser",
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.originalUrl)))
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = colors.divider)

                    if (upNextList.isNotEmpty()) {
                        Text(
                            text = if (isNetflix) "More Like This" else "Up Next",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                items(upNextList, key = { it.id }) { nextVideo ->
                    UpNextVideoRow(
                        video = nextVideo,
                        isCurrentlyPlaying = false,
                        onClick = { onSelectVideo(nextVideo) }
                    )
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun NativeExoPlayerBox(
    exoPlayer: ExoPlayer,
    playerState: PlayerUiState,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleFullscreen: () -> Unit,
    onMinimize: () -> Unit,
    onSwitchToWebPlayer: () -> Unit,
    onRetry: () -> Unit,
    onOpenCast: () -> Unit
) {
    val colors = LocalAppColors.current
    val isNetflix = LocalAppLayout.current == AppLayout.NETFLIX
    var controlsVisible by remember { mutableStateOf(true) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(controlsVisible, playerState.isPlaying) {
        if (controlsVisible && playerState.isPlaying) {
            delay(3200)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(700)
            seekFeedback = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Tap & double-tap gesture layer
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { controlsVisible = !controlsVisible },
                            onDoubleTap = {
                                onSeekBy(-10_000L)
                                seekFeedback = "-10s"
                            }
                        )
                    }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { controlsVisible = !controlsVisible },
                            onDoubleTap = {
                                onSeekBy(10_000L)
                                seekFeedback = "+10s"
                            }
                        )
                    }
            )
        }

        // Double-tap seek indicator
        if (seekFeedback != null) {
            Box(
                modifier = Modifier
                    .align(if (seekFeedback!!.startsWith("-")) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 36.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (seekFeedback!!.startsWith("-")) Icons.Default.FastRewind else Icons.Default.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(seekFeedback!!, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Error overlay
        if (playerState.error != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Playback error: ${playerState.error}",
                        color = Color(0xFFFF8A80),
                        fontSize = 13.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                        ) {
                            Text("Retry", color = Color.White, fontSize = 12.sp)
                        }
                        Button(
                            onClick = onSwitchToWebPlayer,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                        ) {
                            Text("Play in Web Player", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Controls overlay
        AnimatedVisibility(
            visible = playerState.error == null && (controlsVisible || playerState.isBuffering || !playerState.isPlaying),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.65f),
                                Color.Black.copy(alpha = 0.2f),
                                Color.Black.copy(alpha = 0.75f)
                            )
                        )
                    )
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onMinimize) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Minimize",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = playerState.currentVideo?.title.orEmpty(),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenCast) {
                        Icon(Icons.Default.Cast, "Cast", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Box {
                        IconButton(onClick = { speedMenuOpen = true }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Speed, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(
                            expanded = speedMenuOpen,
                            onDismissRequest = { speedMenuOpen = false },
                            modifier = Modifier.background(colors.surfaceElevated)
                        ) {
                            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${speed}x",
                                            color = if (playerState.playbackSpeed == speed) colors.accent else colors.textPrimary,
                                            fontWeight = if (playerState.playbackSpeed == speed) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        speedMenuOpen = false
                                        onSetSpeed(speed)
                                    }
                                )
                            }
                        }
                    }
                }

                // Center playback controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(if (isNetflix) 18.dp else 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPlayPrevious) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White,
                            modifier = Modifier.size(if (isNetflix) 28.dp else 34.dp)
                        )
                    }

                    if (isNetflix) {
                        IconButton(onClick = {
                            onSeekBy(-10_000L)
                            seekFeedback = "-10s"
                        }) {
                            Icon(
                                imageVector = Icons.Default.FastRewind,
                                contentDescription = "Rewind 10s",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playerState.isBuffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    if (isNetflix) {
                        IconButton(onClick = {
                            onSeekBy(10_000L)
                            seekFeedback = "+10s"
                        }) {
                            Icon(
                                imageVector = Icons.Default.FastForward,
                                contentDescription = "Forward 10s",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    IconButton(onClick = onPlayNext) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White,
                            modifier = Modifier.size(if (isNetflix) 28.dp else 34.dp)
                        )
                    }
                }

                // Bottom scrubber bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    val duration = playerState.durationMs.coerceAtLeast(1L)
                    var isDragging by remember { mutableStateOf(false) }
                    var dragPos by remember { mutableStateOf(0f) }

                    val sliderValue = if (isDragging) {
                        dragPos
                    } else {
                        (playerState.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatDuration(playerState.currentPositionMs)} / ${formatDuration(playerState.durationMs)}",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = onToggleFullscreen, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = if (playerState.isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = "Fullscreen",
                                tint = Color.White
                            )
                        }
                    }

                    Slider(
                        value = sliderValue,
                        onValueChange = {
                            isDragging = true
                            dragPos = it
                        },
                        onValueChangeFinished = {
                            isDragging = false
                            onSeekTo((dragPos * duration).toLong())
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebEmbedPlayer(
    url: String,
    isFullscreen: Boolean,
    onMinimize: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onOpenExternal: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
                    val webView = this
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(webView, true)
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        javaScriptCanOpenWindowsAutomatically = true
                        mediaPlaybackRequiresUserGesture = false
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        userAgentString =
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                    }
                    webViewClient = WebViewClient()
                    webChromeClient = WebChromeClient()
                    loadUrl(url)
                }
            },
            update = { webView ->
                if (webView.url != url) {
                    webView.loadUrl(url)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Minimal floating top controls for WebEmbed
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.65f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMinimize, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.KeyboardArrowDown, "Minimize", tint = Color.White)
            }
            IconButton(onClick = onToggleFullscreen, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    "Fullscreen",
                    tint = Color.White
                )
            }
            IconButton(onClick = onOpenExternal, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.OpenInBrowser, "Open Browser", tint = Color.White)
            }
        }
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint ?: colors.textPrimary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun YouTubeMiniPlayer(
    playerState: PlayerUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = playerState.currentVideo ?: return
    val colors = LocalAppColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .clickable(onClick = onExpand)
    ) {
        // Thin red progress bar at top of mini-player
        if (!video.isWebEmbed && playerState.durationMs > 0L) {
            val fraction = (playerState.currentPositionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(colors.divider)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(2.dp)
                        .background(colors.accent)
                )
            }
        } else {
            HorizontalDivider(color = colors.divider, thickness = 1.dp)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoThumbnail(
                video = video,
                modifier = Modifier
                    .width(106.dp)
                    .height(60.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = video.sourceDomain,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!video.isWebEmbed) {
                IconButton(onClick = onTogglePlayPause) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = colors.textPrimary
                    )
                }
            }

            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = colors.textPrimary
                )
            }
        }
    }
}
