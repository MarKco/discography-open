package com.ilsecondodasinistra.discography.core.ui

import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credited_separation
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credited_open_artist
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_credit_records
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Which records of the collection a person appears on: the detail's credits ask it when a row is tapped. Provided at the root. */
interface CreditLookup {
    /** Every record where [artistId] appears, as main artist or in the credits. */
    fun recordsOf(artistId: Long): Flow<List<RecordSummary>>
}

val LocalCreditLookup = staticCompositionLocalOf<CreditLookup> {
    object : CreditLookup {
        override fun recordsOf(artistId: Long): Flow<List<RecordSummary>> = flowOf(emptyList())
    }
}

/**
 * A sheet with a list of records: [title] and the count, and, when [artistId] is a person with a page of their own, the buttons
 * to that page and to the degrees of separation from them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditRecordsSheet(
    title: String,
    records: List<RecordSummary>,
    artistId: Long,
    onDismiss: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onRecordClick: (String) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
        Text(
            pluralStringResource(Res.plurals.core_ui_credit_records, records.size, records.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        if (artistId > 0) {
            Row(Modifier.padding(horizontal = 12.dp)) {
                TextButton(onClick = { onArtistClick(artistId) }) { Text(stringResource(Res.string.core_ui_credited_open_artist)) }
                TextButton(onClick = { onSeparationClick(artistId) }) { Text(stringResource(Res.string.core_ui_credited_separation)) }
            }
        }
        LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            items(records, key = { it.key }) { record -> CreditRecordRow(record) { onRecordClick(record.key) } }
        }
    }
}

@Composable
private fun CreditRecordRow(record: RecordSummary, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RecordCover(record.cover, null, Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)), thumbnail = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(record.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                record.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        (record.originalYear ?: record.year)?.let {
            Spacer(Modifier.width(8.dp))
            Text(it.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
        }
    }
}
