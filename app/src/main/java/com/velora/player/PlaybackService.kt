package com.velora.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * Keeps audio playing (and shows controls on the lock screen / notification shade) when a video is
 * played "as audio" and the player screen is left.
 */
class PlaybackService : Service() {
    companion object {
        const val ACTION_TOGGLE = "com.velora.player.TOGGLE"
        const val ACTION_NEXT = "com.velora.player.NEXT"
        const val ACTION_PREV = "com.velora.player.PREV"
        const val ACTION_STOP = "com.velora.player.STOP"
        private const val CHANNEL = "velora_playback"
        private const val ID = 7

        fun start(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, PlaybackService::class.java))
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, PlaybackService::class.java))
        }
    }

    private lateinit var session: MediaSessionCompat
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Playback", NotificationManager.IMPORTANCE_LOW))
        session = MediaSessionCompat(this, "Velora")
        session.setCallback(object : MediaSessionCompat.Callback() {
            override fun onPlay() { Controller.toggle(this@PlaybackService, prefs) }
            override fun onPause() { Controller.toggle(this@PlaybackService, prefs) }
            override fun onSkipToNext() { Controller.next(this@PlaybackService, prefs) }
            override fun onSkipToPrevious() { Controller.prev(this@PlaybackService, prefs) }
            override fun onStop() { quit() }
            override fun onSeekTo(pos: Long) { Vlc.mp?.setTime(pos) }
        })
        session.isActive = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> Controller.toggle(this, prefs)
            ACTION_NEXT -> Controller.next(this, prefs)
            ACTION_PREV -> Controller.prev(this, prefs)
            ACTION_STOP -> { quit(); return START_NOT_STICKY }
        }
        ServiceCompat.startForeground(this, ID, build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        return START_NOT_STICKY
    }

    private fun quit() {
        Controller.stop(prefs)
        stopSelf()
    }

    private fun refresh() {
        if (Vlc.mp == null || Controller.current() == null) { stopSelf(); return }
        getSystemService(NotificationManager::class.java).notify(ID, build())
    }

    private fun build(): Notification {
        val mp = Vlc.mp
        val playing = mp?.isPlaying == true
        val v = Controller.current()
        val title = v?.title ?: "Velora"
        val len = mp?.length ?: 0L
        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, len)
                .build(),
        )
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_STOP or PlaybackStateCompat.ACTION_SEEK_TO,
                )
                .setState(
                    if (playing) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                    mp?.time ?: 0L, mp?.rate ?: 1f,
                )
                .build(),
        )
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, PlayerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun act(a: String, code: Int) = PendingIntent.getService(
            this, code, Intent(this, PlaybackService::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText("Playing as audio")
            .setContentIntent(open)
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_prev, "Previous", act(ACTION_PREV, 1))
            .addAction(if (playing) R.drawable.ic_pause else R.drawable.ic_play, if (playing) "Pause" else "Play", act(ACTION_TOGGLE, 2))
            .addAction(R.drawable.ic_next, "Next", act(ACTION_NEXT, 3))
            .addAction(R.drawable.ic_close, "Stop", act(ACTION_STOP, 4))
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2),
            )
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        session.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
