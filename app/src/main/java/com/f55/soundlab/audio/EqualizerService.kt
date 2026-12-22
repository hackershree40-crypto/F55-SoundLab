package com.f55.soundlab.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.f55.soundlab.R
import com.f55.soundlab.data.ProfileStore
import com.f55.soundlab.model.EqProfile
import com.f55.soundlab.ui.MainActivity
import java.util.concurrent.ConcurrentHashMap

class EqualizerService : Service() {

    private val binder = LocalBinder()
    private lateinit var store: ProfileStore
    private val chains = ConcurrentHashMap<Int, SessionEffectChain>()
    private val attachedPackages = ConcurrentHashMap<Int, String>()

    var currentProfile: EqProfile = EqProfile("Flat")
        private set

    var onStatusChanged: ((sessionCount: Int, dpReady: Boolean, apps: String) -> Unit)? = null

    inner class LocalBinder : Binder() {
        fun getService(): EqualizerService = this@EqualizerService
    }

    override fun onCreate() {
        super.onCreate()
        store = ProfileStore(this)
        currentProfile = store.loadActiveProfile()
        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification())
        syncGlobalSession()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_POWER -> {
                currentProfile.masterEnabled = !currentProfile.masterEnabled
                applyAndPersist(currentProfile)
            }
            ACTION_OPEN_SESSION -> {
                val sid = intent.getIntExtra(EXTRA_SESSION_ID, -1)
                val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: "Music App"
                if (sid > 0) attachSession(sid, pkg)
            }
            ACTION_CLOSE_SESSION -> {
                val sid = intent.getIntExtra(EXTRA_SESSION_ID, -1)
                if (sid > 0) detachSession(sid)
            }
        }
        return START_STICKY
    }

    fun applyAndPersist(profile: EqProfile) {
        currentProfile = profile.copyDeep()
        store.saveActiveProfile(currentProfile)
        syncGlobalSession()
        chains.values.forEach { it.apply(currentProfile) }
        updateNotification()
        notifyStatus()
    }

    private fun syncGlobalSession() {
        if (currentProfile.globalSessionEnabled) {
            if (!chains.containsKey(0)) {
                val globalChain = SessionEffectChain(0)
                chains[0] = globalChain
                attachedPackages[0] = "Global Output"
            }
            chains[0]?.apply(currentProfile)
        } else {
            chains.remove(0)?.release()
            attachedPackages.remove(0)
        }
    }

    fun attachSession(sessionId: Int, packageName: String) {
        if (sessionId <= 0) return
        val existing = chains[sessionId]
        val chain = existing ?: SessionEffectChain(sessionId).also { chains[sessionId] = it }
        attachedPackages[sessionId] = packageName.substringAfterLast('.')
        chain.apply(currentProfile)
        notifyStatus()
    }

    fun detachSession(sessionId: Int) {
        if (sessionId <= 0) return
        chains.remove(sessionId)?.release()
        attachedPackages.remove(sessionId)
        notifyStatus()
    }

    fun getStatusSummary(): Triple<Int, Boolean, String> {
        val count = chains.size
        val dpReady = chains.values.any { it.isDpAvailable() }
        val names = attachedPackages.values.distinct().take(3).joinToString(", ")
        return Triple(count, dpReady, if (names.isEmpty()) "None" else names)
    }

    private fun notifyStatus() {
        val (c, dp, names) = getStatusSummary()
        onStatusChanged?.invoke(c, dp, names)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            ch.setShowBadge(false)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = Intent(this, EqualizerService::class.java).apply {
            action = ACTION_TOGGLE_POWER
        }
        val togglePi = PendingIntent.getService(
            this, 1, toggleIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stateLabel = if (currentProfile.masterEnabled) "ON • ${currentProfile.name}" else "BYPASSED"
        val toggleLabel = if (currentProfile.masterEnabled) "Bypass" else "Enable"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_eq_notif)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText("$stateLabel | 31-Band Engine")
            .setContentIntent(openPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, toggleLabel, togglePi)
            .build()
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification())
    }

    override fun onDestroy() {
        chains.values.forEach { it.release() }
        chains.clear()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "f55_eq_channel"
        const val NOTIF_ID = 5501
        const val ACTION_TOGGLE_POWER = "com.f55.soundlab.ACTION_TOGGLE_POWER"
        const val ACTION_OPEN_SESSION = "com.f55.soundlab.ACTION_OPEN_SESSION"
        const val ACTION_CLOSE_SESSION = "com.f55.soundlab.ACTION_CLOSE_SESSION"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
    }
}
