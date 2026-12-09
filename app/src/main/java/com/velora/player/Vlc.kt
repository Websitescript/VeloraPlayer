package com.velora.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.Media as VlcMedia

/** One VLC engine for the whole app. */
object Vlc {
    lateinit var lib: LibVLC
    var mp: MediaPlayer? = null

    fun player(ctx: Context): MediaPlayer {
        val app = ctx.applicationContext
        if (!::lib.isInitialized) lib = LibVLC(app, arrayListOf("--audio-time-stretch"))
        var p = mp
        if (p == null) { p = MediaPlayer(lib); mp = p }
        return p
    }
}

/** Queue + playback control, usable from the player screen and the notification service. */
object Controller {
    var queue: List<Video> = emptyList()
    var index = 0
    var audioOnly = false
    var resumeMs = 0L
    var onItemChanged: (() -> Unit)? = null

    private var pfd: ParcelFileDescriptor? = null
    private val main = Handler(Looper.getMainLooper())

    fun current(): Video? = queue.getOrNull(index)

    fun setQueue(list: List<Video>, i: Int) {
        queue = list
        index = i
    }

    fun load(ctx: Context, i: Int, prefs: Prefs) {
        if (i !in queue.indices) return
        val app = ctx.applicationContext
        index = i
        val v = queue[i]
        val mp = Vlc.player(app)
        mp.setEventListener { ev ->
            if (ev.type == MediaPlayer.Event.EndReached) main.post { onEnded(app, prefs) }
        }
        try { pfd?.close() } catch (_: Exception) { }
        pfd = null
        val m: VlcMedia = if (v.isUrl) {
            VlcMedia(Vlc.lib, Uri.parse(v.uri.toString()))
        } else {
            val p = try { app.contentResolver.openFileDescriptor(v.uri, "r") } catch (_: Exception) { null }
            pfd = p
            if (p != null) VlcMedia(Vlc.lib, p.fileDescriptor) else VlcMedia(Vlc.lib, v.uri)
        }
        m.setHWDecoderEnabled(true, false)
        mp.setMedia(m)
        m.release()
        val key = v.uri.toString()
        val saved = prefs.pos(key)
        val d = prefs.dur(key)
        resumeMs = if (saved > 5000 && (d <= 0 || saved < d * 0.97)) saved else 0L
        mp.play()
        onItemChanged?.invoke()
    }

    /** Called from a ticker: jump to the saved position once the file reports a length. */
    fun applyResume() {
        val mp = Vlc.mp ?: return
        if (resumeMs > 0 && mp.length > 0) {
            mp.setTime(resumeMs)
            resumeMs = 0
        }
    }

    fun saveProgress(prefs: Prefs, finished: Boolean = false) {
        val mp = Vlc.mp ?: return
        val v = current() ?: return
        val len = mp.length
        if (len <= 0) return
        prefs.save(v.uri.toString(), if (finished) 0L else mp.time, len)
    }

    private fun onEnded(ctx: Context, prefs: Prefs) {
        saveProgress(prefs, true)
        when {
            prefs.repeat == 1 -> load(ctx, index, prefs)
            index < queue.size - 1 -> load(ctx, index + 1, prefs)
            prefs.repeat == 2 -> load(ctx, 0, prefs)
            else -> onItemChanged?.invoke()
        }
    }

    fun next(ctx: Context, prefs: Prefs) { if (index < queue.size - 1) { saveProgress(prefs); load(ctx, index + 1, prefs) } }
    fun prev(ctx: Context, prefs: Prefs) { if (index > 0) { saveProgress(prefs); load(ctx, index - 1, prefs) } }

    fun toggle(ctx: Context, prefs: Prefs) {
        val mp = Vlc.mp ?: return
        val st = mp.playerState
        if (st == IMedia.State.Ended || st == IMedia.State.Stopped || st == IMedia.State.Error) { load(ctx, index, prefs); return }
        if (mp.isPlaying) mp.pause() else mp.play()
    }

    fun stop(prefs: Prefs?) {
        val mp = Vlc.mp
        if (mp != null && prefs != null) saveProgress(prefs)
        try { mp?.stop() } catch (_: Exception) { }
        try { pfd?.close() } catch (_: Exception) { }
        pfd = null
        audioOnly = false
    }
}
