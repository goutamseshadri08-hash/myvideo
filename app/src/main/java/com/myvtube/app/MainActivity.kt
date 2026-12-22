package com.myvtube.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.myvtube.app.ui.theme.YtRed
import com.myvtube.app.ui.theme.YtSurface
import com.myvtube.app.ui.theme.YtSurfaceElevated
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

@OptIn(ExperimentalMaterial3Api::class)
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
    var sourceChooserVisible by remember { mutableStateOf(false) }
    var castTargetVideo by remember { mutableStateOf<com.myvtube.app.data.VideoItem?>(null) }

    val localVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addLocalVideos(uris)
        }
    }

    val googlePhotosAppPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val pickedUris = mutableListOf<Uri>()
            data?.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let { pickedUris.add(it) }
                }
            }
            if (pickedUris.isEmpty()) {
                data?.data?.let { pickedUris.add(it) }
            }
            if (pickedUris.isNotEmpty()) {
                viewModel.addLocalVideos(pickedUris)
            }
        }
    }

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
                        onOpenGoogleVideos = { sourceChooserVisible = true },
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
                onOpenCast = { video -> castTargetVideo = video },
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
            onSave = viewModel::saveExtractedVideo,
            onSaveAll = viewModel::saveAllExtractedVideos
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

        // Photos / Video Source Chooser Sheet
        if (sourceChooserVisible) {
            ModalBottomSheet(
                onDismissRequest = { sourceChooserVisible = false },
                containerColor = YtSurface,
                contentColor = YtTextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 28.dp)
                ) {
                    Text(
                        text = "Add from Photos or Link",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = YtTextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SourceOptionRow(
                        icon = Icons.Default.PhotoLibrary,
                        title = "Open Google Photos App",
                        subtitle = "Pick videos by person (Search → People) or album in Google Photos",
                        onClick = {
                            sourceChooserVisible = false
                            val photosIntent = Intent(Intent.ACTION_PICK).apply {
                                type = "video/*"
                                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                setPackage("com.google.android.apps.photos")
                            }
                            val fallbackIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                type = "video/*"
                                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                addCategory(Intent.CATEGORY_OPENABLE)
                            }
                            try {
                                googlePhotosAppPicker.launch(photosIntent)
                            } catch (_: Exception) {
                                googlePhotosAppPicker.launch(
                                    Intent.createChooser(fallbackIntent, "Select Videos from Photos")
                                )
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SourceOptionRow(
                        icon = Icons.Default.VideoLibrary,
                        title = "Select from Device Gallery",
                        subtitle = "Pick multiple videos from local storage (stays 100% local)",
                        onClick = {
                            sourceChooserVisible = false
                            localVideoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SourceOptionRow(
                        icon = Icons.Default.Link,
                        title = "Add Video by URL",
                        subtitle = "Scan a website or paste any video link",
                        onClick = {
                            sourceChooserVisible = false
                            viewModel.openAddLinkSheet()
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SourceOptionRow(
                        icon = Icons.Default.CloudQueue,
                        title = "Browse Google Drive",
                        subtitle = "Sign in to drive.google.com",
                        onClick = {
                            sourceChooserVisible = false
                            viewModel.openGoogleBrowser()
                        }
                    )
                }
            }
        }

        // Cast to TV / Screen Sheet
        val castVideo = castTargetVideo
        if (castVideo != null) {
            ModalBottomSheet(
                onDismissRequest = { castTargetVideo = null },
                containerColor = YtSurface,
                contentColor = YtTextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 28.dp)
                ) {
                    Text(
                        text = "Cast Video",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = YtTextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SourceOptionRow(
                        icon = Icons.Default.Cast,
                        title = "Cast / Smart View (Wireless Display)",
                        subtitle = "Mirror or cast your screen to a TV or Chromecast",
                        onClick = {
                            castTargetVideo = null
                            try {
                                context.startActivity(Intent("android.settings.CAST_SETTINGS"))
                            } catch (_: ActivityNotFoundException) {
                                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SourceOptionRow(
                        icon = Icons.Default.Tv,
                        title = "Send Video to TV / Cast App",
                        subtitle = "Open this stream in any installed TV/Cast player",
                        onClick = {
                            castTargetVideo = null
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(Uri.parse(castVideo.streamUrl), "video/*")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            try {
                                context.startActivity(Intent.createChooser(intent, "Cast video using"))
                            } catch (_: Exception) {
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(YtSurfaceElevated)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = YtRed)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, color = YtTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = YtTextSecondary, fontSize = 12.sp)
        }
    }
}
