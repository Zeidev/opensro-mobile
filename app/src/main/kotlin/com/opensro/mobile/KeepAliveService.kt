package com.opensro.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.opensro.mobile.session.BotTelemetry
import com.opensro.mobile.session.GameSession
import com.opensro.mobile.session.SessionAction
import com.opensro.mobile.ui.Format

/**
 * Keeps the process (and therefore the game WebView + NIX) alive in background,
 * and shows a live bot status notification with quick actions.
 */
class KeepAliveService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotifyAt = 0L
    private var lastKey: String? = null
    private var listening = false

    private val telemetryListener: (BotTelemetry?) -> Unit = { t ->
        // Hold the CPU awake only while the bot is actually running; a stopped bot must not drain the battery.
        syncWakeLock(t?.running == true)
        val now = SystemClock.elapsedRealtime()
        // Refresh at most every 5 s, but immediately when the bot starts/stops or enters/leaves the world.
        val key = "${t?.running}:${t?.inWorld}"
        if (listening && (key != lastKey || now - lastNotifyAt >= NOTIFY_INTERVAL_MS)) {
            lastKey = key
            lastNotifyAt = now
            runCatching {
                getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, buildNotification(t))
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                // Close the game too, not just the notification: Quit ends the whole app.
                GameSession.dispatch(SessionAction.QUIT)
                shutdown()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_BOT -> GameSession.dispatch(SessionAction.TOGGLE_BOT)
            ACTION_GO_TOWN -> GameSession.dispatch(SessionAction.GO_TO_TOWN)
        }

        runCatching { ensureNotificationChannel() }
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(GameSession.telemetry), fgsType)
        } catch (_: Throwable) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!listening) {
            listening = true
            GameSession.addListener(telemetryListener)
        }
        // Not sticky: if the process dies while backgrounded there is no game to keep alive, so the service
        // must not restart a misleading notification (and hold the CPU awake) with no activity behind it.
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        shutdown()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        stopListening()
        releaseWakeLock()
        super.onDestroy()
    }

    private fun stopListening() {
        if (listening) GameSession.removeListener(telemetryListener)
        listening = false
    }

    private fun shutdown() {
        stopListening()
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Game session", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Keeps the game and bot running in background and shows live bot status"
                setShowBadge(false)
            },
        )
    }

    private fun servicePending(action: String, requestCode: Int): PendingIntent =
        PendingIntent.getService(
            this,
            requestCode,
            Intent(this, KeepAliveService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun buildNotification(t: BotTelemetry?): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, RealGameActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sro)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPending)

        if (!GameSession.liveNotification || t == null || !t.botLoaded || !t.inWorld) {
            builder.setContentTitle("OpenSRO is running")
                .setContentText("Game kept alive in background · Tap to return")
        } else {
            val status = if (t.running) "Botting" else "Paused"
            val title = buildString {
                append(t.charName.ifBlank { "Character" })
                if (t.level > 0) append(" · Lv ").append(t.level)
                append(" · ").append(status)
            }
            val hp = if (t.hpPct >= 0) "HP ${t.hpPct}%" else null
            val where = locationText(t)
            val stateLine = listOfNotNull(t.stateText.takeIf { it.isNotBlank() } ?: status, hp, where).joinToString(" · ")
            val gph = t.perHour(t.sessionGold)?.let { Format.compact(it) + "/h" } ?: "—"
            val kph = t.killsPerHour()?.let { "$it/h" } ?: "—"
            val targetLine = t.targetName.takeIf { it.isNotBlank() }?.let { "Target: $it\n" } ?: ""
            val spotLine = spotText(t)?.let { "Hunting spot: $it\n" } ?: ""
            builder.setContentTitle(title)
                .setContentText(stateLine)
                .setSubText(listOfNotNull(where, t.sessionMs.takeIf { it > 0 }?.let { Format.duration(it) }).joinToString(" · "))
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        "Where: $where\n" +
                            "State: ${t.stateText.ifBlank { status }}" + (hp?.let { " · $it" } ?: "") + "\n" +
                            targetLine + spotLine +
                            "Gold +${Format.compact(t.sessionGold)} ($gph) · Kills ${t.kills} ($kph)\n" +
                            "Items ${t.items} · SoX ${t.sox} · Deaths ${t.deaths} · Bag ${t.freeBag} free",
                    ),
                )
                .addAction(0, if (t.running) "Stop bot" else "Start bot", servicePending(ACTION_TOGGLE_BOT, 2))
                .addAction(0, "Go to town", servicePending(ACTION_GO_TOWN, 3))
        }
        builder.addAction(0, "Quit", servicePending(ACTION_STOP, 1))
        return builder.build()
    }

    private fun locationText(t: BotTelemetry): String {
        val town = t.currentTown.trim()
        return if (town.isNotBlank()) town else "In the field"
    }

    private fun spotText(t: BotTelemetry): String? {
        val spot = t.spotSummary.trim()
        return spot.takeIf { it.isNotBlank() && !it.equals("No spot saved", ignoreCase = true) }
    }

    private fun syncWakeLock(active: Boolean) {
        if (active) acquireWakeLock() else releaseWakeLock()
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        val lock = wakeLock ?: powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "OpenSRO:SessionKeepAlive").apply {
            setReferenceCounted(false)
            wakeLock = this
        }
        // Held for as long as the service runs: the bot must not sleep out after hours in the background.
        if (!lock.isHeld) runCatching { lock.acquire() }
    }

    private fun releaseWakeLock() {
        val lock = wakeLock ?: return
        if (lock.isHeld) runCatching { lock.release() }
    }

    companion object {
        private const val CHANNEL_ID = "opensro_keepalive"
        private const val NOTIFICATION_ID = 1150
        private const val NOTIFY_INTERVAL_MS = 5_000L
        private const val ACTION_STOP = "com.opensro.mobile.ACTION_STOP_KEEP_ALIVE"
        private const val ACTION_TOGGLE_BOT = "com.opensro.mobile.ACTION_TOGGLE_BOT"
        private const val ACTION_GO_TOWN = "com.opensro.mobile.ACTION_GO_TOWN"

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(
                    context.applicationContext,
                    Intent(context.applicationContext, KeepAliveService::class.java),
                )
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.applicationContext.stopService(Intent(context.applicationContext, KeepAliveService::class.java))
            }
        }
    }
}
