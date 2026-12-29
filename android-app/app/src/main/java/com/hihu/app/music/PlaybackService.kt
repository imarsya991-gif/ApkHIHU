package com.hihu.app.music

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaStyleNotificationHelper
import com.hihu.app.R

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val player = PlayerManager.getPlayer(this)
        mediaSession = MediaSession.Builder(this, player).build()
        // Start foreground immediately to satisfy startForegroundService contract
        startForeground(NOTIF_ID, buildNotification(mediaSession!!, "Hihu Music", "Siap memutar"))

        player.addListener(object : Player.Listener {
            override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) {
                update(mediaSession, player)
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                update(mediaSession, player)
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                update(mediaSession, player)
            }
        })
    }

    private fun update(session: MediaSession?, player: Player) {
        val s = session ?: return
        val meta = player.mediaMetadata
        val title = meta.title?.toString()?.ifBlank { "Hihu Music" } ?: "Hihu Music"
        val artist = meta.artist?.toString()?.ifBlank { if (player.isPlaying) "Sedang memutar" else "Dijeda" } ?: if (player.isPlaying) "Sedang memutar" else "Dijeda"
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification(s, title, artist))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun buildNotification(session: MediaSession, title: String, text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setStyle(MediaStyleNotificationHelper.MediaStyle(session))
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pemutaran Musik",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Kontrol pemutaran musik"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "hihu_playback"
        const val NOTIF_ID = 1001
    }
}
