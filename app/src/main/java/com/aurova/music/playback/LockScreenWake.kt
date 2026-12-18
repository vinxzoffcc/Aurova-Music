package com.aurova.music.playback

import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import com.aurova.music.R
import com.aurova.music.ui.lock.LockScreenActivity

/**
 * Shows the Aurova lock screen page while music plays: when the screen turns on and the phone
 * is locked, a full-screen notification opens [LockScreenActivity] over the lock screen. Android
 * doesn't let a background service start an activity directly, so the full-screen intent is the
 * way in. Unlocking (or the user getting past the lock) clears it again.
 */
object LockScreenWake {
    private const val CHANNEL = "lock_screen"
    private const val NOTIFICATION_ID = 7101
    private var receiver: BroadcastReceiver? = null

    fun register(context: Context, player: Player) {
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_ON -> {
                        val locked = ctx.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
                        if (locked && player.isPlaying) show(ctx)
                    }
                    Intent.ACTION_USER_PRESENT -> cancel(ctx)
                }
            }
        }
        ContextCompat.registerReceiver(
            context, r,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiver = r
    }

    fun unregister(context: Context) {
        receiver?.let { runCatching { context.unregisterReceiver(it) } }
        receiver = null
    }

    private fun show(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Layar kunci", NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(null, null)
                    enableVibration(false)
                },
            )
        }
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, LockScreenActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val note = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Aurova")
            .setContentText("Lagi diputar")
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .build()
        runCatching { nm.notify(NOTIFICATION_ID, note) }
    }

    private fun cancel(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }
}
