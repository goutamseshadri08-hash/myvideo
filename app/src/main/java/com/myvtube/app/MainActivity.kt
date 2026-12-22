package com.myvtube.app

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.myvtube.app.ui.MainTab
import com.myvtube.app.ui.MainViewModel
import com.myvtube.app.ui.components.AddLinkSheet
import com.myvtube.app.ui.components.FaceTagSheet
import com.myvtube.app.ui.components.GoogleVideosBrowserSheet
import com.myvtube.app.ui.components.UpdateSheet
import com.myvtube.app.ui.player.YouTubeMiniPlayer
import com.myvtube.app.ui.player.YouTubeWatchOverlay
import com.myvtube.app.ui.screens.HomeScreen
import com.myvtube.app.ui.screens.LibraryScreen
import com.myvtube.app.ui.theme.MyVTubeTheme
import com.myvtube.app.ui.theme.YtBackground
import com.myvtube.app.ui.theme.YtSurface
import com.myvtube.app.ui.theme.YtTextPrimary
import com.myvtube.app.ui.theme.YtTextSecondary

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            MyVTubeTheme {
                MyVTubeApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.openAddLinkSheet(sharedText)
            }
        }
    }
}

@Composable
fun MyVTubeApp(viewModel: MainViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val filteredVideos by viewModel.filteredVideos.collectAsState()
    val allVideos by viewModel.allVideos.collectAsState()
    val favoriteVideos by viewModel.favoriteVideos.collectAsState()
    val watchLaterVideos by viewModel.watchLaterVideos.collectAsState()
    val watchHistory by viewModel.watchHistory.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val addLinkState by viewModel.addLinkState.collectAsState()
    val allPeople by viewModel.allPeople.collectAsState()
    val selectedPersonId by viewModel.selectedPersonId.collectAsState()
    val googleBrowserVisible by viewModel.googleBrowserVisible.collectAsState()
    val updateSheetVisible by viewModel.updateSheetVisible.collectAsState()
    val faceTagState by viewModel.faceTagState.collectAsState()
    val taggedPeople by viewModel.taggedPeopleForTargetVideo.collectAsState()

    val context = LocalContext.current

    // Handle fullscreen landscape orientation & system bars
    DisposableEffect(playerState.isFullscreen) {
        val activity = context as? Activity
        if (activity != null) {
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (playerState.isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(YtBackground)
    ) {
        Scaffold(
            containerColor = YtBackground,
            bottomBar = {
                if (!playerState.isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(YtSurface)
                            .navigationBarsPadding()
                    ) {
                        if (playerState.currentVideo != null) {
                            YouTubeMiniPlayer(
                                playerState = playerState,
                                onExpand = { viewModel.expandPlayer() },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onClose = { viewModel.closePlayer() }
                            )
                        }
                        NavigationBar(
                            containerColor = YtBackground,
                            contentColor = YtTextPrimary
                        ) {
                            NavigationBarItem(
                                selected = selectedTab == MainTab.HOME,
                                onClick = { viewModel.selectTab(MainTab.HOME) },
                                icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                label = { Text("Home") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = YtTextPrimary,
                                    selectedTextColor = YtTextPrimary,
                                    unselectedIconColor = YtTextSecondary,
                                    unselectedTextColor = YtTextSecondary,
                                    indicatorColor = Color.Transparent
                                )
                            )
                            NavigationBarItem(
                                selected = false,
                                onClick = { viewModel.openAddLinkSheet() },
                                icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = "Add") },
                                label = { Text("Add Link") },
                                colors = NavigationBarItemDefaults.colors(
                                    unselectedIconColor = YtTextPrimary,
                                    unselectedTextColor = YtTextPrimary,
                                    indicatorColor = Color.Transparent
                                )
                            )
                            NavigationBarItem(
                                selected = selectedTab == MainTab.LIBRARY,
                                onClick = { viewModel.selectTab(MainTab.LIBRARY) },
                                icon = { Icon(Icons.Default.VideoLibrary, contentDescription = "Library") },
                                label = { Text("Library") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = YtTextPrimary,
                                    selectedTextColor = YtTextPrimary,
                                    unselectedIconColor = YtTextSecondary,
                                    unselectedTextColor = YtTextSecondary,
                                    indicatorColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    MainTab.HOME -> HomeScreen(
                        videos = filteredVideos,
                        people = allPeople,
                        selectedPersonId = selectedPersonId,
                        selectedFilter = selectedFilter,
                        isSearchActive = isSearchActive,
                        searchQuery = searchQuery,
                        onSelectPerson = viewModel::selectPersonFilter,
                        onSelectFilter = viewModel::selectFilter,
                        onToggleSearch = viewModel::setSearchActive,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onOpenAddLink = { viewModel.openAddLinkSheet() },
                        onOpenGoogleVideos = viewModel::openGoogleBrowser,
                        onOpenUpdate = viewModel::openUpdateSheet,
                        onPlayVideo = viewModel::playVideo,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onToggleWatchLater = viewModel::toggleWatchLater,
                        onDeleteVideo = viewModel::deleteVideo
                    )

                    MainTab.LIBRARY -> LibraryScreen(
                        historyVideos = watchHistory,
                        favoriteVideos = favoriteVideos,
                        watchLaterVideos = watchLaterVideos,
                        onPlayVideo = viewModel::playVideo
                    )
                }
            }
        }

        // Expanded YouTube-style Watch Screen Overlay
        if (playerState.isExpanded && playerState.currentVideo != null) {
            YouTubeWatchOverlay(
                playerState = playerState,
                exoPlayer = viewModel.exoPlayer,
                allVideos = allVideos,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onSeekBy = viewModel::seekBy,
                onPlayNext = viewModel::playNext,
                onPlayPrevious = viewModel::playPrevious,
                onSetSpeed = viewModel::setPlaybackSpeed,
                onToggleFullscreen = viewModel::toggleFullscreen,
                onMinimize = viewModel::minimizePlayer,
                onClose = viewModel::closePlayer,
                onSwitchToWebPlayer = viewModel::switchToWebPlayer,
                onRetry = { playerState.currentVideo?.let(viewModel::playVideo) },
                onOpenFaceTags = viewModel::openFaceTagSheet,
                onSelectVideo = viewModel::playVideo,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleWatchLater = viewModel::toggleWatchLater
            )
        }

        // Add Link Bottom Sheet
        AddLinkSheet(
            state = addLinkState,
            onDismiss = viewModel::closeAddLinkSheet,
            onUrlChange = viewModel::updateAddLinkInput,
            onScan = viewModel::scanLink,
            onSave = viewModel::saveExtractedVideo
        )

        // Google Photos / Drive Browser
        GoogleVideosBrowserSheet(
            isVisible = googleBrowserVisible,
            onDismiss = viewModel::closeGoogleBrowser,
            onAddGoogleVideo = viewModel::saveGoogleVideo
        )

        // App Self-Update Sheet
        UpdateSheet(
            isVisible = updateSheetVisible,
            onDismiss = viewModel::closeUpdateSheet
        )

        // Face Recognition / People Tagging Sheet
        FaceTagSheet(
            isVisible = faceTagState.targetVideo != null,
            taggedPeople = taggedPeople,
            allPeople = allPeople,
            isScanning = faceTagState.isScanning,
            detectedFaces = faceTagState.detectedFaces,
            scanMessage = faceTagState.scanMessage,
            onDismiss = viewModel::closeFaceTagSheet,
            onScanFaces = viewModel::scanCurrentVideoFaces,
            onTagNewPerson = viewModel::tagNewPerson,
            onTagExistingPerson = viewModel::tagExistingPerson,
            onUntagPerson = viewModel::untagPerson
        )
    }
}
