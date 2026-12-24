package com.myvtube.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myvtube.app.data.VideoItem
import com.myvtube.app.ui.AppLayout
import com.myvtube.app.ui.components.UpNextVideoRow
import com.myvtube.app.ui.components.VideoThumbnail
import com.myvtube.app.ui.theme.LocalAppColors
import com.myvtube.app.ui.theme.LocalAppLayout

private enum class LibrarySection(val ytLabel: String, val nfLabel: String, val icon: ImageVector) {
    HISTORY("History", "Continue Watching", Icons.Default.History),
    FAVORITES("Favorites", "Favorites", Icons.Default.Favorite),
    WATCH_LATER("Watch Later", "My List", Icons.Default.Bookmark),
    OFFLINE("Offline", "Downloads", Icons.Default.DownloadDone)
}

@Composable
fun LibraryScreen(
    historyVideos: List<VideoItem>,
    favoriteVideos: List<VideoItem>,
    watchLaterVideos: List<VideoItem>,
    offlineVideos: List<VideoItem>,
    onPlayVideo: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isNetflix = LocalAppLayout.current == AppLayout.NETFLIX
    var selectedSection by remember { mutableStateOf(LibrarySection.HISTORY) }

    val activeList = when (selectedSection) {
        LibrarySection.HISTORY -> historyVideos
        LibrarySection.FAVORITES -> favoriteVideos
        LibrarySection.WATCH_LATER -> watchLaterVideos
        LibrarySection.OFFLINE -> offlineVideos
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            Text(
                text = if (isNetflix) "My Netflix" else "Library",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }

        if (historyVideos.isNotEmpty()) {
            item {
                Text(
                    text = "Recent",
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(historyVideos.take(10), key = { "recent_${it.id}" }) { video ->
                        Column(
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onPlayVideo(video) }
                        ) {
                            VideoThumbnail(
                                video = video,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = video.title,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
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
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.divider)
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibrarySection.entries.forEach { section ->
                    val selected = section == selectedSection
                    val label = if (isNetflix) section.nfLabel else section.ytLabel
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) colors.textPrimary else colors.surfaceElevated)
                            .clickable { selectedSection = section }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = null,
                            tint = if (selected) colors.background else if (section == LibrarySection.FAVORITES) colors.accent else colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            color = if (selected) colors.background else colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        if (activeList.isEmpty()) {
            item {
                val label = if (isNetflix) selectedSection.nfLabel else selectedSection.ytLabel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No videos in $label yet",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(activeList, key = { "lib_${selectedSection.name}_${it.id}" }) { video ->
                UpNextVideoRow(
                    video = video,
                    isCurrentlyPlaying = false,
                    onClick = { onPlayVideo(video) }
                )
            }
        }
    }
}
