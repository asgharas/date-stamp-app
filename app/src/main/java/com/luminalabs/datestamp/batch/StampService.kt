package com.luminalabs.datestamp.batch

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.luminalabs.datestamp.MainActivity
import com.luminalabs.datestamp.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Runs a batch as a foreground service, so the work goes on when the user leaves the app
 * or the screen turns off. Photos are stamped one at a time on a background thread: one
 * full-size bitmap in memory at once, and a failed photo is counted, not fatal.
 *
 * Type: mediaProcessing on Android 15+, dataSync below (mediaProcessing does not exist
 * there). Both are declared in the manifest. startForeground is called with the type
 * directly, not through ServiceCompat, which masks the API 35 type on core-ktx 1.16
 * (same finding as VibeCut's export service).
 */
class StampService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var work: Job? = null
    private val wakeLock: PowerManager.WakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DateStamp:batch")
            .apply { setReferenceCounted(false) }
    }
    private val notifications by lazy { getSystemService(NotificationManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL_PROGRESS, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW)
                .apply { description = getString(R.string.notif_channel_body); setShowBadge(false) },
        )
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL_RESULT, getString(R.string.notif_result_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            work?.cancel()
            if (work == null) stopSelf()
            return START_NOT_STICKY
        }
        // Must reach startForeground quickly after startForegroundService, even when
        // there is nothing to do, or the system kills the app.
        startForeground(NOTIFICATION_ID, progressNotification(0, 0), serviceType())
        val pending = StampJob.take()
        if (pending == null || work?.isActive == true) {
            if (work?.isActive != true) finish()
            return START_NOT_STICKY
        }
        notifications.cancel(RESULT_NOTIFICATION_ID)
        wakeLock.acquire(WAKE_TIMEOUT_MS)
        work = scope.launch { run(pending) }
        return START_NOT_STICKY
    }

    private suspend fun run(pending: StampJob.Pending) {
        val processor = StampProcessor(this)
        val items = pending.items
        val saved = ArrayList<Uri>(items.size)
        var failed = 0
        for ((index, item) in items.withIndex()) {
            // Stop between photos: the photo in hand is finished, so no half file is left.
            if (!currentCoroutineContext().isActive) break
            val stopping = (StampJob.state.value as? StampJob.State.Running)?.stopping == true
            StampJob.report(StampJob.State.Running(index, items.size, item.uri, stopping))
            notifications.notify(NOTIFICATION_ID, progressNotification(index + 1, items.size))
            when (val r = processor.process(item, pending.settings, index)) {
                is StampProcessor.Result.Saved -> saved += r.uri
                is StampProcessor.Result.Failed -> {
                    failed++
                    android.util.Log.w(TAG, "photo ${index + 1} of ${items.size} failed", r.reason)
                }
            }
        }
        val result = StampJob.State.Finished(
            saved = saved,
            failed = failed,
            skipped = pending.skipped,
            stopped = saved.size + failed < items.size,
            settings = pending.settings,
        )
        StampJob.report(result)
        postResult(result)
        finish()
    }

    /** Ends the foreground state. The progress notification goes with it. */
    private fun finish() {
        if (wakeLock.isHeld) runCatching { wakeLock.release() }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15 budget for media processing ran out (6 hours): stop cleanly.
        work?.cancel()
    }

    override fun onDestroy() {
        scope.cancel()
        if (wakeLock.isHeld) runCatching { wakeLock.release() }
        super.onDestroy()
    }

    private fun serviceType(): Int =
        if (Build.VERSION.SDK_INT >= 35) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
        else ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC

    private fun progressNotification(current: Int, total: Int): Notification =
        NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_stamp)
            .setContentTitle(
                if (total == 0) getString(R.string.notif_preparing) else getString(R.string.notif_running, current, total),
            )
            .setProgress(total, (current - 1).coerceAtLeast(0), total == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent())
            .addAction(
                0, getString(R.string.action_cancel),
                PendingIntent.getService(
                    this, 1, Intent(this, StampService::class.java).setAction(ACTION_STOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .build()

    /** A "done" notice only when nobody is looking at the app: the screen already says it. */
    private fun postResult(result: StampJob.State.Finished) {
        if (StampJob.uiVisible) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        val n = result.saved.size
        val title = if (result.stopped && n == 0) getString(R.string.notif_stopped)
        else resources.getQuantityString(R.plurals.notif_done, n, n)
        notifications.notify(
            RESULT_NOTIFICATION_ID,
            NotificationCompat.Builder(this, CHANNEL_RESULT)
                .setSmallIcon(R.drawable.ic_stat_stamp)
                .setContentTitle(title)
                .setContentText(if (n > 0) getString(R.string.notif_done_body) else null)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent())
                .build(),
        )
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this, 0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val ACTION_STOP = "com.luminalabs.datestamp.STOP_STAMPING"
        private const val TAG = "StampService"
        private const val CHANNEL_PROGRESS = "stamping"
        private const val CHANNEL_RESULT = "stamping_done"
        private const val NOTIFICATION_ID = 7
        private const val RESULT_NOTIFICATION_ID = 8
        private const val WAKE_TIMEOUT_MS = 6 * 60 * 60 * 1000L
    }
}
