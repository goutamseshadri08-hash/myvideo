package com.myvtube.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import com.myvtube.app.MyVTubeApplication
import com.myvtube.app.data.PersonEntity
import com.myvtube.app.data.VideoItem
import com.myvtube.app.ml.DetectedFaceCandidate
import com.myvtube.app.ml.FaceRecognitionHelper
import com.myvtube.app.network.ExtractedVideo
import com.myvtube.app.network.OfflineVideoDownloader
import com.myvtube.app.network.VideoLinkExtractor
import com.myvtube.app.network.WebViewVideoSniffer
import com.myvtube.app.security.LockManager
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab { HOME, LIBRARY }
enum class AppLayout(val label: String) {
    YOUTUBE("YouTube"),
    NETFLIX("Netflix")
}
enum class FeedFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    STREAMS("Streams"),
    WEB("Web / Embed"),
    FAVORITES("Favorites"),
    WATCH_LATER("Watch Later")
}

data class PlayerUiState(
    val currentVideo: VideoItem? = null,
    val isExpanded: Boolean = false,
    val isFullscreen: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val error: String? = null
)

data class AddLinkUiState(
    val isVisible: Boolean = false,
    val urlInput: String = "",
    val isExtracting: Boolean = false,
    val candidates: List<ExtractedVideo> = emptyList(),
    val error: String? = null
)

