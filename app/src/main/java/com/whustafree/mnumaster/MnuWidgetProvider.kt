package com.whustafree.mnumaster

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Widget de reloj y acceso rápido al cajón de mnumaster. */
class MnuWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) update(context, appWidgetManager, id)
    }

    companion object {
        fun update(context: Context, manager: AppWidgetManager? = null, id: Int? = null) {
            val mgr = manager ?: AppWidgetManager.getInstance(context)
            val ids = id?.let { intArrayOf(it) }
                ?: mgr.getAppWidgetIds(ComponentName(context, MnuWidgetProvider::class.java))
            val now = Date()
            val locale = context.resources.configuration.locales.get(0) ?: Locale.getDefault()
            val time = SimpleDateFormat("HH:mm", locale).format(now)
            val date = SimpleDateFormat("EEE, d MMM", locale).format(now)
            for (widgetId in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_clock)
                views.setTextViewText(R.id.widget_time, time)
                views.setTextViewText(R.id.widget_date, date)
                val intent = Intent(context, MainActivity::class.java).apply {
                    action = "com.whustafree.mnumaster.OPEN_DRAWER"
                }
                val pending = PendingIntent.getActivity(
                    context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.widget_root, pending)
                mgr.updateAppWidget(widgetId, views)
            }
        }
    }
}
