package com.ilsecondodasinistra.discography.feature.widget.recognize

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.layout.width
import com.ilsecondodasinistra.discography.core.designsystem.R as DesignR
import com.ilsecondodasinistra.discography.feature.widget.R
import com.ilsecondodasinistra.discography.feature.widget.WidgetDeepLink
import com.ilsecondodasinistra.discography.feature.widget.WidgetText
import com.ilsecondodasinistra.discography.feature.widget.widgetSurface

/** One button: opens the app and starts listening to the record on the turntable ("Riconosci il disco"). */
class RecognizeWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                val context = LocalContext.current
                Box(
                    GlanceModifier.fillMaxSize().clickable(actionStartActivity(WidgetDeepLink.recognize(context))),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(GlanceModifier.widgetSurface(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(ImageProvider(DesignR.drawable.ic_vinyl), null, GlanceModifier.size(34.dp))
                        Spacer(GlanceModifier.width(10.dp))
                        Column {
                            WidgetText(context.getString(R.string.widget_recognize_title), size = 15.sp, bold = true)
                            WidgetText(context.getString(R.string.widget_recognize_hint), size = 11.sp, color = GlanceTheme.colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

class RecognizeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RecognizeWidget()
}
