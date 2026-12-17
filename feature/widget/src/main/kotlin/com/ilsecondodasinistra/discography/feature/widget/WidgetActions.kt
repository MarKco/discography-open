package com.ilsecondodasinistra.discography.feature.widget

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState

/**
 * A "next" button: each tap adds one to a counter saved in the widget's state and redraws it (the widget picks the
 * next suggestion, chart or curiosity from it). Glance finds an [ActionCallback] by its class name and widgets already
 * on the home screen keep pointing at it, so every button stays a class of its own: a subclass only names its widget
 * and counter.
 */
abstract class CounterAction(
    private val widget: () -> GlanceAppWidget,
    private val counter: Preferences.Key<Int>,
) : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateAppWidgetState(context, glanceId) { it[counter] = (it[counter] ?: 0) + 1 }
        widget().update(context, glanceId)
    }
}
