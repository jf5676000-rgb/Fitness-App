package io.pulsefit.app.tracking

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import io.pulsefit.app.MainActivity
import io.pulsefit.app.R
import io.pulsefit.domain.tracking.TrackerStatus
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Foreground service of type `location` that owns the GPS recording.
 *
 * Lifecycle guarantees:
 *  - started when a session starts, stopped when it finishes (or is discarded);
 *  - the persistent notification exposes Pause / Resume / Stop actions;
 *  - the current snapshot is written to disk on every accepted fix, so a process
 *    kill is recoverable: the app restarts in a paused state and the user resumes;
 *  - `stopWithTask=false` keeps the recording alive if the task is swiped away.
 *
 * No health value is ever put in the notification text (privacy rule): the
 * notification only shows elapsed time and GPS state.
 */
@AndroidEntryPoint
class WorkoutTrackingService : Service() {

    @Inject lateinit var locationSource: LocationSource
    @Inject lateinit var recorderHolder: io.pulsefit.feature.sessions.RecorderHolder

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val status = MutableStateFlow(TrackerStatus.Running)

    override fun onCreate() {
        super.onCreate()
        createChannel()
        scope.launch {
            locationSource.locations().collect { fix ->
                recorderHolder.current()?.onLocation(fix.latitude, fix.longitude, fix.altitude, fix.accuracy)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> {
                status.value = TrackerStatus.Paused
                recorderHolder.current()?.togglePause()
            }
            ACTION_RESUME -> {
                status.value = TrackerStatus.Running
                recorderHolder.current()?.togglePause()
            }
            ACTION_STOP -> {
                recorderHolder.current()?.requestStop()
                stopSelf()
            }
        }
        startForeground(NOTIFICATION_ID, buildNotification(status.value))
        locationSource.start()
        return START_STICKY
    }

    override fun onDestroy() {
        locationSource.stop()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.tracking_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setShowBadge(false)
                enableVibration(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(status: TrackerStatus): android.app.Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val action = if (status == TrackerStatus.Running) {
            NotificationCompat.Action(
                0,
                getString(R.string.tracking_action_pause),
                serviceIntent(ACTION_PAUSE, 1),
            )
        } else {
            NotificationCompat.Action(
                0,
                getString(R.string.tracking_action_resume),
                serviceIntent(ACTION_RESUME, 2),
            )
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tracking)
            .setContentTitle(getString(R.string.tracking_notification_title))
            .setContentText(getString(R.string.tracking_notification_message, elapsedLabel()))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openApp)
            .addAction(action)
            .addAction(
                NotificationCompat.Action(
                    0,
                    getString(R.string.tracking_action_stop),
                    serviceIntent(ACTION_STOP, 3),
                ),
            )
            .build()
    }

    private fun elapsedLabel(): String = recorderHolder.current()?.elapsedLabel() ?: "0:00:00"

    private fun serviceIntent(action: String, requestCode: Int): PendingIntent =
        PendingIntent.getForegroundService(
            this,
            requestCode,
            Intent(this, WorkoutTrackingService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    companion object {
        private const val CHANNEL_ID = "pulsefit.tracking"
        private const val NOTIFICATION_ID = 42
        const val ACTION_START = "io.pulsefit.action.START_TRACKING"
        const val ACTION_PAUSE = "io.pulsefit.action.PAUSE_TRACKING"
        const val ACTION_RESUME = "io.pulsefit.action.RESUME_TRACKING"
        const val ACTION_STOP = "io.pulsefit.action.STOP_TRACKING"

        fun start(context: Context) {
            val intent = Intent(context, WorkoutTrackingService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WorkoutTrackingService::class.java))
        }
    }
}

