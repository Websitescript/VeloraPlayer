package com.velora.player

import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.util.VLCVideoLayout

class PlayerActivity : ComponentActivity() {
    val launchIntent = mutableStateOf<Intent?>(null)
    val inPip = mutableStateOf(false)
    val audioMode = mutableStateOf(false)
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        launchIntent.value = intent
        audioMode.value = Controller.audioOnly
        setContent { VeloraTheme(2, prefs.accent) { PlayerScreen(this@PlayerActivity, prefs) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchIntent.value = intent
    }

    override fun onResume() { super.onResume(); hideBars() }
    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) hideBars() }

    private fun hideBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onUserLeaveHint() {
        if (Vlc.mp?.isPlaying == true && !audioMode.value) enterPip()
    }

    fun enterPip() {
        if (Build.VERSION.SDK_INT < 26) return
        try {
            val b = PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(16, 9))
            if (Build.VERSION.SDK_INT >= 31) b.setSeamlessResizeEnabled(false) // avoids the black/lost video surface
            enterPictureInPictureMode(b.build())
        } catch (_: Exception) {
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPip.value = isInPictureInPictureMode
    }

    override fun onStop() {
        super.onStop()
        Controller.saveProgress(prefs)
        if (!audioMode.value) Vlc.mp?.pause()
    }

    @Suppress("DEPRECATION")
    override fun finish() {
        super.finish()
        overridePendingTransition(R.anim.main_return, R.anim.player_exit)
    }

    override fun onDestroy() {
        if (isFinishing && !audioMode.value) {
            Controller.stop(prefs)
            PlaybackService.stop(this)
        }
        super.onDestroy()
    }
}

private val GlassDark = Color(0xB3000000)
private val Edge = Color(0x24FFFFFF)

private fun speedLabel(s: Float): String = "%.2f".format(Locale.US, s).trimEnd('0').trimEnd('.') + "x"

private data class Track(val id: Int, val name: String)

/**
 * Audio / subtitle track lists. Read through reflection so it works with the different LibVLC 3.x
 * builds (track API differs slightly between them); returns an empty list if nothing is available.
 */
private fun trackList(spu: Boolean): List<Track> {
    val mp = Vlc.mp ?: return emptyList()
    try {
        val m = mp.javaClass.getMethod(if (spu) "getSpuTracks" else "getAudioTracks")
        val arr = m.invoke(mp) as? Array<*>
        if (arr != null) {
            return arr.mapNotNull { t ->
                if (t == null) null else Track(t.javaClass.getField("id").getInt(t), (t.javaClass.getField("name").get(t) as? String).orEmpty())
            }
        }
    } catch (_: Exception) {
    }
    try {
        val media = mp.getMedia() ?: return emptyList()
        val out = ArrayList<Track>()
        try {
            val n = media.javaClass.getMethod("getTrackCount").invoke(media) as Int
            for (i in 0 until n) {
                val t = media.javaClass.getMethod("getTrack", Int::class.javaPrimitiveType).invoke(media, i) ?: continue
                val kind = t.javaClass.simpleName
                if ((spu && kind == "SubtitleTrack") || (!spu && kind == "AudioTrack")) {
                    val id = t.javaClass.getField("id").getInt(t)
                    val lang = (t.javaClass.getField("language").get(t) as? String).orEmpty()
                    val desc = (t.javaClass.getField("description").get(t) as? String).orEmpty()
                    out += Track(id, listOf(lang, desc).filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { "Track $id" })
                }
            }
        } finally {
            media.release()
        }
        if (spu && out.isNotEmpty()) out.add(0, Track(-1, "Off"))
        return out
    } catch (_: Exception) {
    }
    return emptyList()
}

