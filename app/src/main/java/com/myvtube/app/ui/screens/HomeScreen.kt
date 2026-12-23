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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.myvtube.app.ui.AppLayout
import com.myvtube.app.ui.FeedFilter
import com.myvtube.app.ui.components.NetflixVideoCard
import com.myvtube.app.ui.components.PersonAvatar
import com.myvtube.app.ui.components.VideoThumbnail
import com.myvtube.app.ui.components.YouTubeVideoCard
import com.myvtube.app.ui.theme.LocalAppColors

@Composable
fun HomeScreen(
    appLayout: AppLayout,
    videos: List<VideoItem>,
    people: List<PersonEntity>,
    selectedPersonId: Long?,
    selectedFilter: FeedFilter,
    isSearchActive: Boolean,
    searchQuery: String,
    onToggleLayout: () -> Unit,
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
    val colors = LocalAppColors.current
    val isNetflix = appLayout == AppLayout.NETFLIX

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Bar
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
                    placeholder = { Text("Search your videos...", color = colors.textSecondary) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { onToggleSearch(false) }) {
                            Icon(Icons.Default.Close, "Close search", tint = colors.textPrimary)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.surfaceElevated,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedContainerColor = colors.surfaceElevated,
                        unfocusedContainerColor = colors.surfaceElevated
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
                if (isNetflix) {
                    // Netflix-style "N" Badge
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "N",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "MyVTube",
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                } else {
                    // YouTube-style Play Logo
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.accent),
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
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Instant Layout Switcher Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleLayout)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isNetflix) "Netflix" else "YouTube",
                        color = colors.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onOpenGoogleVideos, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.CloudQueue, "Google Videos", tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = onOpenAddLink, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.Add, "Add link", tint = colors.textPrimary, modifier = Modifier.size(22.dp))
                }
                IconButton(onClick = { onToggleSearch(true) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.Search, "Search", tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = onOpenSecurity, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.Lock, "Lock & Vault", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onOpenUpdate, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.SystemUpdate, "Update App", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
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
                val chipShape = if (isNetflix) RoundedCornerShape(20.dp) else RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .clip(chipShape)
                        .background(if (selected) colors.textPrimary else colors.surfaceElevated)
                        .then(
                            if (isNetflix && !selected) {
                                Modifier.border(0.5.dp, colors.divider, chipShape)
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelectFilter(filter) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = filter.label,
                        color = if (selected) colors.background else colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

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
                                    if (isSelected) Modifier.border(2.dp, colors.accent, CircleShape) else Modifier
                                )
                                .padding(2.dp)
                        ) {
                            PersonAvatar(person = person, sizeDp = 44)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = person.name,
                            color = if (isSelected) colors.accent else colors.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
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
                        tint = colors.textSecondary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (selectedFilter == FeedFilter.ALL && searchQuery.isBlank()) {
                            "Your personal video feed is empty"
                        } else {
                            "No videos match this filter"
                        },
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Paste any direct video link (.mp4, .m3u8) or webpage with videos to watch.",
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onOpenAddLink,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Video Link", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else if (isNetflix) {
            NetflixHomeFeed(
                videos = videos,
                showHero = selectedFilter == FeedFilter.ALL && searchQuery.isBlank() && selectedPersonId == null,
                isFiltered = selectedFilter != FeedFilter.ALL || searchQuery.isNotBlank() || selectedPersonId != null,
                onPlayVideo = onPlayVideo,
                onToggleFavorite = onToggleFavorite,
                onToggleWatchLater = onToggleWatchLater,
                onToggleHidden = onToggleHidden,
                onCopyUrl = { video -> clipboard.setText(AnnotatedString(video.streamUrl)) },
                onDeleteVideo = onDeleteVideo
            )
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

@Composable
private fun NetflixHomeFeed(
    videos: List<VideoItem>,
    showHero: Boolean,
    isFiltered: Boolean,
    onPlayVideo: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onToggleHidden: (VideoItem) -> Unit,
    onCopyUrl: (VideoItem) -> Unit,
    onDeleteVideo: (VideoItem) -> Unit
) {
    val colors = LocalAppColors.current

    val heroVideo = remember(videos) {
        videos.firstOrNull { it.isFavorite } ?: videos.first()
    }
    val continueWatching = remember(videos) {
        videos.filter { it.lastWatchedAt > 0L || it.lastPositionMs > 0L }
            .sortedByDescending { it.lastWatchedAt }
    }
    val myList = remember(videos) { videos.filter { it.isWatchLater } }
    val favorites = remember(videos) { videos.filter { it.isFavorite } }
    val recentlyAdded = remember(videos) { videos.sortedByDescending { it.addedAt } }
    val standardVideos = remember(videos) {
        videos.filter { it.mediaType in listOf("MP4", "WEBM", "MKV", "VIDEO", "LOCAL") }
    }
    val streamsAndWeb = remember(videos) {
        videos.filter { it.mediaType in listOf("HLS", "DASH") || it.isWebEmbed }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showHero) {
            item(key = "nf_hero") {
                NetflixHeroBanner(
                    video = heroVideo,
                    onPlay = { onPlayVideo(heroVideo) },
                    onToggleMyList = { onToggleWatchLater(heroVideo) }
                )
            }
        }

        if (isFiltered) {
            item(key = "nf_filtered") {
                NetflixCarouselSection(
                    title = "Results (${videos.size})",
                    videos = videos,
                    onPlayVideo = onPlayVideo,
                    onToggleFavorite = onToggleFavorite,
                    onToggleWatchLater = onToggleWatchLater,
                    onToggleHidden = onToggleHidden,
                    onCopyUrl = onCopyUrl,
                    onDeleteVideo = onDeleteVideo
                )
            }
        } else {
            if (continueWatching.isNotEmpty()) {
                item(key = "nf_continue") {
                    NetflixCarouselSection(
                        title = "Continue Watching",
                        videos = continueWatching,
                        onPlayVideo = onPlayVideo,
                        onToggleFavorite = onToggleFavorite,
                        onToggleWatchLater = onToggleWatchLater,
                        onToggleHidden = onToggleHidden,
                        onCopyUrl = onCopyUrl,
                        onDeleteVideo = onDeleteVideo
                    )
                }
            }

            if (myList.isNotEmpty()) {
                item(key = "nf_mylist") {
                    NetflixCarouselSection(
                        title = "My List",
                        videos = myList,
                        onPlayVideo = onPlayVideo,
                        onToggleFavorite = onToggleFavorite,
                        onToggleWatchLater = onToggleWatchLater,
                        onToggleHidden = onToggleHidden,
                        onCopyUrl = onCopyUrl,
                        onDeleteVideo = onDeleteVideo
                    )
                }
            }

            if (favorites.isNotEmpty()) {
                item(key = "nf_favorites") {
                    NetflixCarouselSection(
                        title = "Top Favorites",
                        videos = favorites,
                        onPlayVideo = onPlayVideo,
                        onToggleFavorite = onToggleFavorite,
                        onToggleWatchLater = onToggleWatchLater,
                        onToggleHidden = onToggleHidden,
                        onCopyUrl = onCopyUrl,
                        onDeleteVideo = onDeleteVideo
                    )
                }
            }

            item(key = "nf_recent") {
                NetflixCarouselSection(
                    title = "Recently Added",
                    videos = recentlyAdded,
                    onPlayVideo = onPlayVideo,
                    onToggleFavorite = onToggleFavorite,
                    onToggleWatchLater = onToggleWatchLater,
                    onToggleHidden = onToggleHidden,
                    onCopyUrl = onCopyUrl,
                    onDeleteVideo = onDeleteVideo
                )
            }

            if (standardVideos.isNotEmpty() && standardVideos.size < videos.size) {
                item(key = "nf_videos") {
                    NetflixCarouselSection(
                        title = "Videos",
                        videos = standardVideos,
                        onPlayVideo = onPlayVideo,
                        onToggleFavorite = onToggleFavorite,
                        onToggleWatchLater = onToggleWatchLater,
                        onToggleHidden = onToggleHidden,
                        onCopyUrl = onCopyUrl,
                        onDeleteVideo = onDeleteVideo
                    )
                }
            }

            if (streamsAndWeb.isNotEmpty()) {
                item(key = "nf_streams") {
                    NetflixCarouselSection(
                        title = "Streams & Web",
                        videos = streamsAndWeb,
                        onPlayVideo = onPlayVideo,
                        onToggleFavorite = onToggleFavorite,
                        onToggleWatchLater = onToggleWatchLater,
                        onToggleHidden = onToggleHidden,
                        onCopyUrl = onCopyUrl,
                        onDeleteVideo = onDeleteVideo
                    )
                }
            }
        }
    }
}

@Composable
private fun NetflixHeroBanner(
    video: VideoItem,
    onPlay: () -> Unit,
    onToggleMyList: () -> Unit
) {
    val colors = LocalAppColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(14.dp))
            .border(0.5.dp, colors.divider, RoundedCornerShape(14.dp))
            .clickable(onClick = onPlay)
    ) {
        VideoThumbnail(
            video = video,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.1f),
                            Color.Black.copy(alpha = 0.45f),
                            Color.Black.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = "FEATURED • ${video.mediaType}",
                color = colors.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = video.title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = video.sourceDomain,
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Play", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Button(
                    onClick = onToggleMyList,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceHighlight.copy(alpha = 0.85f),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (video.isWatchLater) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (video.isWatchLater) "In My List" else "My List",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun NetflixCarouselSection(
    title: String,
    videos: List<VideoItem>,
    onPlayVideo: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onToggleHidden: (VideoItem) -> Unit,
    onCopyUrl: (VideoItem) -> Unit,
    onDeleteVideo: (VideoItem) -> Unit
) {
    val colors = LocalAppColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos, key = { "${title}_${it.id}" }) { video ->
                NetflixVideoCard(
                    video = video,
                    onPlay = { onPlayVideo(video) },
                    onToggleFavorite = { onToggleFavorite(video) },
                    onToggleWatchLater = { onToggleWatchLater(video) },
                    onToggleHidden = { onToggleHidden(video) },
                    onCopyUrl = { onCopyUrl(video) },
                    onDelete = { onDeleteVideo(video) }
                )
            }
        }
    }
}

