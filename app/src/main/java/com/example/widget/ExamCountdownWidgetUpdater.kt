package com.example.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Coordinates battery-safe periodic updates and instant preference/tap refreshes for
 * ExamCountdownGlanceWidget without requiring the Live Wallpaper to be active.
 */
object ExamCountdownWidgetUpdater {

    private const val UNIQUE_PERIODIC_WORK_NAME = "exam_countdown_widget_periodic_sync"

    suspend fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val widget = ExamCountdownGlanceWidget()
        val manager = GlanceAppWidgetManager(appContext)
        val glanceIds = manager.getGlanceIds(ExamCountdownGlanceWidget::class.java)
        val now = System.currentTimeMillis()
        for (glanceId in glanceIds) {
            updateAppWidgetState(appContext, glanceId) { prefs ->
                prefs[ExamCountdownGlanceWidget.KEY_REVISION] = now
            }
            widget.update(appContext, glanceId)
        }
    }

    fun schedulePeriodicSync(context: Context) {
        val request = PeriodicWorkRequestBuilder<ExamCountdownWidgetWorker>(
            15,
            TimeUnit.MINUTES
        ).build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancelPeriodicSync(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
    }
}

class ExamCountdownWidgetWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        ExamCountdownWidgetUpdater.updateAllWidgets(applicationContext)
        return Result.success()
    }
}

/**
 * Zero-argument Glance ActionCallback triggered when tapping the widget's SYNC pill.
 * Immediately recalculates from System.currentTimeMillis() and refreshes the widget.
 */
class RefreshExamWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext
        updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs[ExamCountdownGlanceWidget.KEY_REVISION] = System.currentTimeMillis()
        }
        ExamCountdownGlanceWidget().update(appContext, glanceId)
    }
}