private fun findSurface(v: View): SurfaceView? {
    if (v is SurfaceView) return v
    if (v is ViewGroup) for (i in 0 until v.childCount) findSurface(v.getChildAt(i))?.let { return it }
    return null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerScreen(act: PlayerActivity, prefs: Prefs) {
    val ctx: Context = act
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val intent by act.launchIntent
    val inPip by act.inPip
    val audioMode by act.audioMode
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT

    var isPlaying by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(false) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableFloatStateOf(1f) }
    var title by remember { mutableStateOf(Controller.current()?.title ?: "") }
    var count by remember { mutableIntStateOf(Controller.queue.size) }
    var cur by remember { mutableIntStateOf(Controller.index) }
    var fit by remember { mutableIntStateOf(0) }
    var repeat by remember { mutableIntStateOf(prefs.repeat) }
    var showControls by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var userAudio by remember { mutableStateOf(Controller.audioOnly) }
    var portraitLock by remember { mutableStateOf<Boolean?>(null) }
    var dialog by remember { mutableStateOf("") }
    var lastDialog by remember { mutableStateOf("speed") }
    var interaction by remember { mutableIntStateOf(0) }
    var sleepMin by remember { mutableIntStateOf(0) }
    var seekSec by remember { mutableIntStateOf(prefs.seekSec) }
    var holdSpeed by remember { mutableFloatStateOf(prefs.holdSpeed) }
    var quick by remember { mutableFloatStateOf(prefs.quickSpeed) } // 0 = quick button removed
    var fb by remember { mutableStateOf<Triple<Boolean, Int, Int>?>(null) }
    var lastFb by remember { mutableStateOf<Triple<Boolean, Int, Int>?>(null) }
    var swipeTarget by remember { mutableStateOf<Long?>(null) }
    var gauge by remember { mutableStateOf<Triple<Boolean, Float, Int>?>(null) } // brightness?, fill 0..1, percent
    var lastGauge by remember { mutableStateOf(Triple(true, 0f, 0)) }
    var boost by remember { mutableStateOf(false) }
    var prevSpeed by remember { mutableFloatStateOf(1f) }
    var flash by remember { mutableIntStateOf(0) }
    var clock by remember { mutableStateOf("") }
    var battery by remember { mutableIntStateOf(-1) }
    var charging by remember { mutableStateOf(false) }

    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val sysPct0 = remember { am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100f / maxVol }
    var volPct by remember {
        val v = Vlc.mp?.volume ?: 100
        mutableFloatStateOf(if (v > 100) v.toFloat() else sysPct0)
    } // 0..200
    var brightness by remember {
        val b = act.window.attributes.screenBrightness
        mutableFloatStateOf(if (b < 0f) 0.5f else b)
    }

    fun applyVolume(p: Float) {
        val sys = (p.coerceAtMost(100f) / 100f * maxVol).roundToInt()
        am.setStreamVolume(AudioManager.STREAM_MUSIC, sys, 0)
        Vlc.mp?.setVolume(if (p > 100f) p.roundToInt() else 100)
    }

    fun setSpeed(v: Float) {
        val r = (v.coerceIn(0.25f, 4f) * 20f).roundToInt() / 20f
        Vlc.mp?.setRate(r)
        speed = r
    }
    fun stepSpeed(d: Float) = setSpeed((Vlc.mp?.rate ?: 1f) + d)
    fun setQuick(v: Float) {
        quick = if (v <= 0f) 0f else (v.coerceIn(0.25f, 4f) * 20f).roundToInt() / 20f
        prefs.quickSpeed = quick
    }

    // ---- item changes ----
    DisposableEffect(Unit) {
        Controller.onItemChanged = {
            title = Controller.current()?.title ?: ""
            count = Controller.queue.size
            cur = Controller.index
        }
        onDispose { Controller.onItemChanged = null }
    }

    // ---- clock + battery ----
    LaunchedEffect(Unit) {
        val f = SimpleDateFormat("h:mm a", Locale.getDefault())
        while (true) { clock = f.format(Date()).lowercase(); delay(10_000) }
    }
    DisposableEffect(Unit) {
        fun read(i: Intent?) {
            if (i == null) return
            val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (l >= 0 && sc > 0) battery = l * 100 / sc
            val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        }
        val rec = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, i: Intent?) { read(i) }
        }
        read(ctx.registerReceiver(rec, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
        onDispose { ctx.unregisterReceiver(rec) }
    }
    val sysInfo = listOfNotNull(if (battery >= 0) (if (charging) "⚡" else "") + "$battery%" else null, clock.ifEmpty { null }).joinToString("  ")

    // ---- start playback from whatever opened us ----
    LaunchedEffect(intent) {
        val it0 = intent
        val streams: List<Uri> = when {
            it0?.data != null -> listOf(it0!!.data!!)
            it0?.action == Intent.ACTION_SEND_MULTIPLE -> it0!!.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            it0?.action == Intent.ACTION_SEND -> listOfNotNull(it0!!.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
            else -> emptyList()
        }
        val list: List<Video>
        var start = 0
        if (streams.isNotEmpty()) {
            list = streams.map { u ->
                val type = ctx.contentResolver.getType(u) ?: ""
                Video(0, u, displayName(ctx, u), 0, 0, 0, isUrl = u.scheme == "http" || u.scheme == "https", isAudio = type.startsWith("audio") || isAudioExt(u.toString()))
            }
        } else if (Queue.items.isNotEmpty()) {
            list = Queue.items
            start = Queue.index.coerceIn(0, Queue.items.lastIndex)
        } else {
            act.audioMode.value = Controller.audioOnly
            return@LaunchedEffect
        }
        Queue.items = emptyList()
        val first = list[start]
        Controller.setQueue(list, start)
        userAudio = false
        Controller.audioOnly = first.isAudio
        act.audioMode.value = first.isAudio
        if (first.isAudio) PlaybackService.start(ctx)
        Controller.load(ctx, start, prefs)
        title = first.title; count = list.size; cur = start
    }

    // ---- poll the engine ----
    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            val mp = Vlc.mp
            if (mp != null) {
                isPlaying = mp.isPlaying
                val st = mp.playerState
                buffering = st == IMedia.State.Opening
                val len = mp.length
                // the seek bar only needs fresh numbers while the controls are on screen -
                // updating them while hidden recomposed the whole player for nothing
                if (showControls || audioMode || dialog.isNotEmpty() || pos == 0L) {
                    pos = mp.time.coerceAtLeast(0L)
                    dur = if (len > 0) len else (Controller.current()?.durationMs ?: 0L)
                }
                speed = mp.rate
                Controller.applyResume()
                if (++tick % 12 == 0 && isPlaying) Controller.saveProgress(prefs)
            }
            delay(if (showControls || audioMode) 250L else 600L)
        }
    }

    // ---- orientation ----
    LaunchedEffect(audioMode, portraitLock) {
        val wantPortrait = portraitLock ?: audioMode
        act.requestedOrientation = if (wantPortrait) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    // ---- timers ----
    LaunchedEffect(showControls, isPlaying, interaction, dialog) {
        if (showControls && isPlaying && dialog.isEmpty()) { delay(3500); showControls = false }
    }
    LaunchedEffect(fb) { val c = fb; if (c != null) { lastFb = c; delay(800); fb = null } }
    LaunchedEffect(gauge) { val g = gauge; if (g != null) { lastGauge = g; delay(900); gauge = null } }
    LaunchedEffect(dialog) { if (dialog.isNotEmpty()) lastDialog = dialog }
    LaunchedEffect(sleepMin) { if (sleepMin > 0) { delay(sleepMin * 60_000L); Vlc.mp?.pause(); sleepMin = 0 } }
    LaunchedEffect(flash) { if (flash > 0) { delay(650); flash = 0 } }

    // ---- helpers ----
    fun seekBy(ms: Long) {
        val mp = Vlc.mp ?: return
        val len = if (mp.length > 0) mp.length else dur
        var t = mp.time + ms
        t = if (len > 0) t.coerceIn(0L, len) else t.coerceAtLeast(0L)
        mp.setTime(t)
    }
    fun doubleTap(forward: Boolean) {
        seekBy(if (forward) seekSec * 1000L else -seekSec * 1000L)
        val prev = fb
        val acc = if (prev != null && prev.first == forward) prev.second + seekSec else seekSec
        fb = Triple(forward, acc, (prev?.third ?: 0) + 1)
    }
    fun togglePlay() { Controller.toggle(ctx, prefs); interaction++ }

    val layout = remember { VLCVideoLayout(ctx) }
    fun screenshot() {
        val sv = findSurface(layout)
        if (sv == null || sv.width == 0 || sv.height == 0 || Build.VERSION.SDK_INT < 26) {
            Toast.makeText(ctx, "Couldn't take screenshot", Toast.LENGTH_SHORT).show(); return
        }
        val bmp = Bitmap.createBitmap(sv.width, sv.height, Bitmap.Config.ARGB_8888)
        PixelCopy.request(sv, bmp, { r ->
            val ok = r == PixelCopy.SUCCESS && saveShot(ctx, bmp)
            Toast.makeText(ctx, if (ok) "Screenshot saved to Pictures/Velora" else "Couldn't take screenshot", Toast.LENGTH_SHORT).show()
        }, Handler(Looper.getMainLooper()))
    }
    val subPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            try {
                val f = File(ctx.cacheDir, "sub_" + System.currentTimeMillis() + "_" + displayName(ctx, u).take(30).replace(Regex("[^A-Za-z0-9._-]"), "_") + ".srt")
                ctx.contentResolver.openInputStream(u)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                Vlc.mp?.addSlave(IMedia.Slave.Type.Subtitle, Uri.fromFile(f), true)
                Toast.makeText(ctx, "Subtitle loaded", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(ctx, "Couldn't load subtitle", Toast.LENGTH_SHORT).show()
            }
        }
    }
    fun setAudioOnly(on: Boolean) {
        userAudio = on
        Controller.audioOnly = on
        act.audioMode.value = on
        if (on) PlaybackService.start(ctx) else PlaybackService.stop(ctx)
        Toast.makeText(ctx, if (on) "Playing as audio" else "Video on", Toast.LENGTH_SHORT).show()
    }

    BackHandler(enabled = locked) { showControls = true }
    BackHandler(enabled = dialog.isNotEmpty()) { dialog = "" }

    val showUi = (showControls || audioMode) && !locked
    val shownDialog = if (dialog.isNotEmpty()) dialog else lastDialog
    val subLine = buildString {
        if (count > 1) append("${cur + 1} of $count")
        if (sysInfo.isNotEmpty()) { if (isNotEmpty()) append("  ·  "); append(sysInfo) }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // ---------------- video / audio-only ----------------
        if (audioMode) {
            Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                VeloraMark(130.dp)
                Spacer(Modifier.height(28.dp))
                Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
        } else {
            DisposableEffect(layout) {
                val mp = Vlc.player(ctx)
                mp.attachViews(layout, null, true, false)
                val lis = View.OnLayoutChangeListener { _, l, t, r, b, _, _, _, _ ->
                    if (r - l > 0 && b - t > 0) mp.getVLCVout().setWindowSize(r - l, b - t)
                }
                layout.addOnLayoutChangeListener(lis)
                mp.setVideoScale(scaleTypes[fit])
                onDispose { layout.removeOnLayoutChangeListener(lis); try { mp.detachViews() } catch (_: Exception) { } }
            }
            AndroidView(factory = { layout }, modifier = Modifier.fillMaxSize())
            // Picture-in-picture resizes the window and the video surface is lost (sound only).
            // Re-attach the video output once the window has settled, entering and leaving PiP.
            val firstRun = remember { booleanArrayOf(true) }
            LaunchedEffect(inPip) {
                if (firstRun[0]) { firstRun[0] = false; return@LaunchedEffect }
                delay(300)
                val mp = Vlc.mp ?: return@LaunchedEffect
                try {
                    mp.detachViews()
                    mp.attachViews(layout, null, true, false)
                    if (layout.width > 0 && layout.height > 0) mp.getVLCVout().setWindowSize(layout.width, layout.height)
                    mp.setVideoScale(scaleTypes[fit])
                } catch (_: Exception) { }
            }
        }

        if (!inPip) {
            // ---------------- gestures ----------------
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(locked) {
                        detectTapGestures(
                            onPress = { tryAwaitRelease(); if (boost) { boost = false; Vlc.mp?.setRate(prevSpeed) } },
                            onLongPress = {
                                if (!locked && isPlaying) { prevSpeed = Vlc.mp?.rate ?: 1f; boost = true; Vlc.mp?.setRate(holdSpeed) }
                            },
                            onDoubleTap = { o ->
                                if (!locked) {
                                    val fx = o.x / size.width
                                    if (fx < 0.33f) doubleTap(false) else if (fx > 0.67f) doubleTap(true) else { togglePlay(); flash++ }
                                }
                            },
                            onTap = { showControls = !showControls; interaction++ },
                        )
                    }
                    .pointerInput(locked, audioMode) {
                        if (!locked && !audioMode) detectHorizontalDragGestures(
                            onDragStart = { swipeTarget = Vlc.mp?.time },
                            onDragEnd = { swipeTarget?.let { Vlc.mp?.setTime(it) }; swipeTarget = null },
                            onDragCancel = { swipeTarget = null },
                            onHorizontalDrag = { change, dx ->
                                change.consume()
                                if (dur > 0) swipeTarget = ((swipeTarget ?: pos) + dx / size.width * 75_000f).toLong().coerceIn(0L, dur)
                            },
                        )
                    }
                    .pointerInput(locked, audioMode) {
                        var left = true
                        if (!locked && !audioMode) detectVerticalDragGestures(
                            onDragStart = { o -> left = o.x < size.width / 2 },
                            onDragEnd = { gauge = null },
                            onDragCancel = { gauge = null },
                            onVerticalDrag = { change, dy ->
                                change.consume()
                                val frac = -dy / size.height
                                if (left) {
                                    // gentle: a full-height swipe changes brightness by 80%
                                    brightness = (brightness + frac * 0.8f).coerceIn(0.02f, 1f)
                                    val lp = act.window.attributes
                                    lp.screenBrightness = brightness
                                    act.window.attributes = lp
                                    gauge = Triple(true, brightness, (brightness * 100).roundToInt())
                                } else {
                                    // gentle: a full-height swipe changes volume by 110 points (200% = about two swipes)
                                    volPct = (volPct + frac * 110f).coerceIn(0f, 200f)
                                    applyVolume(volPct)
                                    gauge = Triple(false, volPct / 200f, volPct.roundToInt())
                                }
                            },
                        )
                    },
            )

            // ---------------- feedback overlays ----------------
            val curFb = fb ?: lastFb
            SeekRipple(fb?.first == false, false, curFb?.second ?: 0, curFb?.third ?: 0)
            SeekRipple(fb?.first == true, true, curFb?.second ?: 0, curFb?.third ?: 0)

            AnimatedVisibility(
                visible = flash > 0 && fb == null && swipeTarget == null,
                modifier = Modifier.align(Alignment.Center), enter = scaleIn(spring(0.5f), initialScale = 0.6f) + fadeIn(), exit = scaleOut() + fadeOut(tween(400)),
            ) {
                Box(Modifier.size(76.dp).clip(CircleShape).background(GlassDark), contentAlignment = Alignment.Center) {
                    Icon(if (isPlaying) Icons.Filled.PlayArrow else Icons.Filled.Pause, null, tint = Color.White, modifier = Modifier.size(40.dp))
                }
            }

            swipeTarget?.let { t ->
                val delta = (t - pos) / 1000
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(Modifier.clip(RoundedCornerShape(16.dp)).background(GlassDark).padding(horizontal = 22.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(fmt(t), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${if (delta >= 0) "+" else "-"}${abs(delta)}s", color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val g = gauge
            val gs = g ?: lastGauge
            AnimatedVisibility(visible = g != null && g.first, modifier = Modifier.align(Alignment.CenterStart).padding(start = 30.dp), enter = fadeIn() + slideInHorizontally { -it }, exit = fadeOut()) {
                GaugeBar(Icons.Filled.BrightnessMedium, gs.second, gs.third, accent)
            }
            AnimatedVisibility(visible = g != null && !g.first, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 30.dp), enter = fadeIn() + slideInHorizontally { it }, exit = fadeOut()) {
                GaugeBar(Icons.Filled.VolumeUp, gs.second, gs.third, accent)
            }

            AnimatedVisibility(
                visible = boost,
                modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(top = 70.dp),
                enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut() + scaleOut(targetScale = 0.8f),
            ) {
                Row(Modifier.clip(RoundedCornerShape(50)).background(GlassDark).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.KeyboardDoubleArrowRight, null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${speedLabel(holdSpeed)} speed", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            // clock + battery when the controls are hidden
            AnimatedVisibility(
                visible = !showUi && sysInfo.isNotEmpty(),
                modifier = Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(top = 8.dp, end = 16.dp),
                enter = fadeIn(), exit = fadeOut(),
            ) {
                Text(sysInfo, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0x59000000)).padding(horizontal = 10.dp, vertical = 4.dp))
            }

            // unlock
            AnimatedVisibility(
                visible = locked && showControls,
                modifier = Modifier.align(Alignment.CenterStart).windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 24.dp),
                enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut(),
            ) { DarkBtn(Icons.Filled.LockOpen, "Unlock", 56.dp) { locked = false; showControls = true; interaction++ } }

            // ---------------- top bar ----------------
            // floating back button + title on one row, icon pill on the right; no full-width background
            AnimatedVisibility(
                visible = showUi, modifier = Modifier.align(Alignment.TopCenter),
                enter = slideInVertically(tween(260)) { -it / 2 } + fadeIn(tween(260)), exit = slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(200)),
            ) {
                val glow = TextStyle(shadow = Shadow(Color(0xB3000000), Offset(0f, 2f), 10f))
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(GlassDark).border(1.dp, Edge, CircleShape)) {
                        DarkBtn(Icons.Filled.ArrowBack, "Back", 46.dp, flat = true) { act.finish() }
                    }
                    // the complete title - never cut off, it wraps instead
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp).padding(top = 2.dp)) {
                        Text(title, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, style = glow)
                        if (subLine.isNotEmpty()) Text(subLine, color = Color(0xCCFFFFFF), fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp), style = glow)
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(30.dp)).background(GlassDark).border(1.dp, Edge, RoundedCornerShape(30.dp)).padding(horizontal = 4.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!audioMode) DarkBtn(Icons.Filled.PhotoCamera, "Screenshot", 40.dp, flat = true) { screenshot() }
                        DarkBtn(if (audioMode) Icons.Filled.Videocam else Icons.Filled.Headphones, "Play as audio", 40.dp, active = audioMode, flat = !audioMode) { setAudioOnly(!audioMode) }
                        if (!audioMode) DarkBtn(Icons.Filled.PictureInPictureAlt, "Picture in picture", 40.dp, flat = true) { act.enterPip() }
                        DarkBtn(Icons.Filled.ScreenRotation, "Rotate", 40.dp, flat = true) { portraitLock = !(portraitLock ?: audioMode) }
                    }
                }
            }

            // ---------------- bottom bar ----------------
            AnimatedVisibility(
                visible = showUi, modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(tween(280)) { it / 2 } + fadeIn(tween(280)), exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(200)),
            ) {
                Column(Modifier.fillMaxWidth().background(GlassDark).windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(fmt(pos), color = Color.White, fontSize = 12.sp, modifier = Modifier.width(52.dp))
                        SeekBar(pos, dur, accent, Modifier.weight(1f)) { Vlc.mp?.setTime(it); interaction++ }
                        Text("-" + fmt(dur - pos), color = Color(0xCCFFFFFF), fontSize = 12.sp, textAlign = TextAlign.End, modifier = Modifier.width(58.dp))
                    }
                    val transport: @Composable () -> Unit = {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (count > 1) DarkBtn(Icons.Filled.SkipPrevious, "Previous", 42.dp) { Controller.prev(ctx, prefs); interaction++ }
                            Box(Modifier.size(58.dp).clip(CircleShape).background(accent).pressClick(0.9f) { togglePlay() }, contentAlignment = Alignment.Center) {
                                if (buffering) CircularProgressIndicator(color = onAccent, strokeWidth = 3.dp, modifier = Modifier.size(58.dp))
                                AnimatedContent(
                                    targetState = isPlaying,
                                    transitionSpec = { (scaleIn(initialScale = 0.5f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.5f) + fadeOut()) },
                                    label = "pp",
                                ) { p -> Icon(if (p) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play / pause", tint = onAccent, modifier = Modifier.size(32.dp)) }
                            }
                            if (count > 1) DarkBtn(Icons.Filled.SkipNext, "Next", 42.dp) { Controller.next(ctx, prefs); interaction++ }
                        }
                    }
                    val stepper: @Composable () -> Unit = {
                        SpeedStepper(
                            speed, quick, accent,
                            onMinus = { stepSpeed(-0.05f) }, onPlus = { stepSpeed(0.05f) }, onOpen = { dialog = "speed" },
                            onQuick = { if (quick > 0f) setSpeed(if (abs(speed - quick) < 0.01f) 1f else quick) },
                            onQuickEdit = { dialog = "quick" },
                        )
                    }
                    val options: @Composable () -> Unit = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DarkBtn(Icons.Filled.Subtitles, "Subtitles", 42.dp, flat = true) { dialog = "subs" }
                            DarkBtn(Icons.Filled.Audiotrack, "Audio track", 42.dp, flat = true) { dialog = "audio" }
                            if (!audioMode) DarkBtn(Icons.Filled.AspectRatio, "Aspect ratio", 42.dp, flat = true) {
                                fit = (fit + 1) % scaleTypes.size
                                Vlc.mp?.setVideoScale(scaleTypes[fit])
                                Toast.makeText(ctx, scaleNames[fit], Toast.LENGTH_SHORT).show()
                            }
                            DarkBtn(Icons.Filled.MoreVert, "More", 42.dp, flat = true) { dialog = "more" }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (isPortrait) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { transport() }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            DarkBtn(Icons.Filled.Lock, "Lock", 42.dp, flat = true) { locked = true; showControls = true; interaction++ }
                            Spacer(Modifier.weight(1f))
                            options()
                        }
                        Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) { stepper() }
                    } else {
                        Box(Modifier.fillMaxWidth()) {
                            Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
                                DarkBtn(Icons.Filled.Lock, "Lock", 42.dp, flat = true) { locked = true; showControls = true; interaction++ }
                                Spacer(Modifier.width(8.dp))
                                stepper()
                            }
                            Box(Modifier.align(Alignment.Center)) { transport() }
                            Box(Modifier.align(Alignment.CenterEnd)) { options() }
                        }
                    }
                }
            }

            // ---------------- side panel ----------------
            AnimatedVisibility(visible = dialog.isNotEmpty(), enter = fadeIn(tween(180)), exit = fadeOut(tween(180))) {
                Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { dialog = "" })
            }
            AnimatedVisibility(
                visible = dialog.isNotEmpty(), modifier = Modifier.align(Alignment.CenterEnd),
                enter = slideInHorizontally(tween(280)) { it } + fadeIn(tween(180)), exit = slideOutHorizontally(tween(220)) { it } + fadeOut(tween(180)),
            ) {
                SidePanel(panelTitle(shownDialog), { dialog = "" }) {
                    when (shownDialog) {
                        "speed" -> {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                StepCircle(Icons.Filled.Remove) { stepSpeed(-0.05f) }
                                Text(speedLabel(speed), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                                StepCircle(Icons.Filled.Add) { stepSpeed(0.05f) }
                            }
                            Slider(
                                value = speed, onValueChange = { setSpeed(it) }, valueRange = 0.25f..4f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color(0x33FFFFFF)),
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 3f, 4f).forEach { s ->
                                    PanelChip(speedLabel(s), abs(speed - s) < 0.01f, accent, onAccent) { setSpeed(s) }
                                }
                            }
                        }
                        "quick" -> {
                            Text("Tap the button to jump to this speed, tap again to return to 1x.", color = Color(0x99FFFFFF), fontSize = 13.sp)
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                StepCircle(Icons.Filled.Remove) { if (quick > 0f) setQuick(quick - 0.05f) }
                                Text(if (quick > 0f) speedLabel(quick) else "Off", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                                StepCircle(Icons.Filled.Add) { setQuick(if (quick > 0f) quick + 0.05f else 1.75f) }
                            }
                            PLabel("Presets")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f).forEach { s ->
                                    PanelChip(speedLabel(s), abs(quick - s) < 0.01f, accent, onAccent) { setQuick(s) }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            PanelRow("Remove this button", false, accent, icon = Icons.Filled.Close) { setQuick(0f); dialog = "" }
                            Text("You can bring it back any time from More.", color = Color(0x80FFFFFF), fontSize = 12.sp)
                        }
                        "subs" -> {
                            val list = trackList(true)
                            val curId = try { Vlc.mp?.getSpuTrack() ?: -1 } catch (_: Exception) { -1 }
                            if (list.isEmpty()) Text("No subtitle tracks in this file.", color = Color(0x99FFFFFF))
                            list.forEach { t -> PanelRow(if (t.id == -1) "Off" else t.name, t.id == curId, accent) { Vlc.mp?.setSpuTrack(t.id); dialog = "" } }
                            PanelRow("Load subtitle file…", false, accent, icon = Icons.Filled.FolderOpen) { dialog = ""; subPicker.launch(arrayOf("*/*")) }
                        }
                        "audio" -> {
                            val list = trackList(false)
                            val curId = try { Vlc.mp?.getAudioTrack() ?: -1 } catch (_: Exception) { -1 }
                            if (list.isEmpty()) Text("No audio tracks.", color = Color(0x99FFFFFF))
                            list.forEach { t -> PanelRow(if (t.id == -1) "Disable" else t.name, t.id == curId, accent) { Vlc.mp?.setAudioTrack(t.id); dialog = "" } }
                        }
                        else -> {
                            PLabel("Repeat")
                            PanelChips(listOf("Off", "One", "All"), repeat, accent, onAccent) { repeat = it; prefs.repeat = it }
                            PLabel("Sleep timer")
                            PanelChips(listOf("Off", "15 min", "30 min", "45 min", "60 min"), listOf(0, 15, 30, 45, 60).indexOf(sleepMin), accent, onAccent) { sleepMin = listOf(0, 15, 30, 45, 60)[it] }
                            PLabel("Skip step (double-tap the sides)")
                            PanelChips(listOf("5 s", "10 s", "15 s", "30 s"), listOf(5, 10, 15, 30).indexOf(seekSec), accent, onAccent) { seekSec = listOf(5, 10, 15, 30)[it]; prefs.seekSec = seekSec }
                            PLabel("Quick speed button (long-press it to edit)")
                            PanelChips(listOf("Off", "1.25x", "1.5x", "1.75x", "2x", "2.5x", "3x"), listOf(0f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f).indexOfFirst { abs(it - quick) < 0.01f }, accent, onAccent) { setQuick(listOf(0f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)[it]) }
                            PLabel("Hold-to-speed (press and hold the video)")
                            PanelChips(listOf("1.5x", "1.75x", "2x", "3x", "4x"), listOf(1.5f, 1.75f, 2f, 3f, 4f).indexOf(holdSpeed), accent, onAccent) { holdSpeed = listOf(1.5f, 1.75f, 2f, 3f, 4f)[it]; prefs.holdSpeed = holdSpeed }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------
//  Pieces
// ------------------------------------------------------------------------------------------

private val scaleTypes = listOf(
    MediaPlayer.ScaleType.SURFACE_BEST_FIT, MediaPlayer.ScaleType.SURFACE_FILL, MediaPlayer.ScaleType.SURFACE_FIT_SCREEN,
    MediaPlayer.ScaleType.SURFACE_16_9, MediaPlayer.ScaleType.SURFACE_4_3,
)
private val scaleNames = listOf("Fit", "Stretch", "Zoom", "16:9", "4:3")

private fun panelTitle(s: String) = when (s) {
    "speed" -> "Playback speed"
    "audio" -> "Audio track"
    "subs" -> "Subtitles"
    "quick" -> "Quick speed button"
    else -> "More"
}

private fun saveShot(ctx: Context, bmp: Bitmap): Boolean = try {
    val name = "Velora_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
    val v = android.content.ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= 29) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Velora")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val r = ctx.contentResolver
    val uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)!!
    r.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
    if (Build.VERSION.SDK_INT >= 29) { v.clear(); v.put(MediaStore.Images.Media.IS_PENDING, 0); r.update(uri, v, null, null) }
    true
} catch (e: Exception) {
    false
}

