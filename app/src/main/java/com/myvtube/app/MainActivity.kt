package com.myvtube.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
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
import com.myvtube.app.ui.components.PinLockScreen
import com.myvtube.app.ui.components.PrivateVaultDialog
import com.myvtube.app.ui.components.SecuritySettingsSheet
import com.myvtube.app.ui.components.UpdateSheet
import com.myvtube.app.ui.player.YouTubeMiniPlayer
import com.myvtube.app.ui.player.YouTubeWatchOverlay
import com.myvtube.app.ui.screens.HomeScreen
import com.myvtube.app.ui.screens.LibraryScreen
import com.myvtube.app.ui.theme.LocalAppColors
import com.myvtube.app.ui.theme.MyVTubeTheme
import com.myvtube.app.ui.theme.YtBackground
import com.myvtube.app.ui.theme.YtRed
import com.myvtube.app.ui.theme.YtSurface
import com.myvtube.app.ui.theme.YtSurfaceElevated
import com.myvtube.app.ui.theme.YtTextPrimary
import com.myvtube.app.ui.theme.YtTextSecondary

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val appLayout by viewModel.appLayout.collectAsState()
            MyVTubeTheme(appLayout = appLayout) {
                MyVTubeApp(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.lockAppIfEnabled()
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
    val appLayout by viewModel.appLayout.collectAsState()
    val colors = LocalAppColors.current
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val filteredVideos by viewModel.filteredVideos.collectAsState()
    val allVideos by viewModel.allVideos.collectAsState()
    val favoriteVideos by viewModel.favoriteVideos.collectAsState()
    val watchLaterVideos by viewModel.watchLaterVideos.collectAsState()
    val watchHistory by viewModel.watchHistory.collectAsState()
    val offlineVideos by viewModel.offlineVideos.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val addLinkState by viewModel.addLinkState.collectAsState()
    val allPeople by viewModel.allPeople.collectAsState()
    val selectedPersonId by viewModel.selectedPersonId.collectAsState()
    val googleBrowserVisible by viewModel.googleBrowserVisible.collectAsState()
    val updateSheetVisible by viewModel.updateSheetVisible.collectAsState()
    val faceTagState by viewModel.faceTagState.collectAsState()
    val taggedPeople by viewModel.taggedPeopleForTargetVideo.collectAsState()
    val hiddenVideos by viewModel.hiddenVideos.collectAsState()
    val isAppLockEnabled by viewModel.isAppLockEnabled.collectAsState()
    val isAppLocked by viewModel.isAppLocked.collectAsState()
    val hasPin by viewModel.hasPin.collectAsState()
    val isVaultOpen by viewModel.isVaultOpen.collectAsState()

    val context = LocalContext.current
    var sourceChooserVisible by remember { mutableStateOf(false) }
    var castTargetVideo by remember { mutableStateOf<com.myvtube.app.data.VideoItem?>(null) }
    var securitySheetVisible by remember { mutableStateOf(false) }
    var pinSetupMode by remember { mutableStateOf(false) }
    var pendingEnableLockAfterSetup by remember { mutableStateOf(false) }
    var pendingOpenVaultAfterPin by remember { mutableStateOf(false) }
    var vaultPinPromptVisible by remember { mutableStateOf(false) }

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
            .background(colors.background)
    ) {
        Scaffold(
            containerColor = colors.background,
            bottomBar = {
                if (!playerState.isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface)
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
                            containerColor = colors.background,
                            contentColor = colors.textPrimary
                        ) {
                            NavigationBarItem(
                                selected = selectedTab == MainTab.HOME,
                                onClick = { viewModel.selectTab(MainTab.HOME) },
                                icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                label = { Text("Home") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.textPrimary,
                                    selectedTextColor = colors.textPrimary,
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary,
                                    indicatorColor = Color.Transparent
                                )
                            )
                            NavigationBarItem(
                                selected = false,
                                onClick = { viewModel.openAddLinkSheet() },
                                icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = "Add") },
                                label = { Text("Add Link") },
                                colors = NavigationBarItemDefaults.colors(
                                    unselectedIconColor = colors.textPrimary,
                                    unselectedTextColor = colors.textPrimary,
                                    indicatorColor = Color.Transparent
                                )
                            )
                            NavigationBarItem(
                                selected = selectedTab == MainTab.LIBRARY,
                                onClick = { viewModel.selectTab(MainTab.LIBRARY) },
                                icon = { Icon(Icons.Default.VideoLibrary, contentDescription = "Library") },
                                label = { Text(if (appLayout == com.myvtube.app.ui.AppLayout.NETFLIX) "My Netflix" else "Library") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.textPrimary,
                                    selectedTextColor = colors.textPrimary,
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary,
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
                        appLayout = appLayout,
                        videos = filteredVideos,
                        people = allPeople,
                        selectedPersonId = selectedPersonId,
                        selectedFilter = selectedFilter,
                        isSearchActive = isSearchActive,
                        searchQuery = searchQuery,
                        onToggleLayout = viewModel::toggleAppLayout,
                        onSelectPerson = viewModel::selectPersonFilter,
                        onSelectFilter = viewModel::selectFilter,
                        onToggleSearch = viewModel::setSearchActive,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onOpenAddLink = { viewModel.openAddLinkSheet() },
                        onOpenGoogleVideos = { sourceChooserVisible = true },
                        onOpenSecurity = { securitySheetVisible = true },
                        onOpenUpdate = viewModel::openUpdateSheet,
                        onPlayVideo = viewModel::playVideo,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onToggleWatchLater = viewModel::toggleWatchLater,
                        onToggleHidden = viewModel::toggleHidden,
                        onDeleteVideo = viewModel::deleteVideo
                    )

                    MainTab.LIBRARY -> LibraryScreen(
                        historyVideos = watchHistory,
                        favoriteVideos = favoriteVideos,
                        watchLaterVideos = watchLaterVideos,
                        offlineVideos = offlineVideos,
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
                onToggleWatchLater = viewModel::toggleWatchLater,
                onToggleHidden = viewModel::toggleHidden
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

        // Security Settings Sheet
        SecuritySettingsSheet(
            isVisible = securitySheetVisible,
            isAppLockEnabled = isAppLockEnabled,
            hasPin = hasPin,
            hiddenCount = hiddenVideos.size,
            onDismiss = { securitySheetVisible = false },
            onToggleAppLock = { enable ->
                if (enable && !hasPin) {
                    securitySheetVisible = false
                    pendingEnableLockAfterSetup = true
                    pinSetupMode = true
                } else {
                    viewModel.setAppLockEnabled(enable)
                }
            },
            onSetupPin = {
                securitySheetVisible = false
                pendingEnableLockAfterSetup = false
                pendingOpenVaultAfterPin = false
                pinSetupMode = true
            },
            onOpenVault = {
                securitySheetVisible = false
                if (!hasPin) {
                    pendingOpenVaultAfterPin = true
                    pinSetupMode = true
                } else {
                    vaultPinPromptVisible = true
                }
            }
        )

        // Private Vault (only shown after PIN/Biometric unlock)
        PrivateVaultDialog(
            isVisible = isVaultOpen,
            hiddenVideos = hiddenVideos,
            onDismiss = viewModel::closeVault,
            onPlayVideo = { video ->
                viewModel.closeVault()
                viewModel.playVideo(video)
            },
            onToggleFavorite = viewModel::toggleFavorite,
            onToggleWatchLater = viewModel::toggleWatchLater,
            onUnhideVideo = viewModel::toggleHidden,
            onDeleteVideo = viewModel::deleteVideo
        )

        // PIN Setup Overlay
        if (pinSetupMode) {
            PinLockScreen(
                title = "Set 4-Digit PIN",
                subtitle = "Used for App Lock and Private Vault",
                isSetupMode = true,
                allowCancel = true,
                onUnlocked = { newPin ->
                    viewModel.savePin(newPin)
                    pinSetupMode = false
                    if (pendingEnableLockAfterSetup) {
                        pendingEnableLockAfterSetup = false
                        viewModel.setAppLockEnabled(true)
                    }
                    if (pendingOpenVaultAfterPin) {
                        pendingOpenVaultAfterPin = false
                        viewModel.openVault()
                    }
                },
                onCancel = {
                    pinSetupMode = false
                    pendingEnableLockAfterSetup = false
                    pendingOpenVaultAfterPin = false
                }
            )
        }

        // Vault Unlock Prompt
        if (vaultPinPromptVisible && !isAppLocked) {
            PinLockScreen(
                title = "Unlock Private Vault",
                subtitle = "Verify PIN or Fingerprint to view hidden videos",
                isSetupMode = false,
                allowCancel = true,
                onUnlocked = {
                    vaultPinPromptVisible = false
                    viewModel.openVault()
                },
                onCancel = { vaultPinPromptVisible = false }
            )
        }

        // App Lock Overlay (covers entire app when locked)
        if (isAppLocked) {
            PinLockScreen(
                title = "MyVTube Locked",
                subtitle = "Enter PIN or use Fingerprint to unlock",
                isSetupMode = false,
                allowCancel = false,
                onUnlocked = { viewModel.unlockApp() }
            )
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
