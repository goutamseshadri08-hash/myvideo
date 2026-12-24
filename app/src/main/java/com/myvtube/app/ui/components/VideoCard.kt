package com.myvtube.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.myvtube.app.data.VideoItem
import com.myvtube.app.ui.theme.LocalAppColors
import com.myvtube.app.ui.theme.YtRed
import com.myvtube.app.ui.theme.YtSurfaceElevated
import com.myvtube.app.ui.theme.YtTextPrimary
import com.myvtube.app.ui.theme.YtTextSecondary

@Composable
fun VideoThumbnail(
    video: VideoItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .build()
    }

    val modelData = video.thumbnailUrl ?: if (!video.isWebEmbed) video.streamUrl else null

    Box(
        modifier = modifier
            .background(Color(0xFF1E1E1E)),
        contentAlignment = Alignment.Center
    ) {
        if (modelData != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(modelData)
                    .videoFrameMillis(2000)
                    .crossfade(true)
                    .build(),
                imageLoader = imageLoader,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.VideoLibrary,
                contentDescription = null,
                tint = YtTextSecondary.copy(alpha = 0.5f),
                modifier = Modifier.size(40.dp)
            )
        }

        // Offline status badge (top-left)
        if (video.offlineStatus == "READY" || video.offlineStatus == "DOWNLOADING") {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (video.offlineStatus == "READY") Color(0xFF1B5E20).copy(alpha = 0.9f)
                        else Color.Black.copy(alpha = 0.8f)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (video.offlineStatus == "READY") "OFFLINE" else "SAVING...",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Badge: Duration if known, else media type
        val badgeText = if (video.durationMs > 0L) {
            formatDuration(video.durationMs)
        } else {
            video.mediaType
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.82f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = badgeText,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Red watch progress bar at bottom of thumbnail
        if (video.durationMs > 0L && video.lastPositionMs > 0L) {
            val accentColor = LocalAppColors.current.accent
            val fraction = (video.lastPositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(3.dp)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
fun YouTubeVideoCard(
    video: VideoItem,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onToggleHidden: () -> Unit = {},
    onCopyUrl: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(bottom = 16.dp)
    ) {
        VideoThumbnail(
            video = video,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Domain Avatar
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(avatarColorForDomain(video.sourceDomain)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = video.sourceDomain.firstOrNull()?.uppercase() ?: "V",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = YtTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${video.sourceDomain} • ${video.mediaType} • ${formatTimeAgo(video.addedAt)}",
                    color = YtTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More options",
                        tint = YtTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(YtSurfaceElevated)
                ) {
                    DropdownMenuItem(
                        text = { Text("Play", color = YtTextPrimary) },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = YtTextPrimary) },
                        onClick = {
                            menuExpanded = false
                            onPlay()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (video.isFavorite) "Remove Favorite" else "Add to Favorites",
                                color = YtTextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (video.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                null,
                                tint = if (video.isFavorite) YtRed else YtTextPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleFavorite()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (video.isWatchLater) "Remove Watch Later" else "Save to Watch Later",
                                color = YtTextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (video.isWatchLater) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                null,
                                tint = YtTextPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleWatchLater()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (video.isHidden) "Unhide (Move to Home)" else "Hide (Private Vault)",
                                color = YtTextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (video.isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                null,
                                tint = YtTextPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleHidden()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Copy Link", color = YtTextPrimary) },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = YtTextPrimary) },
                        onClick = {
                            menuExpanded = false
                            onCopyUrl()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color(0xFFFF6B6B)) },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color(0xFFFF6B6B)) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun NetflixVideoCard(
    video: VideoItem,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onToggleHidden: () -> Unit = {},
    onCopyUrl: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(204.dp)
            .clickable(onClick = onPlay)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceElevated)
        ) {
            VideoThumbnail(
                video = video,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More options",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(colors.surfaceElevated)
                ) {
                    DropdownMenuItem(
                        text = { Text("Play", color = colors.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = colors.textPrimary) },
                        onClick = {
                            menuExpanded = false
                            onPlay()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (video.isFavorite) "Remove Favorite" else "Add to Favorites",
                                color = colors.textPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (video.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                null,
                                tint = if (video.isFavorite) colors.accent else colors.textPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleFavorite()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (video.isWatchLater) "Remove from My List" else "Add to My List",
                                color = colors.textPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (video.isWatchLater) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                null,
                                tint = colors.textPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleWatchLater()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (video.isHidden) "Unhide (Move to Home)" else "Hide (Private Vault)",
                                color = colors.textPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (video.isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                null,
                                tint = colors.textPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleHidden()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Copy Link", color = colors.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = colors.textPrimary) },
                        onClick = {
                            menuExpanded = false
                            onCopyUrl()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color(0xFFFF6B6B)) },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color(0xFFFF6B6B)) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = video.title,
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${video.sourceDomain} • ${video.mediaType}",
            color = colors.textSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun UpNextVideoRow(
    video: VideoItem,
    isCurrentlyPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(if (isCurrentlyPlaying) colors.surfaceElevated.copy(alpha = 0.6f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VideoThumbnail(
            video = video,
            modifier = Modifier
                .width(148.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = video.title,
                color = if (isCurrentlyPlaying) colors.accent else colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${video.sourceDomain} • ${video.mediaType}",
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
