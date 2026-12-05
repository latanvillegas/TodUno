package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/** TextClock updates are handled by the widget host, not a background service. */
class TodUnoClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val owned = ownedWidgetIds(ids, manager.getAppWidgetIds(ComponentName(context, TodUnoClockWidgetProvider::class.java)))
        if (owned.isEmpty()) return
        val open = PendingIntent.getActivity(context, 7912, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        owned.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_toduno_clock)
            views.setOnClickPendingIntent(R.id.clock_widget_root, open)
            manager.updateAppWidget(id, views)
        }
    }
}
