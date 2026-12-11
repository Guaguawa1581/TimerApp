package com.frank.intervaltimer.service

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
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.frank.intervaltimer.MainActivity
import com.frank.intervaltimer.R
import com.frank.intervaltimer.engine.RunState
import com.frank.intervaltimer.engine.TimerController
import com.frank.intervaltimer.model.PhaseType
import com.frank.intervaltimer.model.fmtTime
import com.frank.intervaltimer.model.withAppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the timer alive in the background and shows the
 * ongoing countdown notification. It holds a partial wake lock so the CPU keeps
 * running (and beeps stay on time) while the screen is off.
 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    // notification text follows the language picked in settings
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withAppLanguage())
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        acquireLock()
        startForegroundWith(TimerController.state.value)
        scope.launch {
            TimerController.state.collect { st ->
                if (st == null) {
                    stopSelf()
                } else {
                    getSystemService(NotificationManager::class.java)
                        .notify(NOTIF_ID, buildNotification(st))
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundWith(TimerController.state.value)
        return START_STICKY
    }

    private fun startForegroundWith(st: RunState?) {
        val notif = buildNotification(st)
        if (Build.VERSION.SDK_INT >= 34) {
            ServiceCompat.startForeground(
                this, NOTIF_ID, notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun buildNotification(st: RunState?): Notification {
        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title: String
        val text: String
        when {
            st == null -> {
                title = getString(R.string.app_name)
                text = getString(R.string.notif_starting)
            }
            st.done -> {
                title = st.config.name
                text = resources.getQuantityString(R.plurals.notif_done, st.config.rounds, st.config.rounds)
            }
            else -> {
                val phase = getString(
                    when (st.phaseType) {
                        PhaseType.PREP -> R.string.phase_prep
                        PhaseType.WORK -> R.string.phase_work
                        PhaseType.REST -> R.string.phase_rest
                        PhaseType.DONE -> R.string.phase_done
                    }
                )
                title = getString(
                    if (st.paused) R.string.notif_title_paused else R.string.notif_title,
                    phase, fmtTime(st.remaining),
                )
                text = if (st.phaseType == PhaseType.PREP) st.config.name
                else st.config.name + " · " + getString(R.string.notif_round, st.currentRound, st.config.rounds)
            }
        }

        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW
        ).apply {
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun acquireLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "intervaltimer:run").apply {
            setReferenceCounted(false)
            acquire(4 * 60 * 60 * 1000L) // 4h safety cap
        }
    }

    override fun onDestroy() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wakeLock = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "timer_run"
        private const val NOTIF_ID = 1001
    }
}
