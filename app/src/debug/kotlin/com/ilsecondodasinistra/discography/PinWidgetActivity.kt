package com.ilsecondodasinistra.discography

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle

/** Debug only: `adb shell am start -n <pkg>/.PinWidgetActivity --es receiver <class>` asks the launcher to pin a widget. */
class PinWidgetActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.getStringExtra("receiver")?.let { receiver ->
            getSystemService(AppWidgetManager::class.java).requestPinAppWidget(ComponentName(this, receiver), null, null)
        }
        finish()
    }
}
