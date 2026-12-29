package com.ilsecondodasinistra.discography

import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ilsecondodasinistra.discography.core.data.BackgroundWork
import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.UserPreferencesRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingController
import com.ilsecondodasinistra.discography.core.data.listening.RecordPosition
import com.ilsecondodasinistra.discography.core.model.TrackType
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Debug only: fake listening history for widget preview screenshots.
 * `adb shell am broadcast -n <pkg>/.DemoListensReceiver` adds ~200 listens over 14 months,
 * `--ez clear true` deletes the whole history.
 */
class DemoListensReceiver : BroadcastReceiver() {

    private object DemoEntryPoint : KoinComponent {
        fun collection(): CollectionRepository = get()
        fun listening(): ListeningRepository = get()
        fun nowPlaying(): NowPlayingController = get()
        fun preferences(): UserPreferencesRepository = get()
        fun background(): BackgroundWork = get()
        fun moods(): com.ilsecondodasinistra.discography.core.data.moods.MoodManager = get()
    }

    override fun onReceive(context: Context, intent: Intent) {
        val entryPoint = DemoEntryPoint
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // `--ez moods true`: asks Last.fm for the moods of the collection (the log tag is "Moods").
                if (intent.getBooleanExtra("moods", false)) entryPoint.background().enqueueMoods(manual = true)
                // `--es lastfmUser <name> [--ez stats true] [--ez update true]`: the Last.fm user, the switch of the statistics, and the first download.
                intent.getStringExtra("lastfmUser")?.let { user ->
                    entryPoint.preferences().setLastfmUser(user)
                    entryPoint.preferences().setLastfmEnabled(true)
                    if (intent.hasExtra("stats")) entryPoint.preferences().setLastfmInStats(intent.getBooleanExtra("stats", false))
                    if (intent.getBooleanExtra("update", false)) entryPoint.background().enqueueLastfm(manual = true)
                    return@launch
                }
                val listening = entryPoint.listening()
                if (intent.getBooleanExtra("clear", false)) {
                    listening.observeListens().first().forEach { listening.delete(it.id) }
                    return@launch
                }
                // `--es recognized <recordKey> [--ei track <n>] [--ei seconds <into the song>]`: the record on the turntable as if "Riconosci"
                // had heard its n-th track (0 = first) that many seconds in.
                intent.getStringExtra("recognized")?.let { key ->
                    val record = entryPoint.collection().observeRecord(key).first() ?: return@launch
                    val tracks = record.tracklist.filter { it.type == TrackType.Track }
                    val track = tracks.getOrNull(intent.getIntExtra("track", 0)) ?: return@launch
                    val session = RecordPosition.sideSession(record, track, intent.getIntExtra("seconds", 20) * 1_000L)
                    entryPoint.nowPlaying().play(record, System.currentTimeMillis(), session.elapsedMs, session, recognized = true)
                    return@launch
                }
                // `--es play <recordKey> [--ei sideEndsIn <seconds>]`: the record put on by hand, so long ago that its first side ends in that many seconds.
                intent.getStringExtra("play")?.let { key ->
                    val record = entryPoint.collection().observeRecord(key).first() ?: return@launch
                    val sideEnd = RecordPosition.wholeSession(record)?.tracks?.zipWithNext()?.firstOrNull { (a, b) -> b.startMs > a.startMs + a.durationMs }?.first
                    val elapsed = sideEnd?.let { it.startMs + it.durationMs - intent.getIntExtra("sideEndsIn", 60) * 1_000L } ?: 0L
                    entryPoint.nowPlaying().play(record, System.currentTimeMillis(), elapsed)
                    return@launch
                }
                val random = Random(33)
                val keys = entryPoint.collection().recordKeys().shuffled(random)
                // A few favourites listened often, a long tail listened once or twice.
                val favourites = keys.take(8)
                val tail = keys.drop(8).take(70)
                val zone = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                repeat(200) { i ->
                    // Denser in recent months, plus a streak in the last days.
                    val daysAgo = if (i < 6) i.toLong() else (random.nextDouble() * random.nextDouble() * 420).toLong() + 1
                    val key = if (random.nextFloat() < 0.45f) favourites.random(random) else tail.random(random)
                    val record = entryPoint.collection().observeRecord(key).first() ?: return@repeat
                    val start = today.minusDays(daysAgo).atTime(18 + random.nextInt(5), random.nextInt(60)).atZone(zone)
                    listening.addManual(record, start.toInstant().toEpochMilli(), if (random.nextFloat() < 0.15f) 0.5f else 1f)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
