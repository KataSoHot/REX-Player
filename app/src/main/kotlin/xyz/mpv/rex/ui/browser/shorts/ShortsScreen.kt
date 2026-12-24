package xyz.mpv.rex.ui.browser.shorts

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import xyz.mpv.rex.R
import xyz.mpv.rex.domain.media.model.Video
import xyz.mpv.rex.preferences.BrowserPreferences
import xyz.mpv.rex.preferences.PlayerPreferences
import xyz.mpv.rex.preferences.preference.collectAsState
import xyz.mpv.rex.presentation.Screen
import xyz.mpv.rex.ui.browser.MainScreen
import xyz.mpv.rex.ui.browser.miniplayer.MiniPlayerStateManager
import xyz.mpv.rex.ui.motion.RexPress
import xyz.mpv.rex.ui.player.HeadlessPlaybackController
import xyz.mpv.rex.ui.player.MPVView
import xyz.mpv.rex.ui.player.PlayerActivity
import xyz.mpv.rex.ui.player.controls.components.glassSurface
import xyz.mpv.rex.ui.preferences.BlockedShortsScreen
import xyz.mpv.rex.ui.utils.LocalBackStack
import xyz.mpv.rex.ui.utils.navigateBack
import xyz.mpv.rex.utils.media.MediaUtils
import kotlin.math.abs
import kotlin.random.Random

@Stable
private class ShortsZoomState {
    var scale by mutableFloatStateOf(1f)
    var panX by mutableFloatStateOf(0f)
    var panY by mutableFloatStateOf(0f)
    val isZoomed: Boolean by derivedStateOf { scale > 1.02f }

    fun update(newScale: Float, newPanX: Float, newPanY: Float) {
        scale = newScale
        panX = newPanX
        panY = newPanY
    }

    fun reset() {
        if (scale != 1f || panX != 0f || panY != 0f) {
            scale = 1f
            panX = 0f
            panY = 0f
        }
    }
}

private object ShortsExtrasStore {
    private const val PREFS_NAME = "shorts_extras_prefs"
    private const val KEY_WATCHED = "watched_paths"
    private const val KEY_UNWATCHED_ONLY = "unwatched_only"
    private const val KEY_COLLECTIONS = "collection_names"
    private const val KEY_COL_PREFIX = "col_items_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadWatched(context: Context): Set<String> =
        HashSet(prefs(context).getStringSet(KEY_WATCHED, emptySet()) ?: emptySet())

    fun saveWatched(context: Context, paths: Set<String>) {
        prefs(context).edit().putStringSet(KEY_WATCHED, HashSet(paths)).apply()
    }

    fun loadUnwatchedOnly(context: Context): Boolean =
        prefs(context).getBoolean(KEY_UNWATCHED_ONLY, false)

    fun saveUnwatchedOnly(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_UNWATCHED_ONLY, enabled).apply()
    }

    fun loadCollections(context: Context): Map<String, Set<String>> {
        val p = prefs(context)
        val names = HashSet(p.getStringSet(KEY_COLLECTIONS, emptySet()) ?: emptySet())
        return names.sorted().associateWith { name ->
            HashSet(p.getStringSet(KEY_COL_PREFIX + name, emptySet()) ?: emptySet())
        }
    }

    fun saveCollections(context: Context, collections: Map<String, Set<String>>) {
        val p = prefs(context)
        val oldNames = HashSet(p.getStringSet(KEY_COLLECTIONS, emptySet()) ?: emptySet())
        val editor = p.edit()
        oldNames.forEach { old ->
            if (!collections.containsKey(old)) {
                editor.remove(KEY_COL_PREFIX + old)
            }
        }
        editor.putStringSet(KEY_COLLECTIONS, HashSet(collections.keys))
        collections.forEach { (name, items) ->
            editor.putStringSet(KEY_COL_PREFIX + name, HashSet(items))
        }
        editor.apply()
    }
}

private suspend fun extractAccentColor(bitmap: Bitmap): Color? = withContext(Dispatchers.Default) {
    runCatching {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return@runCatching null
        val stepX = (bitmap.width / 16).coerceAtLeast(1)
        val stepY = (bitmap.height / 16).coerceAtLeast(1)
        val bucketCounts = IntArray(12)
        val bucketHueSum = FloatArray(12)
        val bucketSatSum = FloatArray(12)
        val bucketValSum = FloatArray(12)
        val hsv = FloatArray(3)

        var y = stepY / 2
        while (y < bitmap.height) {
            var x = stepX / 2
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                android.graphics.Color.colorToHSV(pixel, hsv)
                if (hsv[1] >= 0.30f && hsv[2] in 0.25f..0.95f) {
                    val bucket = ((hsv[0] / 30f).toInt()).coerceIn(0, 11)
                    bucketCounts[bucket]++
                    bucketHueSum[bucket] += hsv[0]
                    bucketSatSum[bucket] += hsv[1]
                    bucketValSum[bucket] += hsv[2]
                }
                x += stepX
            }
            y += stepY
        }

        var bestBucket = -1
        var bestCount = 0
        for (i in 0 until 12) {
            if (bucketCounts[i] > bestCount) {
                bestCount = bucketCounts[i]
                bestBucket = i
            }
        }
        if (bestBucket == -1 || bestCount < 3) return@runCatching null

        val hue = bucketHueSum[bestBucket] / bestCount
        val sat = (bucketSatSum[bestBucket] / bestCount).coerceIn(0.55f, 0.85f)
        val value = (bucketValSum[bestBucket] / bestCount).coerceIn(0.78f, 0.98f)
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }.getOrNull()
}

