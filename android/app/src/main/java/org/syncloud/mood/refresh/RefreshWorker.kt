package org.syncloud.mood.refresh

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.syncloud.mood.Graph
import org.syncloud.mood.engine.recommend.Activity
import org.syncloud.mood.progress.RefreshNotice

class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    private val notifications = RefreshNotifications(context, NotificationManagerCompat.from(context))

    override suspend fun doWork(): Result {
        Graph.init(applicationContext)
        return when (Graph.refreshJob.run(runAttemptCount) { followProgress() }) {
            RefreshResult.SUCCESS -> Result.success()
            RefreshResult.RETRY -> Result.retry()
            RefreshResult.FAILURE -> Result.failure()
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo = notifications.foregroundInfo(RefreshNotice.of(Activity()))

    private suspend fun followProgress() {
        delay(FOREGROUND_AFTER_MILLIS)
        Graph.host.await().activity.first { activity ->
            if (!promote(RefreshNotice.of(activity))) return@first true
            delay(NOTICE_INTERVAL_MILLIS)
            false
        }
    }

    private suspend fun promote(notice: RefreshNotice): Boolean =
        try {
            setForeground(notifications.foregroundInfo(notice))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            Graph.log.warn("refresh: cannot show the progress notification", "error", e)
            false
        }

    private companion object {
        const val FOREGROUND_AFTER_MILLIS = 15_000L
        const val NOTICE_INTERVAL_MILLIS = 2_000L
    }
}
