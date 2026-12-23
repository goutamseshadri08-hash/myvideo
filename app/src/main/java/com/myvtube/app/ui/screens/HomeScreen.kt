package com.myvtube.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myvtube.app.data.PersonEntity
import com.myvtube.app.data.VideoItem
import com.myvtube.app.ui.FeedFilter
import com.myvtube.app.ui.components.PersonAvatar
import com.myvtube.app.ui.components.YouTubeVideoCard
import com.myvtube.app.ui.theme.YtBackground
import com.myvtube.app.ui.theme.YtDivider
import com.myvtube.app.ui.theme.YtRed
import com.myvtube.app.ui.theme.YtSurfaceElevated
import com.myvtube.app.ui.theme.YtTextPrimary
import com.myvtube.app.ui.theme.YtTextSecondary

@Composable
fun HomeScreen(
    videos: List<VideoItem>,
    people: List<PersonEntity>,
    selectedPersonId: Long?,
    selectedFilter: FeedFilter,
    isSearchActive: Boolean,
    searchQuery: String,
    onSelectPerson: (Long?) -> Unit,
    onSelectFilter: (FeedFilter) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAddLink: () -> Unit,
    onOpenGoogleVideos: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenUpdate: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onToggleHidden: (VideoItem) -> Unit,
    onDeleteVideo: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(YtBackground)
    ) {
        // YouTube-style Top Bar
        if (isSearchActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search your videos...", color = YtTextSecondary) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { onToggleSearch(false) }) {
                            Icon(Icons.Default.Close, "Close search", tint = YtTextPrimary)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = YtRed,
                        unfocusedBorderColor = YtSurfaceElevated,
                        focusedTextColor = YtTextPrimary,
                        unfocusedTextColor = YtTextPrimary,
                        focusedContainerColor = YtSurfaceElevated,
                        unfocusedContainerColor = YtSurfaceElevated
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // YouTube-style Play Logo
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(YtRed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "MyVTube",
                    color = YtTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onOpenGoogleVideos) {
                    Icon(Icons.Default.CloudQueue, "Google Videos", tint = YtTextPrimary)
                }
                IconButton(onClick = onOpenAddLink) {
                    Icon(Icons.Default.Add, "Add link", tint = YtTextPrimary)
                }
                IconButton(onClick = { onToggleSearch(true) }) {
                    Icon(Icons.Default.Search, "Search", tint = YtTextPrimary)
                }
                IconButton(onClick = onOpenSecurity) {
                    Icon(Icons.Default.Lock, "Lock & Vault", tint = YtTextPrimary)
                }
                IconButton(onClick = onOpenUpdate) {
                    Icon(Icons.Default.SystemUpdate, "Update App", tint = YtTextPrimary)
                }
            }
        }

        // Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeedFilter.entries.forEach { filter ->
                val selected = filter == selectedFilter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) YtTextPrimary else YtSurfaceElevated)
                        .clickable { onSelectFilter(filter) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = filter.label,
                        color = if (selected) YtBackground else YtTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        HorizontalDivider(color = YtDivider, thickness = 0.5.dp)

        if (people.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                people.forEach { person ->
                    val isSelected = person.id == selectedPersonId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(56.dp)
                            .clickable { onSelectPerson(person.id) }
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(
                                    if (isSelected) Modifier.border(2.dp, YtRed, CircleShape) else Modifier
                                )
                                .padding(2.dp)
                        ) {
                            PersonAvatar(person = person, sizeDp = 44)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = person.name,
                            color = if (isSelected) YtRed else YtTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = YtDivider, thickness = 0.5.dp)
        }

        if (videos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = YtTextSecondary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (selectedFilter == FeedFilter.ALL && searchQuery.isBlank()) {
                            "Your personal video feed is empty"
                        } else {
                            "No videos match this filter"
                        },
                        color = YtTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Paste any direct video link (.mp4, .m3u8) or webpage with videos to watch in a YouTube-style player.",
                        color = YtTextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onOpenAddLink,
                        colors = ButtonDefaults.buttonColors(containerColor = YtRed, contentColor = Color.White),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Video Link", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
            ) {
                items(videos, key = { it.id }) { video ->
                    YouTubeVideoCard(
                        video = video,
                        onPlay = { onPlayVideo(video) },
                        onToggleFavorite = { onToggleFavorite(video) },
                        onToggleWatchLater = { onToggleWatchLater(video) },
                        onToggleHidden = { onToggleHidden(video) },
                        onCopyUrl = { clipboard.setText(AnnotatedString(video.streamUrl)) },
                        onDelete = { onDeleteVideo(video) }
                    )
                }
            }
        }
    }
}
