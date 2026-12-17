package com.ilsecondodasinistra.discography.feature.quiz

import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_separation
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_open_artist
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_track
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_released
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_pressed_in
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_player
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_person
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_listened
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_label
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_instrument
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_genre_italian
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_genre_foreign
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_genre
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_from
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_chain
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_bought_in
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_bought_at
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_kind_artist
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_empty_person
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_empty_instrument
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_sheet_empty
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_records
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_main
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_decade_old
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_decade_new
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.Res
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.QuizData
import com.ilsecondodasinistra.discography.core.model.QuizDetail
import com.ilsecondodasinistra.discography.core.model.QuizFigure
import com.ilsecondodasinistra.discography.core.model.QuizReveal
import com.ilsecondodasinistra.discography.core.model.QuizSheet
import com.ilsecondodasinistra.discography.core.model.QuizSheetRow
import com.ilsecondodasinistra.discography.core.model.formatEuro
import com.ilsecondodasinistra.discography.core.model.formatShort
import com.ilsecondodasinistra.discography.core.model.sheet
import com.ilsecondodasinistra.discography.core.ui.MutedText
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The sheet an answer opens once the question is answered: what the collection says about [detail] (the records of an artist, genre, decade, label,
 * the listens of a weekday, the chain of a separation…). The data is loaded by [loadData] the first time (an instant while playing, a moment from the
 * history). A record tapped, or a button to the artist, closes the sheet and goes there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuizInfoSheet(
    detail: QuizDetail,
    loadData: suspend () -> QuizData,
    onDismiss: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
) {
    val sheet by produceState<QuizSheet?>(null, detail) { value = withContext(Dispatchers.Default) { loadData().sheet(detail) } }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
        val shown = sheet
        if (shown == null) {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp) }
        } else {
            SheetContent(shown, onDismiss, onRecordClick, onArtistClick, onSeparationClick)
        }
    }
}

@Composable
private fun SheetContent(
    sheet: QuizSheet,
    onDismiss: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
) {
    Text(sheet.heading(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
    Text(
        sheet.detail.kindText(),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp),
    )
    if (sheet.rows.isNotEmpty()) {
        MutedText(pluralStringResource(Res.plurals.feature_quiz_reveal_records, sheet.rows.size, sheet.rows.size), Modifier.padding(horizontal = 24.dp, vertical = 2.dp))
    }
    if (sheet.artistId > 0) {
        Row(Modifier.padding(horizontal = 12.dp)) {
            TextButton(onClick = { onDismiss(); onArtistClick(sheet.artistId) }) { Text(stringResource(Res.string.feature_quiz_sheet_open_artist)) }
            TextButton(onClick = { onDismiss(); onSeparationClick(sheet.artistId) }) { Text(stringResource(Res.string.feature_quiz_sheet_separation)) }
        }
    }
    if (sheet.rows.isEmpty()) {
        Text(
            sheet.emptyText(),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 24.dp),
        )
    } else {
        LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            items(sheet.rows, key = { it.record.key }) { row -> RecordLine(row) { onDismiss(); onRecordClick(row.record.key) } }
        }
    }
}

@Composable
private fun RecordLine(row: QuizSheetRow, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RecordCover(row.record.cover, null, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)), thumbnail = true)
        Column(Modifier.weight(1f)) {
            Text(row.record.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(row.record.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val figures = listOfNotNull(row.figure, row.extra).map { it.text() }.filter { it.isNotBlank() }
            if (figures.isNotEmpty()) Text(figures.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.width(4.dp))
    }
}

/** A figure beside a record, as words: a date as "mar 1975", listens, a price, roles. */
@Composable
private fun QuizFigure.text(): String = when (this) {
    is QuizFigure.Date -> PartialDate.parse(raw)?.formatShort() ?: raw
    is QuizFigure.Listens -> listensText(weight)
    is QuizFigure.Euro -> formatEuro(cents)
    is QuizFigure.Text -> if (value == QuizReveal.MAIN) stringResource(Res.string.feature_quiz_reveal_main) else value
}

/** The title of the sheet: names as they are; decades, weekdays and countries in Italian. */
@Composable
private fun QuizSheet.heading(): String = when (val kind = detail) {
    is QuizDetail.Decade, is QuizDetail.ListenedDecade -> title.toIntOrNull()?.let { decadeName(it) } ?: title
    is QuizDetail.ListenedOn -> kind.day.getDisplayName(TextStyle.FULL, Locale.ITALIAN).replaceFirstChar { it.uppercase() }
    is QuizDetail.ArtistsFrom -> Locale.Builder().setRegion(kind.country).build().getDisplayCountry(Locale.ITALIAN).ifBlank { title }
    else -> title
}

@Composable
internal fun decadeName(year: Int): String =
    if (year < 2000) stringResource(Res.string.feature_quiz_decade_old, (year % 100).toString().padStart(2, '0')) else stringResource(Res.string.feature_quiz_decade_new, year)

/** What the list under the title is. */
@Composable
private fun QuizDetail.kindText(): String = when (this) {
    is QuizDetail.Year, is QuizDetail.Decade -> stringResource(Res.string.feature_quiz_sheet_kind_released)
    is QuizDetail.Genre -> stringResource(Res.string.feature_quiz_sheet_kind_genre)
    is QuizDetail.GenreByNationality -> stringResource(
        if (nationality == Nationality.Foreign) Res.string.feature_quiz_sheet_kind_genre_foreign else Res.string.feature_quiz_sheet_kind_genre_italian,
    )
    is QuizDetail.Label, is QuizDetail.PressedBy -> stringResource(Res.string.feature_quiz_sheet_kind_label)
    is QuizDetail.ArtistNamed, is QuizDetail.ArtistRecords -> stringResource(Res.string.feature_quiz_sheet_kind_artist)
    is QuizDetail.Person, is QuizDetail.PersonNamed -> stringResource(Res.string.feature_quiz_sheet_kind_person)
    is QuizDetail.Player -> stringResource(Res.string.feature_quiz_sheet_kind_player)
    is QuizDetail.Instrument -> stringResource(Res.string.feature_quiz_sheet_kind_instrument, instrument)
    is QuizDetail.Track -> stringResource(Res.string.feature_quiz_sheet_kind_track)
    is QuizDetail.PressedIn -> stringResource(Res.string.feature_quiz_sheet_kind_pressed_in)
    is QuizDetail.ArtistsFrom -> stringResource(Res.string.feature_quiz_sheet_kind_from)
    is QuizDetail.ListenedDecade, is QuizDetail.ListenedOn -> stringResource(Res.string.feature_quiz_sheet_kind_listened)
    is QuizDetail.BoughtAt -> stringResource(Res.string.feature_quiz_sheet_kind_bought_at)
    is QuizDetail.BoughtIn -> stringResource(Res.string.feature_quiz_sheet_kind_bought_in)
    is QuizDetail.Chain -> stringResource(Res.string.feature_quiz_sheet_kind_chain)
}

@Composable
private fun QuizSheet.emptyText(): String = when (val kind = detail) {
    is QuizDetail.Instrument -> stringResource(Res.string.feature_quiz_sheet_empty_instrument, kind.instrument)
    is QuizDetail.PersonNamed -> stringResource(Res.string.feature_quiz_sheet_empty_person)
    else -> stringResource(Res.string.feature_quiz_sheet_empty)
}
