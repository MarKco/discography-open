package com.ilsecondodasinistra.discography.feature.widget

import android.graphics.drawable.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.glance.layout.padding
import androidx.glance.background
import androidx.glance.appwidget.appWidgetBackground
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.appwidget.cornerRadius
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.ilsecondodasinistra.discography.core.designsystem.R as DesignR

internal val White = ColorProvider(Color.White)
internal val WhiteSoft = ColorProvider(Color.White.copy(alpha = 0.8f))

/** A catalog image served by [CatalogImageProvider], or the vinyl when missing. */
@Composable
internal fun CoverImage(path: String?, modifier: GlanceModifier = GlanceModifier, contentScale: ContentScale = ContentScale.Crop) {
    val context = LocalContext.current
    Image(
        provider = path?.let { ImageProvider(Icon.createWithContentUri(CatalogImageProvider.uri(context, it))) } ?: ImageProvider(DesignR.drawable.ic_vinyl),
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
internal fun WidgetHeader(title: String, modifier: GlanceModifier = GlanceModifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(ImageProvider(DesignR.drawable.ic_vinyl), null, GlanceModifier.size(20.dp))
        Spacer(GlanceModifier.width(8.dp))
        Text(
            title,
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

@Composable
internal fun WidgetText(
    text: String,
    size: TextUnit = 13.sp,
    color: ColorProvider = GlanceTheme.colors.onSurface,
    bold: Boolean = false,
    maxLines: Int = 1,
    modifier: GlanceModifier = GlanceModifier,
) {
    Text(
        text,
        modifier = modifier,
        style = TextStyle(color = color, fontSize = size, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
        maxLines = maxLines,
    )
}

@Composable
internal fun EmptyWidget(text: String) {
    Box(GlanceModifier.fillMaxSize().cornerRadius(16.dp), contentAlignment = Alignment.Center) {
        WidgetText(text, color = GlanceTheme.colors.onSurfaceVariant)
    }
}

/** The rounded card every widget sits on, filling the cell, with the system widget background. */
@Composable
internal fun GlanceModifier.widgetSurface(padding: Dp = 12.dp): GlanceModifier =
    fillMaxSize().appWidgetBackground().cornerRadius(22.dp).background(GlanceTheme.colors.widgetBackground).padding(padding)
