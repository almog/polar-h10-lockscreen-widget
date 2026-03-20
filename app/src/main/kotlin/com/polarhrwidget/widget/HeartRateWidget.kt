package com.polarhrwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.polarhrwidget.HrApplication
import com.polarhrwidget.R
import com.polarhrwidget.data.HrState

class HeartRateWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val state = (context.applicationContext as? HrApplication)
            ?.repository?.hrState?.value ?: HrState.Disconnected
        appWidgetIds.forEach { id -> update(context, appWidgetManager, id, state) }
    }

    companion object {

        fun updateAll(context: Context, state: HrState) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, HeartRateWidget::class.java)
            )
            ids.forEach { id -> update(context, manager, id, state) }
        }

        private fun update(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            state: HrState
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_heart_rate)
            views.setTextViewText(
                R.id.tv_bpm,
                if (state is HrState.Connected) "${state.bpm}" else "--"
            )
            manager.updateAppWidget(widgetId, views)
        }
    }
}
