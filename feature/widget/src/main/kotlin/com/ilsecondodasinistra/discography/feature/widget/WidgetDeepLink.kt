package com.ilsecondodasinistra.discography.feature.widget

import com.ilsecondodasinistra.discography.core.model.DeepLinkTarget
import com.ilsecondodasinistra.discography.core.model.StorySpan
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.ilsecondodasinistra.discography.core.model.HomeTab

/**
 * Deep links from widgets into the app. A distinct data URI per target keeps every
 * PendingIntent unique (extras alone would be merged by the system).
 */
object WidgetDeepLink {
    private const val SCHEME = "discography"
    private const val MAIN_ACTIVITY = "com.ilsecondodasinistra.discography.MainActivity"

    fun record(context: Context, key: String) = intent(context, Uri.parse("$SCHEME://record/${Uri.encode(key)}"))

    fun artist(context: Context, id: Long) = intent(context, Uri.parse("$SCHEME://artist/$id"))

    fun home(context: Context) = intent(context, Uri.parse("$SCHEME://home"))

    /** "Statistiche di ascolto". */
    fun stats(context: Context) = intent(context, Uri.parse("$SCHEME://stats"))

    /** The shortcuts of the launcher icon point at these (`res/xml/shortcuts.xml`). */
    fun tab(context: Context, tab: HomeTab) = intent(context, Uri.parse("$SCHEME://tab/${tab.name.lowercase()}"))

    fun quiz(context: Context, start: Boolean = false) = intent(context, Uri.parse(if (start) "$SCHEME://quiz/start" else "$SCHEME://quiz"))

    /** "Riconosci il disco": opens the app and starts listening (the shortcut and the widget). */
    fun recognize(context: Context) = intent(context, Uri.parse("$SCHEME://recognize"))

    /** "Andamento nel tempo" full screen. */
    fun trend(context: Context) = intent(context, Uri.parse("$SCHEME://trend"))

    /** A page's timeline of covers full screen (`TimelineKind`). */
    fun timeline(context: Context, kind: String) = intent(context, Uri.parse("$SCHEME://timeline/${Uri.encode(kind)}"))

    fun parse(intent: Intent?): DeepLinkTarget? {
        val uri = intent?.data?.takeIf { it.scheme == SCHEME } ?: return null
        val value = uri.pathSegments.firstOrNull()
        return when (uri.host) {
            "record" -> value?.let { DeepLinkTarget.Record(it) }
            "artist" -> value?.toLongOrNull()?.let { DeepLinkTarget.Artist(it) }
            "home" -> DeepLinkTarget.Home
            "stats" -> DeepLinkTarget.Stats
            "wall" -> DeepLinkTarget.Wall
            "trend" -> DeepLinkTarget.Trend
            "story" -> value?.let(StorySpan::decode)?.let { DeepLinkTarget.VinylStory(it, uri.pathSegments.getOrNull(1)?.toIntOrNull()) }
            "tab" -> HomeTab.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }?.let { DeepLinkTarget.Tab(it) }
            "quiz" -> DeepLinkTarget.Quiz(start = value == "start")
            "recognize" -> DeepLinkTarget.Recognize
            "timeline" -> value?.let { DeepLinkTarget.Timeline(it) }
            else -> null
        }
    }

    private fun intent(context: Context, uri: Uri) = Intent(Intent.ACTION_VIEW, uri)
        .setClassName(context.packageName, MAIN_ACTIVITY)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
}
