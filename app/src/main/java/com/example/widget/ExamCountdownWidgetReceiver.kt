package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * AppWidget broadcast receiver hosting ExamCountdownGlanceWidget and managing its
 * periodic WorkManager refresh lifecycle cleanly.
 */
class ExamCountdownWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = ExamCountdownGlanceWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        ExamCountdownWidgetUpdater.schedulePeriodicSync(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        ExamCountdownWidgetUpdater.schedulePeriodicSync(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        ExamCountdownWidgetUpdater.cancelPeriodicSync(context)
    }
}