@Serializable
data class ShortsScreen(
    val initialVideoPath: String? = null,
    val blockedOnly: Boolean = false
) : Screen {

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val backstack = LocalBackStack.current
        val miniPlayerStateManager = koinInject<MiniPlayerStateManager>()
        val headlessPlaybackController = koinInject<HeadlessPlaybackController>()
        val playerPreferences = koinInject<PlayerPreferences>()
        val keepScreenOnWhenPaused by playerPreferences.keepScreenOnWhenPaused.collectAsState()
        val viewModel: ShortsViewModel = viewModel(
            factory = ShortsViewModel.factory(context.applicationContext as android.app.Application)
        )

        val shorts by viewModel.shorts.collectAsState()
        val isLoading by viewModel.isLoading.collectAsState()
        val activeTab by viewModel.activeTab.collectAsState()
        val lovedPaths by viewModel.lovedPaths.collectAsState()
        val favoritePaths by viewModel.favoritePaths.collectAsState()
        val blockedPaths by viewModel.blockedPaths.collectAsState()
        val autoSwipe by viewModel.autoSwipe.collectAsState()
        val currentSpeed by viewModel.currentSpeed.collectAsState()

        var watchedPaths by remember { mutableStateOf(emptySet<String>()) }
        var unwatchedOnly by remember { mutableStateOf(false) }
        var sessionAllowedPaths by remember { mutableStateOf(emptySet<String>()) }
        var collections by remember { mutableStateOf(emptyMap<String, Set<String>>()) }
        var extrasLoaded by remember { mutableStateOf(false) }
        var selectedCollection by remember { mutableStateOf<String?>(null) }
        var showSearchDialog by remember { mutableStateOf(false) }
        var pendingJumpPath by remember { mutableStateOf<String?>(null) }

        val displayedShorts = remember(
            shorts,
            activeTab,
            lovedPaths,
            favoritePaths,
            blockedOnly,
            selectedCollection,
            collections,
            unwatchedOnly,
            watchedPaths,
            sessionAllowedPaths
        ) {
            val base = if (blockedOnly) {
                shorts
            } else if (selectedCollection != null) {
                val paths = collections[selectedCollection].orEmpty()
                shorts.filter { paths.contains(it.path) }
            } else {
                when (activeTab) {
                    ShortsTab.FOR_YOU -> shorts
                    ShortsTab.LIKES -> shorts.filter { lovedPaths.contains(it.path) }
                    ShortsTab.FAVORITES -> shorts.filter { favoritePaths.contains(it.path) }
                }
            }
            if (!blockedOnly && unwatchedOnly) {
                base.filter { !watchedPaths.contains(it.path) || sessionAllowedPaths.contains(it.path) }
            } else {
                base
            }
        }

        val view = LocalView.current
        val currentIsDarkTheme by rememberUpdatedState(
            MaterialTheme.colorScheme.surface.luminance() < 0.5f
        )

        if (!view.isInEditMode) {
            DisposableEffect(Unit) {
                val window = view.context.findActivity()?.window
                val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
                insetsController?.isAppearanceLightStatusBars = false
                insetsController?.isAppearanceLightNavigationBars = false
                onDispose {
                    insetsController?.isAppearanceLightStatusBars = !currentIsDarkTheme
                    insetsController?.isAppearanceLightNavigationBars = !currentIsDarkTheme
                    window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    view.keepScreenOn = false
                }
            }
        }

        LaunchedEffect(Unit) {
            if (headlessPlaybackController.isSessionActive || headlessPlaybackController.ownsNativeSession) {
                headlessPlaybackController.stop()
            }
            miniPlayerStateManager.clearState()
            PlayerActivity.finishBackgroundInstance()
            val (loadedWatched, loadedUnwatched, loadedCollections) = withContext(Dispatchers.IO) {
                Triple(
                    ShortsExtrasStore.loadWatched(context),
                    ShortsExtrasStore.loadUnwatchedOnly(context),
                    ShortsExtrasStore.loadCollections(context)
                )
            }
            watchedPaths = loadedWatched
            unwatchedOnly = loadedUnwatched
            collections = loadedCollections
            extrasLoaded = true
            viewModel.loadShorts(initialVideoPath, blockedOnly)
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            if (!extrasLoaded || (isLoading && shorts.isEmpty())) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (shorts.isEmpty()) {
                Text(
                    text = if (blockedOnly) stringResource(R.string.shorts_no_blocked_videos_found) else stringResource(R.string.shorts_no_vertical_videos_found),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                var mpvView by remember { mutableStateOf<MPVView?>(null) }
                var playerEverReady by remember { mutableStateOf(false) }
                var isDisposing by remember { mutableStateOf(false) }
                var playingPageIndex by remember { mutableIntStateOf(-1) }

                val currentPlaybackProgressState = remember { mutableFloatStateOf(0f) }
                val currentDurationSecState = remember { mutableDoubleStateOf(0.0) }
                var currentPlaybackPaused by remember { mutableStateOf(false) }
                var isManuallyPaused by remember { mutableStateOf(false) }
                var isFreeModeEnabled by remember { mutableStateOf(false) }

                val zoomState = remember { ShortsZoomState() }

                val initialIndex = remember {
                    viewModel.getInitialPageIndex(initialVideoPath, blockedOnly)
                }
                val pagerState = rememberPagerState(
                    initialPage = initialIndex.coerceIn(0, (displayedShorts.size - 1).coerceAtLeast(0)),
                    pageCount = {
                        if (displayedShorts.isNotEmpty()) displayedShorts.size + 1 else 0
                    }
                )

                var lastHandledTab by remember { mutableStateOf(activeTab) }
                var lastHandledCollection by remember { mutableStateOf(selectedCollection) }
                var lastHandledUnwatchedOnly by remember { mutableStateOf(unwatchedOnly) }
                var pendingRestoreTabPage by remember { mutableStateOf(false) }
                var hasRestoredInitialPage by remember { mutableStateOf(displayedShorts.isNotEmpty()) }

                val lifecycleOwner = LocalLifecycleOwner.current
                val coroutineScope = rememberCoroutineScope()
                var isLifecycleResumed by remember {
                    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
                }
                val isTopScreen = backstack.lastOrNull() == MainScreen || backstack.lastOrNull() == this@ShortsScreen

                val currentDisplayedShorts by rememberUpdatedState(displayedShorts)
                val currentAutoSwipe by rememberUpdatedState(autoSwipe)
                val currentActiveTab by rememberUpdatedState(activeTab)
                val currentIsManuallyPaused by rememberUpdatedState(isManuallyPaused)
                val currentSelectedCollection by rememberUpdatedState(selectedCollection)
                val currentIsTopScreen by rememberUpdatedState(isTopScreen)
                val currentIsLifecycleResumed by rememberUpdatedState(isLifecycleResumed)

                DisposableEffect(Unit) {
                    onDispose {
                        isDisposing = true
                        runCatching {
                            if (!blockedOnly && currentSelectedCollection == null && currentDisplayedShorts.isNotEmpty() && pagerState.pageCount > 0) {
                                viewModel.savePageForTab(
                                    currentActiveTab,
                                    pagerState.currentPage.coerceIn(0, (currentDisplayedShorts.size - 1).coerceAtLeast(0))
                                )
                            }
                        }
                    }
                }

                LaunchedEffect(displayedShorts.size) {
                    if (!hasRestoredInitialPage && displayedShorts.isNotEmpty()) {
                        val targetPage = viewModel.getInitialPageIndex(initialVideoPath, blockedOnly)
                            .coerceIn(0, (displayedShorts.size - 1).coerceAtLeast(0))
                        playingPageIndex = -1
                        if (targetPage != pagerState.currentPage) {
                            pagerState.scrollToPage(targetPage)
                        }
                        hasRestoredInitialPage = true
                    }
                }

                LaunchedEffect(activeTab) {
                    if (lastHandledTab != activeTab) {
                        zoomState.reset()
                        sessionAllowedPaths = emptySet()
                        pendingRestoreTabPage = false
                        if (selectedCollection == null) {
                            val targetList = displayedShorts
                            if (targetList.isNotEmpty()) {
                                val savedPage = viewModel.getSavedPageForTab(activeTab)
                                    .coerceIn(0, (targetList.size - 1).coerceAtLeast(0))
                                playingPageIndex = -1
                                pagerState.scrollToPage(savedPage)
                                hasRestoredInitialPage = true
                            } else {
                                playingPageIndex = -1
                                playerEverReady = false
                                if (mpvView != null && !isDisposing) {
                                    runCatching { MPVLib.setPropertyBoolean("pause", true) }
                                }
                            }
                        }
                        lastHandledTab = activeTab
                    }
                }

                LaunchedEffect(selectedCollection, unwatchedOnly) {
                    val collectionChanged = lastHandledCollection != selectedCollection
                    val unwatchedChanged = lastHandledUnwatchedOnly != unwatchedOnly
                    if (!collectionChanged && !unwatchedChanged) return@LaunchedEffect
                    lastHandledCollection = selectedCollection
                    lastHandledUnwatchedOnly = unwatchedOnly

                    if (pendingJumpPath != null || lastHandledTab != activeTab) {
                        pendingRestoreTabPage = false
                        return@LaunchedEffect
                    }

                    zoomState.reset()
                    if (displayedShorts.isNotEmpty()) {
                        val targetPage = when {
                            pendingRestoreTabPage && selectedCollection == null -> {
                                viewModel.getSavedPageForTab(activeTab)
                                    .coerceIn(0, displayedShorts.lastIndex)
                            }
                            selectedCollection != null || unwatchedChanged -> 0
                            else -> pagerState.currentPage.coerceIn(0, displayedShorts.lastIndex)
                        }
                        pendingRestoreTabPage = false
                        playingPageIndex = -1
                        pagerState.scrollToPage(targetPage)
                    } else {
                        pendingRestoreTabPage = false
                        playingPageIndex = -1
                        playerEverReady = false
                        if (mpvView != null && !isDisposing) {
                            runCatching { MPVLib.setPropertyBoolean("pause", true) }
                        }
                    }
                }

                LaunchedEffect(pendingJumpPath, displayedShorts) {
                    val jumpPath = pendingJumpPath ?: return@LaunchedEffect
                    val idx = displayedShorts.indexOfFirst { it.path == jumpPath }
                    if (idx != -1) {
                        zoomState.reset()
                        playingPageIndex = -1
                        pagerState.scrollToPage(idx)
                        pendingJumpPath = null
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize().clipToBounds().background(Color.Black)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .graphicsLayer {
                                val totalScroll = if (displayedShorts.isNotEmpty()) {
                                    pagerState.currentPage + pagerState.currentPageOffsetFraction
                                } else {
                                    0f
                                }
                                val scrollOffset = totalScroll * size.height
                                scaleX = zoomState.scale
                                scaleY = zoomState.scale
                                translationX = zoomState.panX
                                translationY = -scrollOffset + (playingPageIndex * size.height) + zoomState.panY
                                alpha = if (
                                    playerEverReady &&
                                    playingPageIndex >= 0 &&
                                    displayedShorts.isNotEmpty() &&
                                    playingPageIndex < displayedShorts.size &&
                                    pagerState.currentPage < displayedShorts.size
                                ) 1f else 0f
                            }
                    ) {
                        ShortsPlayerHost(
                            modifier = Modifier.fillMaxSize(),
                            onReady = { mpvView = it },
                            onPlayerReadyChange = { ready ->
                                if (ready && !isDisposing) {
                                    playerEverReady = true
                                    playingPageIndex = pagerState.currentPage
                                }
                            },
                            onProgressUpdate = { timePos, duration ->
                                currentDurationSecState.doubleValue = duration
                                currentPlaybackProgressState.floatValue = if (duration > 0.0) {
                                    (timePos / duration).toFloat().coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                            },
                            onPauseUpdate = { paused ->
                                currentPlaybackPaused = paused
                            },
                            onPlaybackEnd = {
                                if (currentAutoSwipe && !isDisposing && pagerState.currentPage < currentDisplayedShorts.size) {
                                    coroutineScope.launch {
                                        delay(100)
                                        val nextPage = pagerState.currentPage + 1
                                        if (!isDisposing && nextPage < pagerState.pageCount) {
                                            pagerState.animateScrollToPage(nextPage)
                                        }
                                    }
                                }
                            }
                        )
                    }

                    LaunchedEffect(isTopScreen, mpvView) {
                        if (mpvView == null || isDisposing) return@LaunchedEffect
                        runCatching {
                            if (isTopScreen) {
                                if (!isManuallyPaused && isLifecycleResumed && displayedShorts.isNotEmpty() && pagerState.currentPage < displayedShorts.size) {
                                    MPVLib.setPropertyBoolean("pause", false)
                                }
                            } else {
                                MPVLib.setPropertyBoolean("pause", true)
                            }
                        }
                    }

                    DisposableEffect(lifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_PAUSE -> {
                                    isLifecycleResumed = false
                                    if (mpvView != null && !isDisposing) {
                                        runCatching { MPVLib.setPropertyBoolean("pause", true) }
                                    }
                                }
                                Lifecycle.Event.ON_RESUME -> {
                                    isLifecycleResumed = true
                                    if (mpvView != null && !isDisposing &&
                                        currentDisplayedShorts.isNotEmpty() &&
                                        pagerState.currentPage < currentDisplayedShorts.size &&
                                        !currentIsManuallyPaused &&
                                        currentIsTopScreen
                                    ) {
                                        runCatching { MPVLib.setPropertyBoolean("pause", false) }
                                    }
                                }
                                else -> {}
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    val isPlayingEndCard = displayedShorts.isEmpty() || pagerState.currentPage >= displayedShorts.size
                    val isPlaybackPaused = currentPlaybackPaused || isManuallyPaused
                    val shouldKeepScreenOn = isTopScreen &&
                        isLifecycleResumed &&
                        !isPlayingEndCard &&
                        (!isPlaybackPaused || keepScreenOnWhenPaused)

                    DisposableEffect(shouldKeepScreenOn) {
                        val window = view.context.findActivity()?.window
                        if (shouldKeepScreenOn) {
                            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            view.keepScreenOn = true
                        } else {
                            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            view.keepScreenOn = false
                        }
                        onDispose {
                            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            view.keepScreenOn = false
                        }
                    }

                    LaunchedEffect(autoSwipe, mpvView) {
                        if (mpvView != null && !isDisposing) {
                            runCatching {
                                MPVLib.setPropertyString("loop-file", if (autoSwipe) "no" else "inf")
                            }
                        }
                    }

                    val targetPage = pagerState.currentPage
                    val currentVideo = displayedShorts.getOrNull(targetPage)
                    val currentVideoPath = currentVideo?.path

                    LaunchedEffect(currentVideoPath, isTopScreen, isLifecycleResumed, blockedOnly) {
                        if (!blockedOnly && currentVideoPath != null && isTopScreen && isLifecycleResumed) {
                            delay(1500)
                            if (!watchedPaths.contains(currentVideoPath)) {
                                val updated = watchedPaths + currentVideoPath
                                watchedPaths = updated
                                sessionAllowedPaths = sessionAllowedPaths + currentVideoPath
                                ShortsExtrasStore.saveWatched(context, updated)
                            }
                        }
                    }

                    LaunchedEffect(targetPage, mpvView, currentVideoPath, activeTab, lastHandledTab, selectedCollection) {
                        if (lastHandledTab != activeTab) return@LaunchedEffect
                        if (mpvView != null && !isDisposing) {
                            zoomState.reset()
                            if (currentVideo != null) {
                                val shouldPlay = currentIsTopScreen && currentIsLifecycleResumed
                                currentPlaybackProgressState.floatValue = 0f
                                currentDurationSecState.doubleValue = 0.0
                                isManuallyPaused = false
                                currentPlaybackPaused = !shouldPlay
                                runCatching { MPVLib.command("loadfile", currentVideo.path) }
                                runCatching { MPVLib.setPropertyBoolean("pause", !shouldPlay) }
                                viewModel.syncPlaybackSpeed()
                                if (!blockedOnly && selectedCollection == null && hasRestoredInitialPage) {
                                    viewModel.savePageForTab(activeTab, targetPage)
                                }
                                viewModel.onShortSettled(currentVideo)
                            } else {
                                runCatching { MPVLib.setPropertyBoolean("pause", true) }
                                playingPageIndex = -1
                                playerEverReady = false
                            }
                        }
                    }

                    if (displayedShorts.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = when {
                                        unwatchedOnly && !blockedOnly -> "All shorts watched"
                                        selectedCollection != null -> "No shorts in \"$selectedCollection\""
                                        activeTab == ShortsTab.LIKES -> "No liked shorts yet"
                                        activeTab == ShortsTab.FAVORITES -> "No favorite shorts yet"
                                        else -> stringResource(R.string.shorts_no_vertical_videos_found)
                                    },
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 16.sp,
                                    style = textWithStroke
                                )
                                if (unwatchedOnly && !blockedOnly && watchedPaths.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    TextButton(
                                        onClick = {
                                            watchedPaths = emptySet()
                                            sessionAllowedPaths = emptySet()
                                            ShortsExtrasStore.saveWatched(context, emptySet())
                                        }
                                    ) {
                                        Text("Reset watched history", color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    } else {
                        ShortsPager(
                            shorts = displayedShorts,
                            pagerState = pagerState,
                            lovedPaths = lovedPaths,
                            favoritePaths = favoritePaths,
                            blockedPaths = blockedPaths,
                            isPlayerReady = playerEverReady,
                            isMpvInitialized = mpvView != null && !isDisposing,
                            currentSpeed = currentSpeed,
                            playingPageIndex = playingPageIndex,
                            playbackProgressProvider = { currentPlaybackProgressState.floatValue },
                            durationSecProvider = { currentDurationSecState.doubleValue },
                            onSeekCommit = { frac ->
                                currentPlaybackProgressState.floatValue = frac
                            },
                            playbackPaused = currentPlaybackPaused,
                            isFreeModeEnabled = isFreeModeEnabled,
                            unwatchedOnly = unwatchedOnly,
                            watchedCount = watchedPaths.size,
                            collections = collections,
                            zoomState = zoomState,
                            onFreeModeToggle = { isFreeModeEnabled = !isFreeModeEnabled },
                            onSetFreeMode = { enabled -> isFreeModeEnabled = enabled },
                            onToggleUnwatchedOnly = {
                                val next = !unwatchedOnly
                                unwatchedOnly = next
                                sessionAllowedPaths = emptySet()
                                ShortsExtrasStore.saveUnwatchedOnly(context, next)
                            },
                            onResetWatchedHistory = {
                                watchedPaths = emptySet()
                                sessionAllowedPaths = emptySet()
                                ShortsExtrasStore.saveWatched(context, emptySet())
                            },
                            onUpdateCollections = { updated ->
                                collections = updated
                                if (selectedCollection != null && !updated.containsKey(selectedCollection)) {
                                    pendingRestoreTabPage = true
                                    selectedCollection = null
                                }
                                ShortsExtrasStore.saveCollections(context, updated)
                            },
                            onOpenSearch = { showSearchDialog = true },
                            onTogglePause = {
                                if (mpvView != null && !isDisposing) {
                                    val nextPause = !(currentPlaybackPaused || isManuallyPaused)
                                    isManuallyPaused = nextPause
                                    currentPlaybackPaused = nextPause
                                    runCatching { MPVLib.setPropertyBoolean("pause", nextPause) }
                                }
                            },
                            onDeleteShort = { videoToDelete ->
                                val listSnapshot = currentDisplayedShorts
                                val deletedIndex = listSnapshot.indexOfFirst { it.path == videoToDelete.path }
                                playingPageIndex = -1
                                if (mpvView != null && !isDisposing) {
                                    runCatching { MPVLib.command("stop") }
                                }

                                viewModel.deleteShort(videoToDelete) { deleted ->
                                    if (deleted) {
                                        if (watchedPaths.contains(videoToDelete.path)) {
                                            val updatedWatched = watchedPaths - videoToDelete.path
                                            watchedPaths = updatedWatched
                                            ShortsExtrasStore.saveWatched(context, updatedWatched)
                                        }
                                        sessionAllowedPaths = sessionAllowedPaths - videoToDelete.path
                                        if (collections.values.any { it.contains(videoToDelete.path) }) {
                                            val updatedCollections = collections.mapValues { (_, items) ->
                                                items - videoToDelete.path
                                            }
                                            collections = updatedCollections
                                            ShortsExtrasStore.saveCollections(context, updatedCollections)
                                        }
                                        if (deletedIndex == listSnapshot.lastIndex && listSnapshot.size > 1) {
                                            coroutineScope.launch {
                                                pagerState.scrollToPage((deletedIndex - 1).coerceAtLeast(0))
                                            }
                                        }
                                    } else {
                                        Toast.makeText(context, "Could not delete video", Toast.LENGTH_SHORT).show()
                                        if (mpvView != null && !isDisposing &&
                                            currentDisplayedShorts.getOrNull(pagerState.currentPage)?.path == videoToDelete.path
                                        ) {
                                            val shouldPlay = currentIsTopScreen && currentIsLifecycleResumed
                                            runCatching { MPVLib.command("loadfile", videoToDelete.path) }
                                            runCatching { MPVLib.setPropertyBoolean("pause", !shouldPlay) }
                                        }
                                    }
                                }
                            },
                            viewModel = viewModel,
                            onBack = {
                                if (backstack.size > 1) {
                                    backstack.navigateBack()
                                } else {
                                    MainScreen.requestPreviousTab()
                                }
                            },
                            onLove = { viewModel.toggleLove(it) },
                            onFavorite = { viewModel.toggleFavorite(it) },
                            onBlock = { viewModel.toggleBlock(it) },
                            onRestart = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(0)
                                }
                            },
                            onReshuffle = {
                                coroutineScope.launch {
                                    playingPageIndex = -1
                                    sessionAllowedPaths = emptySet()
                                    viewModel.loadShorts(forceRefresh = true)
                                    pagerState.scrollToPage(0)
                                }
                            }
                        )
                    }

                    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(statusBarHeight)
                            .background(Color.Black)
                            .align(Alignment.TopCenter)
                    )

                    if (!blockedOnly && (!isFreeModeEnabled || isPlaybackPaused || displayedShorts.isEmpty())) {
                        ShortsTabBar(
                            activeTab = activeTab,
                            selectedCollection = selectedCollection,
                            collectionNames = collections.keys.toList(),
                            onSelectTab = { newTab ->
                                if (selectedCollection != null || newTab != activeTab) {
                                    if (selectedCollection == null && displayedShorts.isNotEmpty()) {
                                        viewModel.savePageForTab(
                                            activeTab,
                                            pagerState.currentPage.coerceIn(0, (displayedShorts.size - 1).coerceAtLeast(0))
                                        )
                                    }
                                    sessionAllowedPaths = emptySet()
                                    if (newTab != activeTab) {
                                        pendingRestoreTabPage = false
                                        selectedCollection = null
                                        viewModel.selectTab(newTab)
                                    } else {
                                        pendingRestoreTabPage = true
                                        selectedCollection = null
                                    }
                                }
                            },
                            onSelectCollection = { name ->
                                if (selectedCollection != name) {
                                    if (selectedCollection == null && displayedShorts.isNotEmpty()) {
                                        viewModel.savePageForTab(
                                            activeTab,
                                            pagerState.currentPage.coerceIn(0, (displayedShorts.size - 1).coerceAtLeast(0))
                                        )
                                    }
                                    pendingRestoreTabPage = false
                                    selectedCollection = name
                                    sessionAllowedPaths = emptySet()
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = statusBarHeight + 12.dp, start = 16.dp, end = 16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(navigationBarHeight)
                            .background(Color.Black)
                            .align(Alignment.BottomCenter)
                    )

                    if (showSearchDialog) {
                        ShortsSearchDialog(
                            shorts = shorts,
                            onDismiss = { showSearchDialog = false },
                            onSelectVideo = { picked ->
                                showSearchDialog = false
                                val inCurrentIdx = displayedShorts.indexOfFirst { it.path == picked.path }
                                if (inCurrentIdx != -1) {
                                    coroutineScope.launch {
                                        zoomState.reset()
                                        playingPageIndex = -1
                                        pagerState.scrollToPage(inCurrentIdx)
                                    }
                                } else {
                                    if (unwatchedOnly && watchedPaths.contains(picked.path)) {
                                        sessionAllowedPaths = sessionAllowedPaths + picked.path
                                    }
                                    pendingRestoreTabPage = false
                                    selectedCollection = null
                                    if (activeTab != ShortsTab.FOR_YOU) {
                                        viewModel.selectTab(ShortsTab.FOR_YOU)
                                    }
                                    pendingJumpPath = picked.path
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun androidx.compose.ui.graphics.Color.luminance(): Float {
        return 0.299f * red + 0.587f * green + 0.114f * blue
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

private val textWithStroke = TextStyle(
    fontWeight = FontWeight.Bold,
    shadow = Shadow(
        color = Color.Black,
        offset = Offset(2f, 2f),
        blurRadius = 4f
    )
)

@Composable
private fun ShortsTabBar(
    activeTab: ShortsTab,
    selectedCollection: String?,
    collectionNames: List<String>,
    onSelectTab: (ShortsTab) -> Unit,
    onSelectCollection: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        ShortsTab.FOR_YOU to "For You",
        ShortsTab.LIKES to "Likes",
        ShortsTab.FAVORITES to "Favorites"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.45f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { (tab, label) ->
            val isSelected = selectedCollection == null && tab == activeTab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    style = if (isSelected) textWithStroke else TextStyle.Default
                )
            }
        }
        collectionNames.forEach { name ->
            val isSelected = selectedCollection == name
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onSelectCollection(name) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name,
                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    style = if (isSelected) textWithStroke else TextStyle.Default
                )
            }
        }
    }
}

@Composable
private fun ShortsSearchDialog(
    shorts: List<Video>,
    onDismiss: () -> Unit,
    onSelectVideo: (Video) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(shorts, query) {
        if (query.isBlank()) {
            shorts.take(30)
        } else {
            val q = query.trim()
            shorts.filter { it.displayName.contains(q, ignoreCase = true) }.take(50)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Search Shorts") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search by name...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Text(
                        text = "No matching shorts",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                        items(filtered, key = { it.path }) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectVideo(item) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = item.displayName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = listOfNotNull(
                                    item.resolution.takeIf { it.isNotEmpty() && it != "0x0" },
                                    item.sizeFormatted.takeIf { it.isNotEmpty() }
                                ).joinToString(" • ")
                                if (subtitle.isNotEmpty()) {
                                    Text(
                                        text = subtitle,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
private fun CollectionsDialog(
    videoPath: String,
    collections: Map<String, Set<String>>,
    onUpdateCollections: (Map<String, Set<String>>) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Collections") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("New collection...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            val trimmed = newName.trim()
                            if (trimmed.isNotEmpty()) {
                                val updated = collections.toMutableMap()
                                val existing = updated[trimmed].orEmpty()
                                updated[trimmed] = existing + videoPath
                                onUpdateCollections(updated)
                                newName = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Create")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (collections.isEmpty()) {
                    Text(
                        text = "No collections yet",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
                        items(collections.keys.toList(), key = { it }) { name ->
                            val itemsSet = collections[name].orEmpty()
                            val checked = itemsSet.contains(videoPath)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val updated = collections.toMutableMap()
                                        updated[name] = if (checked) itemsSet - videoPath else itemsSet + videoPath
                                        onUpdateCollections(updated)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        val updated = collections.toMutableMap()
                                        updated[name] = if (isChecked) itemsSet + videoPath else itemsSet - videoPath
                                        onUpdateCollections(updated)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${itemsSet.size} videos",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val updated = collections.toMutableMap()
                                        updated.remove(name)
                                        onUpdateCollections(updated)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete collection",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
private fun FinishedPageItem(
    onRestart: () -> Unit,
    onReshuffle: () -> Unit,
    onBack: () -> Unit
) {
    val browserPreferences = koinInject<BrowserPreferences>()
    val enableGlass by browserPreferences.enableGlassShortsControls.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(320.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.shorts_all_finished_title),
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                style = textWithStroke
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.shorts_all_finished_message),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(36.dp))

            Button(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.shorts_restart_from_beginning),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val reshuffleModifier = if (enableGlass) {
                Modifier.glassSurface(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = Color.White.copy(alpha = 0.08f),
                    borderColor = Color.White.copy(alpha = 0.2f),
                    borderWidth = 1.dp
                )
            } else {
                Modifier.background(Color.White.copy(alpha = 0.12f), shape = RoundedCornerShape(16.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .then(reshuffleModifier)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onReshuffle() },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.shorts_reshuffle_feed),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            TextButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.go_back),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortsPager(
    shorts: List<Video>,
    pagerState: PagerState,
    lovedPaths: Set<String>,
    favoritePaths: Set<String>,
    blockedPaths: Set<String>,
    isPlayerReady: Boolean,
    isMpvInitialized: Boolean,
    currentSpeed: Double,
    playingPageIndex: Int,
    playbackProgressProvider: () -> Float,
    durationSecProvider: () -> Double,
    onSeekCommit: (Float) -> Unit,
    playbackPaused: Boolean,
    isFreeModeEnabled: Boolean,
    unwatchedOnly: Boolean,
    watchedCount: Int,
    collections: Map<String, Set<String>>,
    zoomState: ShortsZoomState,
    onFreeModeToggle: () -> Unit,
    onSetFreeMode: (Boolean) -> Unit,
    onToggleUnwatchedOnly: () -> Unit,
    onResetWatchedHistory: () -> Unit,
    onUpdateCollections: (Map<String, Set<String>>) -> Unit,
    onOpenSearch: () -> Unit,
    onTogglePause: () -> Unit,
    onDeleteShort: (Video) -> Unit,
    viewModel: ShortsViewModel,
    onBack: () -> Unit,
    onLove: (Video) -> Unit,
    onFavorite: (Video) -> Unit,
    onBlock: (Video) -> Unit,
    onRestart: () -> Unit,
    onReshuffle: () -> Unit
) {
    VerticalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = !zoomState.isZoomed,
        beyondViewportPageCount = 5,
        key = { page -> if (page < shorts.size) shorts[page].path else "finished_end_card" }
    ) { page ->
        if (page < shorts.size) {
            val video = shorts[page]
            ShortPageItem(
                video = video,
                nextVideo = shorts.getOrNull(page + 1),
                isCurrent = page == pagerState.currentPage,
                isSettled = page == pagerState.settledPage,
                isPlaying = page == playingPageIndex,
                isPlayerReady = isPlayerReady,
                isMpvInitialized = isMpvInitialized,
                isLoved = lovedPaths.contains(video.path),
                isFavorite = favoritePaths.contains(video.path),
                isBlocked = blockedPaths.contains(video.path),
                currentSpeed = currentSpeed,
                playbackProgressProvider = playbackProgressProvider,
                durationSecProvider = durationSecProvider,
                onSeekCommit = onSeekCommit,
                playbackPaused = playbackPaused,
                isFreeModeEnabled = isFreeModeEnabled,
                unwatchedOnly = unwatchedOnly,
                watchedCount = watchedCount,
                collections = collections,
                zoomState = zoomState,
                onFreeModeToggle = onFreeModeToggle,
                onSetFreeMode = onSetFreeMode,
                onToggleUnwatchedOnly = onToggleUnwatchedOnly,
                onResetWatchedHistory = onResetWatchedHistory,
                onUpdateCollections = onUpdateCollections,
                onOpenSearch = onOpenSearch,
                onTogglePause = onTogglePause,
                onDeleteShort = { onDeleteShort(video) },
                viewModel = viewModel,
                onBack = onBack,
                onLove = { onLove(video) },
                onFavorite = { onFavorite(video) },
                onBlock = { onBlock(video) }
            )
        } else {
            FinishedPageItem(
                onRestart = onRestart,
                onReshuffle = onReshuffle,
                onBack = onBack
            )
        }
    }
}

@Composable
private fun ShortPageItem(
    video: Video,
    nextVideo: Video?,
    isCurrent: Boolean,
    isSettled: Boolean,
    isPlaying: Boolean,
    isPlayerReady: Boolean,
    isMpvInitialized: Boolean,
    isLoved: Boolean,
    isFavorite: Boolean,
    isBlocked: Boolean,
    currentSpeed: Double,
    playbackProgressProvider: () -> Float,
    durationSecProvider: () -> Double,
    onSeekCommit: (Float) -> Unit,
    playbackPaused: Boolean,
    isFreeModeEnabled: Boolean,
    unwatchedOnly: Boolean,
    watchedCount: Int,
    collections: Map<String, Set<String>>,
    zoomState: ShortsZoomState,
    onFreeModeToggle: () -> Unit,
    onSetFreeMode: (Boolean) -> Unit,
    onToggleUnwatchedOnly: () -> Unit,
    onResetWatchedHistory: () -> Unit,
    onUpdateCollections: (Map<String, Set<String>>) -> Unit,
    onOpenSearch: () -> Unit,
    onTogglePause: () -> Unit,
    onDeleteShort: () -> Unit,
    viewModel: ShortsViewModel,
    onBack: () -> Unit,
    onLove: () -> Unit,
    onFavorite: () -> Unit,
    onBlock: () -> Unit
) {
    val backstack = LocalBackStack.current
    val coroutineScope = rememberCoroutineScope()
    val isPaused = isPlaying && playbackPaused
    var thumbnail by remember(video.path) { mutableStateOf<Bitmap?>(null) }
    var extractedAccent by remember(video.path) { mutableStateOf<Color?>(null) }
    var showInfo by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showCollectionsDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    val defaultAccent = MaterialTheme.colorScheme.primary
    val accentColor by animateColorAsState(
        targetValue = extractedAccent ?: defaultAccent,
        animationSpec = tween(350),
        label = "dynamic_accent"
    )

    val playerPreferences = koinInject<PlayerPreferences>()
    val holdForMultipleSpeed by playerPreferences.holdForMultipleSpeed.collectAsState()

    var isLongPressSpeedActive by remember { mutableStateOf(false) }
    var isSpeedLockedState by remember { mutableStateOf(false) }
    val view = LocalView.current

    val currentIsCurrent by rememberUpdatedState(isCurrent)
    val currentIsSettled by rememberUpdatedState(isSettled)
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    val currentIsMpvInitialized by rememberUpdatedState(isMpvInitialized)
    val currentIsPaused by rememberUpdatedState(isPaused)
    val currentIsLoved by rememberUpdatedState(isLoved)
    val currentSpeedState by rememberUpdatedState(currentSpeed)
    val currentIsSpeedLocked by rememberUpdatedState(isSpeedLockedState)
    val currentOnTogglePause by rememberUpdatedState(onTogglePause)
    val currentOnLove by rememberUpdatedState(onLove)
    val currentOnSetFreeMode by rememberUpdatedState(onSetFreeMode)
    val currentOnSeekCommit by rememberUpdatedState(onSeekCommit)
    val currentProgressProvider by rememberUpdatedState(playbackProgressProvider)
    val currentDurationProvider by rememberUpdatedState(durationSecProvider)

    LaunchedEffect(video.path, isCurrent) {
        if (isCurrent) {
            isSpeedLockedState = false
            isLongPressSpeedActive = false
        }
    }

    LaunchedEffect(isPaused, isPlaying, isMpvInitialized) {
        if (isPaused && isPlaying && (isSpeedLockedState || isLongPressSpeedActive)) {
            isSpeedLockedState = false
            isLongPressSpeedActive = false
            if (isMpvInitialized) {
                runCatching { MPVLib.setPropertyFloat("speed", currentSpeedState.toFloat()) }
            }
        }
    }

    var containerRootOffset by remember { mutableStateOf(Offset.Zero) }
    var heartTapOffset by remember { mutableStateOf(Offset.Zero) }
    var loveButtonCenter by remember { mutableStateOf(Offset.Zero) }
    val heartScale = remember { Animatable(0f) }
    val heartAlpha = remember { Animatable(0f) }
    val confettiTrigger = remember { mutableStateOf(0L) }

    var isSeeking by remember { mutableStateOf(false) }
    var seekProgress by remember { mutableFloatStateOf(0f) }

    var playPauseTrigger by remember { mutableStateOf(0L) }

    LaunchedEffect(video.path) {
        thumbnail = viewModel.getThumbnail(video)
    }

    LaunchedEffect(thumbnail) {
        val bmp = thumbnail
        if (bmp != null) {
            extractedAccent = extractAccentColor(bmp)
        }
    }

    LaunchedEffect(isCurrent, nextVideo?.path) {
        if (isCurrent && nextVideo != null) {
            viewModel.getThumbnail(nextVideo)
        }
    }

    val progressBarHeight by animateDpAsState(
        targetValue = if (isSeeking) 10.dp else 4.dp,
        animationSpec = tween(200),
        label = "progress_bar_height"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                containerRootOffset = coords.positionInRoot()
            }
            // 0. 120Hz GPU Persistent Focal-Point Pinch-to-Zoom & 1-Finger Pan
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown(requireUnconsumed = false)
                        var isPinching = false
                        var isPanning = false
                        var totalDrag = Offset.Zero
                        val touchSlop = viewConfiguration.touchSlop

                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }

                            if (pressedCount >= 2 && currentIsCurrent && currentIsPlaying) {
                                isPinching = true
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = true)
                                val oldZoom = zoomState.scale
                                val newZoom = (oldZoom * zoomChange).coerceIn(1f, 8f)
                                val effectiveZoom = newZoom / oldZoom
                                val centerX = size.width / 2f
                                val centerY = size.height / 2f
                                val cRelX = if (centroid != Offset.Unspecified) centroid.x - centerX else 0f
                                val cRelY = if (centroid != Offset.Unspecified) centroid.y - centerY else 0f
                                val maxPanX = (size.width * (newZoom - 1f)) / 2f
                                val maxPanY = (size.height * (newZoom - 1f)) / 2f
                                val newPanX = if (newZoom > 1.02f) {
                                    (cRelX * (1f - effectiveZoom) + zoomState.panX * effectiveZoom + panChange.x)
                                        .coerceIn(-maxPanX, maxPanX)
                                } else 0f
                                val newPanY = if (newZoom > 1.02f) {
                                    (cRelY * (1f - effectiveZoom) + zoomState.panY * effectiveZoom + panChange.y)
                                        .coerceIn(-maxPanY, maxPanY)
                                } else 0f
                                zoomState.update(newZoom, newPanX, newPanY)
                                event.changes.forEach { if (it.pressed) it.consume() }
                            } else if (pressedCount == 1 && !isPinching && currentIsCurrent && currentIsPlaying && zoomState.isZoomed) {
                                val panChange = event.calculatePan()
                                totalDrag += panChange
                                if (!isPanning && totalDrag.getDistance() > touchSlop) {
                                    isPanning = true
                                }
                                if (isPanning) {
                                    val maxPanX = (size.width * (zoomState.scale - 1f)) / 2f
                                    val maxPanY = (size.height * (zoomState.scale - 1f)) / 2f
                                    val newPanX = (zoomState.panX + panChange.x).coerceIn(-maxPanX, maxPanX)
                                    val newPanY = (zoomState.panY + panChange.y).coerceIn(-maxPanY, maxPanY)
                                    zoomState.update(zoomState.scale, newPanX, newPanY)
                                    event.changes.forEach { if (it.pressed) it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        if (isPinching && !zoomState.isZoomed) {
                            zoomState.reset()
                        }
                    }
                }
            }
            // 0b. Swipe-left for Clean Mode, Swipe-right to restore UI
            .pointerInput(Unit) {
                val swipeThresholdPx = 48.dp.toPx()
                val touchSlop = viewConfiguration.touchSlop
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (!currentIsCurrent || !currentIsPlaying || zoomState.isZoomed) continue
                        val startPos = down.position
                        val pointerId = down.id
                        var aborted = false
                        var triggered = false

                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } > 1 || zoomState.isZoomed || isSeeking) {
                                aborted = true
                            }
                            val pointer = event.changes.firstOrNull { it.id == pointerId }
                            if (pointer != null && !aborted && !triggered) {
                                if (pointer.isConsumed) {
                                    aborted = true
                                } else if (pointer.pressed) {
                                    val dx = pointer.position.x - startPos.x
                                    val dy = pointer.position.y - startPos.y
                                    if (abs(dy) > touchSlop * 2f && abs(dy) > abs(dx)) {
                                        aborted = true
                                    } else if (abs(dx) > swipeThresholdPx && abs(dx) > abs(dy) * 1.6f) {
                                        triggered = true
                                        currentOnSetFreeMode(dx < 0f)
                                        pointer.consume()
                                    }
                                }
                            } else if (triggered && pointer != null) {
                                pointer.consume()
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
            }
            // 1. Taps (pause/resume) and Double Taps (reset zoom OR like/confetti)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        val screenHeight = size.height
                        val topThreshold = screenHeight * 0.1f
                        val bottomThreshold = screenHeight * 0.9f
                        if (offset.y in topThreshold..bottomThreshold) {
                            if (currentIsCurrent && currentIsPlaying) {
                                currentOnTogglePause()
                                playPauseTrigger = System.currentTimeMillis()
                            }
                        }
                    },
                    onDoubleTap = { offset ->
                        if (currentIsCurrent) {
                            if (zoomState.isZoomed) {
                                zoomState.reset()
                                return@detectTapGestures
                            }
                            heartTapOffset = offset
                            coroutineScope.launch {
                                heartAlpha.snapTo(1f)
                                heartScale.snapTo(0.7f)
                                confettiTrigger.value = System.currentTimeMillis()
                                heartScale.animateTo(1.5f, spring(dampingRatio = 0.5f))
                                delay(300)
                                launch { heartScale.animateTo(2f, tween(400)) }
                                launch { heartAlpha.animateTo(0f, tween(400)) }
                            }
                            if (!currentIsLoved) currentOnLove()
                        }
                    }
                )
            }
            // 2. Left/Right long press speed-up (temporary while holding)
            .pointerInput(holdForMultipleSpeed) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val startX = down.position.x
                        val screenWidth = size.width.toFloat()
                        val isLeftOrRight = startX < screenWidth * 0.35f || startX > screenWidth * 0.65f

                        if (isLeftOrRight && currentIsCurrent && currentIsPlaying && currentIsMpvInitialized && !currentIsPaused && !zoomState.isZoomed) {
                            var longPressTriggered = false
                            val job = coroutineScope.launch {
                                delay(400)
                                if (currentIsMpvInitialized) {
                                    longPressTriggered = true
                                    isLongPressSpeedActive = true
                                    runCatching { MPVLib.setPropertyFloat("speed", holdForMultipleSpeed) }
                                    view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                                }
                            }

                            val pointerId = down.id
                            try {
                                do {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } > 1) {
                                        break
                                    }
                                    val pointer = event.changes.firstOrNull { it.id == pointerId }
                                    if (pointer == null || !pointer.pressed || pointer.isConsumed) {
                                        break
                                    }
                                } while (event.changes.any { it.pressed })
                            } finally {
                                job.cancel()
                                if (longPressTriggered) {
                                    isLongPressSpeedActive = false
                                    if (currentIsMpvInitialized) {
                                        val targetSpeed = if (currentIsSpeedLocked) {
                                            holdForMultipleSpeed
                                        } else {
                                            currentSpeedState.toFloat()
                                        }
                                        runCatching { MPVLib.setPropertyFloat("speed", targetSpeed) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // 3. Center drag seeking
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        val screenWidth = size.width.toFloat()
                        val isCenter = offset.x in (screenWidth * 0.35f)..(screenWidth * 0.65f)
                        if (currentIsSettled && currentIsPlaying && currentIsMpvInitialized && isCenter && !zoomState.isZoomed) {
                            isSeeking = true
                            seekProgress = currentProgressProvider()
                        }
                    },
                    onDragEnd = {
                        if (isSeeking) {
                            if (currentIsMpvInitialized) {
                                val duration = currentDurationProvider().takeIf { it > 0.0 }
                                    ?: runCatching { MPVLib.getPropertyDouble("duration") }.getOrNull()
                                    ?: 0.0
                                if (duration > 0.0) {
                                    val newPos = seekProgress * duration
                                    runCatching { MPVLib.setPropertyDouble("time-pos", newPos) }
                                    currentOnSeekCommit(seekProgress)
                                }
                            }
                            isSeeking = false
                        }
                    },
                    onDragCancel = { isSeeking = false },
                    onDrag = { change, dragAmount ->
                        if (isSeeking) {
                            val screenWidth = size.width.toFloat()
                            val delta = dragAmount.x / screenWidth
                            seekProgress = (seekProgress + delta).coerceIn(0f, 1f)
                            change.consume()
                        }
                    }
                )
            }
    ) {
        val showThumbnail = !isPlaying || !isPlayerReady

        Crossfade(
            targetState = showThumbnail,
            animationSpec = tween(100),
            label = "thumbnail_fade"
        ) { targetShowThumbnail ->
            if (targetShowThumbnail) {
                thumbnail?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().background(Color.Black),
                        contentScale = ContentScale.Fit
                    )
                } ?: Box(modifier = Modifier.fillMaxSize().background(Color.Black))
            } else {
                Box(modifier = Modifier.fillMaxSize())
            }
        }

        if (!isCurrent) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
        }

        val localLoveButtonCenter = if (loveButtonCenter != Offset.Zero) {
            loveButtonCenter - containerRootOffset
        } else {
            Offset.Zero
        }
        ConfettiBurst(trigger = confettiTrigger.value, center = localLoveButtonCenter)

        if (heartAlpha.value > 0f) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = Color.Red,
                modifier = Modifier
                    .size(100.dp)
                    .graphicsLayer {
                        translationX = heartTapOffset.x - size.width / 2f
                        translationY = heartTapOffset.y - size.height / 2f
                        scaleX = heartScale.value
                        scaleY = heartScale.value
                        alpha = heartAlpha.value
                    }
            )
        }

        if (playPauseTrigger > 0L) {
            val scale = remember { Animatable(0.6f) }
            val alpha = remember { Animatable(0f) }
            LaunchedEffect(playPauseTrigger) {
                alpha.snapTo(0f)
                scale.snapTo(0.6f)
                launch { scale.animateTo(1.2f, spring(dampingRatio = 0.5f)) }
                launch { alpha.animateTo(0.8f, tween(150)) }
                delay(300)
                launch { scale.animateTo(1.5f, tween(300)) }
                launch { alpha.animateTo(0f, tween(300)) }
            }
            if (alpha.value > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .scale(scale.value)
                        .alpha(alpha.value)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }

        val isUiVisible = !isFreeModeEnabled || isPaused

        if (isUiVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                        )
                    )
                    .padding(start = 16.dp, end = 96.dp, bottom = 36.dp)
            ) {
                Text(
                    text = video.displayName,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = textWithStroke
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val res = video.resolution
                    if (res.isNotEmpty() && res != "0x0") {
                        MetadataChip(text = res)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    if (video.sizeFormatted.isNotEmpty()) {
                        MetadataChip(text = video.sizeFormatted)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                // Direct draggable scrub bar with generous 28.dp touch area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .pointerInput(video.path) {
                            awaitPointerEventScope {
                                while (true) {
                                    val down = awaitFirstDown(requireUnconsumed = true)
                                    if (!currentIsCurrent || !currentIsPlaying || !currentIsMpvInitialized) continue
                                    down.consume()
                                    val width = size.width.toFloat().coerceAtLeast(1f)
                                    isSeeking = true
                                    seekProgress = (down.position.x / width).coerceIn(0f, 1f)

                                    val pointerId = down.id
                                    try {
                                        do {
                                            val event = awaitPointerEvent()
                                            val pointer = event.changes.firstOrNull { it.id == pointerId }
                                            if (pointer != null) {
                                                pointer.consume()
                                                if (pointer.pressed) {
                                                    seekProgress = (pointer.position.x / width).coerceIn(0f, 1f)
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })

                                        if (currentIsMpvInitialized) {
                                            val duration = currentDurationProvider().takeIf { it > 0.0 }
                                                ?: runCatching { MPVLib.getPropertyDouble("duration") }.getOrNull()
                                                ?: 0.0
                                            if (duration > 0.0) {
                                                runCatching { MPVLib.setPropertyDouble("time-pos", seekProgress * duration) }
                                                currentOnSeekCommit(seekProgress)
                                            }
                                        }
                                    } finally {
                                        isSeeking = false
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    LinearProgressIndicator(
                        progress = {
                            if (isSeeking) seekProgress
                            else if (isPlaying) playbackProgressProvider()
                            else 0f
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(progressBarHeight)
                            .clip(RoundedCornerShape(50)),
                        color = if (isSeeking) accentColor else accentColor.copy(alpha = 0.85f),
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                }
            }

            ActionColumn(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 48.dp, end = 16.dp),
                isLoved = isLoved,
                isFavorite = isFavorite,
                isBlocked = isBlocked,
                isFreeModeEnabled = isFreeModeEnabled,
                accentColor = accentColor,
                onLove = onLove,
                onFavorite = onFavorite,
                onBlock = onBlock,
                onFreeModeToggle = onFreeModeToggle,
                onBack = onBack,
                onMore = { showMore = true },
                onLoveButtonPositioned = { loveButtonCenter = it }
            )
        }

        if (isSeeking) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                val durationSec = durationSecProvider()
                val currentSeekMs = (seekProgress * durationSec * 1000.0).toLong()
                val totalMs = (durationSec * 1000.0).toLong()
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = xyz.mpv.rex.utils.media.MediaFormatter.formatDuration(currentSeekMs),
                        color = Color.White,
                        fontSize = 44.sp,
                        style = textWithStroke
                    )
                    if (totalMs > 0L) {
                        Text(
                            text = "/ ${xyz.mpv.rex.utils.media.MediaFormatter.formatDuration(totalMs)}",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 18.sp,
                            style = textWithStroke
                        )
                    }
                }
            }
        }

        if (showInfo) {
            AlertDialog(
                onDismissRequest = { showInfo = false },
                title = { Text(text = stringResource(R.string.shorts_video_info_title)) },
                text = {
                    Column {
                        Text(text = stringResource(R.string.name) + ": ${video.displayName}", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = stringResource(R.string.shorts_video_info_resolution, video.width, video.height))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = stringResource(R.string.path) + ": ${video.path}", fontSize = 12.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showInfo = false }) {
                        Text(stringResource(R.string.close))
                    }
                }
            )
        }

        if (showCollectionsDialog) {
            CollectionsDialog(
                videoPath = video.path,
                collections = collections,
                onUpdateCollections = onUpdateCollections,
                onDismiss = { showCollectionsDialog = false }
            )
        }

        if (showMore) {
            val isAutoSwipeEnabled by viewModel.autoSwipe.collectAsState()
            val context = LocalContext.current
            MoreActionsSheet(
                onDismiss = { showMore = false },
                isMpvInitialized = isMpvInitialized,
                isAutoSwipeEnabled = isAutoSwipeEnabled,
                onToggleAutoSwipe = { viewModel.toggleAutoSwipe() },
                isUnwatchedOnly = unwatchedOnly,
                watchedCount = watchedCount,
                onToggleUnwatchedOnly = onToggleUnwatchedOnly,
                onResetWatchedHistory = onResetWatchedHistory,
                isSpeedLocked = isSpeedLockedState,
                onToggleSpeedLock = { locked ->
                    isSpeedLockedState = locked
                    if (isMpvInitialized) {
                        runCatching {
                            if (locked) {
                                MPVLib.setPropertyFloat("speed", holdForMultipleSpeed)
                            } else {
                                MPVLib.setPropertyFloat("speed", currentSpeedState.toFloat())
                            }
                        }
                    }
                },
                onSearch = {
                    showMore = false
                    onOpenSearch()
                },
                onCollections = {
                    showMore = false
                    showCollectionsDialog = true
                },
                onShare = {
                    showMore = false
                    MediaUtils.shareVideos(context, listOf(video))
                },
                onShowBlocked = {
                    showMore = false
                    backstack.add(BlockedShortsScreen)
                },
                onShowInfo = {
                    showMore = false
                    showInfo = true
                },
                onDeleteShort = {
                    showMore = false
                    showDeleteConfirmation = true
                }
            )
        }

        if (showDeleteConfirmation) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmation = false },
                title = { Text(text = stringResource(R.string.delete_short)) },
                text = {
                    Column {
                        Text(text = stringResource(R.string.delete_short_confirm_message), modifier = Modifier.padding(bottom = 8.dp))
                        Text(text = stringResource(R.string.path) + ":", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(text = video.path, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteConfirmation = false
                            onDeleteShort()
                        }
                    ) {
                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmation = false }) {
                        Text(stringResource(R.string.generic_cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun ConfettiBurst(trigger: Long, center: Offset) {
    val animProgress = remember(trigger) { Animatable(0f) }
    val particles = remember(trigger) {
        if (trigger == 0L || center == Offset.Zero) {
            emptyList()
        } else {
            val colors = listOf(Color.Red, Color.Yellow, Color.White, Color.Magenta)
            List(15) {
                val angle = Random.nextFloat() * 360f
                val distance = 50f + Random.nextFloat() * 150f
                val target = Offset(
                    x = center.x + Math.cos(Math.toRadians(angle.toDouble())).toFloat() * distance,
                    y = center.y + Math.sin(Math.toRadians(angle.toDouble())).toFloat() * distance
                )
                val color = colors.random()
                target to color
            }
        }
    }

    LaunchedEffect(trigger) {
        if (trigger != 0L && center != Offset.Zero) {
            animProgress.snapTo(0f)
            animProgress.animateTo(1f, tween(600))
        }
    }

    if (trigger != 0L && center != Offset.Zero && animProgress.value < 1f) {
        particles.forEach { (targetOffset, color) ->
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = center.x + (targetOffset.x - center.x) * animProgress.value - size.width / 2f
                        translationY = center.y + (targetOffset.y - center.y) * animProgress.value - size.height / 2f
                        alpha = 1f - animProgress.value
                        scaleX = 1f - animProgress.value * 0.5f
                        scaleY = 1f - animProgress.value * 0.5f
                    }
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun MoreActionsSheet(
    onDismiss: () -> Unit,
    isMpvInitialized: Boolean,
    isAutoSwipeEnabled: Boolean,
    onToggleAutoSwipe: () -> Unit,
    isUnwatchedOnly: Boolean,
    watchedCount: Int,
    onToggleUnwatchedOnly: () -> Unit,
    onResetWatchedHistory: () -> Unit,
    isSpeedLocked: Boolean,
    onToggleSpeedLock: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onCollections: () -> Unit,
    onShare: () -> Unit,
    onShowBlocked: () -> Unit,
    onShowInfo: () -> Unit,
    onDeleteShort: () -> Unit
) {
    val playerPreferences = koinInject<PlayerPreferences>()
    val holdForMultipleSpeed by playerPreferences.holdForMultipleSpeed.collectAsState()
    val view = LocalView.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        shape = MaterialTheme.shapes.extraLarge
                    )
            )
        }
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            ListItem(
                headlineContent = { Text("Search shorts") },
                leadingContent = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.clickable { onSearch() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            ListItem(
                headlineContent = { Text("Collections") },
                supportingContent = { Text("Add to or manage custom collections") },
                leadingContent = { Icon(Icons.Default.Folder, contentDescription = null) },
                modifier = Modifier.clickable { onCollections() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            ListItem(
                headlineContent = { Text("Unwatched only") },
                supportingContent = {
                    Text(
                        if (watchedCount > 0) "$watchedCount watched • Hold to reset history"
                        else "Hide shorts you've already watched"
                    )
                },
                leadingContent = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
                trailingContent = {
                    Switch(
                        checked = isUnwatchedOnly,
                        onCheckedChange = { onToggleUnwatchedOnly() },
                        modifier = Modifier.scale(0.8f)
                    )
                },
                modifier = Modifier.combinedClickable(
                    onClick = { onToggleUnwatchedOnly() },
                    onLongClick = {
                        if (watchedCount > 0) {
                            onResetWatchedHistory()
                        }
                    }
                ),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.auto_swipe_to_next_short)) },
                supportingContent = { Text(stringResource(R.string.auto_swipe_to_next_short_desc)) },
                leadingContent = { Icon(Icons.Default.Speed, contentDescription = null) },
                trailingContent = {
                    Switch(
                        checked = isAutoSwipeEnabled,
                        onCheckedChange = { onToggleAutoSwipe() },
                        modifier = Modifier.scale(0.8f),
                        thumbContent = {
                            Crossfade(
                                targetState = isAutoSwipeEnabled,
                                animationSpec = tween(durationMillis = 200),
                                label = "SwitchIconAnimation"
                            ) { isChecked ->
                                if (isChecked) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    )
                },
                modifier = Modifier.clickable { onToggleAutoSwipe() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.long_press_speed)) },
                supportingContent = {
                    Text(
                        text = stringResource(R.string.long_press_speed_desc),
                        color = if (isSpeedLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingContent = { Icon(Icons.Default.Speed, contentDescription = null) },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isSpeedLocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isSpeedLocked) "${holdForMultipleSpeed}x 🔒" else "${holdForMultipleSpeed}x",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                },
                modifier = Modifier.combinedClickable(
                    onClick = {
                        val nextSpeed = when (holdForMultipleSpeed) {
                            1.5f -> 2.0f
                            2.0f -> 2.5f
                            2.5f -> 3.0f
                            3.0f -> 4.0f
                            else -> 1.5f
                        }
                        playerPreferences.holdForMultipleSpeed.set(nextSpeed)
                        if (isSpeedLocked && isMpvInitialized) {
                            runCatching { MPVLib.setPropertyFloat("speed", nextSpeed) }
                        }
                    },
                    onLongClick = {
                        onToggleSpeedLock(!isSpeedLocked)
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                    }
                ),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.generic_share)) },
                leadingContent = { Icon(Icons.Default.Share, contentDescription = null) },
                modifier = Modifier.clickable { onShare() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.video_information)) },
                leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
                modifier = Modifier.clickable { onShowInfo() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.blocked_videos_manager)) },
                leadingContent = { Icon(Icons.Default.Block, contentDescription = null) },
                modifier = Modifier.clickable { onShowBlocked() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.delete_short), color = MaterialTheme.colorScheme.error) },
                supportingContent = { Text(stringResource(R.string.delete_short_desc), color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)) },
                leadingContent = {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                modifier = Modifier.clickable { onDeleteShort() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
    }
}

@Composable
private fun ActionColumn(
    modifier: Modifier = Modifier,
    isLoved: Boolean,
    isFavorite: Boolean,
    isBlocked: Boolean,
    isFreeModeEnabled: Boolean,
    accentColor: Color,
    onLove: () -> Unit,
    onFavorite: () -> Unit,
    onBlock: () -> Unit,
    onFreeModeToggle: () -> Unit,
    onBack: () -> Unit,
    onMore: () -> Unit,
    onLoveButtonPositioned: (Offset) -> Unit
) {
    val browserPreferences = koinInject<BrowserPreferences>()
    val showBackButton by browserPreferences.showShortsBackButton.collectAsState()

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.alpha(0.8f)) {
            ActionButton(
                icon = if (isLoved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                label = if (isLoved) stringResource(R.string.shorts_action_loved) else stringResource(R.string.shorts_action_love),
                iconColor = if (isLoved) Color.Red else Color.White,
                onClick = onLove,
                modifier = Modifier.onGloballyPositioned { coords ->
                    val position = coords.positionInRoot()
                    onLoveButtonPositioned(
                        Offset(
                            position.x + coords.size.width / 2,
                            position.y + coords.size.height / 2
                        )
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        ActionButton(
            icon = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
            label = if (isFavorite) "Favorited" else "Favorite",
            iconColor = if (isFavorite) Color(0xFFFFD700) else Color.White,
            onClick = onFavorite
        )

        Spacer(modifier = Modifier.height(12.dp))

        ActionButton(
            icon = Icons.Filled.Block,
            label = if (isBlocked) stringResource(R.string.shorts_action_blocked) else stringResource(R.string.shorts_action_block),
            iconColor = if (isBlocked) Color.Red else Color.White,
            onClick = onBlock
        )

        Spacer(modifier = Modifier.height(12.dp))

        ActionButton(
            icon = if (isFreeModeEnabled) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
            label = stringResource(R.string.shorts_action_free),
            iconColor = if (isFreeModeEnabled) accentColor else Color.White,
            onClick = onFreeModeToggle
        )

        if (showBackButton) {
            Spacer(modifier = Modifier.height(12.dp))

            ActionButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = stringResource(R.string.shorts_action_back),
                onClick = onBack
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        ActionButton(icon = Icons.Filled.MoreVert, label = stringResource(R.string.shorts_action_more), onClick = onMore)
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    iconColor: Color = Color.White,
    onClick: () -> Unit
) {
    val browserPreferences = koinInject<BrowserPreferences>()
    val enableGlass by browserPreferences.enableGlassShortsControls.collectAsState()

    val interactionSource = remember { MutableInteractionSource() }
    val scale by RexPress.pressScale(interactionSource, RexPress.SCALE_SMALL_TARGET)

    val buttonModifier = if (enableGlass) {
        Modifier.glassSurface(
            shape = RoundedCornerShape(50),
            backgroundColor = Color.White.copy(alpha = 0.05f),
            borderColor = Color.White.copy(alpha = 0.15f),
            borderWidth = 1.dp,
            outerShadowColor = Color.Black.copy(alpha = 0.00f),
            outerShadowBlur = 0.dp,
            outerShadowOffsetX = 0.dp,
            outerShadowOffsetY = 0.dp,
            innerHighlightColor = Color.White.copy(alpha = 0.35f),
            innerHighlightBlur = 5.dp,
            innerHighlightOffsetX = (-2).dp,
            innerHighlightOffsetY = (-2).dp,
            innerShadowColor = Color.Black.copy(alpha = 0.35f),
            innerShadowBlur = 5.dp,
            innerShadowOffsetX = 2.dp,
            innerShadowOffsetY = 2.dp
        )
    } else {
        Modifier.background(Color.White.copy(alpha = 0.15f), shape = RoundedCornerShape(50))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.scale(scale)
    ) {
        IconButton(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier
                .size(48.dp)
                .then(buttonModifier)
                .clip(RoundedCornerShape(50))
                .padding(4.dp)
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp).graphicsLayer { translationX = 1f; translationY = 1f }
                )
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            style = textWithStroke
        )
    }
}

@Composable
private fun MetadataChip(text: String) {
    val browserPreferences = koinInject<BrowserPreferences>()
    val enableGlass by browserPreferences.enableGlassShortsControls.collectAsState()

    val chipModifier = if (enableGlass) {
        Modifier.glassSurface(
            shape = RoundedCornerShape(6.dp),
            backgroundColor = Color.White.copy(alpha = 0.05f),
            borderColor = Color.White.copy(alpha = 0.15f),
            borderWidth = 1.dp,
            outerShadowColor = Color.Black.copy(alpha = 0.00f),
            outerShadowBlur = 0.dp,
            outerShadowOffsetX = 0.dp,
            outerShadowOffsetY = 0.dp,
            innerHighlightColor = Color.White.copy(alpha = 0.35f),
            innerHighlightBlur = 5.dp,
            innerHighlightOffsetX = (-2).dp,
            innerHighlightOffsetY = (-2).dp,
            innerShadowColor = Color.Black.copy(alpha = 0.35f),
            innerShadowBlur = 5.dp,
            innerShadowOffsetX = 2.dp,
            innerShadowOffsetY = 2.dp
        )
    } else {
        Modifier.background(Color.White.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp))
    }

    Box(
        modifier = Modifier
            .then(chipModifier)
            .clip(RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