data class FaceTagUiState(
    val targetVideo: VideoItem? = null,
    val isScanning: Boolean = false,
    val detectedFaces: List<DetectedFaceCandidate> = emptyList(),
    val scanMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as MyVTubeApplication).repository

    val allVideos: StateFlow<List<VideoItem>> = repository.allVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hiddenVideos: StateFlow<List<VideoItem>> = repository.hiddenVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isAppLockEnabled = MutableStateFlow(LockManager.isAppLockEnabled(application))
    val isAppLockEnabled: StateFlow<Boolean> = _isAppLockEnabled.asStateFlow()

    private val _isAppLocked = MutableStateFlow(LockManager.isAppLockEnabled(application))
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _hasPin = MutableStateFlow(LockManager.hasPin(application))
    val hasPin: StateFlow<Boolean> = _hasPin.asStateFlow()

    private val _isVaultOpen = MutableStateFlow(false)
    val isVaultOpen: StateFlow<Boolean> = _isVaultOpen.asStateFlow()

    val favoriteVideos: StateFlow<List<VideoItem>> = repository.favoriteVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchLaterVideos: StateFlow<List<VideoItem>> = repository.watchLaterVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<VideoItem>> = repository.watchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val offlineVideos: StateFlow<List<VideoItem>> = repository.offlineVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPeople: StateFlow<List<PersonEntity>> = repository.allPeople
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allVideoPersonLinks = repository.allVideoPersonLinks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedPersonId = MutableStateFlow<Long?>(null)
    val selectedPersonId: StateFlow<Long?> = _selectedPersonId.asStateFlow()

    private val _googleBrowserVisible = MutableStateFlow(false)
    val googleBrowserVisible: StateFlow<Boolean> = _googleBrowserVisible.asStateFlow()

    private val _updateSheetVisible = MutableStateFlow(false)
    val updateSheetVisible: StateFlow<Boolean> = _updateSheetVisible.asStateFlow()

    private val _faceTagState = MutableStateFlow(FaceTagUiState())
    val faceTagState: StateFlow<FaceTagUiState> = _faceTagState.asStateFlow()

    private val prefs = application.getSharedPreferences("myvtube_prefs", Context.MODE_PRIVATE)

    private val _appLayout = MutableStateFlow(
        runCatching {
            AppLayout.valueOf(prefs.getString("app_layout", AppLayout.YOUTUBE.name) ?: AppLayout.YOUTUBE.name)
        }.getOrDefault(AppLayout.YOUTUBE)
    )
    val appLayout: StateFlow<AppLayout> = _appLayout.asStateFlow()

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _selectedFilter = MutableStateFlow(FeedFilter.ALL)
    val selectedFilter: StateFlow<FeedFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    val filteredVideos: StateFlow<List<VideoItem>> = combine(
        allVideos,
        _selectedFilter,
        _searchQuery,
        _selectedPersonId,
        allVideoPersonLinks
    ) { videos, filter, query, personId, links ->
        val personVideoIds = if (personId != null) {
            links.filter { it.personId == personId }.map { it.videoId }.toSet()
        } else {
            null
        }
        videos.filter { video ->
            val matchesFilter = when (filter) {
                FeedFilter.ALL -> true
                FeedFilter.VIDEOS -> video.mediaType in listOf("MP4", "WEBM", "MKV", "VIDEO", "LOCAL")
                FeedFilter.STREAMS -> video.mediaType in listOf("HLS", "DASH")
                FeedFilter.WEB -> video.isWebEmbed
                FeedFilter.FAVORITES -> video.isFavorite
                FeedFilter.WATCH_LATER -> video.isWatchLater
            }
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                video.title.lowercase().contains(q) ||
                video.sourceDomain.lowercase().contains(q) ||
                video.originalUrl.lowercase().contains(q)
            val matchesPerson = personVideoIds == null || video.id in personVideoIds
            matchesFilter && matchesQuery && matchesPerson
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val taggedPeopleForTargetVideo: StateFlow<List<PersonEntity>> = combine(
        _faceTagState,
        allPeople,
        allVideoPersonLinks
    ) { state, people, links ->
        val vid = state.targetVideo?.id ?: return@combine emptyList()
        val personIds = links.filter { it.videoId == vid }.map { it.personId }.toSet()
        people.filter { it.id in personIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private val _addLinkState = MutableStateFlow(AddLinkUiState())
    val addLinkState: StateFlow<AddLinkUiState> = _addLinkState.asStateFlow()

    val exoPlayer: ExoPlayer = createExoPlayer(application)

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playerState.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val duration = exoPlayer.duration.takeIf { it > 0 } ?: 0L
                _playerState.update {
                    it.copy(
                        isBuffering = buffering,
                        durationMs = if (duration > 0) duration else it.durationMs
                    )
                }
                if (playbackState == Player.STATE_ENDED) {
                    playNext()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val current = _playerState.value.currentVideo
                val shouldAutoFallbackToWeb = current != null &&
                    !current.isWebEmbed &&
                    current.originalUrl.startsWith("http") &&
                    error.errorCode in listOf(
                        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
                        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
                    )

                if (shouldAutoFallbackToWeb) {
                    switchToWebPlayer()
                    return
                }

                val rootCause = error.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                val message = if (rootCause != null && rootCause != error.localizedMessage) {
                    "${error.errorCodeName}: $rootCause"
                } else {
                    error.localizedMessage ?: "Playback failed (${error.errorCodeName})"
                }
                _playerState.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        error = message
                    )
                }
            }
        })

        // Poll progress & persist to Room periodically
        viewModelScope.launch {
            var tick = 0
            while (isActive) {
                val current = _playerState.value.currentVideo
                if (current != null && !current.isWebEmbed) {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.takeIf { it > 0 } ?: current.durationMs
                    val buf = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                    _playerState.update {
                        it.copy(
                            currentPositionMs = pos,
                            durationMs = dur,
                            bufferedPositionMs = buf
                        )
                    }
                    if (tick % 6 == 0 && exoPlayer.isPlaying && dur > 0) {
                        repository.updateProgress(current.id, pos, dur)
                    }
                }
                tick++
                delay(500)
            }
        }

        // Keep currentVideo in sync with Room updates (e.g. favorite/watchLater/hidden toggles)
        viewModelScope.launch {
            combine(allVideos, hiddenVideos) { visible, hidden -> visible + hidden }.collect { list ->
                val currentId = _playerState.value.currentVideo?.id ?: return@collect
                val updated = list.find { it.id == currentId }
                if (updated != null) {
                    _playerState.update { it.copy(currentVideo = updated) }
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun createDataSourceFactory(refererUrl: String? = null): DataSource.Factory {
        val headers = mutableMapOf<String, String>()
        if (!refererUrl.isNullOrBlank() && refererUrl.startsWith("http")) {
            headers["Referer"] = refererUrl
            try {
                val uri = java.net.URI(refererUrl)
                if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                    headers["Origin"] = "${uri.scheme}://${uri.host}"
                }
            } catch (_: Exception) {
            }
        }
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(headers)
        return DefaultDataSource.Factory(getApplication(), httpFactory)
    }

    @OptIn(UnstableApi::class)
    private fun createExoPlayer(application: Application): ExoPlayer {
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
        return ExoPlayer.Builder(application)
            .setMediaSourceFactory(DefaultMediaSourceFactory(createDataSourceFactory(), extractorsFactory))
            .build()
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun setAppLayout(layout: AppLayout) {
        _appLayout.value = layout
        prefs.edit().putString("app_layout", layout.name).apply()
    }

    fun toggleAppLayout() {
        val next = if (_appLayout.value == AppLayout.YOUTUBE) AppLayout.NETFLIX else AppLayout.YOUTUBE
        setAppLayout(next)
    }

    fun selectFilter(filter: FeedFilter) {
        _selectedFilter.value = filter
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openAddLinkSheet(prefillUrl: String? = null) {
        _addLinkState.value = AddLinkUiState(
            isVisible = true,
            urlInput = prefillUrl.orEmpty()
        )
        if (!prefillUrl.isNullOrBlank()) {
            scanLink()
        }
    }

    fun closeAddLinkSheet() {
        _addLinkState.update { it.copy(isVisible = false) }
    }

    fun updateAddLinkInput(input: String) {
        _addLinkState.update { it.copy(urlInput = input, error = null) }
    }

    fun scanLink() {
        val raw = _addLinkState.value.urlInput.trim()
        if (raw.isBlank()) {
            _addLinkState.update { it.copy(error = "Please paste a video or webpage link") }
            return
        }
        viewModelScope.launch {
            _addLinkState.update { it.copy(isExtracting = true, error = null, candidates = emptyList()) }
            val result = VideoLinkExtractor.extract(raw)
            val directOnly = result.candidates.filter { !it.isWebEmbed }

            // If static HTML scan found <= 1 video (or only web/embed fallback),
            // run the live WebView JS & network sniffer to capture dynamically loaded videos.
            val finalCandidates = if (directOnly.isEmpty() || (result.candidates.size <= 1 && !raw.lowercase().endsWith(".mp4") && !raw.lowercase().endsWith(".m3u8"))) {
                val targetUrl = VideoLinkExtractor.extractUrlFromText(raw)
                val sniffed = WebViewVideoSniffer.sniff(getApplication(), targetUrl)
                val merged = linkedMapOf<String, ExtractedVideo>()
                sniffed.forEach { merged[it.streamUrl] = it }
                result.candidates.filter { it.mediaType != "WEB" }.forEach { merged.putIfAbsent(it.streamUrl, it) }
                if (merged.isNotEmpty()) {
                    merged.values.take(50)
                } else {
                    result.candidates
                }
            } else {
                result.candidates
            }

            _addLinkState.update {
                it.copy(
                    isExtracting = false,
                    candidates = finalCandidates,
                    error = if (finalCandidates.isEmpty()) result.errorMessage else null
                )
            }
        }
    }

    fun saveExtractedVideo(
        extracted: ExtractedVideo,
        customTitle: String? = null,
        playImmediately: Boolean = false,
        isHidden: Boolean = false,
        saveForOffline: Boolean = false
    ) {
        viewModelScope.launch {
            val canDownload = saveForOffline && OfflineVideoDownloader.isSupportedForOffline(
                extracted.mediaType,
                extracted.isWebEmbed,
                extracted.streamUrl
            )
            val item = VideoItem(
                title = customTitle?.takeIf { it.isNotBlank() } ?: extracted.title,
                originalUrl = extracted.originalUrl,
                streamUrl = extracted.streamUrl,
                thumbnailUrl = extracted.thumbnailUrl,
                sourceDomain = extracted.sourceDomain,
                mediaType = extracted.mediaType,
                isWebEmbed = extracted.isWebEmbed,
                isHidden = isHidden,
                offlineStatus = if (canDownload) "DOWNLOADING" else "NONE"
            )
            val newId = repository.addVideo(item)
            val savedItem = item.copy(id = newId)
            closeAddLinkSheet()
            if (canDownload) {
                startOfflineDownload(savedItem)
            }
            if (playImmediately) {
                playVideo(savedItem)
            }
        }
    }

    fun saveAllExtractedVideos(
        candidates: List<ExtractedVideo>,
        isHidden: Boolean = false,
        saveForOffline: Boolean = false
    ) {
        if (candidates.isEmpty()) return
        viewModelScope.launch {
            var firstSaved: VideoItem? = null
            for (extracted in candidates) {
                val canDownload = saveForOffline && OfflineVideoDownloader.isSupportedForOffline(
                    extracted.mediaType,
                    extracted.isWebEmbed,
                    extracted.streamUrl
                )
                val item = VideoItem(
                    title = extracted.title,
                    originalUrl = extracted.originalUrl,
                    streamUrl = extracted.streamUrl,
                    thumbnailUrl = extracted.thumbnailUrl,
                    sourceDomain = extracted.sourceDomain,
                    mediaType = extracted.mediaType,
                    isWebEmbed = extracted.isWebEmbed,
                    isHidden = isHidden,
                    offlineStatus = if (canDownload) "DOWNLOADING" else "NONE"
                )
                val newId = repository.addVideo(item)
                val savedItem = item.copy(id = newId)
                if (canDownload) {
                    startOfflineDownload(savedItem)
                }
                if (firstSaved == null) {
                    firstSaved = savedItem
                }
            }
            closeAddLinkSheet()
            firstSaved?.let { playVideo(it) }
        }
    }

    private fun startOfflineDownload(video: VideoItem) {
        viewModelScope.launch {
            repository.updateOfflineState(video.id, null, "DOWNLOADING")
            val result = OfflineVideoDownloader.downloadVideo(getApplication(), video)
            result.fold(
                onSuccess = { path ->
                    repository.updateOfflineState(video.id, path, "READY")
                },
                onFailure = {
                    repository.updateOfflineState(video.id, null, "FAILED")
                }
            )
        }
    }

    @OptIn(UnstableApi::class)
    fun playVideo(video: VideoItem) {
        saveCurrentProgress()
        _playerState.value = PlayerUiState(
            currentVideo = video,
            isExpanded = true,
            isFullscreen = false,
            isPlaying = !video.isWebEmbed,
            isBuffering = !video.isWebEmbed,
            currentPositionMs = video.lastPositionMs,
            durationMs = video.durationMs,
            playbackSpeed = _playerState.value.playbackSpeed,
            error = null
        )

        viewModelScope.launch {
            repository.updateProgress(video.id, video.lastPositionMs, video.durationMs)
        }

        if (video.isWebEmbed) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        } else {
            val offlineFile = video.offlinePath?.let { File(it) }?.takeIf { video.offlineStatus == "READY" && it.exists() }
            val playbackUri = if (offlineFile != null) Uri.fromFile(offlineFile).toString() else video.streamUrl
            val mediaItem = MediaItem.fromUri(playbackUri)
            val extractorsFactory = DefaultExtractorsFactory()
                .setConstantBitrateSeekingEnabled(true)
            val mediaSource = DefaultMediaSourceFactory(
                createDataSourceFactory(video.originalUrl),
                extractorsFactory
            ).createMediaSource(mediaItem)
            exoPlayer.setMediaSource(mediaSource)
            if (video.lastPositionMs > 2000L && (video.durationMs == 0L || video.lastPositionMs < video.durationMs - 5000L)) {
                exoPlayer.seekTo(video.lastPositionMs)
            }
            exoPlayer.playbackParameters = PlaybackParameters(_playerState.value.playbackSpeed)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    fun switchToWebPlayer() {
        val current = _playerState.value.currentVideo ?: return
        val webVideo = current.copy(
            streamUrl = current.originalUrl,
            mediaType = "WEB",
            isWebEmbed = true
        )
        viewModelScope.launch {
            repository.updateVideo(webVideo)
        }
        playVideo(webVideo)
    }

    fun playNext() {
        val current = _playerState.value.currentVideo ?: return
        val list = allVideos.value
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == current.id }
        val next = if (idx in 0 until list.lastIndex) list[idx + 1] else list.firstOrNull()
        if (next != null && next.id != current.id) {
            playVideo(next)
        }
    }

    fun playPrevious() {
        val current = _playerState.value.currentVideo ?: return
        if (!current.isWebEmbed && exoPlayer.currentPosition > 4000L) {
            exoPlayer.seekTo(0L)
            return
        }
        val list = allVideos.value
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == current.id }
        val prev = if (idx > 0) list[idx - 1] else list.lastOrNull()
        if (prev != null && prev.id != current.id) {
            playVideo(prev)
        }
    }

    fun togglePlayPause() {
        if (_playerState.value.currentVideo?.isWebEmbed == true) return
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            saveCurrentProgress()
        } else {
            exoPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs.coerceAtLeast(0L))
        _playerState.update { it.copy(currentPositionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun seekBy(deltaMs: Long) {
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(
            0L,
            exoPlayer.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        )
        seekTo(target)
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer.playbackParameters = PlaybackParameters(speed)
        _playerState.update { it.copy(playbackSpeed = speed) }
    }

    fun minimizePlayer() {
        _playerState.update { it.copy(isExpanded = false, isFullscreen = false) }
    }

    fun expandPlayer() {
        _playerState.update { it.copy(isExpanded = true) }
    }

    fun toggleFullscreen() {
        _playerState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun setFullscreen(fullscreen: Boolean) {
        _playerState.update { it.copy(isFullscreen = fullscreen) }
    }

    fun closePlayer() {
        saveCurrentProgress()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _playerState.value = PlayerUiState()
    }

    fun toggleFavorite(video: VideoItem) {
        viewModelScope.launch { repository.toggleFavorite(video) }
    }

    fun toggleWatchLater(video: VideoItem) {
        viewModelScope.launch { repository.toggleWatchLater(video) }
    }

    fun toggleHidden(video: VideoItem) {
        viewModelScope.launch {
            repository.toggleHidden(video)
        }
    }

    fun lockAppIfEnabled() {
        if (_isAppLockEnabled.value) {
            exoPlayer.pause()
            _isAppLocked.value = true
            _isVaultOpen.value = false
        }
    }

    fun unlockApp() {
        _isAppLocked.value = false
    }

    fun setAppLockEnabled(enabled: Boolean) {
        LockManager.setAppLockEnabled(getApplication(), enabled)
        _isAppLockEnabled.value = enabled
        if (!enabled) {
            _isAppLocked.value = false
        }
    }

    fun savePin(pin: String) {
        LockManager.savePin(getApplication(), pin)
        _hasPin.value = true
    }

    fun openVault() {
        _isVaultOpen.value = true
    }

    fun closeVault() {
        _isVaultOpen.value = false
    }

    fun deleteVideo(video: VideoItem) {
        if (_playerState.value.currentVideo?.id == video.id) {
            closePlayer()
        }
        OfflineVideoDownloader.deleteOfflineFile(video.offlinePath)
        viewModelScope.launch { repository.deleteVideo(video) }
    }

    private fun saveCurrentProgress() {
        val current = _playerState.value.currentVideo ?: return
        if (current.isWebEmbed) return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.takeIf { it > 0 } ?: current.durationMs
        if (dur > 0) {
            viewModelScope.launch {
                repository.updateProgress(current.id, pos, dur)
            }
        }
    }

    fun selectPersonFilter(personId: Long?) {
        _selectedPersonId.value = if (_selectedPersonId.value == personId) null else personId
    }

    fun openGoogleBrowser() {
        _googleBrowserVisible.value = true
    }

    fun closeGoogleBrowser() {
        _googleBrowserVisible.value = false
    }

    fun addLocalVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val appContext = getApplication<Application>()
        viewModelScope.launch {
            var firstAdded: VideoItem? = null
            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    try {
                        appContext.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: Exception) {
                        // Some pickers grant temporary permission without persistable flag
                    }

                    var displayName = "Local Video"
                    appContext.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                displayName = cursor.getString(idx)
                                    ?.substringBeforeLast('.')
                                    ?.takeIf { it.isNotBlank() } ?: displayName
                            }
                        }
                    }

                    var durationMs = 0L
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(appContext, uri)
                        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull() ?: 0L
                    } catch (_: Exception) {
                    } finally {
                        try {
                            retriever.release()
                        } catch (_: Exception) {
                        }
                    }

                    val uriStr = uri.toString()
                    val item = VideoItem(
                        title = displayName,
                        originalUrl = uriStr,
                        streamUrl = uriStr,
                        thumbnailUrl = null,
                        sourceDomain = "Photos / Device",
                        mediaType = "LOCAL",
                        isWebEmbed = false,
                        durationMs = durationMs
                    )
                    val id = repository.addVideo(item)
                    if (firstAdded == null) {
                        firstAdded = item.copy(id = id)
                    }
                }
            }
            firstAdded?.let { playVideo(it) }
        }
    }

    fun saveGoogleVideo(url: String, title: String, mediaType: String) {
        viewModelScope.launch {
            val extracted = VideoLinkExtractor.extract(url)
            val candidate = extracted.candidates.firstOrNull()
            val item = if (candidate != null && !candidate.isWebEmbed) {
                VideoItem(
                    title = title.ifBlank { candidate.title },
                    originalUrl = url,
                    streamUrl = candidate.streamUrl,
                    thumbnailUrl = candidate.thumbnailUrl,
                    sourceDomain = candidate.sourceDomain,
                    mediaType = mediaType,
                    isWebEmbed = false
                )
            } else {
                VideoItem(
                    title = title.ifBlank { "Google Video" },
                    originalUrl = url,
                    streamUrl = candidate?.streamUrl ?: url,
                    thumbnailUrl = candidate?.thumbnailUrl,
                    sourceDomain = if (mediaType == "GPHOTOS") "photos.google.com" else "drive.google.com",
                    mediaType = mediaType,
                    isWebEmbed = true
                )
            }
            val id = repository.addVideo(item)
            _googleBrowserVisible.value = false
            playVideo(item.copy(id = id))
        }
    }

    fun openUpdateSheet() {
        _updateSheetVisible.value = true
    }

    fun closeUpdateSheet() {
        _updateSheetVisible.value = false
    }

    fun openFaceTagSheet(video: VideoItem) {
        _faceTagState.value = FaceTagUiState(targetVideo = video)
    }

    fun closeFaceTagSheet() {
        _faceTagState.value = FaceTagUiState()
    }

    fun scanCurrentVideoFaces() {
        val video = _faceTagState.value.targetVideo ?: return
        viewModelScope.launch {
            _faceTagState.update { it.copy(isScanning = true, scanMessage = null, detectedFaces = emptyList()) }
            val known = repository.getAllPeopleOnce()
            val faces = FaceRecognitionHelper.detectFacesInVideo(getApplication(), video, known)
            _faceTagState.update {
                it.copy(
                    isScanning = false,
                    detectedFaces = faces,
                    scanMessage = if (faces.isEmpty()) {
                        "No faces detected automatically. You can still tag people by name below."
                    } else {
                        "Detected ${faces.size} face(s). Name them below to link this video!"
                    }
                )
            }
        }
    }

    fun tagNewPerson(name: String, avatarPath: String?, signature: String) {
        val video = _faceTagState.value.targetVideo ?: return
        viewModelScope.launch {
            val existing = repository.getAllPeopleOnce().find { it.name.equals(name, ignoreCase = true) }
            val personId = existing?.id ?: repository.addPerson(
                PersonEntity(name = name, avatarPath = avatarPath, faceSignature = signature)
            )
            repository.linkVideoToPerson(video.id, personId)
        }
    }

    fun tagExistingPerson(person: PersonEntity) {
        val video = _faceTagState.value.targetVideo ?: return
        viewModelScope.launch {
            repository.linkVideoToPerson(video.id, person.id)
        }
    }

    fun untagPerson(person: PersonEntity) {
        val video = _faceTagState.value.targetVideo ?: return
        viewModelScope.launch {
            repository.unlinkVideoFromPerson(video.id, person.id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        exoPlayer.release()
    }
}