@Composable
private fun DarkBtn(icon: ImageVector, desc: String, size: Dp, active: Boolean = false, flat: Boolean = false, onClick: () -> Unit) {
    val bg = when { active -> MaterialTheme.colorScheme.primary; flat -> Color.Transparent; else -> Color(0x33FFFFFF) }
    val fg = if (active) MaterialTheme.colorScheme.onPrimary else Color.White
    Box(Modifier.size(size).clip(CircleShape).background(bg).pressClick(0.86f, onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = fg, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
private fun SpeedStepper(
    speed: Float, quick: Float, accent: Color,
    onMinus: () -> Unit, onPlus: () -> Unit, onOpen: () -> Unit, onQuick: () -> Unit, onQuickEdit: () -> Unit,
) {
    val fast = abs(speed - 1f) > 0.01f
    val speedColor by animateColorAsState(if (fast) accent else Color.White, tween(200), label = "spc")
    // remember the last real value so the button can shrink away while still showing its label
    val lastQuick = remember { mutableFloatStateOf(1.75f) }
    if (quick > 0f) lastQuick.floatValue = quick
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.clip(RoundedCornerShape(22.dp)).background(Color(0x26FFFFFF)), verticalAlignment = Alignment.CenterVertically) {
            StepHold(Icons.Filled.Remove, onMinus)
            Text(
                speedLabel(speed), color = speedColor, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center,
                modifier = Modifier.width(58.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onOpen() }.padding(vertical = 10.dp),
            )
            StepHold(Icons.Filled.Add, onPlus)
        }
        AnimatedVisibility(
            visible = quick > 0f,
            enter = fadeIn(tween(220)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 400f)) + expandHorizontally(),
            exit = fadeOut(tween(160)) + scaleOut(tween(160)) + shrinkHorizontally(),
        ) {
            val q = abs(speed - lastQuick.floatValue) < 0.01f
            val onAccent = MaterialTheme.colorScheme.onPrimary
            val bg by animateColorAsState(if (q) accent else Color(0x26FFFFFF), tween(200), label = "qbg")
            val fg by animateColorAsState(if (q) onAccent else Color.White, tween(200), label = "qfg")
            var pressed by remember { mutableStateOf(false) }
            val sc by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "qsc")
            val tap by rememberUpdatedState(onQuick)
            val hold by rememberUpdatedState(onQuickEdit)
            Row {
                Spacer(Modifier.width(8.dp))
                Text(
                    speedLabel(lastQuick.floatValue), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = fg,
                    modifier = Modifier.graphicsLayer { scaleX = sc; scaleY = sc }
                        .clip(RoundedCornerShape(20.dp)).background(bg)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                                onTap = { tap() },
                                onLongPress = { hold() },
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
    }
}

/** -/+ button: tap for one 0.05x step, hold to keep stepping. */
@Composable
private fun StepHold(icon: ImageVector, onStep: () -> Unit) {
    val scope = rememberCoroutineScope()
    val step by rememberUpdatedState(onStep)
    Box(
        Modifier.size(40.dp).pointerInput(Unit) {
            detectTapGestures(onPress = {
                step()
                val job = scope.launch { delay(450); while (true) { step(); delay(110) } }
                tryAwaitRelease()
                job.cancel()
            })
        },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun StepCircle(icon: ImageVector, onStep: () -> Unit) {
    val scope = rememberCoroutineScope()
    val step by rememberUpdatedState(onStep)
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(Color(0x26FFFFFF)).pointerInput(Unit) {
            detectTapGestures(onPress = {
                step()
                val job = scope.launch { delay(450); while (true) { step(); delay(110) } }
                tryAwaitRelease()
                job.cancel()
            })
        },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
}

@Composable
private fun BoxScope.SeekRipple(visible: Boolean, forward: Boolean, acc: Int, tick: Int) {
    AnimatedVisibility(
        visible = visible, modifier = Modifier.align(if (forward) Alignment.CenterEnd else Alignment.CenterStart),
        enter = fadeIn(tween(100)), exit = fadeOut(tween(300)),
    ) {
        val sc = remember { Animatable(0.85f) }
        LaunchedEffect(tick) { sc.snapTo(0.85f); sc.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(0.36f)
                .clip(if (forward) RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50) else RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50))
                .background(Color(0x1FFFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.graphicsLayer { scaleX = sc.value; scaleY = sc.value }, horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(if (forward) Icons.Filled.KeyboardDoubleArrowRight else Icons.Filled.KeyboardDoubleArrowLeft, null, tint = Color.White, modifier = Modifier.size(38.dp))
                Text(if (forward) "+$acc s" else "-$acc s", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun GaugeBar(icon: ImageVector, level: Float, percent: Int, accent: Color) {
    val a by animateFloatAsState(level.coerceIn(0f, 1f), tween(120), label = "gauge")
    val hot = percent > 100
    Box(Modifier.width(54.dp).height(190.dp).clip(RoundedCornerShape(27.dp)).background(GlassDark).border(1.dp, Edge, RoundedCornerShape(27.dp))) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(a).background(if (hot) Color(0xFFE5483B) else accent))
        Text("$percent%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
        Icon(icon, null, tint = Color.White, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).size(20.dp))
    }
}

@Composable
private fun SidePanel(title: String, onClose: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
    Column(
        Modifier.fillMaxHeight().width(340.dp).clip(shape).background(Color(0xFF16181C))
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            DarkBtn(Icons.Filled.Close, "Close", 38.dp, onClick = onClose)
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun PLabel(t: String) {
    Text(t, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0x8CFFFFFF), modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun PanelChip(label: String, selected: Boolean, accent: Color, onAccent: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) accent else Color(0x1FFFFFFF), tween(220), label = "chipBg")
    val fg by animateColorAsState(if (selected) onAccent else Color.White, tween(220), label = "chipFg")
    Text(
        label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg,
        modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(bg).pressClick(0.93f, onClick).padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PanelChips(labels: List<String>, selected: Int, accent: Color, onAccent: Color, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, s -> PanelChip(s, selected == i, accent, onAccent) { onPick(i) } }
    }
}

@Composable
private fun PanelRow(label: String, selected: Boolean, accent: Color, icon: ImageVector? = null, onClick: () -> Unit) {
    val rowBg by animateColorAsState(if (selected) accent.copy(alpha = 0.22f) else Color(0x14FFFFFF), tween(220), label = "rowBg")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(rowBg).pressClick(0.98f, onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(12.dp)) }
        Text(label, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Filled.Check, null, tint = accent, modifier = Modifier.size(20.dp))
    }
}

/** Flat seek bar: thin track, round thumb; a time chip shows while dragging. */
@Composable
private fun SeekBar(pos: Long, dur: Long, accent: Color, modifier: Modifier, onSeek: (Long) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    var w by remember { mutableIntStateOf(1) }
    val dragging = drag != null
    val frac = drag ?: if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
    val th by animateFloatAsState(if (dragging) 7f else 4f, spring(), label = "th")
    val tr by animateFloatAsState(if (dragging) 10f else 6.5f, spring(dampingRatio = 0.5f), label = "tr")
    val chipA by animateFloatAsState(if (dragging) 1f else 0f, tween(150), label = "chip")
    val shown = drag?.let { (it * dur).toLong() } ?: pos
    Box(
        modifier.height(40.dp).onSizeChanged { w = it.width.coerceAtLeast(1) }
            .pointerInput(dur) { detectTapGestures { o -> if (dur > 0) onSeek((o.x / size.width * dur).toLong()) } }
            .pointerInput(dur) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { drag?.let { f -> if (dur > 0) onSeek((f * dur).toLong()) }; drag = null },
                    onDragCancel = { drag = null },
                    onHorizontalDrag = { ch, _ -> ch.consume(); drag = (ch.position.x / size.width).coerceIn(0f, 1f) },
                )
            },
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2
            val t = th.dp.toPx()
            val x = size.width * frac
            drawRoundRect(Color(0x47FFFFFF), Offset(0f, cy - t / 2), Size(size.width, t), CornerRadius(t / 2))
            drawRoundRect(accent, Offset(0f, cy - t / 2), Size(x, t), CornerRadius(t / 2))
            drawCircle(Color.White, radius = tr.dp.toPx(), center = Offset(x, cy))
        }
        Text(
            fmt(shown), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopStart)
                .offset { IntOffset((frac * w - 26.dp.toPx()).coerceIn(0f, (w - 52.dp.toPx()).coerceAtLeast(0f)).roundToInt(), -20.dp.roundToPx()) }
                .graphicsLayer { alpha = chipA }
                .background(accent, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}
