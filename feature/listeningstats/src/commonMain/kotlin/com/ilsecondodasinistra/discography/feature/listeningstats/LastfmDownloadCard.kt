package com.ilsecondodasinistra.discography.feature.listeningstats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.ui.LastfmBadge
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_download_button
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_download_interrupted
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_download_retry
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_download_running
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_download_running_count
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_download_starting
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_download_text
import com.ilsecondodasinistra.discography.feature.listeningstats.generated.resources.feature_listeningstats_lastfm_download_title
import java.text.NumberFormat
import java.util.Locale
import org.jetbrains.compose.resources.stringResource

private val count = NumberFormat.getIntegerInstance(Locale.ITALIAN)

/**
 * The offer to download the Last.fm history of the user that is set (maybe by another device, through the sync) and has none on this device. Nothing starts by itself:
 * the download takes about half an hour, so it begins when the button is tapped; while it runs the card shows how far it is.
 */
@Composable
internal fun LastfmDownloadCard(toggle: LastfmToggle, onDownload: () -> Unit) {
    if (!toggle.needsDownload && !toggle.downloading) return
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LastfmBadge(size = 28.dp)
                Text(stringResource(Res.string.feature_listeningstats_lastfm_download_title), style = MaterialTheme.typography.titleMedium)
            }
            if (toggle.downloading) {
                val progress = toggle.progress
                val total = progress?.total
                Text(
                    when {
                        progress != null && total != null && total > 0 ->
                            stringResource(Res.string.feature_listeningstats_lastfm_download_running, count.format(progress.done), count.format(total))
                        progress != null && progress.done > 0 -> stringResource(Res.string.feature_listeningstats_lastfm_download_running_count, count.format(progress.done))
                        else -> stringResource(Res.string.feature_listeningstats_lastfm_download_starting)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (progress != null && total != null && total > 0) {
                    LinearProgressIndicator(progress = { (progress.done.toFloat() / total).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            } else {
                Text(
                    if (toggle.interrupted) stringResource(Res.string.feature_listeningstats_lastfm_download_interrupted)
                    else stringResource(Res.string.feature_listeningstats_lastfm_download_text, toggle.user),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = onDownload) {
                    Text(stringResource(if (toggle.interrupted) Res.string.feature_listeningstats_lastfm_download_retry else Res.string.feature_listeningstats_lastfm_download_button))
                }
            }
        }
    }
}
