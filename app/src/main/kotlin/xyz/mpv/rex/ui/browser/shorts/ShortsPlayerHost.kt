package xyz.mpv.rex.ui.browser.shorts

import android.util.Xml
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import `is`.xyz.mpv.MPVLib
import `is`.xyz.mpv.MPVNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import xyz.mpv.rex.R
import xyz.mpv.rex.ui.player.MPVLifecycleLock
import xyz.mpv.rex.ui.player.MPVView
import xyz.mpv.rex.ui.player.MpvConfigSync

@Composable
fun ShortsPlayerHost(
    modifier: Modifier = Modifier,
    onReady: (MPVView) -> Unit,
    onPlayerReadyChange: (Boolean) -> Unit,
    onProgressUpdate: (timePos: Double, duration: Double) -> Unit = { _, _ -> },
    onPauseUpdate: (Boolean) -> Unit = {},
    onPlaybackEnd: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val currentOnReady by rememberUpdatedState(onReady)
    val currentOnPlayerReadyChange by rememberUpdatedState(onPlayerReadyChange)
    val currentOnProgressUpdate by rememberUpdatedState(onProgressUpdate)
    val currentOnPauseUpdate by rememberUpdatedState(onPauseUpdate)
    val currentOnPlaybackEnd by rememberUpdatedState(onPlaybackEnd)

    var isMpvReady by remember { mutableStateOf(false) }

    val mpvView = remember {
        val parser = context.resources.getLayout(R.layout.shorts_dummy_layout)
        try {
            var type: Int
            while (parser.next().also { type = it } != XmlPullParser.START_TAG &&
                type != XmlPullParser.END_DOCUMENT
            ) {
                // Advance to root tag
            }
            val attrs = Xml.asAttributeSet(parser)

            MPVView(context, attrs).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        } finally {
            parser.close()
        }
    }

    DisposableEffect(Unit) {
        var fileLoadedJob: Job? = null
        var isInitialized = false
        var isDisposed = false

        val observer = object : MPVLib.EventObserver {
            private var lastTimePos = 0.0
            private var lastDuration = 0.0

            override fun event(eventId: Int, data: MPVNode) {
                coroutineScope.launch(Dispatchers.Main.immediate) {
                    if (isDisposed) return@launch
                    when (eventId) {
                        MPVLib.MpvEvent.MPV_EVENT_START_FILE -> {
                            fileLoadedJob?.cancel()
                            fileLoadedJob = null
                            currentOnPlayerReadyChange(false)
                            lastTimePos = 0.0
                            lastDuration = 0.0
                            currentOnProgressUpdate(0.0, 0.0)
                        }
                        MPVLib.MpvEvent.MPV_EVENT_FILE_LOADED -> {
                            fileLoadedJob?.cancel()
                            fileLoadedJob = coroutineScope.launch {
                                delay(150)
                                if (!isDisposed) {
                                    currentOnPlayerReadyChange(true)
                                }
                            }
                        }
                    }
                }
            }

            override fun eventProperty(property: String) {}

            override fun eventProperty(property: String, value: Long) {}

            override fun eventProperty(property: String, value: Boolean) {
                coroutineScope.launch(Dispatchers.Main.immediate) {
                    if (isDisposed) return@launch
                    when (property) {
                        "pause" -> currentOnPauseUpdate(value)
                        "eof-reached" -> if (value) currentOnPlaybackEnd()
                    }
                }
            }

            override fun eventProperty(property: String, value: String) {}

            override fun eventProperty(property: String, value: Double) {
                when (property) {
                    "time-pos" -> {
                        coroutineScope.launch(Dispatchers.Main.immediate) {
                            if (isDisposed) return@launch
                            lastTimePos = value
                            currentOnProgressUpdate(lastTimePos, lastDuration)
                        }
                    }
                    "duration" -> {
                        coroutineScope.launch(Dispatchers.Main.immediate) {
                            if (isDisposed) return@launch
                            lastDuration = value
                            currentOnProgressUpdate(lastTimePos, lastDuration)
                        }
                    }
                }
            }

            override fun eventProperty(property: String, value: MPVNode) {}
        }

        val initJob = coroutineScope.launch {
            withContext(Dispatchers.IO) {
                if (MPVLifecycleLock.isTearingDown.value) {
                    MPVLifecycleLock.awaitTeardown()
                }
                MpvConfigSync.prepare(context)
            }

            if (!isActive || isDisposed) return@launch

            mpvView.initialize(context.filesDir.path, context.cacheDir.path)
            isInitialized = true

            runCatching {
                MPVLib.setPropertyString("loop-file", "inf")
                MPVLib.setPropertyString("hwdec", "mediacodec-copy")
                MPVLib.setPropertyString("framedrop", "no")
                MPVLib.setPropertyString("vd-lavc-framedrop", "none")
                MPVLib.setPropertyString("audio-stream-silence", "yes")
                MPVLib.setPropertyString("prefetch-playlist", "yes")
                MPVLib.setPropertyString("demuxer-max-bytes", "67108864")
                MPVLib.setPropertyString("demuxer-readahead-secs", "20")
                MPVLib.setPropertyString("cache-pause", "no")
                MPVLib.setPropertyString("cache-pause-initial", "no")
                MPVLib.setPropertyString("hr-seek", "yes")
            }

            MPVLib.observeProperty("time-pos", MPVLib.MpvFormat.MPV_FORMAT_DOUBLE)
            MPVLib.observeProperty("duration", MPVLib.MpvFormat.MPV_FORMAT_DOUBLE)
            MPVLib.observeProperty("pause", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
            MPVLib.observeProperty("eof-reached", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
            MPVLib.addObserver(observer)
            isMpvReady = true
            currentOnReady(mpvView)
        }

        onDispose {
            isDisposed = true
            isMpvReady = false
            initJob.cancel()
            fileLoadedJob?.cancel()
            fileLoadedJob = null
            if (isInitialized) {
                MPVLib.removeObserver(observer)
                MPVLifecycleLock.onTeardownStart()
                try {
                    mpvView.destroy()
                } finally {
                    MPVLifecycleLock.onTeardownComplete()
                }
            }
        }
    }

    if (isMpvReady) {
        AndroidView(
            factory = {
                FrameLayout(context).apply {
                    (mpvView.parent as? ViewGroup)?.removeView(mpvView)
                    addView(mpvView)
                }
            },
            modifier = modifier
        )
    }
}
