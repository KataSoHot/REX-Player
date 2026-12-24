package xyz.mpv.rex.ui.browser.shorts

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.os.Build
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import xyz.mpv.rex.database.dao.ShortsMediaDao
import xyz.mpv.rex.database.entities.ShortsMediaEntity
import xyz.mpv.rex.database.repository.VideoMetadataCacheRepository
import xyz.mpv.rex.domain.media.model.Video
import xyz.mpv.rex.preferences.BrowserPreferences
import xyz.mpv.rex.utils.media.MediaFormatter
import xyz.mpv.rex.utils.media.ShortsDiscoveryOps
import java.security.SecureRandom
import kotlin.random.Random

enum class ShortsTab {
    FOR_YOU,
    LIKES,
    FAVORITES
}

class ShortsViewModel(
    application: Application
) : AndroidViewModel(application), KoinComponent {

    private val shortsMediaDao: ShortsMediaDao by inject()
    private val browserPreferences: BrowserPreferences by inject()
    private val metadataCache: VideoMetadataCacheRepository by inject()

    private val favoritesPrefs = application.getSharedPreferences(PREFS_FAVORITES, Context.MODE_PRIVATE)

    private val _shorts = MutableStateFlow<List<Video>>(sessionAllShorts ?: emptyList())
    val shorts: StateFlow<List<Video>> = _shorts.asStateFlow()

    private val _isLoading = MutableStateFlow(sessionAllShorts == null)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _totalShortsCount = MutableStateFlow(sessionAllShorts?.size ?: 0)
    val totalShortsCount: StateFlow<Int> = _totalShortsCount.asStateFlow()

    private val _activeTab = MutableStateFlow(sessionActiveTab)
    val activeTab: StateFlow<ShortsTab> = _activeTab.asStateFlow()

    val lovedPaths: StateFlow<Set<String>> = shortsMediaDao.observeAllShortsMedia()
        .map { list -> list.filter { it.isLoved }.map { it.path }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _favoritePaths = MutableStateFlow(
        favoritesPrefs.getStringSet(KEY_FAVORITE_PATHS, emptySet())?.toSet() ?: emptySet()
    )
    val favoritePaths: StateFlow<Set<String>> = _favoritePaths.asStateFlow()

    val blockedPaths: StateFlow<Set<String>> = shortsMediaDao.observeAllShortsMedia()
        .map { list -> list.filter { it.isBlocked }.map { it.path }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val autoSwipe: StateFlow<Boolean> = browserPreferences.autoSwipeShorts.changes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), browserPreferences.autoSwipeShorts.get())

    private val _currentSpeed = MutableStateFlow(1.0)
    val currentSpeed: StateFlow<Double> = _currentSpeed.asStateFlow()

    private var currentLoadedBlockedOnly: Boolean? = null
    private var loadJob: Job? = null

    fun selectTab(tab: ShortsTab) {
        sessionActiveTab = tab
        _activeTab.value = tab
    }

    fun savePageForTab(tab: ShortsTab, page: Int) {
        sessionPageByTab[tab] = page.coerceAtLeast(0)
    }

    fun getSavedPageForTab(tab: ShortsTab): Int {
        return sessionPageByTab[tab] ?: 0
    }

    fun getDisplayedShorts(blockedOnly: Boolean): List<Video> {
        val all = _shorts.value
        if (blockedOnly) return all
        return when (_activeTab.value) {
            ShortsTab.FOR_YOU -> all
            ShortsTab.LIKES -> all.filter { lovedPaths.value.contains(it.path) }
            ShortsTab.FAVORITES -> all.filter { _favoritePaths.value.contains(it.path) }
        }
    }

    fun loadShorts(initialVideoPath: String? = null, blockedOnly: Boolean = false, forceRefresh: Boolean = false) {
        if (!forceRefresh && !blockedOnly && initialVideoPath == null && sessionAllShorts != null) {
            val cached = sessionAllShorts!!
            currentLoadedBlockedOnly = false
            _shorts.value = cached
            _totalShortsCount.value = cached.size
            _isLoading.value = false
            return
        }

        if (!forceRefresh && _shorts.value.isNotEmpty() && currentLoadedBlockedOnly == blockedOnly && initialVideoPath == null) {
            _isLoading.value = false
            return
        }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            currentLoadedBlockedOnly = blockedOnly
            _shorts.value = emptyList()
            _totalShortsCount.value = 0

            if (forceRefresh) {
                sessionAllShorts = null
                sessionPageByTab.clear()
                browserPreferences.lastWatchedShortPath.set("")
            }

            if (initialVideoPath != null) {
                selectTab(ShortsTab.FOR_YOU)
                sessionPageByTab[ShortsTab.FOR_YOU] = 0
            }

            try {
                if (blockedOnly) {
                    val blockedShorts = loadBlockedShorts()
                    _totalShortsCount.value = blockedShorts.size
                    _shorts.value = blockedShorts
                    return@launch
                }

                val received = mutableListOf<Video>()
                var requestedInitial: Video? = null

                ShortsDiscoveryOps.discoverShortsProgressively(
                    getApplication(),
                    shortsMediaDao,
                    metadataCache,
                    browserPreferences,
                ).collect { video ->
                    if (initialVideoPath != null && video.path == initialVideoPath) {
                        requestedInitial = video
                    } else {
                        received.add(video)
                    }
                }

                val random = Random(SecureRandom().nextLong())
                val shuffled = received.shuffled(random)
                val ordered = if (requestedInitial != null) {
                    listOf(requestedInitial!!) + shuffled
                } else {
                    shuffled
                }

                sessionAllShorts = ordered
                _shorts.value = ordered
                _totalShortsCount.value = ordered.size
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Blocked-only feed; inherently a full scan, so it stays a single pass. */
    private suspend fun loadBlockedShorts(): List<Video> = withContext(Dispatchers.IO) {
        val blockedInDb = shortsMediaDao.getAllShortsMedia().filter { it.isBlocked }
        val configuredFoldersSet = browserPreferences.shortsSourceFolders.get()
        val flatFolders = xyz.mpv.rex.utils.storage.CoreMediaScanner.getFlatMediaFolders(getApplication())
        val filteredFolders = if (configuredFoldersSet.isNotEmpty()) {
            flatFolders.filter { it.path in configuredFoldersSet }
        } else {
            flatFolders
        }
        val allVideos = filteredFolders.flatMap { folder ->
            xyz.mpv.rex.utils.storage.VideoScanUtils.getVideosInFolder(getApplication(), folder.path)
        }.filter { !it.isAudio }

        val blockedPathsSet = blockedInDb.map { it.path }.toSet()
        val blockedVideos = allVideos.filter { it.path in blockedPathsSet }

        val fileTriples = blockedVideos.mapNotNull { video ->
            val file = java.io.File(video.path)
            if (file.exists()) Triple(file, video.uri, video.displayName) else null
        }
        val metadataMap = metadataCache.getOrExtractMetadataBatch(fileTriples)
        blockedVideos.map { video ->
            val metadata = metadataMap[video.path]
            if (metadata != null) {
                video.copy(
                    duration = metadata.durationMs,
                    durationFormatted = MediaFormatter.formatDuration(metadata.durationMs),
                    width = metadata.width,
                    height = metadata.height,
                    fps = metadata.fps,
                    resolution = MediaFormatter.formatResolutionWithFps(metadata.width, metadata.height, metadata.fps),
                    hasEmbeddedSubtitles = metadata.hasEmbeddedSubtitles,
                    subtitleCodec = metadata.subtitleCodec
                )
            } else {
                video
            }
        }
    }

    fun getInitialPageIndex(initialVideoPath: String? = null, blockedOnly: Boolean = false): Int {
        val currentShorts = getDisplayedShorts(blockedOnly)
        if (currentShorts.isEmpty()) return 0
        if (initialVideoPath != null) {
            val idx = currentShorts.indexOfFirst { it.path == initialVideoPath }
            if (idx != -1) return idx
        }
        if (blockedOnly) return 0
        return getSavedPageForTab(_activeTab.value).coerceIn(0, (currentShorts.size - 1).coerceAtLeast(0))
    }

    fun onShortSettled(video: Video) {
        // Keep session position in RAM only
    }

    suspend fun getThumbnail(video: Video): Bitmap? {
        thumbnailCache.get(video.path)?.let { return it }
        return withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(video.path)
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 540, 960)
                } else {
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
                bitmap?.also { thumbnailCache.put(video.path, it) }
            } catch (_: Exception) {
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun syncPlaybackSpeed() {
        runCatching { MPVLib.setPropertyDouble("speed", _currentSpeed.value) }
    }

    fun setPlaybackSpeed(speed: Double) {
        runCatching { MPVLib.setPropertyDouble("speed", speed) }
        _currentSpeed.value = speed
    }

    fun cycleSpeed() {
        val speeds = listOf(1.0, 1.5, 2.0, 0.5)
        val current = _currentSpeed.value
        val nextIndex = (speeds.indexOf(current) + 1) % speeds.size
        setPlaybackSpeed(speeds[nextIndex])
    }

    fun toggleAutoSwipe() {
        val newState = !browserPreferences.autoSwipeShorts.get()
        browserPreferences.autoSwipeShorts.set(newState)
    }

    fun toggleLove(video: Video) {
        viewModelScope.launch {
            val current = shortsMediaDao.getShortsMediaByPath(video.path)
            val isLoved = current?.isLoved ?: false
            val newEntity = current?.copy(isLoved = !isLoved)
                ?: ShortsMediaEntity(path = video.path, isLoved = true)
            shortsMediaDao.upsert(newEntity)
        }
    }

    fun toggleFavorite(video: Video) {
        val updated = _favoritePaths.value.toMutableSet()
        if (!updated.add(video.path)) {
            updated.remove(video.path)
        }
        _favoritePaths.value = updated.toSet()
        favoritesPrefs.edit().putStringSet(KEY_FAVORITE_PATHS, HashSet(updated)).apply()
    }

    fun toggleBlock(video: Video) {
        viewModelScope.launch {
            val current = shortsMediaDao.getShortsMediaByPath(video.path)
            val isBlocked = current?.isBlocked ?: false
            val newEntity = current?.copy(isBlocked = !isBlocked)
                ?: ShortsMediaEntity(path = video.path, isBlocked = true, addedDate = System.currentTimeMillis())
            shortsMediaDao.upsert(newEntity)
        }
    }

    fun deleteShort(video: Video, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = withContext(NonCancellable + Dispatchers.IO) {
                delay(300)
                val app = getApplication<Application>()
                val file = java.io.File(video.path)
                val deletedViaFile = runCatching { file.exists() && file.delete() }.getOrDefault(false)
                runCatching { app.contentResolver.delete(video.uri, null, null) }
                if (deletedViaFile) {
                    runCatching { MediaScannerConnection.scanFile(app, arrayOf(video.path), null, null) }
                }
                !file.exists()
            }

            if (deleted) {
                val updatedList = _shorts.value.filter { it.path != video.path }
                _shorts.value = updatedList
                _totalShortsCount.value = updatedList.size
                if (currentLoadedBlockedOnly == false) {
                    sessionAllShorts = updatedList
                }
                thumbnailCache.remove(video.path)
                if (_favoritePaths.value.contains(video.path)) {
                    val updatedFavs = _favoritePaths.value - video.path
                    _favoritePaths.value = updatedFavs
                    favoritesPrefs.edit().putStringSet(KEY_FAVORITE_PATHS, HashSet(updatedFavs)).apply()
                }
                shortsMediaDao.deleteByPath(video.path)
            }
            onResult(deleted)
        }
    }

    companion object {
        private const val PREFS_FAVORITES = "shorts_favorites_prefs"
        private const val KEY_FAVORITE_PATHS = "favorite_paths"

        private val thumbnailCache = LruCache<String, Bitmap>(30)
        private var sessionAllShorts: List<Video>? = null
        private var sessionActiveTab: ShortsTab = ShortsTab.FOR_YOU
        private val sessionPageByTab = mutableMapOf<ShortsTab, Int>()

        fun factory(application: Application) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ShortsViewModel(application) as T
        }
    }
}
